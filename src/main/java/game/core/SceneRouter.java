package game.core;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javafx.scene.Parent;

/**
 * 화면 전환 담당. 화면은 이동할 때마다 supplier로 새로 만들어서 상태가 남지 않게 한다.
 * 화면을 실제로 표시하는 방법은 생성자에서 받는다(보통 scene::setRoot).
 */
public class SceneRouter {
    private final Consumer<Parent> display;
    private final Map<Screen, Supplier<Parent>> views = new EnumMap<>(Screen.class);
    private Screen current;

    public SceneRouter(Consumer<Parent> display) {
        this.display = display;
    }

    public void register(Screen screen, Supplier<Parent> view) {
        views.put(screen, view);
    }

    public void go(Screen screen) {
        Supplier<Parent> view = views.get(screen);
        if (view == null) {
            throw new IllegalStateException("등록되지 않은 화면: " + screen);
        }
        display.accept(view.get());
        current = screen;
    }

    public Screen current() {
        return current;
    }
}
