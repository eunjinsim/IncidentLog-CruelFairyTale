package game.ui;

import game.core.GameEngine;
import game.model.Ending;
import game.model.Suspect;
import game.util.Faces;
import game.util.Korean;
import game.util.PixelImage;
import java.util.function.Consumer;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;

/**
 * 범인 지목: 용의자 4명 중 한 명을 고르면 확인 창이 한 번 더 묻는다. 지목은 한 번뿐이고 결과는 GameEngine이 판단한다.
 */
public final class AccuseView {
    private final GameEngine engine;
    private final Consumer<Ending> onAccused;

    private final StackPane root = new StackPane();
    private final StackPane confirm = new StackPane();
    private final Pane confirmLayer = Px.layer();
    private final Label question = Px.centered("", 24, UiAssets.BODY, true, 640, 494);
    private final Pane surprisedFace = new Pane();
    private final Pane page = Px.screen();
    private String pending;

    public AccuseView(GameEngine engine, Runnable onBack, Consumer<Ending> onAccused) {
        this.engine = engine;
        this.onAccused = onAccused;

        page.getChildren().addAll(Px.centered("범인 지목", 36, UiAssets.TITLE, true, 640, 170),
                Px.centered("지목은 한 번뿐이다. 신중하게 고르자.", 20, UiAssets.SUB, false, 640, 230));
        int i = 0;
        for (Suspect s : engine.data().suspects()) {
            double x = 280 + 186 * i++;
            ImageButton pick = new ImageButton("이 사람이 범인", "ui_btn_danger", () -> ask(s));
            pick.setId("accuse-" + s.id());
            Label name = Ui.label(s.name(), 20, UiAssets.BODY, true);
            name.setPrefWidth(140);
            name.setAlignment(Pos.CENTER);
            page.getChildren().addAll(
                    Px.at(Px.pic("ui_frame_portrait_m", 140, 140, "#3b2f52"), x, 276),
                    Px.at(PixelImage.node(s.portrait(), s.name(), 124, 124, Color.web("#4a3d63")), x + 8, 284),
                    Px.at(name, x, 424),
                    Px.at(pick, x - 20, 458));
        }
        ImageButton back = new ImageButton("돌아가기", "ui_btn_m", onBack);
        back.setId("accuse-back");
        page.getChildren().add(Px.at(back, 550, 530));

        buildConfirm();
        root.getChildren().addAll(page, confirm);
        root.setAlignment(Pos.TOP_LEFT);
        root.setStyle("-fx-background-color: " + Ui.BG + ";");
    }

    public Parent root() {
        return root;
    }

    /** 확인창: 뒤는 검정 0.75, ui_confirm_accuse 640x520을 (320,100)에. */
    private void buildConfirm() {
        ImageButton yes = new ImageButton("지목한다", "ui_btn_danger", this::decide);
        yes.setId("accuse-yes");
        ImageButton no = new ImageButton("다시 생각한다", "ui_btn_m", () -> confirm.setVisible(false));
        no.setId("accuse-no");
        question.setId("accuse-question");
        Label warning = Px.centered("지목하면 되돌릴 수 없다.", 19, UiAssets.SUB, false, 640, 528);

        // 창 안으로 뒤가 전혀 비치지 않게, 같은 크기의 진한 사각형을 먼저 깐다.
        javafx.scene.shape.Rectangle solid = new javafx.scene.shape.Rectangle(640, 520, Color.web("#1A1020"));
        solid.setArcWidth(16);
        solid.setArcHeight(16);
        confirmLayer.getChildren().addAll(Px.at(solid, 320, 100),
                Px.at(Px.pic("ui_confirm_accuse", 640, 520, Ui.PANEL), 320, 100),
                surprisedFace, question, warning, Px.at(yes, 440, 558), Px.at(no, 660, 558));
        confirm.setId("accuse-confirm");
        confirm.getChildren().add(confirmLayer);
        confirm.setAlignment(Pos.TOP_LEFT);
        confirm.setStyle("-fx-background-color: rgba(0, 0, 0, 0.92);");
        confirm.visibleProperty().addListener((o, was, visible) -> {
            // 확인창이 떠 있는 동안 뒤 화면은 흐리게, 버튼은 눌리지 않게 막는다.
            page.setEffect(visible ? new javafx.scene.effect.GaussianBlur(12) : null);
            page.setDisable(visible);
        });
        confirm.setVisible(false);
        confirm.setOnMouseClicked(e -> e.consume());
    }

    private void ask(Suspect s) {
        pending = s.id();
        question.setText(Korean.eulReul(s.name()) + " 범인으로 지목할까?");
        // 놀란 표정: 너비 200, 아래 끝이 y=470, 가운데 정렬
        Node face = Faces.node(s.id(), "surprised", s.name() + " 놀란 표정", 200);
        Px.at(face, 540, 270);
        surprisedFace.getChildren().setAll(face);
        confirm.setVisible(true);
    }

    private void decide() {
        if (pending == null || !engine.canAccuse()) {
            return;
        }
        String id = pending;
        pending = null;
        confirm.setVisible(false);
        onAccused.accept(engine.accuse(id));
    }
}
