package cruelfairytale.view;

import java.net.URL;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;

/**
 * 도트 이미지 로더. resources/images/ 에 파일이 있으면 쓰고, 없으면 자리표시자를 보여 준다.
 * 도트 깨짐 방지: 스무딩 끄기 + 정수 배 확대.
 */
final class PixelImages {
    /** 도트 스프라이트 기본 크기(28x28) */
    static final int BASE = 28;

    private PixelImages() {}

    private static Image load(String file) {
        if (file == null) {
            return null;
        }
        URL url = PixelImages.class.getResource("/images/" + file);
        return url == null ? null : new Image(url.toExternalForm());
    }

    /** 28x28 도트 스프라이트를 scale 배로. 파일이 없으면 fallbackText가 적힌 네모. */
    static Node sprite(String file, String fallbackText, int scale) {
        Image img = load(file);
        if (img != null) {
            ImageView view = new ImageView(img);
            view.setSmooth(false);
            view.setPreserveRatio(true);
            view.setFitWidth(img.getWidth() * scale);
            return view;
        }
        StackPane box = new StackPane(new Label(fallbackText));
        box.getStyleClass().add("placeholder");
        box.setPrefSize(BASE * scale, BASE * scale);
        box.setMinSize(BASE * scale, BASE * scale);
        box.setMaxSize(BASE * scale, BASE * scale);
        box.setAlignment(Pos.CENTER);
        return box;
    }

    /** 배경 이미지. 파일이 없으면 단색 자리표시자. */
    static Node background(String file, double width, double height) {
        Image img = load(file);
        if (img != null) {
            ImageView view = new ImageView(img);
            view.setSmooth(false);
            view.setPreserveRatio(false);
            view.setFitWidth(width);
            view.setFitHeight(height);
            return view;
        }
        Region r = new Region();
        r.getStyleClass().add("bg-placeholder");
        r.setPrefSize(width, height);
        return r;
    }
}
