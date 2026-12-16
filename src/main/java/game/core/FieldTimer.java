package game.core;

/**
 * 현장 조사 제한 시간. 화면과 무관한 순수 계산이라 시간은 tick(초)으로 직접 흘린다.
 * 일시정지 중에는 줄지 않는다(대사창이 떠 있는 동안).
 */
public class FieldTimer {
    private final double total;
    private final double warningAt;
    private double remaining;
    private boolean paused;
    private boolean warned;

    public FieldTimer() {
        this(Constants.FIELD_SECONDS, Constants.TIMER_WARNING_SECONDS);
    }

    public FieldTimer(int totalSeconds, int warningSeconds) {
        this.total = totalSeconds;
        this.warningAt = warningSeconds;
        this.remaining = totalSeconds;
    }

    public void tick(double seconds) {
        if (paused || isFinished() || seconds <= 0) {
            return;
        }
        remaining = Math.max(0, remaining - seconds);
    }

    public void pause() { paused = true; }
    public void resume() { paused = false; }
    public boolean isPaused() { return paused; }

    public double remaining() { return remaining; }
    public double total() { return total; }
    public double progress() { return remaining / total; }
    public boolean isFinished() { return remaining <= 0; }

    /** 남은 시간이 경고 시점 이하가 되면 단 한 번 true. */
    public boolean consumeWarning() {
        if (!warned && remaining <= warningAt) {
            warned = true;
            return true;
        }
        return false;
    }

    /** 남은 초를 올림해서 "분:초"로. 예) 105.2 → "1:46" */
    public static String clock(double remainingSeconds) {
        int s = (int) Math.ceil(Math.max(0, remainingSeconds));
        return (s / 60) + ":" + String.format("%02d", s % 60);
    }
}
