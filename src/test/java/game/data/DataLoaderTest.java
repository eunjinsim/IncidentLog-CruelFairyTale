package game.data;

import static org.junit.jupiter.api.Assertions.*;

import game.model.Clue;
import game.model.Dialogue;
import game.model.Ending;
import game.model.Place;
import game.model.Question;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class DataLoaderTest {

    private static GameData data;

    @BeforeAll
    static void load() {
        data = DataLoader.load();
    }

    private static Set<String> ids(List<String> l) {
        return Set.copyOf(l);
    }

    // ---------- 개수 ----------

    @Test
    void 데이터_개수는_설계서와_같다() {
        assertEquals(11, data.clues().size());
        assertEquals(16, data.questions().size());
        assertEquals(4, data.suspects().size());
        assertEquals(4, data.endings().size());
    }

    @Test
    void 용의자_순서는_신데렐라_아나스타샤_드리젤라_왕자() {
        assertEquals(List.of("CINDERELLA", "ANASTASIA", "DRIZELLA", "PRINCE"),
                data.suspects().stream().map(s -> s.id()).toList());
    }

    // ---------- 단서 ----------

    @Test
    void 장소별_단서_개수() {
        Map<Place, Long> byPlace = data.clues().stream()
                .collect(Collectors.groupingBy(Clue::place, Collectors.counting()));
        assertEquals(4L, byPlace.get(Place.HALL));
        assertEquals(4L, byPlace.get(Place.KITCHEN));
        assertEquals(3L, byPlace.get(Place.TEA));
    }

    @Test
    void 필수_단서는_7개() {
        Set<String> required = data.clues().stream().filter(Clue::required)
                .map(Clue::id).collect(Collectors.toSet());
        assertEquals(Set.of("H1", "H4", "H5", "K1", "K2", "T1", "T4"), required);
    }

    // ---------- 질문 ----------

    @Test
    void 기본_질문은_B1_B4_네_개() {
        List<String> basic = data.questions().stream().filter(Question::isBasic).map(Question::id).toList();
        assertEquals(List.of("B1", "B2", "B3", "B4"), basic);
    }

    @Test
    void 필수_단서_7개만으로_질문_12개가_열린다() {
        Set<String> required = data.clues().stream().filter(Clue::required)
                .map(Clue::id).collect(Collectors.toSet());
        long open = data.questions().stream()
                .filter(q -> q.isBasic() || required.contains(q.unlockedBy())).count();
        assertEquals(12, open);
    }

    @Test
    void 모든_질문에_4명_전원의_답이_있다() {
        for (Question q : data.questions()) {
            assertEquals(Set.of("CINDERELLA", "ANASTASIA", "DRIZELLA", "PRINCE"), q.answers().keySet(), q.id());
        }
    }

    @Test
    void 답_표_샘플() {
        Question c10 = data.question("C10");
        assertTrue(c10.answers().get("DRIZELLA"));
        assertFalse(c10.answers().get("CINDERELLA"));
        assertFalse(c10.answers().get("ANASTASIA"));
        assertFalse(c10.answers().get("PRINCE"));
        assertEquals("T1", c10.unlockedBy());

        Question b3 = data.question("B3");
        assertTrue(b3.answers().values().stream().allMatch(b -> b));
    }

    // ---------- 참조 무결성 ----------

    @Test
    void 데이터의_모든_참조가_올바르다() {
        assertEquals(List.of(), data.validate());
    }

    @Test
    void 잘못된_참조는_validate가_잡아낸다() {
        Question bad = new Question("X1", "깨진 질문",
                Map.of("CINDERELLA", true, "ANASTASIA", true, "DRIZELLA", true, "PRINCE", true), "NOPE");
        GameData broken = new GameData(data.clues(), List.of(bad),
                data.suspects(), data.endings(), data.dialogue());
        assertFalse(broken.validate().isEmpty());
    }

    // ---------- 대사 / 엔딩 ----------

    @Test
    void 대사_구성() {
        Dialogue d = data.dialogue();
        assertEquals(6, d.prologue().size());
        assertEquals(4, d.rat().size());
        assertEquals(List.of("A_CIN", "A_ANA", "A_DRI", "A_PRI"),
                d.interview().stream().map(l -> l.alibiId()).toList());
        assertEquals(ids(List.of("visit1", "visit2", "timerEnd", "questionLast", "questionEmpty")),
                d.monologue().keySet());
    }

    @Test
    void 개인_심문은_용의자_4명_모두_있고_기록_문구가_있다() {
        var talks = data.dialogue().personalTalks();
        assertEquals(List.of("CINDERELLA", "ANASTASIA", "DRIZELLA", "PRINCE"),
                talks.stream().map(t -> t.suspectId()).toList());
        for (var t : talks) {
            assertEquals(3, t.questions().size(), t.suspectId() + ": 처음 질문은 3개");
            for (var q : t.questions()) {
                assertFalse(q.followUps().isEmpty(), "물으면 새 질문이 늘어나야 한다: " + q.question());
            }
        }
    }

    @Test
    void 쥐_대사에는_왕자와_와인이_없다() {
        for (String line : data.dialogue().rat()) {
            assertFalse(line.contains("왕자") || line.contains("와인"), line);
        }
    }

    @Test
    void 엔딩은_왕자만_정답() {
        for (Ending e : data.endings()) {
            assertEquals(e.accusedId().equals("PRINCE"), e.correct(), e.accusedId());
        }
    }

    @Test
    void 배드엔딩_신문은_단서의_정체를_말하지_않는다() {
        for (Ending e : data.endings()) {
            if (e.correct()) continue;
            String text = e.headline() + e.subtitle();
            for (String secret : List.of("설탕", "쥐약", "은고리", "와인", "투구꽃")) {
                assertFalse(text.contains(secret), e.accusedId() + " 신문에 '" + secret + "' 노출");
            }
        }
    }
}
