package game.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class FieldTimerTest {

    @Test
    void 처음에는_상수만큼_남아_있고_끝나지_않았다() {
        FieldTimer t = new FieldTimer();
        assertEquals(Constants.FIELD_SECONDS, t.remaining(), 1e-9);
        assertFalse(t.isFinished());
        assertEquals(1.0, t.progress(), 1e-9);
    }

    @Test
    void tick하면_시간이_줄어든다() {
        FieldTimer t = new FieldTimer(120, 10);
        t.tick(30);
        assertEquals(90, t.remaining(), 1e-9);
        assertEquals(0.75, t.progress(), 1e-9);
    }

    @Test
    void 일시정지_중에는_시간이_줄지_않고_재개하면_다시_흐른다() {
        FieldTimer t = new FieldTimer(120, 10);
        t.pause();
        assertTrue(t.isPaused());
        t.tick(50);
        assertEquals(120, t.remaining(), 1e-9);
        t.resume();
        t.tick(20);
        assertEquals(100, t.remaining(), 1e-9);
    }

    @Test
    void 남은_10초_경고는_한_번만_나온다() {
        FieldTimer t = new FieldTimer(120, 10);
        t.tick(109.9);
        assertFalse(t.consumeWarning());
        t.tick(0.2);
        assertTrue(t.consumeWarning());
        assertFalse(t.consumeWarning());
        t.tick(1);
        assertFalse(t.consumeWarning());
    }

    @Test
    void 시간이_다_되면_0에서_멈추고_끝난_상태가_된다() {
        FieldTimer t = new FieldTimer(120, 10);
        t.tick(500);
        assertEquals(0, t.remaining(), 1e-9);
        assertTrue(t.isFinished());
        t.tick(10);
        assertEquals(0, t.remaining(), 1e-9);
    }

    @Test
    void 음수_시간은_무시한다() {
        FieldTimer t = new FieldTimer(120, 10);
        t.tick(-5);
        assertEquals(120, t.remaining(), 1e-9);
    }

    @Test
    void 시계_표기는_올림한_분_초() {
        assertEquals("2:00", FieldTimer.clock(120));
        assertEquals("1:46", FieldTimer.clock(105.2));
        assertEquals("0:59", FieldTimer.clock(59.0));
        assertEquals("0:01", FieldTimer.clock(0.1));
        assertEquals("0:00", FieldTimer.clock(0));
    }
}
