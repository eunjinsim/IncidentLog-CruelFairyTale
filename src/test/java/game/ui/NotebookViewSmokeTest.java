package game.ui;

import static game.ui.FxTestSupport.*;
import static org.junit.jupiter.api.Assertions.*;

import game.core.GameEngine;
import game.data.DataLoader;
import game.data.GameData;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import org.junit.jupiter.api.Test;

class NotebookViewSmokeTest {

    private static final GameData DATA = DataLoader.load();

    private static NotebookView view(GameEngine engine) {
        NotebookView v = new NotebookView(engine, () -> {});
        new Scene(v.root(), 1280, 720);
        v.open();
        v.root().applyCss();
        v.root().layout();
        return v;
    }

    private static Node item(NotebookView v, String item) {
        return find(v.root(), "item-" + item.replace(':', '_'));
    }

    private static void tab(NotebookView v, String name) {
        press(v.root(), "tab-" + name);
        v.root().applyCss();
        v.root().layout();
    }

    private static String itemText(NotebookView v, String item) {
        return ((Label) item(v, item)).getText();
    }

    private static GameEngine engineWithInterviews() {
        GameEngine engine = new GameEngine(DATA);
        while (engine.nextInterview().isPresent()) {
            // 4명 모두 면담
        }
        return engine;
    }

    @Test
    void 처음에는_닫혀_있고_열고_닫을_수_있다() {
        fx(() -> {
            int[] closed = {0};
            NotebookView v = new NotebookView(new GameEngine(DATA), () -> closed[0]++);
            assertFalse(v.isOpen());
            v.open();
            assertTrue(v.isOpen());
            press(v.root(), "notebook-close");
            assertFalse(v.isOpen());
            assertEquals(1, closed[0]);
        });
    }

    @Test
    void ESC로도_닫힌다() {
        fx(() -> {
            int[] closed = {0};
            NotebookView v = new NotebookView(new GameEngine(DATA), () -> closed[0]++);
            Scene scene = new Scene(v.root(), 1280, 720);
            v.open();
            javafx.event.Event.fireEvent(scene, new javafx.scene.input.KeyEvent(javafx.scene.input.KeyEvent.KEY_PRESSED,
                    "", "", javafx.scene.input.KeyCode.ESCAPE, false, false, false, false));
            assertFalse(v.isOpen());
            assertEquals(1, closed[0]);
        });
    }

    @Test
    void 탭은_5개다() {
        fx(() -> {
            NotebookView v = view(new GameEngine(DATA));
            for (String t : new String[] {"people", "alibi", "clues", "log", "personal"}) {
                assertNotNull(find(v.root(), "tab-" + t), t);
            }
        });
    }

    @Test
    void 인물_소개는_피해자와_용의자_카드가_있고_누르면_상세_목록으로_돌아온다() {
        fx(() -> {
            NotebookView v = view(new GameEngine(DATA));
            tab(v, "people");
            assertNotNull(find(v.root(), "person-VICTIM"), "죽은 계모 소개");
            for (var s : DATA.suspects()) {
                assertNotNull(find(v.root(), "person-" + s.id()), s.id());
            }
            click(find(v.root(), "person-PRINCE"));
            v.root().applyCss();
            v.root().layout();
            assertNotNull(find(v.root(), "person-back"), "상세 모드");
            assertNull(find(v.root(), "person-CINDERELLA"), "상세에서는 한 명만");
            press(v.root(), "person-back");
            v.root().applyCss();
            v.root().layout();
            assertNotNull(find(v.root(), "person-CINDERELLA"));
        });
    }

    @Test
    void 개인_심문_기록은_개인_심문_탭에_인물별로_남고_인물_소개에는_붙지_않는다() {
        fx(() -> {
            GameEngine engine = new GameEngine(DATA);
            NotebookView empty = view(engine);
            tab(empty, "personal");
            assertNull(item(empty, "personal:PRINCE:0"));

            engine.startPersonal("PRINCE");
            var first = engine.askPersonal("PRINCE", 1);
            var second = engine.askPersonal("PRINCE", 0);
            engine.startPersonal("CINDERELLA");
            var third = engine.askPersonal("CINDERELLA", 0);

            NotebookView v = view(engine);
            tab(v, "personal");
            // 가장 최근에 시작한 인물(신데렐라)이 골라져 있다.
            assertEquals("Q. " + third.question(), itemText(v, "personal:CINDERELLA:0"));
            assertEquals("A. " + third.answer(), itemText(v, "personalA:CINDERELLA:0"));
            assertNull(item(v, "personal:PRINCE:0"));

            click(find(v.root(), "personal-PRINCE"));
            v.root().applyCss();
            v.root().layout();
            assertEquals("Q. " + first.question(), itemText(v, "personal:PRINCE:0"));
            assertEquals("Q. " + second.question(), itemText(v, "personal:PRINCE:1"));
            assertEquals("A. " + second.answer(), itemText(v, "personalA:PRINCE:1"));
            assertNull(item(v, "personal:PRINCE:2"), "물은 만큼만 남는다");

            tab(v, "people");
            assertNull(item(v, "personal:PRINCE:0"));
        });
    }

    @Test
    void 알리바이_탭은_면담한_주장만_이름_한_번으로_보여_준다() {
        fx(() -> {
            NotebookView before = view(new GameEngine(DATA));
            tab(before, "alibi");
            assertNull(item(before, "A_PRI"), "면담 전에는 알리바이가 없다");

            NotebookView after = view(engineWithInterviews());
            tab(after, "alibi");
            assertEquals("집에 있었다", itemText(after, "A_CIN"));
            assertEquals("소녀를 찾아다녔다", itemText(after, "A_PRI"));
            assertEquals(DATA.dialogue().interview().get(0).line(), ((Label) find(after.root(), "alibi-full")).getText(),
                    "처음에는 면담한 첫 인물이 골라져 있다");
        });
    }

    @Test
    void 단서_탭은_얻은_단서만_보여_준다() {
        fx(() -> {
            GameEngine engine = new GameEngine(DATA);
            engine.collectClue("H1");
            NotebookView v = view(engine);
            tab(v, "clues");
            assertNotNull(item(v, "H1"));
            assertNull(item(v, "H2"));
        });
    }

    @Test
    void 질문_로그_탭은_한_질문의_답을_용의자별로_보여_준다() {
        fx(() -> {
            GameEngine engine = new GameEngine(DATA);
            engine.ask("B2");
            NotebookView v = view(engine);
            tab(v, "log");
            // B2: 신 O, 아 X, 드 O, 왕 O
            assertEquals("O", item(v, "Q:B2:CINDERELLA").getProperties().get("answer"));
            assertEquals("X", item(v, "Q:B2:ANASTASIA").getProperties().get("answer"));
            assertEquals("O", item(v, "Q:B2:DRIZELLA").getProperties().get("answer"));
            assertEquals("O", item(v, "Q:B2:PRINCE").getProperties().get("answer"));
            assertNull(item(v, "Q:B1:PRINCE"), "하지 않은 질문은 없다");
        });
    }
}
