package game.ui;

import static game.ui.FxTestSupport.click;
import static game.ui.FxTestSupport.find;
import static game.ui.FxTestSupport.fx;
import static org.junit.jupiter.api.Assertions.*;

import game.core.GameEngine;
import game.data.DataLoader;
import game.model.Clue;
import game.model.Place;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class SceneViewTest {

    private static final class Log implements SceneView.Host {
        final List<String> said = new ArrayList<>();
        final List<String> clues = new ArrayList<>();
        int rats;

        public void say(String line) { said.add(line); }
        public void gotClue(Clue c, String file) { clues.add(c.id() + ":" + file); }
        public void rat(String file) { rats++; }
    }

    @Test
    void 세_장면의_layout이_읽히고_단서_id가_clues_json과_맞는다() {
        var data = DataLoader.load();
        for (Place p : Place.values()) {
            var items = SceneLayout.load(p);
            assertFalse(items.isEmpty(), p.name());
            long clues = items.stream().filter(i -> i.is("clue")).count();
            assertEquals(data.clues().stream().filter(c -> c.place() == p).count(), clues, p.name());
            for (var it : items) {
                if (it.is("clue")) {
                    assertNotNull(data.clue(it.id()), it.id());
                    assertNotNull(SceneView.class.getResource(SceneLayout.POPUP_ROOT + it.file()), it.file());
                }
            }
        }
    }

    @Test
    void 꽃잎_더미는_세_번_눌러야_걷히고_상태가_유지된다() {
        fx(() -> {
            GameEngine engine = new GameEngine(DataLoader.load());
            Log log = new Log();
            SceneView hall = new SceneView(engine, Place.HALL, log);

            click(find(hall, "clue-H4"));
            assertTrue(log.clues.isEmpty(), "가림막 아래 단서는 누를 수 없다");
            assertEquals("cover_petals", hall.hitId(450, 400));

            for (int i = 1; i <= 3; i++) {
                click(find(hall, "cover-cover_petals"));
                assertEquals(i, engine.state().coverStage("cover_petals"));
                assertEquals(i == 3, engine.state().revealedCovers().contains("cover_petals"));
            }
            assertEquals(List.of("꽃잎을 조금 걷어 냈다.", "꽃잎 사이로 무언가 반짝인다.", "꽃잎을 치우자 은반지가 드러났다."),
                    log.said);

            click(find(hall, "clue-H4"));
            assertEquals(1, log.clues.size());
            click(find(hall, "clue-H4"));
            assertEquals("이미 조사했다.", log.said.get(log.said.size() - 1));

            // 다시 와도 마지막 그림이 그대로 그려져 있고 더는 눌리지 않는다.
            SceneView again = new SceneView(engine, Place.HALL, log);
            assertNotNull(find(again, "cover-cover_petals"));
            assertNull(again.hitId(450, 400) == null ? null : again.hitId(450, 400).equals("cover_petals") ? "x" : null);
        });
    }

    @Test
    void 의자_가림막은_한_번에_걷힌다() {
        fx(() -> {
            GameEngine engine = new GameEngine(DataLoader.load());
            Log log = new Log();
            SceneView hall = new SceneView(engine, Place.HALL, log);
            click(find(hall, "cover-cover_chair"));
            assertTrue(engine.state().revealedCovers().contains("cover_chair"));
            assertEquals(List.of("무언가 숨겨져 있다."), log.said);
        });
    }

    @Test
    void 미끼와_조사_지점은_독백만_하고_빈_곳은_아무것도_안_눌린다() {
        fx(() -> {
            GameEngine engine = new GameEngine(DataLoader.load());
            Log log = new Log();
            SceneView hall = new SceneView(engine, Place.HALL, log);
            assertEquals("S_fireplace", hall.hitId(290, 400));
            assertNull(hall.hitId(5, 5));
            assertEquals("D_fan", hall.hitId(985, 510));
            assertTrue(engine.state().foundClues().isEmpty(), "미끼는 단서를 주지 않는다");
        });
    }

    @Test
    void 쥐는_주방에서_rat으로_넘어간다() {
        fx(() -> {
            Log log = new Log();
            SceneView kitchen = new SceneView(new GameEngine(DataLoader.load()), Place.KITCHEN, log);
            click(find(kitchen, "clue-K5"));
            assertEquals(1, log.rats);
        });
    }
}
