package game.ui;

import static game.ui.FxTestSupport.*;
import static org.junit.jupiter.api.Assertions.*;

import game.core.GameEngine;
import game.data.DataLoader;
import game.data.GameData;
import java.util.List;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.util.Duration;
import org.junit.jupiter.api.Test;

class InterrogationViewSmokeTest {

    private static final GameData DATA = DataLoader.load();
    private static final List<String> SUSPECTS = List.of("CINDERELLA", "ANASTASIA", "DRIZELLA", "PRINCE");

    private static InterrogationView view(GameEngine engine, Runnable onRevisit, Runnable onAccuse) {
        return view(engine, onRevisit, onAccuse, Duration.millis(1));
    }

    private static InterrogationView view(GameEngine engine, Runnable onRevisit, Runnable onAccuse, Duration step) {
        InterrogationView v = new InterrogationView(engine, onRevisit, onAccuse, step);
        // ScrollPane 안의 질문 버튼은 Scene에 붙어 스타일이 적용된 뒤에야 노드 트리에서 찾을 수 있다.
        new Scene(v.root(), 1280, 720);
        v.root().applyCss();
        v.root().layout();
        return v;
    }

    private static Button button(InterrogationView v, String id) {
        return (Button) find(v.root(), id);
    }

    private static String bubble(InterrogationView v, String suspectId) {
        Node n = find(v.root(), "bubble-" + suspectId);
        return n.isVisible() ? ((Label) n).getText() : "";
    }

    private static boolean allBubblesShown(InterrogationView v) {
        return SUSPECTS.stream().noneMatch(s -> bubble(v, s).isEmpty());
    }

    private static boolean dialogueShowing(InterrogationView v) {
        return find(v.root(), "dialogue").isVisible();
    }

    private static void select(InterrogationView v, String qid) {
        press(v.root(), "q-" + qid);
    }

    // ---------- 질문 목록 ----------

    @Test
    void 처음에는_기본_문장_4개만_열려_있고_나머지는_물음표() {
        fx(() -> {
            InterrogationView v = view(new GameEngine(DATA), () -> {}, () -> {});
            for (String id : List.of("B1", "B2", "B3", "B4")) {
                assertFalse(button(v, "q-" + id).isDisabled(), id);
                assertEquals(DATA.question(id).text(), button(v, "q-" + id).getText());
            }
            for (String id : List.of("C1", "C5", "C12")) {
                assertTrue(button(v, "q-" + id).isDisabled(), id);
                assertEquals("???", button(v, "q-" + id).getText(), "닫힌 문장은 내용을 숨긴다");
            }
        });
    }

    @Test
    void 단서를_얻은_뒤에는_연결된_문장이_열려_보인다() {
        fx(() -> {
            GameEngine engine = new GameEngine(DATA);
            engine.collectClue("H5");
            InterrogationView v = view(engine, () -> {}, () -> {});
            assertEquals(DATA.question("C3").text(), button(v, "q-C3").getText());
            assertEquals(DATA.question("C11").text(), button(v, "q-C11").getText());
            assertEquals("???", button(v, "q-C1").getText());
        });
    }

    @Test
    void 문장을_고르기_전에는_묻는다가_비활성() {
        fx(() -> {
            InterrogationView v = view(new GameEngine(DATA), () -> {}, () -> {});
            assertTrue(button(v, "ask-button").isDisabled());
            select(v, "B1");
            assertFalse(button(v, "ask-button").isDisabled());
        });
    }

    // ---------- 질문하기 ----------

    @Test
    void 질문하면_4명이_차례로_O_X로_답하고_횟수가_줄고_로그에_쌓인다() {
        GameEngine engine = new GameEngine(DATA);
        InterrogationView v = onFx(() -> {
            InterrogationView view = view(engine, () -> {}, () -> {});
            select(view, "B2");
            press(view.root(), "ask-button");
            assertEquals(5, engine.state().questionsLeft());
            return view;
        });
        waitUntil(() -> allBubblesShown(v));
        fx(() -> {
            // B2: 신 O, 아 X, 드 O, 왕 O
            assertEquals("O", bubble(v, "CINDERELLA"));
            assertEquals("X", bubble(v, "ANASTASIA"));
            assertEquals("O", bubble(v, "DRIZELLA"));
            assertEquals("O", bubble(v, "PRINCE"));
            assertEquals(4, engine.state().questionLog().size());
            assertTrue(button(v, "q-B2").getText().startsWith("✔"), "한 질문은 체크 표시");
            assertTrue(button(v, "q-B2").isDisabled(), "같은 문장은 다시 못 한다");
            assertTrue(((Label) find(v.root(), "questions-left")).getText().contains("5"));
            assertTrue(button(v, "ask-button").isDisabled(), "선택이 비워져 다시 묻는다가 비활성");
        });
    }

    @Test
    void 연출이_진행되는_동안에는_다른_질문을_할_수_없다() {
        GameEngine engine = new GameEngine(DATA);
        InterrogationView v = onFx(() -> view(engine, () -> {}, () -> {}, Duration.seconds(5)));
        fx(() -> {
            select(v, "B1");
            press(v.root(), "ask-button");
            assertTrue(button(v, "q-B3").isDisabled());
            assertTrue(button(v, "ask-button").isDisabled());
            assertEquals(5, engine.state().questionsLeft());
        });
    }

    // ---------- 독백 / 소진 ----------

    @Test
    void 마지막_1번에서_독백이_뜨고_소진되면_독백과_함께_질문이_잠긴다() {
        GameEngine engine = new GameEngine(DATA);
        engine.collectClue("H1");
        engine.collectClue("H4");
        for (String q : List.of("B1", "B2", "B3", "B4")) {
            engine.ask(q);
        }
        InterrogationView v = onFx(() -> {
            InterrogationView view = view(engine, () -> {}, () -> {});
            assertFalse(dialogueShowing(view));
            select(view, "C1");
            press(view.root(), "ask-button");
            return view;
        });
        waitUntil(() -> dialogueShowing(v));
        fx(() -> {
            assertEquals(1, engine.state().questionsLeft());
            click(find(v.root(), "dialogue"));
            select(v, "C4");
            press(v.root(), "ask-button");
        });
        waitUntil(() -> dialogueShowing(v));
        fx(() -> {
            assertEquals(0, engine.state().questionsLeft());
            click(find(v.root(), "dialogue"));
            assertTrue(button(v, "ask-button").isDisabled());
            assertTrue(button(v, "q-B1").isDisabled());
        });
    }

    @Test
    void 질문이_이미_소진된_상태로_들어와도_질문은_잠겨_있다() {
        GameEngine engine = new GameEngine(DATA);
        engine.collectClue("H1");
        engine.collectClue("H4");
        for (String q : List.of("B1", "B2", "B3", "B4", "C1", "C4")) {
            engine.ask(q);
        }
        fx(() -> {
            InterrogationView v = view(engine, () -> {}, () -> {});
            assertTrue(button(v, "ask-button").isDisabled());
            for (String id : List.of("B1", "C1", "C4")) {
                assertTrue(button(v, "q-" + id).isDisabled());
            }
        });
    }

    // ---------- 하단 버튼 ----------

    @Test
    void 재방문_버튼은_남은_횟수를_보여_주고_0이면_비활성() {
        fx(() -> {
            GameEngine engine = new GameEngine(DATA);
            int[] revisit = {0};
            engine.startVisit();
            InterrogationView v = view(engine, () -> revisit[0]++, () -> {});
            Button b = button(v, "revisit-button");
            assertTrue(b.getText().contains("1"), "남은 횟수 표시: " + b.getText());
            assertFalse(b.isDisabled());
            press(v.root(), "revisit-button");
            assertEquals(1, revisit[0]);

            engine.startVisit();
            InterrogationView none = view(engine, () -> revisit[0]++, () -> {});
            assertTrue(button(none, "revisit-button").isDisabled());
            assertTrue(button(none, "revisit-button").getText().contains("0"));
            press(none.root(), "revisit-button");
            assertEquals(1, revisit[0], "비활성 버튼은 동작하지 않는다");
        });
    }

    // ---------- 개인 심문 ----------

    @Test
    void 개인_심문은_얼굴_클로즈업에서_질문을_골라_3번_묻고_질문이_늘어나며_수첩에_기록한다() {
        fx(() -> {
            GameEngine engine = new GameEngine(DATA);
            InterrogationView v = view(engine, () -> {}, () -> {});
            assertFalse(find(v.root(), "personal-talk").isVisible());
            assertFalse(find(v.root(), "personal-picker").isVisible());

            press(v.root(), "personal-open");
            assertTrue(find(v.root(), "personal-picker").isVisible());
            press(v.root(), "personal-PRINCE");
            assertFalse(find(v.root(), "personal-picker").isVisible());
            assertTrue(find(v.root(), "personal-talk").isVisible());
            assertEquals("왕자", ((Label) find(v.root(), "personal-name")).getText());
            assertTrue(button(v, "ask-button").isDisabled(), "대화 중에는 다른 입력이 잠긴다");
            assertTrue(button(v, "accuse-button").isDisabled());

            // 처음에는 질문 3개
            assertNotNull(find(v.root(), "personal-q-2"));
            assertNull(find(v.root(), "personal-q-3"));
            String asked = ((Button) find(v.root(), "personal-q-1")).getText();

            // 하나 물으면 답이 나오고, 목록에 새 질문이 늘어난다
            press(v.root(), "personal-q-1");
            assertTrue(((Label) find(v.root(), "personal-question")).getText().contains(asked));
            assertFalse(((Label) find(v.root(), "personal-answer")).getText().isBlank());
            assertTrue(((Button) find(v.root(), "personal-q-1")).getText().startsWith("✔"));
            assertTrue(((Button) find(v.root(), "personal-q-1")).isDisabled(), "물은 질문은 다시 못 묻는다");
            assertNotNull(find(v.root(), "personal-q-3"), "새 질문이 늘어난다");
            assertTrue(((Button) find(v.root(), "personal-q-3")).getText().startsWith("[새 질문]"));

            // 새로 생긴 질문도 물을 수 있다. 총 3번까지
            press(v.root(), "personal-q-3");
            press(v.root(), "personal-q-0");
            assertTrue(((Label) find(v.root(), "personal-progress")).getText().contains("3 / 3"));
            assertTrue(((Button) find(v.root(), "personal-q-2")).isDisabled(), "3번을 다 물으면 더 못 묻는다");

            press(v.root(), "personal-end");
            assertTrue(find(v.root(), "personal-talk").isMouseTransparent(), "닫히는 중에는 클릭을 막지 않는다");
            assertEquals(3, engine.personalRecord("PRINCE").size());
            assertEquals(6, engine.state().questionsLeft(), "질문 횟수는 그대로");
            assertFalse(find(v.root(), "personal-picker").isVisible());
            assertTrue(button(v, "personal-PRINCE").isDisabled());
            assertFalse(button(v, "personal-CINDERELLA").isDisabled());
            assertFalse(button(v, "accuse-button").isDisabled());
            assertEquals(3, engine.state().personalLeft());
        });
    }
    @Test
    void 수첩_버튼으로_수첩을_열고_닫을_수_있다() {
        fx(() -> {
            InterrogationView v = view(new GameEngine(DATA), () -> {}, () -> {});
            assertFalse(find(v.root(), "notebook").isVisible());
            press(v.root(), "notebook-open");
            assertTrue(find(v.root(), "notebook").isVisible());
            press(v.root(), "notebook-close");
            assertFalse(find(v.root(), "notebook").isVisible());
        });
    }

    @Test
    void 범인_지목_버튼은_콜백을_부른다() {
        fx(() -> {
            int[] accuse = {0};
            InterrogationView v = view(new GameEngine(DATA), () -> {}, () -> accuse[0]++);
            press(v.root(), "accuse-button");
            assertEquals(1, accuse[0]);
        });
    }
}
