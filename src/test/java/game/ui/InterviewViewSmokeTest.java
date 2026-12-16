package game.ui;

import static game.ui.FxTestSupport.*;
import static org.junit.jupiter.api.Assertions.*;

import game.core.GameEngine;
import game.data.DataLoader;
import game.data.GameData;
import java.util.List;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import org.junit.jupiter.api.Test;

class InterviewViewSmokeTest {

    private static final GameData DATA = DataLoader.load();

    private static String text(InterviewView v, String id) {
        return ((Label) find(v.root(), id)).getText();
    }

    @Test
    void 네_명과_순서대로_면담하고_알리바이가_기록되며_끝나면_콜백() {
        fx(() -> {
            GameEngine engine = new GameEngine(DATA);
            int[] done = {0};
            InterviewView v = new InterviewView(engine, () -> done[0]++);

            List<String> names = List.of("신데렐라", "아나스타샤", "드리젤라", "왕자");
            List<String> lines = DATA.dialogue().interview().stream().map(l -> l.line()).toList();
            for (int i = 0; i < 4; i++) {
                assertEquals(names.get(i), text(v, "interview-name"));
                assertEquals("\"" + lines.get(i) + "\"", text(v, "interview-line"));
                assertTrue(text(v, "interview-note").contains(DATA.dialogue().interview().get(i).summary()));
                assertEquals(i + 1, engine.state().alibis().size());
                if (i < 3) {
                    assertEquals("다음", ((Button) find(v.root(), "interview-next")).getText());
                } else {
                    assertEquals("심문 시작", ((Button) find(v.root(), "interview-next")).getText());
                }
                press(v.root(), "interview-next");
            }
            assertEquals(1, done[0]);
            assertEquals(6, engine.state().questionsLeft(), "면담은 질문 횟수를 쓰지 않는다");
        });
    }
}
