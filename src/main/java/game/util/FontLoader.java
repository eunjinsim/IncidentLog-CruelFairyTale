package game.util;

import java.io.InputStream;
import javafx.scene.text.Font;

/**
 * 도트 글꼴 갈무리(resources/img/fonts/Galmuri11.ttf, Galmuri11-Bold.ttf)를 시작할 때 한 번 읽는다.
 * 읽지 못하면 경로를 콘솔에 찍고 기본 글꼴로 계속한다.
 */
public final class FontLoader {
    static final String REGULAR_FILE = "/img/fonts/Galmuri11.ttf";
    static final String BOLD_FILE = "/img/fonts/Galmuri11-Bold.ttf";

    private static String regular;
    private static String bold;

    private FontLoader() {}

    /** 글꼴을 읽는다(여러 번 불러도 한 번만 읽는다). 이름은 regular(), bold()로 얻는다. */
    public static synchronized void load() {
        if (regular != null) {
            return;
        }
        regular = read(REGULAR_FILE);
        bold = read(BOLD_FILE);
        if (bold == null) {
            bold = regular;
        }
        System.out.println("[글꼴] 본문=" + regular + ", 굵게=" + bold);
        if (regular == null) {
            regular = "";
            bold = "";
        }
    }

    /** 본문 글꼴 이름. 못 읽었으면 빈 문자열(기본 글꼴). */
    public static synchronized String regular() {
        load();
        return regular;
    }

    /** 제목 글꼴 이름. 못 읽었으면 빈 문자열(기본 글꼴). */
    public static synchronized String bold() {
        load();
        return bold;
    }

    private static String read(String path) {
        try (InputStream in = FontLoader.class.getResourceAsStream(path)) {
            if (in == null) {
                System.out.println("[글꼴] 파일을 찾을 수 없음: " + path + " → 기본 글꼴로 실행합니다.");
                return null;
            }
            Font font = Font.loadFont(in, 16);
            if (font == null) {
                System.out.println("[글꼴] 읽을 수 없는 글꼴 파일: " + path + " → 기본 글꼴로 실행합니다.");
                return null;
            }
            System.out.println("[글꼴] 읽음 " + path + " → family=" + font.getFamily() + ", name=" + font.getName());
            return font.getFamily();
        } catch (Exception e) {
            System.out.println("[글꼴] 읽는 중 오류: " + path + " (" + e + ") → 기본 글꼴로 실행합니다.");
            return null;
        }
    }
}
