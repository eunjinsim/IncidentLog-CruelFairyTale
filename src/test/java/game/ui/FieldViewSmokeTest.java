package game.ui;

import static org.junit.jupiter.api.Assertions.*;

import game.core.FieldTimer;
import game.core.GameEngine;
import game.data.DataLoader;
import game.data.GameData;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * 현장 화면을 실제 JavaFX로 만들어 클릭을 흉내 낸다. 시간은 tick()으로 직접 흘린다.
 * JavaFX를 띄울 수 없는 환경(화면 없음)에서는 건너뛴다.
 */
class FieldViewSmokeTest {

    private static boolean fxAvailable;
    private static GameData data;

    @BeforeAll
    static void startFx() {
        data = DataLoader.load();
        try {
            Platform.startup(() -> {});
            fxAvailable = true;
        } catch (IllegalStateException alreadyRunning) {
            fxAvailable = true;
        } catch (Throwable t) {
            fxAvailable = false;
        }
    }

    /** FX 스레드에서 실행하고 예외를 테스트 스레드로 되돌려 준다. */
    private static void fx(Runnable r) {
        Assumptions.assumeTrue(fxAvailable, "JavaFX를 사용할 수 없는 환경");
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                r.run();
            } catch (Throwable t) {
                error.set(t);
            } finally {
                done.countDown();
            }
        });
        try {
            assertTrue(done.await(10, TimeUnit.SECONDS), "FX 스레드 시간 초과");
        } catch (InterruptedException e) {
            throw new AssertionError(e);
        }
        if (error.get() != null) {
            throw new AssertionError(error.get());
        }
    }

    private static void click(Node n) {
        assertNotNull(n, "클릭할 노드가 없음");
        n.fireEvent(new MouseEvent(MouseEvent.MOUSE_CLICKED, 0, 0, 0, 0, MouseButton.PRIMARY, 1,
                false, false, false, false, true, false, false, true, false, false, null));
    }

    /** 장소 버튼처럼 Button인 노드는 ActionEvent로 눌러야 동작한다. */
    private static void press(FieldView v, String id) {
        ((javafx.scene.control.Button) find(v, id)).fire();
    }

    private static Node find(FieldView v, String id) {
        return v.root().lookup("#" + id);
    }

    private static boolean dialogueShowing(FieldView v) {
        return find(v, "dialogue").isVisible();
    }

    private static void closeDialogue(FieldView v) {
        click(find(v, "dialogue"));
    }

    @Test
    void 시작하면_방문_독백이_먼저_뜨고_타이머는_멈춰_있다() {
        fx(() -> {
            FieldTimer timer = new FieldTimer();
            FieldView v = new FieldView(new GameEngine(data), 1, timer, () -> {});
            v.start();
            try {
                assertTrue(dialogueShowing(v));
                assertTrue(timer.isPaused());
                v.tick(30);
                assertEquals(120, timer.remaining(), 1e-9, "독백 중에는 시간이 흐르지 않는다");

                closeDialogue(v);
                assertFalse(dialogueShowing(v));
                assertFalse(timer.isPaused());
                v.tick(30);
                assertEquals(90, timer.remaining(), 1e-9);
            } finally {
                v.stop();
            }
        });
    }

    @Test
    void 단서를_클릭하면_얻고_다시_누르면_이미_조사했다고_나온다() {
        fx(() -> {
            GameEngine engine = new GameEngine(data);
            FieldView v = new FieldView(engine, 1, new FieldTimer(), () -> {});
            v.start();
            try {
                closeDialogue(v);
                Node h1 = find(v, "clue-H1");
                click(h1);
                assertTrue(engine.state().foundClues().contains("H1"));
                assertEquals(1.0, h1.getOpacity(), "그림은 그대로 둔다");
                click(h1);
                assertTrue(dialogueShowing(v), "이미 조사했다");
                closeDialogue(v);
            } finally {
                v.stop();
            }
        });
    }

    @Test
    void 장소를_옮기면_그_장소의_단서만_보이고_시간은_계속_흐른다() {
        fx(() -> {
            FieldTimer timer = new FieldTimer();
            FieldView v = new FieldView(new GameEngine(data), 1, timer, () -> {});
            v.start();
            try {
                closeDialogue(v);
                assertNotNull(find(v, "clue-H1"));
                assertNull(find(v, "clue-K1"));

                press(v, "place-KITCHEN");
                assertNull(find(v, "clue-H1"));
                assertNotNull(find(v, "clue-K1"));
                assertNotNull(find(v, "clue-K5"), "주방에는 쥐가 있다");

                v.tick(10);
                assertEquals(110, timer.remaining(), 1e-9);
            } finally {
                v.stop();
            }
        });
    }

    @Test
    void 쥐를_네_번_누르면_대사가_차례로_나오고_K5를_얻는다_대사_중에는_타이머_정지() {
        fx(() -> {
            GameEngine engine = new GameEngine(data);
            FieldTimer timer = new FieldTimer();
            FieldView v = new FieldView(engine, 1, timer, () -> {});
            v.start();
            try {
                closeDialogue(v);
                press(v, "place-KITCHEN");
                for (int i = 0; i < 4; i++) {
                    click(find(v, "clue-K5"));
                    assertTrue(dialogueShowing(v), (i + 1) + "번째 클릭에서 대사가 떠야 한다");
                    assertTrue(timer.isPaused());
                    assertFalse(engine.state().foundClues().contains("K5") && i < 3);
                    closeDialogue(v);
                    assertFalse(timer.isPaused());
                }
                assertTrue(engine.state().foundClues().contains("K5"));

                click(find(v, "clue-K5"));
                assertTrue(dialogueShowing(v), "끝난 뒤에도 마지막 대사를 반복한다");
                closeDialogue(v);
            } finally {
                v.stop();
            }
        });
    }

    @Test
    void 남은_10초가_되면_독백이_나오고_다시_나오지_않는다() {
        fx(() -> {
            FieldTimer timer = new FieldTimer();
            FieldView v = new FieldView(new GameEngine(data), 1, timer, () -> {});
            v.start();
            try {
                closeDialogue(v);
                v.tick(105);
                assertFalse(dialogueShowing(v));
                v.tick(10);
                assertTrue(dialogueShowing(v), "10초 전 독백");
                assertTrue(timer.isPaused());
                closeDialogue(v);
                v.tick(1);
                assertFalse(dialogueShowing(v), "독백은 한 번만");
            } finally {
                v.stop();
            }
        });
    }

    @Test
    void 시간이_남아도_심문실로_버튼으로_조사를_마칠_수_있다() {
        fx(() -> {
            int[] count = {0};
            FieldTimer timer = new FieldTimer();
            FieldView v = new FieldView(new GameEngine(data), 1, timer, () -> count[0]++);
            v.start();
            try {
                press(v, "to-interrogation");
                assertEquals(0, count[0], "독백이 떠 있는 동안에는 가지 않는다");
                closeDialogue(v);
                press(v, "to-interrogation");
                assertEquals(1, count[0]);
                assertTrue(timer.remaining() > 0, "시간이 남은 채로 나왔다");
                press(v, "to-interrogation");
                v.tick(1);
                assertEquals(1, count[0], "한 번만 불린다");
            } finally {
                v.stop();
            }
        });
    }

    @Test
    void 수첩을_열어도_타이머는_계속_흐른다() {
        fx(() -> {
            FieldTimer timer = new FieldTimer();
            FieldView v = new FieldView(new GameEngine(data), 1, timer, () -> {});
            v.start();
            try {
                closeDialogue(v);
                press(v, "notebook-open");
                assertTrue(find(v, "notebook").isVisible());
                double before = timer.remaining();
                v.tick(1);
                assertTrue(timer.remaining() < before, "NOTEBOOK_PAUSES_TIMER=false 이면 시간이 흐른다");
                press(v, "notebook-close");
                assertFalse(find(v, "notebook").isVisible());
            } finally {
                v.stop();
            }
        });
    }

    @Test
    void 시간이_다_되면_심문으로_넘어가는_콜백이_한_번_불린다() {
        fx(() -> {
            AtomicBoolean called = new AtomicBoolean();
            int[] count = {0};
            FieldView v = new FieldView(new GameEngine(data), 1, new FieldTimer(), () -> {
                called.set(true);
                count[0]++;
            });
            v.start();
            try {
                closeDialogue(v);
                v.tick(200);
                assertTrue(called.get());
                v.tick(10);
                assertEquals(1, count[0]);
            } finally {
                v.stop();
            }
        });
    }
}
