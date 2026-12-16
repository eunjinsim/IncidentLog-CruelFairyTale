package game.ui;

import game.core.GameEngine;
import game.core.GameState;
import game.data.GameData;
import game.model.Clue;
import game.model.DialogueLine;
import game.model.PersonalTalk;
import game.model.Question;
import game.model.Suspect;
import game.model.Victim;
import game.util.FontLoader;
import game.util.PixelImage;
import java.util.List;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.Text;

/**
 * 수첩: 펼친 책 모양의 겹침 화면. 지금까지 알아낸 것을 보기만 한다.
 * 탭 5개: 인물 소개 / 알리바이 / 단서 / 질문 로그 / 개인 심문. 좌표는 모두 1280x720 기준.
 * 책의 가로줄은 화면 y = 124 + 28k 에 있고, 글자는 줄 위에 얹히게 ly(k)에 놓는다.
 */
public final class NotebookView {
    private enum Tab {
        PEOPLE("people", "인물 소개"), ALIBI("alibi", "알리바이"), CLUES("clues", "단서"),
        LOG("log", "질문 로그"), PERSONAL("personal", "개인 심문");

        final String key;
        final String title;

        Tab(String key, String title) {
            this.key = key;
            this.title = title;
        }
    }

    private static final String RED = "#82222E";
    private static final String BODY = "#3C261E";
    private static final String SUB = "#8C6434";
    private static final String DIM = "#AA9678";
    private static final String PLATE = "#F4EAD4";
    private static final String TAB_OFF = "#6E503C";
    private static final double LINE = 28;

    /** 글줄 k의 글자 위쪽 y (줄 y = 124 + 28k, 글자 높이 21만큼 위). */
    private static double ly(int k) {
        return 103 + LINE * k;
    }

    private final GameEngine engine;
    private final GameData data;
    private final Runnable onClose;

    private final StackPane root = new StackPane();
    private final Pane layer = Px.layer();
    private final Pane tabBar = new Pane();
    private final Pane pages = new Pane();

    private Tab tab = Tab.PEOPLE;
    private String selectedPerson; // null이면 목록 모드
    private String selectedAlibi;
    private String selectedClue;
    private String selectedPersonal;
    private boolean keyHooked;

    public NotebookView(GameEngine engine, Runnable onClose) {
        this.engine = engine;
        this.data = engine.data();
        this.onClose = onClose;

        Node book = Px.at(Px.pic("nb_book", 994, 614, "#e8dcc0"), 145, 66);

        ImageButton close = new ImageButton("", "nb_close", this::closeAndNotify);
        close.setId("notebook-close");
        Px.at(close, 1040, 26);
        Label closeText = centerText("닫기", 16, BODY, true, 96, 36);
        Px.at(closeText, 1040, 26);

        layer.setPickOnBounds(false);
        // 빈 곳은 클릭을 통과시킨다(pages가 아래의 탭을 가리지 않게).
        tabBar.setPickOnBounds(false);
        pages.setPickOnBounds(false);
        layer.getChildren().addAll(book, tabBar, pages, close, closeText);
        root.getChildren().add(layer);
        root.setAlignment(Pos.TOP_LEFT);
        root.setId("notebook");
        // 뒤 화면은 흐리게(blur 6) + 검정 0.35 덮개
        root.setStyle("-fx-background-color: rgba(0, 0, 0, 0.35);");
        Px.blurBehind(root, 6);
        root.setVisible(false);
        // 수첩이 떠 있는 동안 뒤 화면이 클릭되지 않게 한다.
        root.setOnMouseClicked(e -> e.consume());
    }

    public Parent root() {
        return root;
    }

    public boolean isOpen() {
        return root.isVisible();
    }

    public void open() {
        refresh();
        root.setVisible(true);
        Scene scene = root.getScene();
        if (scene != null && !keyHooked) {
            keyHooked = true;
            scene.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
                if (isOpen() && e.getCode() == KeyCode.ESCAPE) {
                    closeAndNotify();
                    e.consume();
                }
            });
        }
    }

    public void close() {
        root.setVisible(false);
    }

    private void closeAndNotify() {
        if (isOpen()) {
            close();
            onClose.run();
        }
    }

    // ---------- 공통 도구 ----------

    /** 페이지 하나: 정해진 영역을 세로로 스크롤한다. add()에는 화면 좌표를 그대로 쓴다. */
    private final class Page {
        final Pane box = new Pane();
        final double ox;
        final double oy;

        Page(double x, double y, double w, double h) {
            ox = x;
            oy = y;
            ScrollPane sp = new ScrollPane(box);
            sp.getStyleClass().add("nb-scroll");
            var css = NotebookView.class.getResource("/css/notebook.css");
            if (css != null) {
                sp.getStylesheets().add(css.toExternalForm());
            }
            sp.setFitToWidth(true);
            sp.setFitToHeight(true); // 내용이 짧으면 영역을 채우고, 길 때만 스크롤된다
            sp.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
            sp.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
            sp.setPrefSize(w, h);
            sp.setMinSize(w, h);
            sp.setMaxSize(w, h);
            sp.setLayoutX(x);
            sp.setLayoutY(y);
            // 스크롤은 줄 간격(28)의 배수로만 움직인다.
            sp.addEventFilter(ScrollEvent.SCROLL, e -> {
                double range = box.getHeight() - sp.getViewportBounds().getHeight();
                if (range > 0 && e.getDeltaY() != 0) {
                    double cur = Math.round(sp.getVvalue() * range / LINE) * LINE;
                    cur = Math.max(0, Math.min(range, cur + (e.getDeltaY() > 0 ? -LINE : LINE)));
                    sp.setVvalue(cur / range);
                }
                e.consume();
            });
            pages.getChildren().add(sp);
        }

        <T extends Node> T add(T n, double ax, double ay) {
            n.setLayoutX(ax - ox);
            n.setLayoutY(ay - oy);
            box.getChildren().add(n);
            return n;
        }
    }

    private Page leftPage() {
        return new Page(168, 96, 462, 552);
    }

    private Page rightPage() {
        return new Page(650, 96, 470, 552);
    }

    private static Font font(int size, boolean bold) {
        String family = bold ? FontLoader.bold() : FontLoader.regular();
        int px = Ui.fontSize(size);
        return family == null || family.isEmpty() ? Font.font(px) : Font.font(family, px);
    }

    private static double lineHeight(int size, boolean bold) {
        return textHeight("가", size, bold, 0);
    }

    private static double textHeight(String s, int size, boolean bold, double width) {
        Text t = new Text(s);
        t.setFont(font(size, bold));
        if (width > 0) {
            t.setWrappingWidth(width);
        }
        return t.getLayoutBounds().getHeight();
    }

    /** s가 width 안에서 몇 줄이 되는가. */
    private static int lineCount(String s, int size, boolean bold, double width) {
        double lh = lineHeight(size, bold);
        return Math.max(1, (int) Math.round(textHeight(s, size, bold, width) / lh));
    }

    /** 글. width > 0이면 줄바꿈하며 줄 간격은 28을 유지한다. */
    private Label text(String s, int size, String color, boolean bold, double width) {
        Label l = Ui.label(s, size, color, bold);
        if (width > 0) {
            l.setWrapText(true);
            l.setMaxWidth(width);
            l.setMinWidth(width);
            l.setPrefWidth(width);
            l.setMinHeight(Region.USE_PREF_SIZE);
        }
        l.setLineSpacing(LINE - lineHeight(size, bold));
        return l;
    }

    private Label centerText(String s, int size, String color, boolean bold, double w, double h) {
        Label l = Ui.label(s, size, color, bold);
        l.setPrefSize(w, h);
        l.setMinSize(w, h);
        l.setMaxSize(w, h);
        l.setAlignment(Pos.CENTER);
        l.setMouseTransparent(true);
        return l;
    }

    /** 이미지(원래 크기). 없으면 같은 크기의 색 사각형. */
    private Node pic(String name, double w, double h) {
        return Px.pic(name, w, h, "#d9c9a3");
    }

    /** 이미지를 w x h에 꽉 채우고 넘치는 부분은 가운데 기준으로 자른다. 줄일 때만 보간. */
    private Node portrait(String path, double w, double h) {
        Image img = path == null ? null : PixelImage.load(path);
        if (img == null) {
            return pic("nb_silhouette", w, h);
        }
        double iw = img.getWidth();
        double ih = img.getHeight();
        double vw = Math.min(iw, ih * w / h);
        double vh = vw * h / w;
        ImageView v = new ImageView(img);
        v.setViewport(new javafx.geometry.Rectangle2D((iw - vw) / 2, (ih - vh) / 2, vw, vh));
        v.setFitWidth(w);
        v.setFitHeight(h);
        v.setSmooth(vw > w || vh > h);
        v.setMouseTransparent(true);
        return v;
    }

    /** w x h 안에 비율을 지켜 넣는다(가운데 정렬은 호출한 쪽이). 줄이므로 보간을 켠다. */
    private ImageView fit(String file, double maxW, double maxH) {
        java.net.URL url = file == null ? null : getClass().getResource(SceneLayout.POPUP_ROOT + file);
        if (url == null) {
            return null;
        }
        ImageView v = new ImageView(new Image(url.toExternalForm()));
        double scale = Math.min(maxW / v.getImage().getWidth(), maxH / v.getImage().getHeight());
        v.setFitWidth(v.getImage().getWidth() * scale);
        v.setFitHeight(v.getImage().getHeight() * scale);
        v.setSmooth(true);
        v.setMouseTransparent(true);
        return v;
    }

    /** 130x160 인물 카드. 누를 수 있으면 올렸을 때 hover 그림과 손 모양 커서. */
    private Node card(String id, String base, Node face, String name, Runnable onClick) {
        Pane c = new Pane();
        c.setId(id);
        c.setPrefSize(130, 160);
        c.setMinSize(130, 160);
        c.setMaxSize(130, 160);
        Node frame = pic(base, 130, 160);
        c.getChildren().addAll(frame, Px.at(face, 8, 8));
        Label plate = centerText(name, 16, PLATE, true, 130, 30);
        Px.at(plate, 0, 130);
        c.getChildren().add(plate);
        if (onClick != null) {
            c.setCursor(Cursor.HAND);
            if (UiAssets.has(base + "_hover") && frame instanceof ImageView fv) {
                c.setOnMouseEntered(e -> fv.setImage(UiAssets.image(base + "_hover")));
                c.setOnMouseExited(e -> fv.setImage(UiAssets.image(base)));
            }
            c.setOnMouseClicked(e -> {
                onClick.run();
                e.consume();
            });
        }
        return c;
    }

    /** 이미지 버튼 + 그 위의 글자(굵게·가운데). 버튼은 눌러서 동작한다. */
    private ImageButton button(Page p, String base, String label, int size, double x, double y, double w, double h,
                               Runnable action) {
        ImageButton b = new ImageButton("", base, action);
        p.add(b, x, y);
        p.add(centerText(label, size, BODY, true, w, h), x, y);
        return b;
    }

    private void select(Page p, String file, double x, double y) {
        p.add(pic(file, 0, 0), x, y);
    }

    private Pane clickArea(String id, double w, double h, Runnable onClick) {
        Pane a = new Pane();
        a.setId(id);
        a.setPrefSize(w, h);
        a.setMinSize(w, h);
        a.setMaxSize(w, h);
        a.setCursor(Cursor.HAND);
        a.setOnMouseClicked(e -> {
            onClick.run();
            e.consume();
        });
        return a;
    }

    // ---------- 그리기 ----------

    private void refresh() {
        tabBar.getChildren().clear();
        pages.getChildren().clear();
        for (int i = 0; i < Tab.values().length; i++) {
            Tab t = Tab.values()[i];
            double x = 172 + i * 160;
            ImageButton b = new ImageButton("", "nb_tab", () -> {
                tab = t;
                refresh();
            });
            b.setId("tab-" + t.key);
            b.setActive(t == tab);
            boolean on = t == tab;
            Label l = centerText(t.title, 18, on ? BODY : TAB_OFF, true, 150, 26);
            tabBar.getChildren().addAll(Px.at(b, x, 22), Px.at(l, x, 22 + (on ? 14 : 18)));
        }
        switch (tab) {
            case PEOPLE -> people();
            case ALIBI -> alibis();
            case CLUES -> clues();
            case LOG -> log();
            case PERSONAL -> personal();
        }
    }

    // ---------- 인물 소개 ----------

    private void people() {
        Page left = leftPage();
        Victim victim = data.dialogue().victim();
        if (victim != null) {
            left.add(card("person-VICTIM", "nb_card_victim", portrait(victim.portrait(), 114, 122), victim.name(), null),
                    190, 110);
            left.add(text("피해자", 14, RED, true, 0), 340, 116);
            left.add(text(victim.name(), 22, RED, true, 0), 340, 138);
            left.add(text(victim.intro(), 17, BODY, false, 270), 340, ly(3));
            int introLines = lineCount(victim.intro(), 17, false, 270);
            int k = Math.max(7, 3 + introLines + 1);
            left.add(text("사건 개요", 20, RED, true, 0), 190, ly(k));
            int i = 1;
            for (String s : victim.summaryOrEmpty()) {
                left.add(text(s, 17, BODY, false, 420), 190, ly(k + i++));
            }
        }

        Page right = rightPage();
        List<Suspect> suspects = data.suspects();
        if (selectedPerson == null) {
            double[][] pos = {{680, 110}, {850, 110}, {680, 300}, {850, 300}};
            for (int i = 0; i < suspects.size() && i < pos.length; i++) {
                Suspect s = suspects.get(i);
                boolean met = engine.state().alibis().contains(s.alibiId());
                Node face = portrait(s.portrait(), 114, 122);
                right.add(card("person-" + s.id(), "nb_card", face, s.name(), () -> {
                    selectedPerson = s.id();
                    refresh();
                }), pos[i][0], pos[i][1]);
            }
            right.add(text("초상을 누르면 인물 소개와", 15, SUB, false, 0), 680, ly(14));
            right.add(text("면담 내용을 볼 수 있다.", 15, SUB, false, 0), 680, ly(15));
        } else {
            personDetail(right, data.suspect(selectedPerson));
        }
    }

    private void personDetail(Page p, Suspect s) {
        boolean met = engine.state().alibis().contains(s.alibiId());
        Node face = portrait(s.portrait(), 114, 122);
        p.add(card("person-" + s.id(), "nb_card", face, s.name(), null), 680, 96);
        p.add(text("용의자", 14, RED, true, 0), 830, ly(0));
        p.add(text(s.name(), 22, RED, true, 0), 830, ly(1) - 4);

        int k = 6;
        p.add(text(s.intro(), 16, BODY, false, 430), 680, ly(k));
        k += lineCount(s.intro(), 16, false, 430) + 1;

        p.add(text("알리바이 주장", 16, RED, true, 0), 680, ly(k));
        DialogueLine l = interviewOf(s.id());
        if (met && l != null) {
            Label claim = p.add(text(claim(l), 16, BODY, false, 430), 680, ly(k + 1));
            claim.setId("person-claim-" + s.id());
            k += 1 + lineCount(claim(l), 16, false, 430) + 1;
        } else {
            p.add(text("아직 면담하지 않았다", 16, DIM, false, 0), 680, ly(k + 1));
            k += 3;
        }

        p.add(text("개인 심문", 16, RED, true, 0), 680, ly(k));
        int n = engine.personalRecord(s.id()).size();
        boolean did = engine.state().personalDone().contains(s.id());
        Label link = text(did ? "질문 " + n + "개 · 개인 심문 탭에서 보기" : "아직 하지 않았다", 15, did ? SUB : DIM, false, 0);
        p.add(link, 680, ly(k + 1));
        if (did) {
            Pane area = clickArea("person-personal-" + s.id(), 360, 28, () -> {
                selectedPersonal = s.id();
                tab = Tab.PERSONAL;
                refresh();
            });
            p.add(area, 680, ly(k + 1));
        }

        ImageButton back = button(p, "nb_btn_back", "← 목록", 15, 980, 608, 120, 32, () -> {
            selectedPerson = null;
            refresh();
        });
        back.setId("person-back");
    }

    private DialogueLine interviewOf(String suspectId) {
        for (DialogueLine l : data.dialogue().interview()) {
            if (l.suspectId().equals(suspectId)) {
                return l;
            }
        }
        return null;
    }

    // ---------- 알리바이 ----------

    private void alibis() {
        List<Suspect> suspects = data.suspects();
        if (selectedAlibi == null || !interviewed(selectedAlibi)) {
            selectedAlibi = null;
            for (DialogueLine l : data.dialogue().interview()) {
                if (engine.state().alibis().contains(l.alibiId())) {
                    selectedAlibi = l.suspectId();
                    break;
                }
            }
        }

        Page left = leftPage();
        left.add(text("알리바이 주장", 22, RED, true, 0), 186, ly(0) - 4);
        for (int i = 0; i < suspects.size(); i++) {
            Suspect s = suspects.get(i);
            int k = 1 + i * 3;
            boolean met = interviewed(s.id());
            boolean sel = s.id().equals(selectedAlibi);
            if (sel) {
                select(left, "nb_row_selected", 174, ly(k) - 6);
            }
            left.add(text(s.name(), 18, met ? BODY : DIM, true, 0), 186, ly(k));
            if (met) {
                DialogueLine l = interviewOf(s.id());
                Label claim = left.add(text(claim(l), 16, TAB_OFF, false, 420), 186, ly(k + 1));
                claim.setId("item-" + s.alibiId());
                left.add(clickArea("alibi-" + s.id(), 444, 56, () -> {
                    selectedAlibi = s.id();
                    refresh();
                }), 174, ly(k) - 6);
            } else {
                left.add(text("아직 면담하지 않았다", 16, DIM, false, 0), 186, ly(k + 1));
            }
        }

        Page right = rightPage();
        right.add(text("면담 원문", 22, RED, true, 0), 670, ly(0) - 4);
        if (selectedAlibi != null) {
            right.add(text(data.suspect(selectedAlibi).name(), 18, RED, true, 0), 670, ly(1));
            Label full = right.add(text(interviewOf(selectedAlibi).line(), 17, BODY, false, 440), 670, ly(3));
            full.setId("alibi-full");
        } else {
            right.add(text("아직 면담한 사람이 없다.", 16, DIM, false, 0), 670, ly(1));
            right.add(text("심문실에서 면담을 하면", 16, DIM, false, 0), 670, ly(3));
            right.add(text("알리바이가 여기에 적힌다.", 16, DIM, false, 0), 670, ly(4));
        }
    }

    private boolean interviewed(String suspectId) {
        DialogueLine l = interviewOf(suspectId);
        return l != null && engine.state().alibis().contains(l.alibiId());
    }

    // ---------- 단서 ----------

    private void clues() {
        if (selectedClue != null && !engine.state().foundClues().contains(selectedClue)) {
            selectedClue = null;
        }
        Page left = leftPage();
        int total = data.clues().size();
        left.add(text("모은 단서   " + engine.state().foundClues().size() + " / " + total, 22, RED, true, 0),
                186, ly(0) - 4);
        List<Clue> all = data.clues();
        for (int i = 0; i < all.size(); i++) {
            Clue c = all.get(i);
            boolean found = engine.state().foundClues().contains(c.id());
            boolean sel = c.id().equals(selectedClue);
            double x = 180 + (i % 4) * 110;
            double y = 140 + (i / 4) * 110;
            Pane slot = new Pane();
            slot.setPrefSize(96, 96);
            slot.setMinSize(96, 96);
            slot.setMaxSize(96, 96);
            slot.getChildren().add(pic(found ? sel ? "nb_slot_selected" : "nb_slot" : "nb_slot_locked", 96, 96));
            if (found) {
                slot.setId("item-" + c.id());
                ImageView v = fit(SceneLayout.popupFile(c.id()), 76, 76);
                if (v != null) {
                    Px.at(v, 10 + (76 - v.getFitWidth()) / 2, 10 + (76 - v.getFitHeight()) / 2);
                    slot.getChildren().add(v);
                }
                slot.setCursor(Cursor.HAND);
                slot.setOnMouseClicked(e -> {
                    selectedClue = c.id();
                    refresh();
                });
            }
            left.add(slot, x, y);
        }

        Page right = rightPage();
        if (selectedClue == null) {
            right.add(text("단서를 고르면 자세한 내용이 보인다.", 16, DIM, false, 0), 680, ly(1));
            return;
        }
        Clue c = data.clue(selectedClue);
        ImageView big = fit(SceneLayout.popupFile(c.id()), 150, 150);
        if (big != null) {
            right.add(big, 880 - big.getFitWidth() / 2, 110);
        }
        Label name = right.add(text(c.name(), 22, RED, true, 0), 680, ly(6) - 4);
        name.setId("clue-detail-name");
        String spot = c.spot() == null ? "" : " · " + c.spot();
        right.add(text(c.place().displayName() + spot, 15, SUB, false, 0), 680, ly(7));
        right.add(text(c.notebookText(), 17, BODY, false, 440), 680, ly(9));
    }

    // ---------- 질문 로그 ----------

    private void log() {
        Page page = new Page(168, 96, 954, 552);
        List<Suspect> suspects = data.suspects();
        page.add(text("질문 기록    남은 질문 " + engine.state().questionsLeft(), 22, RED, true, 0), 186, ly(0) - 4);
        page.add(text("질문", 15, SUB, true, 0), 180, ly(1));
        for (int j = 0; j < suspects.size(); j++) {
            String first = suspects.get(j).name().substring(0, 1);
            Label l = centerText(first, 15, SUB, true, 28, 24);
            page.add(l, 894 + j * 60, ly(1) - 2);
        }
        Rectangle rule = new Rectangle(940, 2, Color.web(SUB));
        page.add(rule, 172, 170);

        int i = 0;
        int count = engine.state().askedQuestions().size();
        for (String qid : engine.state().askedQuestions()) {
            Question q = data.question(qid);
            double y = 180 + i * 56;
            if (i == count - 1) {
                select(page, "nb_row_selected_wide", 172, y + 2);
            }
            page.add(text((i + 1) + ". " + q.text(), 17, BODY, false, 690), 180, y + 14);
            for (int j = 0; j < suspects.size(); j++) {
                String sid = suspects.get(j).id();
                for (GameState.LogEntry e : engine.state().questionLog()) {
                    if (e.questionId().equals(qid) && e.itemId().equals("Q:" + qid + ":" + sid)) {
                        boolean yes = q.answers().get(sid);
                        Node icon = pic(yes ? "nb_icon_o" : "nb_icon_x", 28, 28);
                        icon.setId("item-Q_" + qid + "_" + sid);
                        icon.getProperties().put("answer", yes ? "O" : "X");
                        page.add(icon, 894 + j * 60, y + 11);
                    }
                }
            }
            i++;
        }
        if (count == 0) {
            page.add(text("아직 물어본 질문이 없다.", 16, DIM, false, 0), 180, 190);
        }
    }

    // ---------- 개인 심문 ----------

    private void personal() {
        List<String> done = engine.state().personalDone();
        if (selectedPersonal == null || !done.contains(selectedPersonal)) {
            selectedPersonal = done.isEmpty() ? null : done.get(done.size() - 1);
        }
        Page left = leftPage();
        left.add(text("개인 심문 기록", 22, RED, true, 0), 186, ly(0) - 4);
        List<Suspect> suspects = data.suspects();
        for (int i = 0; i < suspects.size(); i++) {
            Suspect s = suspects.get(i);
            int k = 1 + i * 3;
            boolean did = done.contains(s.id());
            if (s.id().equals(selectedPersonal)) {
                select(left, "nb_row_selected", 174, ly(k) - 6);
            }
            left.add(text(s.name(), 18, did ? BODY : DIM, true, 0), 186, ly(k));
            if (did) {
                left.add(text("질문 " + engine.personalRecord(s.id()).size() + "개", 16, TAB_OFF, false, 0), 186, ly(k + 1));
                left.add(clickArea("personal-" + s.id(), 444, 56, () -> {
                    selectedPersonal = s.id();
                    refresh();
                }), 174, ly(k) - 6);
            } else {
                left.add(text("아직 하지 않았다", 16, DIM, false, 0), 186, ly(k + 1));
            }
        }

        Page right = rightPage();
        if (selectedPersonal == null) {
            right.add(text("아직 개인 심문을 하지 않았다.", 16, DIM, false, 0), 670, ly(1));
            return;
        }
        right.add(text(data.suspect(selectedPersonal).name(), 22, RED, true, 0), 670, ly(0) - 4);
        List<PersonalTalk.Branch> record = engine.personalRecord(selectedPersonal);
        int k = 1;
        for (int i = 0; i < record.size(); i++) {
            PersonalTalk.Branch b = record.get(i);
            String q = "Q. " + b.question();
            String a = "A. " + b.answer();
            Label ql = right.add(text(q, 16, RED, true, 440), 670, ly(k));
            ql.setId("item-personal_" + selectedPersonal + "_" + i);
            k += lineCount(q, 16, true, 440);
            Label al = right.add(text(a, 16, BODY, false, 440), 670, ly(k));
            al.setId("item-personalA_" + selectedPersonal + "_" + i);
            k += lineCount(a, 16, false, 440) + 1;
        }
    }

    /** 면담에서 한 말: summary는 "신데렐라: 집에 있었다" 형태라 이름 부분을 뗀다. */
    private static String claim(DialogueLine l) {
        String s = l.summary();
        int colon = s.indexOf(": ");
        return colon >= 0 ? s.substring(colon + 2) : s;
    }
}
