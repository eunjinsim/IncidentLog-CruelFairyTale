package cruelfairytale.view;

import cruelfairytale.model.Case;
import cruelfairytale.model.Suspect;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

final class EndingView {
    private EndingView() {}

    static Parent build(Navigator nav, String accusedId) {
        Case c = nav.engine().getCase();
        boolean correct = nav.engine().accuse(accusedId);
        Suspect accused = c.findSuspect(accusedId);
        Suspect culprit = c.findSuspect(c.getCulpritId());

        Label headline = Ui.label(correct ? "사건 해결!" : "오답… 진범은 따로 있었다", correct ? "title-win" : "title-lose");
        Label verdict = Ui.label(correct
                ? accused.getName() + "이(가) 진범이었다."
                : "당신은 " + accused.getName() + "을(를) 지목했지만, 진범은 " + culprit.getName() + "였다.", "subtitle");
        Label solution = Ui.label(c.getSolution(), "body");
        solution.setMaxWidth(680);

        HBox buttons = new HBox(14, Ui.button("다시 하기", nav::restart), Ui.button("종료", Platform::exit));
        buttons.setAlignment(Pos.CENTER);

        VBox root = new VBox(22, headline, verdict, solution, buttons);
        root.getStyleClass().add("root-pane");
        root.setAlignment(Pos.CENTER);
        root.setPadding(new Insets(40));
        return root;
    }
}
