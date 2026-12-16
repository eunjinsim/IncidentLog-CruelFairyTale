package game.core;

/** 게임 규칙·화면 숫자는 전부 여기서만 바꾼다. */
public final class Constants {
    private Constants() {}

    /** 현장 조사 1회의 제한 시간(초) */
    public static final int FIELD_SECONDS = 120;
    /** 현장 방문 가능 횟수(첫 조사를 1번으로 센다) */
    public static final int MAX_VISITS = 2;
    /** 심문에서 던질 수 있는 질문 횟수 */
    public static final int MAX_QUESTIONS = 6;
    /** 개인 심문 횟수(용의자 한 명당 한 번이라 4 이상이면 모두 할 수 있다) */
    public static final int MAX_PERSONAL = 4;
    /** 개인 심문 한 번에 물을 수 있는 질문 수(질문 → 답변 → 새 질문을 이만큼 이어 간다) */
    public static final int PERSONAL_QUESTIONS = 3;
    /** 현장 종료 이 시간(초) 전에 형사 독백이 한 번 나온다 */
    public static final int TIMER_WARNING_SECONDS = 10;
    /** 현장에서 수첩을 열면 타이머가 멈추는가 */
    public static final boolean NOTEBOOK_PAUSES_TIMER = false;

    /** 화면 크기(16:9 고정) */
    public static final int WIDTH = 1280;
    public static final int HEIGHT = 720;
    /** 28x28 도트 원본의 확대 배율(정수) */
    public static final int PIXEL_SCALE = 16;

    /** 개발용: 단서 클릭 영역을 색 사각형으로 표시 */
    public static final boolean DEBUG_SHOW_HITBOX = false;
}
