package game.util;

import java.net.URL;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;

/**
 * resources/img/ 의 도트 이미지를 읽는다. 파일이 없으면 이름이 적힌 색 사각형을 대신 그린다.
 * 나중에 같은 이름의 PNG를 넣으면 코드 수정 없이 바뀐다. 확대할 때 보간은 끈다.
 */
public final class PixelImage {
    /** 도트 원본 한 변(28px) */
    public static final int BASE = 28;

    private PixelImage() {}

    /** 이미지가 있으면 반환, 없으면 null */
    public static Image load(String file) {
        if (file == null) {
            return null;
        }
        URL url = PixelImage.class.getResource("/img/" + file);
        return url == null ? null : new Image(url.toExternalForm());
    }

    /** w x h 크기로 그린다. 파일이 없으면 label이 적힌 placeholder 색 사각형. */
    public static Node node(String file, String label, double w, double h, Color placeholder) {
        Image img = load(file);
        if (img != null) {
            ImageView view = new ImageView(img);
            // 도트 원본을 키울 때는 보간을 끄고, 큰 그림을 줄일 때는 깨지지 않게 켠다.
            view.setSmooth(img.getWidth() > w || img.getHeight() > h);
            view.setPreserveRatio(false);
            view.setFitWidth(w);
            view.setFitHeight(h);
            return view;
        }
        Label text = new Label(label);
        text.setStyle("-fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: 14px;");
        text.setWrapText(true);
        text.setMaxWidth(w - 8);
        StackPane box = new StackPane(new Rectangle(w, h, placeholder), text);
        box.setAlignment(Pos.CENTER);
        box.setPrefSize(w, h);
        box.setMinSize(w, h);
        box.setMaxSize(w, h);
        return box;
    }

    /** 28x28 도트를 정수 배(scale)로 확대한 정사각형 */
    public static Node sprite(String file, String label, int scale) {
        double size = BASE * scale;
        return node(file, label, size, size, Color.web("#4a3d63"));
    }
}
