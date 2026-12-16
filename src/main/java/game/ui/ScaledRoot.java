package game.ui;

import game.core.Constants;
import javafx.scene.Node;
import javafx.scene.layout.Pane;
import javafx.scene.transform.Scale;

/**
 * 1280x720 기준 화면을 창 크기에 맞춰 같은 비율로 늘려 주는 바깥틀(Scale 변환 한 번). 남는 곳은 검게 비운다.
 */
public final class ScaledRoot extends Pane {
    private final Scale scale = new Scale(1, 1, 0, 0);
    private Node screen;

    public ScaledRoot() {
        setStyle("-fx-background-color: black;");
        setMinSize(0, 0);
    }

    /** 지금 보여 줄 화면(1280x720 기준)을 바꾼다. */
    public void setScreen(Node node) {
        if (screen != null) {
            screen.getTransforms().remove(scale);
        }
        screen = node;
        getChildren().setAll(node);
        node.getTransforms().add(scale);
        requestLayout();
    }

    double factor() {
        return scale.getX();
    }

    @Override
    protected void layoutChildren() {
        if (screen == null) {
            return;
        }
        double s = Math.min(getWidth() / Constants.WIDTH, getHeight() / Constants.HEIGHT);
        if (s <= 0) {
            s = 1;
        }
        scale.setX(s);
        scale.setY(s);
        if (screen instanceof javafx.scene.layout.Region r) {
            r.resize(Constants.WIDTH, Constants.HEIGHT);
        }
        screen.relocate((getWidth() - Constants.WIDTH * s) / 2, (getHeight() - Constants.HEIGHT * s) / 2);
    }
}
