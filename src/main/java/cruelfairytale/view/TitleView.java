package cruelfairytale.view;

import cruelfairytale.model.Case;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

final class TitleView {
    private TitleView() {}

    static Parent build(Navigator nav) {
        Case c = nav.engine().getCase();

        Label game = Ui.label("사건파일 : 잔혹동화", "title");
        Label caseTitle = Ui.label(c.getTitle(), "subtitle");
        Label intro = Ui.label(c.getIntro(), "body");
        intro.setMaxWidth(640);

        VBox root = new VBox(24, game, caseTitle, intro, Ui.button("수사 시작", nav::toExplore));
        root.getStyleClass().add("root-pane");
        root.setAlignment(Pos.CENTER);
        root.setPadding(new Insets(40));
        return root;
    }
}
