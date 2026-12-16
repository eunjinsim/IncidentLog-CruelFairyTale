package game.ui;

import static game.ui.FxTestSupport.*;
import static org.junit.jupiter.api.Assertions.*;

import game.core.FieldTimer;
import org.junit.jupiter.api.Test;

class TimerBarTest {
    @Test
    void 남은_비율에_따라_채움_너비와_상태가_바뀐다() {
        fx(() -> {
            FieldTimer t = new FieldTimer();
            TimerBar bar = new TimerBar();
            bar.update(t);
            assertEquals("", bar.state());
            assertEquals(640, bar.fillWidth(), 0.001);
            assertFalse(bar.isBlinking());

            t.tick(70);   // 남은 50/120 = 41% → 주의
            bar.update(t);
            assertEquals("_warn", bar.state());
            assertEquals(640 * t.progress(), bar.fillWidth(), 0.001);

            t.tick(40);   // 남은 10/120 = 8% → 위험, 깜빡임
            bar.update(t);
            assertEquals("_danger", bar.state());
            assertTrue(bar.isBlinking());
            assertEquals(FieldTimer.clock(t.remaining()), bar.clockText());
            bar.stop();
            assertFalse(bar.isBlinking());
        });
    }

    @Test
    void 전체_10초로_줄여_금색_주황_빨강으로_바뀌고_시작부터_채움이_보인다() {
        fx(() -> {
            FieldTimer t = new FieldTimer(10, 3);   // 테스트용 10초. 실제 게임은 Constants.FIELD_SECONDS(120)를 쓴다.
            TimerBar bar = new TimerBar();
            bar.update(t);
            assertEquals("", bar.state());
            assertNotNull(bar.fillImage(), "시작부터 금색 채움 이미지가 있어야 한다");
            assertSame(UiAssets.image("ui_timer_fill"), bar.fillImage());
            assertEquals(640, bar.fillWidth(), 0.001);

            t.tick(5);   // 남은 50% → 아직 금색(0.5 이상)
            bar.update(t);
            assertSame(UiAssets.image("ui_timer_fill"), bar.fillImage());
            t.tick(1);   // 40% → 주황
            bar.update(t);
            assertSame(UiAssets.image("ui_timer_fill_warn"), bar.fillImage());
            assertFalse(bar.isBlinking());
            t.tick(3);   // 10% → 빨강 + 깜빡임
            bar.update(t);
            assertSame(UiAssets.image("ui_timer_fill_danger"), bar.fillImage());
            assertTrue(bar.isBlinking());
            assertEquals(64, bar.fillWidth(), 0.001);
            t.tick(1);   // 0% → 반짝임 숨김
            bar.update(t);
            assertFalse(bar.glintVisible());
            bar.stop();
        });
    }
}
