package game.ui;

import java.net.URL;
import java.util.HashMap;
import java.util.Map;
import javafx.scene.image.Image;

/**
 * UI 이미지(resources/img/ui/*.png)를 한 번만 읽어 모아 둔다. 파일이 없으면 null을 돌려주고,
 * 쓰는 쪽은 지금처럼 색 사각형으로 그려 실행이 멈추지 않게 한다. 이름은 확장자 없이 쓴다(예: "ui_btn_s_hover").
 */
public final class UiAssets {
    // 글자 색(이미지에는 글자가 없다)
    public static final String TITLE = "#E8C46E";
    public static final String BODY = "#F0E6D2";
    public static final String SUB = "#AA96AA";
    public static final String ON_GOLD = "#321E14";
    public static final String NEW_QUESTION = "#D6C4FA";

    private static final Map<String, Entry> CACHE = new HashMap<>();

    private record Entry(Image image, String url) {}

    private UiAssets() {}

    /** 이미지가 있으면 반환, 없으면 null. 처음 한 번만 읽는다. */
    public static synchronized Image image(String name) {
        return entry(name).image();
    }

    /** CSS url(...)에 쓰는 주소. 없으면 null. */
    public static synchronized String url(String name) {
        return entry(name).url();
    }

    public static boolean has(String name) {
        return image(name) != null;
    }

    private static Entry entry(String name) {
        return CACHE.computeIfAbsent(name, n -> {
            URL url = UiAssets.class.getResource("/img/ui/" + n + ".png");
            // 도트 그림이라 원래 크기 그대로 쓴다. 보간을 끄려면 ImageView.setSmooth(false)와 함께 쓴다.
            return url == null ? new Entry(null, null) : new Entry(new Image(url.toExternalForm()), url.toExternalForm());
        });
    }
}
