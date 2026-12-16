package cruelfairytale.model;

public class Truth {
    private String id;
    private String text;
    private TruthCategory category;
    private UnlockType unlockType;
    /** 타임라인용 시각("HH:mm"). 시각이 없는 진실은 null. */
    private String time;

    /** JSON에서 읽지 않는 플레이 상태 */
    private transient boolean unlocked;

    public String getId() { return id; }
    public String getText() { return text; }
    public TruthCategory getCategory() { return category; }
    public UnlockType getUnlockType() { return unlockType; }
    public String getTime() { return time; }

    public boolean isUnlocked() { return unlocked; }
    public void unlock() { this.unlocked = true; }
}
