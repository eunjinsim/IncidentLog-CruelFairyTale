package game.ui;

import static game.ui.FxTestSupport.*;
import static org.junit.jupiter.api.Assertions.*;

import game.core.GameEngine;
import game.data.DataLoader;
import game.data.GameData;
import game.model.Ending;
import java.util.ArrayList;
import java.util.List;
import javafx.scene.control.Label;
import org.junit.jupiter.api.Test;

class EndingViewsSmokeTest {

    private static final GameData DATA = DataLoader.load();

    private static String text(javafx.scene.Parent root, String id) {
        return ((Label) find(root, id)).getText();
    }

    // ---------- 지목 ----------

    @Test
    void 지목은_확인_창에서_한_번_더_묻고_예를_눌러야_확정된다() {
        fx(() -> {
            GameEngine engine = new GameEngine(DATA);
            List<Ending> got = new ArrayList<>();
            AccuseView v = new AccuseView(engine, () -> {}, got::add);

            assertFalse(find(v.root(), "accuse-confirm").isVisible());
            press(v.root(), "accuse-PRINCE");
            assertTrue(find(v.root(), "accuse-confirm").isVisible());
            assertTrue(text(v.root(), "accuse-question").contains("왕자"));
            assertTrue(got.isEmpty());
            assertTrue(engine.canAccuse(), "확인 전에는 지목되지 않는다");

            press(v.root(), "accuse-yes");
            assertEquals(1, got.size());
            assertTrue(got.get(0).correct());
            assertFalse(engine.canAccuse());
        });
    }

    @Test
    void 다시_생각한다를_누르면_지목하지_않고_다른_사람을_고를_수_있다() {
        fx(() -> {
            GameEngine engine = new GameEngine(DATA);
            List<Ending> got = new ArrayList<>();
            AccuseView v = new AccuseView(engine, () -> {}, got::add);
            press(v.root(), "accuse-DRIZELLA");
            press(v.root(), "accuse-no");
            assertFalse(find(v.root(), "accuse-confirm").isVisible());
            assertTrue(engine.canAccuse());

            press(v.root(), "accuse-CINDERELLA");
            press(v.root(), "accuse-yes");
            assertEquals(1, got.size());
            assertFalse(got.get(0).correct());
            assertEquals("CINDERELLA", got.get(0).accusedId());
        });
    }

    @Test
    void 돌아가기는_콜백을_부른다() {
        fx(() -> {
            int[] back = {0};
            AccuseView v = new AccuseView(new GameEngine(DATA), () -> back[0]++, e -> {});
            press(v.root(), "accuse-back");
            assertEquals(1, back[0]);
        });
    }

    // ---------- 신문 / 결말 / 결과 ----------

    @Test
    void 네_엔딩_모두_신문을_보여_주고_클릭하면_넘어간다() {
        fx(() -> {
            for (Ending e : DATA.endings()) {
                int[] next = {0};
                NewspaperView v = new NewspaperView(e, () -> next[0]++);
                assertEquals("newspaper", v.root().getId(), e.accusedId());
                click(v.root());
                assertEquals(1, next[0]);
            }
        });
    }

    @Test
    void 오답_엔딩은_형사의_결말을_보여_준다() {
        fx(() -> {
            for (Ending e : DATA.endings()) {
                if (e.correct()) {
                    continue;
                }
                int[] next = {0};
                FateView v = new FateView(e, () -> next[0]++);
                assertEquals(e.fate(), text(v.root(), "fate-text"));
                click(v.root());
                assertEquals(1, next[0]);
            }
        });
    }

    @Test
    void 결과_화면은_해피와_배드를_구분하고_다시하기_종료가_동작한다() {
        fx(() -> {
            Ending good = DATA.ending("PRINCE");
            Ending bad = DATA.ending("CINDERELLA");
            int[] restart = {0};
            int[] quit = {0};
            ResultView happy = new ResultView(good, () -> restart[0]++, () -> quit[0]++);
            ResultView sad = new ResultView(bad, () -> {}, () -> {});
            assertEquals("해피 엔딩", text(happy.root(), "result-title"));
            assertEquals("배드 엔딩", text(sad.root(), "result-title"));

            press(happy.root(), "result-restart");
            press(happy.root(), "result-quit");
            assertEquals(1, restart[0]);
            assertEquals(1, quit[0]);
        });
    }

    // ---------- 타이틀 / 프롤로그 ----------

    @Test
    void 타이틀은_등장중_클릭하면_완성되고_다시_클릭하면_콜백() {
        int[] n = {0};
        TitleScreen[] t = new TitleScreen[1];
        fx(() -> t[0] = new TitleScreen(() -> n[0]++));
        fx(() -> {
            assertEquals(TitleScreen.Phase.APPEARING, t[0].phase());
            t[0].handleClick();
            assertEquals(TitleScreen.Phase.READY, t[0].phase());
            assertEquals(0, n[0]);
            t[0].handleClick();
            assertEquals(TitleScreen.Phase.LEAVING, t[0].phase());
        });
        waitUntil(() -> n[0] == 1);
        assertEquals(1, n[0]);
        fx(() -> t[0].stop());
    }

    @Test
    void 프롤로그는_컷을_차례로_넘기고_끝나면_사건_현장_연출_뒤_콜백이_한_번만_불린다() {
        List<String> cuts = DATA.dialogue().prologue();
        int[] done = {0};
        PrologueView[] v = new PrologueView[1];
        fx(() -> {
            v[0] = new PrologueView(cuts, () -> done[0]++);
            for (int i = 0; i < cuts.size(); i++) {
                assertEquals(cuts.get(i), text(v[0].root(), "prologue-text"));
                assertEquals(0, done[0]);
                press(v[0].root(), "prologue-next");
            }
            assertEquals(0, done[0], "연출이 끝나기 전에는 현장으로 넘어가지 않는다");
            assertNotNull(find(v[0].root(), "crime-intro"));
            assertTrue(find(v[0].root(), "prologue-next").isDisabled());
            // 연출 중 클릭하면 건너뛰고, 여러 번 눌러도 한 번만 불린다.
            click(find(v[0].root(), "crime-intro"));
            click(find(v[0].root(), "crime-intro"));
        });
        waitUntil(() -> done[0] == 1);
        fx(() -> {
            assertEquals(1, done[0]);
            assertNull(find(v[0].root(), "crime-intro"), "연출 층은 지워진다");
        });
    }
}
