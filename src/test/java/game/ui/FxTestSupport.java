package game.ui;

import static org.junit.jupiter.api.Assertions.*;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import org.junit.jupiter.api.Assumptions;

/** 화면 스모크 테스트용 도구. JavaFX를 띄울 수 없는 환경이면 테스트를 건너뛴다. */
final class FxTestSupport {
    private static final boolean FX_AVAILABLE;

    static {
        boolean ok;
        try {
            Platform.startup(() -> {});
            ok = true;
        } catch (IllegalStateException alreadyRunning) {
            ok = true;
        } catch (Throwable t) {
            ok = false;
        }
        FX_AVAILABLE = ok;
    }

    private FxTestSupport() {}

    /** FX 스레드에서 값을 계산해 돌려준다. 예외는 테스트 스레드로 되돌린다. */
    static <T> T onFx(Supplier<T> job) {
        Assumptions.assumeTrue(FX_AVAILABLE, "JavaFX를 사용할 수 없는 환경");
        AtomicReference<T> result = new AtomicReference<>();
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                result.set(job.get());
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
        return result.get();
    }

    static void fx(Runnable job) {
        onFx(() -> {
            job.run();
            return null;
        });
    }

    /** 애니메이션이 끝날 때까지 최대 5초 기다린다. */
    static void waitUntil(Supplier<Boolean> condition) {
        for (int i = 0; i < 100; i++) {
            if (onFx(condition)) {
                return;
            }
            try {
                Thread.sleep(50);
            } catch (InterruptedException e) {
                throw new AssertionError(e);
            }
        }
        fail("조건이 5초 안에 충족되지 않음");
    }

    static Node find(Parent root, String id) {
        return root.lookup("#" + id);
    }

    /** 마우스 클릭(단서, 대사창처럼 MOUSE_CLICKED를 받는 노드) */
    static void click(Node n) {
        assertNotNull(n, "클릭할 노드가 없음");
        n.fireEvent(new MouseEvent(MouseEvent.MOUSE_CLICKED, 0, 0, 0, 0, MouseButton.PRIMARY, 1,
                false, false, false, false, true, false, false, true, false, false, null));
    }

    /** Button 누르기. 비활성이면 아무 일도 일어나지 않는다(실제 사용과 같다). */
    static void press(Parent root, String id) {
        Button b = (Button) find(root, id);
        assertNotNull(b, id + " 버튼이 없음");
        if (!b.isDisabled()) {
            b.fire();
        }
    }
}
