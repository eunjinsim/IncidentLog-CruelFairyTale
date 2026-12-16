package game.model;

/** 현장 3곳. JSON에는 HALL / KITCHEN / TEA 로 적는다. */
public enum Place {
    HALL("메인 홀"),
    KITCHEN("주방"),
    TEA("티 테이블");

    private final String displayName;

    Place(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }
}
