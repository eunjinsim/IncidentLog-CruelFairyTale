package game.core;

import static org.junit.jupiter.api.Assertions.*;

import game.data.DataLoader;
import game.data.GameData;
import game.model.DialogueLine;
import game.model.Ending;
import game.model.Question;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class GameEngineTest {

    private static GameData data;
    private GameEngine engine;

    @BeforeAll
    static void loadData() {
        data = DataLoader.load();
    }

    @BeforeEach
    void setUp() {
        engine = new GameEngine(data);
    }

    private List<String> unlockedIds() {
        return engine.unlockedQuestions().stream().map(Question::id).toList();
    }

    private void collect(String... clueIds) {
        for (String id : clueIds) {
            engine.collectClue(id);
        }
    }

    private void interviewAll() {
        while (engine.nextInterview().isPresent()) {
            // 면담 4명 모두 진행
        }
    }

    // ---------- (1) 단서 획득 시 문장 해금 ----------

    @Test
    void 처음에는_기본_문장_4개만_열려_있다() {
        assertEquals(List.of("B1", "B2", "B3", "B4"), unlockedIds());
    }

    @Test
    void 단서를_얻으면_연결된_문장이_열린다() {
        assertTrue(engine.collectClue("H5"));
        assertTrue(unlockedIds().containsAll(List.of("C3", "C11")), "H5는 C3, C11을 연다");
        assertEquals(6, unlockedIds().size());
    }

    @Test
    void 같은_단서를_다시_얻으면_false() {
        assertTrue(engine.collectClue("H1"));
        assertFalse(engine.collectClue("H1"));
        assertEquals(Set.of("H1"), engine.state().foundClues());
    }

    @Test
    void 필수_단서_7개로_문장_12개가_열린다() {
        collect("H1", "H4", "H5", "K1", "K2", "T1", "T4");
        assertEquals(12, unlockedIds().size());
    }

    @Test
    void 열리지_않은_문장은_물을_수_없다() {
        assertThrows(IllegalStateException.class, () -> engine.ask("C1"));
        assertEquals(Constants.MAX_QUESTIONS, engine.state().questionsLeft());
    }

    // ---------- (2) 질문 횟수 소진 ----------

    @Test
    void 질문하면_4명의_답이_순서대로_나오고_횟수와_로그가_갱신된다() {
        GameEngine.AskResult r = engine.ask("B1");
        assertEquals(List.of("CINDERELLA", "ANASTASIA", "DRIZELLA", "PRINCE"), List.copyOf(r.answers().keySet()));
        assertEquals(Map.of("CINDERELLA", true, "ANASTASIA", false, "DRIZELLA", false, "PRINCE", false),
                r.answers());
        assertEquals(Constants.MAX_QUESTIONS - 1, engine.state().questionsLeft());
        assertEquals(4, engine.state().questionLog().size(), "O와 X 모두 로그에 쌓인다");
    }

    @Test
    void 같은_문장은_두_번_물을_수_없다() {
        engine.ask("B1");
        assertThrows(IllegalStateException.class, () -> engine.ask("B1"));
        assertEquals(Constants.MAX_QUESTIONS - 1, engine.state().questionsLeft());
    }

    @Test
    void 질문_6번을_다_쓰면_더_물을_수_없다() {
        collect("H1", "H4", "K2");
        for (String q : List.of("B1", "B2", "B3", "B4", "C1", "C4")) {
            engine.ask(q);
        }
        assertEquals(0, engine.state().questionsLeft());
        assertThrows(IllegalStateException.class, () -> engine.ask("C6"));
        assertEquals(24, engine.state().questionLog().size());
    }

    @Test
    void 독백_신호는_마지막_1번과_소진_때만_나온다() {
        collect("H1", "H4");
        assertNull(engine.ask("B1").monologueKey());
        assertNull(engine.ask("B2").monologueKey());
        assertNull(engine.ask("B3").monologueKey());
        assertNull(engine.ask("B4").monologueKey());
        assertEquals("questionLast", engine.ask("C1").monologueKey());
        assertEquals("questionEmpty", engine.ask("C4").monologueKey());
    }

    // ---------- (4) 방문 횟수 ----------

    @Test
    void 방문은_첫_조사를_포함해_2번까지_재방문은_1번() {
        assertEquals(1, engine.startVisit());
        assertEquals(Constants.MAX_VISITS - 1, engine.state().visitsLeft());
        assertEquals(1, engine.state().visitsLeft());
        assertTrue(engine.canRevisit());
        assertEquals(2, engine.startVisit());
        assertEquals(0, engine.state().visitsLeft());
        assertFalse(engine.canRevisit());
        assertThrows(IllegalStateException.class, () -> engine.startVisit());
    }

    // ---------- 개인 심문 ----------

    @Test
    void 개인_심문은_시작하면_용의자마다_한_번이고_질문_횟수를_쓰지_않는다() {
        assertTrue(engine.canTalkPersonally("PRINCE"));
        var first = engine.startPersonal("PRINCE");
        assertEquals(3, first.size(), "첫 질문 후보는 3개");
        assertEquals(Constants.MAX_PERSONAL - 1, engine.state().personalLeft());
        assertEquals(Constants.MAX_QUESTIONS, engine.state().questionsLeft());
        assertFalse(engine.canTalkPersonally("PRINCE"), "같은 사람과 두 번은 못 한다");
        assertThrows(IllegalStateException.class, () -> engine.startPersonal("PRINCE"));
        assertTrue(engine.canTalkPersonally("CINDERELLA"));
    }

    @Test
    void 질문을_하나_물으면_그_답변에서_이어지는_새_질문이_목록_끝에_늘어난다() {
        engine.startPersonal("PRINCE");
        assertEquals(3, engine.personalEntries("PRINCE").size());

        var asked = engine.askPersonal("PRINCE", 0);
        assertFalse(asked.answer().isBlank());
        var entries = engine.personalEntries("PRINCE");
        assertEquals(3 + asked.followUps().size(), entries.size(), "처음 3개 + 새로 생긴 질문");
        assertTrue(entries.get(0).asked(), "물은 질문은 표시된다");
        assertFalse(entries.get(1).asked());
        for (int i = 3; i < entries.size(); i++) {
            assertTrue(entries.get(i).newlyAdded(), "새 질문은 목록 끝에 붙는다");
            assertEquals(asked.followUps().get(i - 3).question(), entries.get(i).branch().question());
        }
        assertEquals(2 + asked.followUps().size(), engine.personalOptions("PRINCE").size(),
                "남은 처음 질문 2개 + 새 질문");
    }

    @Test
    void 총_3번_묻고_나면_더_묻지_못한다() {
        engine.startPersonal("PRINCE");
        for (int i = 0; i < Constants.PERSONAL_QUESTIONS; i++) {
            assertFalse(engine.personalOptions("PRINCE").isEmpty());
            engine.askPersonal("PRINCE", 0);
        }
        assertTrue(engine.personalOptions("PRINCE").isEmpty());
        assertEquals(Constants.PERSONAL_QUESTIONS, engine.personalRecord("PRINCE").size());
        assertTrue(engine.personalEntries("PRINCE").stream().allMatch(e -> e.optionIndex() < 0));
        assertThrows(IllegalStateException.class, () -> engine.askPersonal("PRINCE", 0));
    }

    @Test
    void 어떤_질문을_물었느냐에_따라_늘어나는_질문이_다르다() {
        engine.startPersonal("DRIZELLA");
        engine.askPersonal("DRIZELLA", 0);
        String viaFirst = engine.personalEntries("DRIZELLA").get(3).branch().question();

        GameEngine other = new GameEngine(data);
        other.startPersonal("DRIZELLA");
        other.askPersonal("DRIZELLA", 1);
        assertNotEquals(viaFirst, other.personalEntries("DRIZELLA").get(3).branch().question());
    }

    @Test
    void 새로_생긴_질문도_물을_수_있다() {
        engine.startPersonal("CINDERELLA");
        engine.askPersonal("CINDERELLA", 0);
        var added = engine.personalEntries("CINDERELLA").get(3);
        assertTrue(added.optionIndex() >= 0);
        var asked = engine.askPersonal("CINDERELLA", added.optionIndex());
        assertEquals(added.branch().question(), asked.question());
        assertEquals(2, engine.personalRecord("CINDERELLA").size());
    }

    @Test
    void 시작하지_않았거나_없는_번호는_고를_수_없다() {
        assertTrue(engine.personalOptions("PRINCE").isEmpty());
        assertThrows(IllegalStateException.class, () -> engine.askPersonal("PRINCE", 0));
        engine.startPersonal("PRINCE");
        assertThrows(IllegalStateException.class, () -> engine.askPersonal("PRINCE", 3));
        assertThrows(IllegalStateException.class, () -> engine.askPersonal("PRINCE", -1));
    }

    @Test
    void 개인_심문_기록은_물은_질문과_답변이_순서대로_남는다() {
        engine.startPersonal("ANASTASIA");
        var a = engine.askPersonal("ANASTASIA", 2);
        var b = engine.askPersonal("ANASTASIA", 0);
        var record = engine.personalRecord("ANASTASIA");
        assertEquals(List.of(a.question(), b.question()), record.stream().map(r -> r.question()).toList());
        assertTrue(engine.personalRecord("PRINCE").isEmpty());
    }
    @Test
    void 개인_심문_횟수를_다_쓰면_더_시작할_수_없다() {
        for (String id : List.of("CINDERELLA", "ANASTASIA", "DRIZELLA", "PRINCE")) {
            if (engine.state().personalLeft() > 0) {
                engine.startPersonal(id);
            }
        }
        assertEquals(0, engine.state().personalLeft());
        assertEquals(4, engine.state().personalDone().size());
        for (String id : List.of("CINDERELLA", "ANASTASIA", "DRIZELLA", "PRINCE")) {
            assertFalse(engine.canTalkPersonally(id), id);
        }
    }
    // ---------- 면담 / 쥐 ----------

    @Test
    void 면담은_신데렐라_아나스타샤_드리젤라_왕자_순서이고_질문_횟수를_쓰지_않는다() {
        for (String expected : List.of("CINDERELLA", "ANASTASIA", "DRIZELLA", "PRINCE")) {
            DialogueLine line = engine.nextInterview().orElseThrow();
            assertEquals(expected, line.suspectId());
        }
        assertTrue(engine.nextInterview().isEmpty());
        assertEquals(Constants.MAX_QUESTIONS, engine.state().questionsLeft());
        assertEquals(List.of("A_CIN", "A_ANA", "A_DRI", "A_PRI"), engine.state().alibis());
        assertTrue(engine.state().alibis().contains("A_DRI"));
    }

    @Test
    void 면담이_남았는지_알_수_있다() {
        assertTrue(engine.hasInterviewsLeft());
        for (int i = 0; i < 3; i++) {
            engine.nextInterview();
        }
        assertTrue(engine.hasInterviewsLeft());
        engine.nextInterview();
        assertFalse(engine.hasInterviewsLeft());
    }

    @Test
    void 쥐는_네_번째_대사를_보면_K5를_준다() {
        List<String> rat = data.dialogue().rat();
        for (int i = 0; i < 3; i++) {
            GameEngine.RatResult r = engine.clickRat();
            assertEquals(rat.get(i), r.line());
            assertFalse(r.gotClue());
        }
        assertFalse(engine.state().foundClues().contains("K5"));

        GameEngine.RatResult fourth = engine.clickRat();
        assertEquals(rat.get(3), fourth.line());
        assertTrue(fourth.gotClue());
        assertTrue(engine.state().foundClues().contains("K5"));

        GameEngine.RatResult again = engine.clickRat();
        assertEquals(rat.get(3), again.line(), "끝난 뒤에는 마지막 대사를 반복");
        assertFalse(again.gotClue());
    }

    @Test
    void K5를_얻으면_C9이_열린다() {
        for (int i = 0; i < 4; i++) {
            engine.clickRat();
        }
        assertTrue(unlockedIds().contains("C9"));
    }

    // ---------- (5) 지목 결과 분기 ----------

    @Test
    void 왕자를_지목하면_정답_엔딩() {
        assertTrue(engine.canAccuse());
        Ending e = engine.accuse("PRINCE");
        assertTrue(e.correct());
        assertEquals("PRINCE", engine.state().accusedId());
    }

    @Test
    void 다른_사람을_지목하면_오답_엔딩이고_형사의_결말이_있다() {
        for (String id : List.of("CINDERELLA", "ANASTASIA", "DRIZELLA")) {
            Ending e = new GameEngine(data).accuse(id);
            assertFalse(e.correct(), id);
            assertEquals(id, e.accusedId());
            assertNotNull(e.fateImage(), id);
        }
    }

    @Test
    void 지목은_한_번만_할_수_있다() {
        engine.accuse("CINDERELLA");
        assertFalse(engine.canAccuse());
        assertThrows(IllegalStateException.class, () -> engine.accuse("PRINCE"));
    }
}
