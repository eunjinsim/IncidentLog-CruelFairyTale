package game.ui;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;

/** 1280x720 기준 좌표로 그릴 때 쓰는 작은 도구들. UI 이미지는 원래 크기 그대로, 보간 없이 그린다. */
final class Px {
    private Px() {}

    /** UI 이미지 한 장. 파일이 없으면 같은 크기의 색 사각형(실행이 멈추지 않게). */
    static Node pic(String name, double w, double h, String fallbackColor) {
        if (UiAssets.has(name)) {
            ImageView v = new ImageView(UiAssets.image(name));
            v.setSmooth(false);
            v.setMouseTransparent(true);
            return v;
        }
        Rectangle r = new Rectangle(w, h, Color.web(fallbackColor));
        r.setMouseTransparent(true);
        return r;
    }

    /** 이미지 크기를 알고 있을 때: 이미지가 있으면 그 크기, 없으면 지정한 크기. */
    static Node pic(String name, double w, double h) {
        return pic(name, w, h, Ui.PANEL);
    }

    static <T extends Node> T at(T node, double x, double y) {
        node.setLayoutX(x);
        node.setLayoutY(y);
        return node;
    }

    /** 가운데 x(cx)를 기준으로 가운데 정렬한 글자. */
    static Label centered(String text, int size, String color, boolean bold, double cx, double y) {
        Label l = Ui.label(text, size, color, bold);
        l.setPrefWidth(1000);
        l.setMinWidth(1000);
        l.setAlignment(Pos.CENTER);
        l.setLayoutX(cx - 500);
        l.setLayoutY(y);
        return l;
    }

    /** 1280x720 기준 빈 화면(크기 고정, 바탕색 칠함). */
    static Pane screen() {
        Pane p = new Pane();
        p.setPrefSize(1280, 720);
        p.setMinSize(1280, 720);
        p.setMaxSize(1280, 720);
        p.setStyle("-fx-background-color: " + Ui.BG + ";");
        return p;
    }

    /**
     * 겹침 창(overlay)이 보이는 동안 같은 부모 안의 맨 아래 화면(첫 자식)을 흐리게 하고, 닫히면 되돌린다.
     */
    static void blurBehind(Node overlay, double radius) {
        overlay.visibleProperty().addListener((o, was, visible) -> {
            javafx.scene.Parent p = overlay.getParent();
            if (p != null && !p.getChildrenUnmodifiable().isEmpty()) {
                Node base = p.getChildrenUnmodifiable().get(0);
                if (base != overlay) {
                    base.setEffect(visible ? new javafx.scene.effect.GaussianBlur(radius) : null);
                }
            }
        });
    }

    /** 겹침 화면용: 크기가 고정된 투명 Pane. */
    static Pane layer() {
        Pane p = new Pane();
        p.setPrefSize(1280, 720);
        p.setMinSize(1280, 720);
        p.setMaxSize(1280, 720);
        return p;
    }
}
