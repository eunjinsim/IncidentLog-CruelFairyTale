package cruelfairytale.view;

import cruelfairytale.model.Suspect;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

/** 범인 지목: 한 번 확정하면 되돌릴 수 없으므로 확인 단계를 둔다. */
final class AccuseView {
    private AccuseView() {}

    static Parent build(Navigator nav) {
        Label confirmText = Ui.label("", "message");
        HBox confirmButtons = new HBox(12);
        confirmButtons.setAlignment(Pos.CENTER);
        VBox confirmBox = new VBox(10, confirmText, confirmButtons);
        confirmBox.setAlignment(Pos.CENTER);
        confirmBox.setVisible(false);

        HBox cards = new HBox(20);
        cards.setAlignment(Pos.CENTER);
        for (Suspect s : nav.engine().getCase().getSuspects()) {
            VBox card = new VBox(8,
                    PixelImages.sprite(s.getImage(), s.getName().substring(0, 1), 5),
                    Ui.label(s.getName(), "suspect-name"),
                    Ui.label(s.getDescription(), "body-small"),
                    Ui.button("이 사람이다", () -> {
                        confirmText.setText("정말 " + s.getName() + "을(를) 범인으로 지목하시겠습니까?\n(한 번 지목하면 되돌릴 수 없습니다)");
                        confirmButtons.getChildren().setAll(
                                Ui.button("지목 확정", () -> nav.toEnding(s.getId())),
                                Ui.button("취소", () -> confirmBox.setVisible(false)));
                        confirmBox.setVisible(true);
                    }));
            card.setAlignment(Pos.TOP_CENTER);
            card.setPrefWidth(190);
            card.setMaxWidth(190);
            card.getStyleClass().add("card");
            card.setPadding(new Insets(12));
            cards.getChildren().add(card);
        }

        VBox center = new VBox(24, Ui.label("범인을 지목하라", "title-small"), cards, confirmBox);
        center.setAlignment(Pos.CENTER);

        BorderPane root = new BorderPane();
        root.getStyleClass().add("root-pane");
        root.setPadding(new Insets(16));
        root.setTop(Ui.button("← 현장으로", nav::toExplore));
        root.setCenter(center);
        return root;
    }
}
