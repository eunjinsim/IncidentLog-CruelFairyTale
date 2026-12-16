package cruelfairytale.view;

import cruelfairytale.logic.GameEngine;
import cruelfairytale.logic.TimelineEntry;
import cruelfairytale.model.Case;
import cruelfairytale.model.Clue;
import cruelfairytale.model.Suspect;
import cruelfairytale.model.Truth;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

/** 수첩: 밝혀진 진실, 획득한 단서, 타임라인. 진실의 분류(CORE/DECOY)는 보여 주지 않는다. */
final class NotebookView {
    private NotebookView() {}

    static Parent build(Navigator nav) {
        GameEngine engine = nav.engine();

        TabPane tabs = new TabPane(
                tab("진실", truthPane(engine.getCase())),
                tab("단서", cluePane(engine)),
                tab("타임라인", timelinePane(engine)));
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        HBox top = new HBox(12, Ui.button("← 현장으로", nav::toExplore), Ui.label("수첩", "heading"));
        top.setAlignment(Pos.CENTER_LEFT);

        BorderPane root = new BorderPane();
        root.getStyleClass().add("root-pane");
        root.setPadding(new Insets(16));
        root.setTop(top);
        root.setCenter(tabs);
        BorderPane.setMargin(tabs, new Insets(12, 0, 0, 0));
        return root;
    }

    private static Tab tab(String title, Node content) {
        ScrollPane sp = new ScrollPane(content);
        sp.setFitToWidth(true);
        sp.getStyleClass().add("scroll");
        return new Tab(title, sp);
    }

    private static Node truthPane(Case c) {
        VBox box = new VBox(16);
        box.setPadding(new Insets(12));
        for (Suspect s : c.getSuspects()) {
            VBox section = new VBox(4, Ui.label(s.getName(), "heading-small"));
            for (Truth t : s.getTruths()) {
                section.getChildren().add(t.isUnlocked()
                        ? Ui.label("• " + t.getText() + (t.getTime() != null ? "  (" + t.getTime() + ")" : ""), "body")
                        : Ui.label("• ???  아직 밝혀지지 않았다.", "locked"));
            }
            section.getStyleClass().add("card");
            section.setPadding(new Insets(10));
            box.getChildren().add(section);
        }
        return box;
    }

    private static Node cluePane(GameEngine engine) {
        VBox box = new VBox(12);
        box.setPadding(new Insets(12));
        if (engine.getState().getFoundClueIds().isEmpty()) {
            box.getChildren().add(Ui.label("아직 획득한 단서가 없다.", "locked"));
        }
        for (String id : engine.getState().getFoundClueIds()) {
            Clue clue = engine.getCase().findClue(id);
            VBox text = new VBox(4, Ui.label(clue.getName(), "heading-small"), Ui.label(clue.getDescription(), "body"));
            HBox row = new HBox(14, PixelImages.sprite(clue.getImage(), "?", 3), text);
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("card");
            row.setPadding(new Insets(10));
            box.getChildren().add(row);
        }
        return box;
    }

    private static Node timelinePane(GameEngine engine) {
        VBox box = new VBox(8);
        box.setPadding(new Insets(12));
        var entries = engine.timeline();
        if (entries.isEmpty()) {
            box.getChildren().add(Ui.label("시각이 밝혀진 진술이 아직 없다.", "locked"));
        }
        for (TimelineEntry e : entries) {
            Label time = Ui.label(e.time(), "time");
            Label line = Ui.label(e.suspectName() + " — " + e.text(), "body");
            HBox row = new HBox(14, time, line);
            row.setAlignment(Pos.TOP_LEFT);
            box.getChildren().add(row);
        }
        return box;
    }
}
