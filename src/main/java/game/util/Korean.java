package game.util;

/** 한국어 조사 고르기. */
public final class Korean {
    private Korean() {}

    /** 이름 뒤에 받침이 있으면 "을", 없으면 "를"을 붙인 문자열. 예: 신데렐라 → "신데렐라를", 왕자 → "왕자를", 드리젤라 → "드리젤라를". */
    public static String eulReul(String name) {
        return name + (hasFinalConsonant(name) ? "을" : "를");
    }

    static boolean hasFinalConsonant(String s) {
        if (s == null || s.isEmpty()) {
            return false;
        }
        char c = s.charAt(s.length() - 1);
        return c >= 0xAC00 && c <= 0xD7A3 && (c - 0xAC00) % 28 != 0;
    }
}
