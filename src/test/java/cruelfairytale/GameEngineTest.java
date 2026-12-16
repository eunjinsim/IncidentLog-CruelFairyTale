package cruelfairytale;

import static org.junit.jupiter.api.Assertions.*;

import cruelfairytale.data.CaseLoader;
import cruelfairytale.logic.GameEngine;
import cruelfairytale.logic.TimelineEntry;
import cruelfairytale.model.Case;
import cruelfairytale.model.Clue;
import cruelfairytale.model.Question;
import cruelfairytale.model.Suspect;
import cruelfairytale.model.Truth;
import cruelfairytale.model.UnlockType;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class GameEngineTest {

    private Case gameCase;
    private GameEngine engine;

    @BeforeEach
    void setUp() {
        gameCase = CaseLoader.load("/data/cinderella.json");
        engine = new GameEngine(gameCase);
    }

    // ---------- 데이터 구조 검증 (기획 JSON 작성 시 실수 방지) ----------

    @Test
    void 용의자는_4명이고_진실은_각_5개_총_20개() {
        assertEquals(4, gameCase.getSuspects().size());
        for (Suspect s : gameCase.getSuspects()) {
            assertEquals(5, s.getTruths().size(), s.getName());
        }
    }

    @Test
    void 진실_1_4번은_QUESTION_5번은_CLUE() {
        for (Suspect s : gameCase.getSuspects()) {
            for (int i = 0; i < 5; i++) {
                UnlockType expected = (i == 4) ? UnlockType.CLUE : UnlockType.QUESTION;
                assertEquals(expected, s.getTruths().get(i).getUnlockType(), s.getId() + " #" + (i + 1));
            }
        }
    }

    @Test
    void 모든_진실은_질문_또는_단서로_해금_가능하다() {
        Set<String> reachable = new HashSet<>();
        for (Question q : gameCase.getQuestions()) {
            for (Question.Unlock u : q.getUnlocks()) {
                reachable.add(u.getSuspectId() + "/" + u.getTruthId());
            }
        }
        for (Clue c : gameCase.getClues()) {
            reachable.add(c.getTargetSuspectId() + "/" + c.getTargetTruthId());
        }
        for (Suspect s : gameCase.getSuspects()) {
            for (Truth t : s.getTruths()) {
                assertTrue(reachable.contains(s.getId() + "/" + t.getId()), "해금 불가: " + t.getId());
            }
        }
    }

    @Test
    void 질문은_12개보다_많고_범인은_실존_용의자() {
        assertTrue(gameCase.getQuestions().size() > 12);
        assertNotNull(gameCase.findSuspect(gameCase.getCulpritId()));
    }

    // ---------- 질문 / O·X 판정 ----------

    @Test
    void 초기_질문_횟수는_12() {
        assertEquals(12, engine.getState().getRemainingQuestions());
    }

    @Test
    void 질문하면_4명_동시에_OX가_나오고_횟수가_차감된다() {
        Map<String, Boolean> r = engine.ask("q1");
        assertEquals(4, r.size());
        assertTrue(r.values().stream().allMatch(b -> b));
        assertEquals(11, engine.getState().getRemainingQuestions());
        assertTrue(gameCase.findSuspect("cinderella").findTruth("cinderella_1").isUnlocked());
    }

    @Test
    void 일부_용의자만_O가_나오는_질문() {
        Map<String, Boolean> r = engine.ask("q3");
        assertFalse(r.get("cinderella"));
        assertTrue(r.get("stepmother"));
        assertTrue(r.get("stepsister"));
        assertFalse(r.get("godmother"));
    }

    @Test
    void 아무도_반응하지_않는_질문도_횟수를_차감한다() {
        Map<String, Boolean> r = engine.ask("q11");
        assertTrue(r.values().stream().noneMatch(b -> b));
        assertEquals(11, engine.getState().getRemainingQuestions());
    }

    @Test
    void 같은_질문은_두_번_할_수_없다() {
        engine.ask("q1");
        assertThrows(IllegalStateException.class, () -> engine.ask("q1"));
        assertEquals(11, engine.getState().getRemainingQuestions());
    }

    @Test
    void 횟수를_모두_쓰면_더_질문할_수_없다() {
        for (int i = 1; i <= 12; i++) {
            engine.ask("q" + i);
        }
        assertEquals(0, engine.getState().getRemainingQuestions());
        assertThrows(IllegalStateException.class, () -> engine.ask("q13"));
    }

    // ---------- 장소 / 단서 ----------

    @Test
    void 다른_장소의_단서는_획득할_수_없다() {
        // 시작 장소는 첫 번째 장소(ballroom)
        assertThrows(IllegalStateException.class, () -> engine.collectClue("glass_shoe"));
    }

    @Test
    void 장소를_이동해_단서를_획득한다() {
        engine.moveTo("clock_tower");
        assertTrue(engine.collectClue("glass_shoe"));
        assertFalse(engine.collectClue("glass_shoe"), "중복 획득은 false");
        assertTrue(engine.getState().hasClue("glass_shoe"));
    }

    // ---------- 단서 제시 ----------

    @Test
    void 획득하지_않은_단서는_제시할_수_없다() {
        assertThrows(IllegalStateException.class, () -> engine.presentClue("glass_shoe", "cinderella"));
    }

    @Test
    void 올바른_용의자에게_단서를_제시하면_5번째_진실이_열린다() {
        engine.moveTo("clock_tower");
        engine.collectClue("glass_shoe");
        Optional<Truth> t = engine.presentClue("glass_shoe", "cinderella");
        assertTrue(t.isPresent());
        assertEquals("cinderella_5", t.get().getId());
        assertTrue(t.get().isUnlocked());
    }

    @Test
    void 다른_용의자에게_제시하면_아무_일도_없다() {
        engine.moveTo("clock_tower");
        engine.collectClue("glass_shoe");
        assertTrue(engine.presentClue("glass_shoe", "godmother").isEmpty());
        assertFalse(gameCase.findSuspect("cinderella").findTruth("cinderella_5").isUnlocked());
    }

    @Test
    void 단서_제시는_질문_횟수를_차감하지_않는다() {
        engine.moveTo("clock_tower");
        engine.collectClue("glass_shoe");
        engine.presentClue("glass_shoe", "cinderella");
        assertEquals(12, engine.getState().getRemainingQuestions());
    }

    // ---------- 타임라인 ----------

    @Test
    void 타임라인은_시간순이고_자정_이후가_맨_뒤() {
        engine.ask("q1");
        engine.moveTo("ballroom");
        engine.collectClue("pumpkin_track");
        engine.presentClue("pumpkin_track", "godmother"); // 00:00

        List<TimelineEntry> tl = engine.timeline();
        List<String> times = tl.stream().map(TimelineEntry::time).toList();
        assertEquals(List.of("21:00", "21:30", "22:00", "23:40", "00:00"), times);
    }

    // ---------- 범인 지목 ----------

    @Test
    void 범인_지목_판정() {
        assertTrue(engine.accuse(gameCase.getCulpritId()));
        assertFalse(new GameEngine(gameCase).accuse("cinderella"));
    }
}
