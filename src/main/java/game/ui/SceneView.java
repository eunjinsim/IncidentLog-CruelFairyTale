package game.ui;

import game.core.GameEngine;
import game.model.Clue;
import game.model.Place;
import game.ui.SceneLayout.Item;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javafx.animation.FadeTransition;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.image.PixelReader;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

/**
 * 현장 영역 하나(1280x568). 배경 → 단서·미끼 → 가림막 순서로 그리고 클릭을 처리한다.
 * 클릭 판정은 그림의 투명한 픽셀을 빼고 사방 MARGIN px 넉넉하게 잡는다. 장면 3개가 같은 클래스를 쓴다.
 */
final class SceneView extends Pane {
    static final double W = 1280;
    static final double H = 568;
    static final int MARGIN = 8;

    /** FieldView가 해 줄 일. */
    interface Host {
        /** 형사 독백 */
        void say(String line);

        /** 새 단서를 얻었다. popupFile은 큰 그림 파일 이름. */
        void gotClue(Clue clue, String popupFile);

        /** 쥐를 눌렀다. */
        void rat(String popupFile);
    }

    private final GameEngine engine;
    private final Host host;
    private final List<Entry> entries = new ArrayList<>();
    private final Map<String, Entry> covers = new HashMap<>();

    private static final class Entry {
        final Item item;
        Node node; // spot은 없음
        boolean[][] opaque; // 그림이 없으면 null(사각형 전체)
        boolean gone; // 걷힌 가림막
        List<Image> stageImages; // 단계 가림막의 그림들

        Entry(Item item) {
            this.item = item;
        }
    }

    SceneView(GameEngine engine, Place place, Host host) {
        this.engine = engine;
        this.host = host;
        setPrefSize(W, H);
        setMinSize(W, H);
        setMaxSize(W, H);
        setClip(new Rectangle(W, H));

        String folder = SceneLayout.SCENE_ROOT + SceneLayout.folder(place) + "/";
        Image bg = image(folder + "bg.png");
        if (bg != null) {
            ImageView v = new ImageView(bg);
            v.setSmooth(true); // 배경만 원본 그림이라 늘어날 때 보간한다
            getChildren().add(v);
        } else {
            getChildren().add(new Rectangle(W, H, Color.web("#3d2c5e")));
        }

        List<Item> items = SceneLayout.load(place);
        for (Item it : items) {
            if (it.is("clue") || it.is("decoy")) {
                add(it, folder);
            }
        }
        for (Item it : items) {
            boolean revealed = engine.state().revealedCovers().contains(it.id());
            if (it.is("cover") && (!revealed || it.staged())) {
                Entry en = add(it, folder);
                en.gone = revealed; // 단계 가림막은 걷혀도 마지막 그림을 그대로 둔다
                covers.put(it.id(), en);
            } else if (it.is("spot")) {
                entries.add(new Entry(it));
            }
        }

        setOnMouseClicked(e -> {
            Entry hit = hit(e.getX(), e.getY());
            if (hit != null) {
                activate(hit);
            }
        });
        setOnMouseMoved(e -> setCursor(hit(e.getX(), e.getY()) != null ? Cursor.HAND : Cursor.DEFAULT));
    }

    private Entry add(Item it, String folder) {
        Entry en = new Entry(it);
        Image img = image(folder + it.file());
        if (it.is("cover") && it.staged()) {
            en.stageImages = new ArrayList<>();
            for (String f : it.stages()) {
                en.stageImages.add(image(folder + f));
            }
            int stage = Math.min(engine.state().coverStage(it.id()), it.stages().size() - 1);
            if (engine.state().revealedCovers().contains(it.id())) {
                stage = it.stages().size() - 1;
            }
            img = en.stageImages.get(stage);
        }
        if (img != null) {
            ImageView v = new ImageView(img);
            v.setSmooth(false);
            en.node = v;
            en.opaque = en.stageImages != null ? null : mask(img); // 단계 가림막은 사각형 전체로 판정
        } else {
            Color c = it.is("clue") ? Color.web("#2d9cdb", 0.6) : it.is("cover") ? Color.web("#5e3d2c", 0.9)
                    : Color.web("#7a7a8a", 0.6);
            en.node = new Rectangle(it.w(), it.h(), c);
        }
        en.node.setLayoutX(it.x());
        en.node.setLayoutY(it.y());
        en.node.setMouseTransparent(true); // 실제 클릭은 이 장면이 받아 판정한다
        if (it.is("clue")) {
            en.node.setId("clue-" + it.id());
        } else if (it.is("cover")) {
            en.node.setId("cover-" + it.id());
        }
        // 테스트나 코드에서 노드에 직접 이벤트를 보내도 같은 동작을 하게 한다.
        en.node.setOnMouseClicked(e -> activate(en));
        getChildren().add(en.node);
        entries.add(en);
        return en;
    }

    // ---------- 판정 ----------

    /** (x, y)에서 눌리는 항목. 가림막 → 위에 그려진 단서·미끼 → 조사 지점 순. 없으면 null. */
    Entry hit(double x, double y) {
        for (Entry en : covers.values()) {
            if (!en.gone && touches(en, x, y)) {
                return en;
            }
        }
        for (int i = entries.size() - 1; i >= 0; i--) {
            Entry en = entries.get(i);
            if ((en.item.is("clue") || en.item.is("decoy")) && !isCovered(en) && touches(en, x, y)) {
                return en;
            }
        }
        for (Entry en : entries) {
            if (en.item.is("spot") && inRect(en.item, x, y, 0)) {
                return en;
            }
        }
        return null;
    }

    /** 화면 좌표 대신 장면 좌표(0,0이 현장 영역 왼쪽 위)로 어떤 항목이 눌리는지 id를 돌려준다(테스트용). */
    String hitId(double x, double y) {
        Entry en = hit(x, y);
        return en == null ? null : en.item.id();
    }

    private boolean isCovered(Entry en) {
        Item it = en.item;
        if (it.cover() == null) {
            return false;
        }
        Entry c = covers.get(it.cover());
        return c != null && !c.gone;
    }

    private static boolean touches(Entry en, double x, double y) {
        if (en.opaque == null) {
            return inRect(en.item, x, y, MARGIN);
        }
        int lx = (int) Math.floor(x - en.item.x());
        int ly = (int) Math.floor(y - en.item.y());
        for (int j = ly - MARGIN; j <= ly + MARGIN; j++) {
            if (j < 0 || j >= en.opaque.length) {
                continue;
            }
            for (int i = lx - MARGIN; i <= lx + MARGIN; i++) {
                if (i >= 0 && i < en.opaque[j].length && en.opaque[j][i]) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean inRect(Item it, double x, double y, double m) {
        return x >= it.x() - m && x <= it.x() + it.w() + m && y >= it.y() - m && y <= it.y() + it.h() + m;
    }

    // ---------- 동작 ----------

    private void activate(Entry en) {
        Item it = en.item;
        switch (it.kind()) {
            case "cover" -> revealCover(en);
            case "decoy", "spot" -> host.say(it.text());
            case "clue" -> {
                if (isCovered(en)) {
                    return;
                }
                clueClicked(it);
            }
            default -> { }
        }
    }

    private void clueClicked(Item it) {
        if (it.id().equals(GameEngine.RAT_CLUE_ID)) {
            host.rat(it.file());
            return;
        }
        Clue clue = clueOf(it.id());
        if (clue != null && engine.collectClue(it.id())) {
            host.gotClue(clue, it.file());
        } else {
            host.say("이미 조사했다.");
        }
    }

    private Clue clueOf(String id) {
        for (Clue c : engine.data().clues()) {
            if (c.id().equals(id)) {
                return c;
            }
        }
        return null;
    }

    private void revealCover(Entry en) {
        if (en.item.staged()) {
            stepCover(en);
            return;
        }
        engine.revealCover(en.item.id());
        en.gone = true;
        host.say("무언가 숨겨져 있다.");
        FadeTransition fade = new FadeTransition(Duration.seconds(0.4), en.node);
        fade.setToValue(0);
        fade.setOnFinished(e -> en.node.setVisible(false));
        fade.play();
    }

    /** 꽃잎 더미처럼 눌릴 때마다 그림이 바뀌는 가림막. 마지막 그림이 되면 걷힌 것으로 친다. */
    private void stepCover(Entry en) {
        Item it = en.item;
        int stage = engine.advanceCover(it.id());
        int last = it.stages().size() - 1;
        stage = Math.min(stage, last);
        Image next = en.stageImages.get(stage);
        if (next != null && en.node instanceof ImageView) {
            ((ImageView) en.node).setImage(next);
        }
        if (it.lines() != null && stage - 1 < it.lines().size()) {
            host.say(it.lines().get(stage - 1));
        }
        if (stage >= last) {
            engine.revealCover(it.id());
            en.gone = true;
        }
        FadeTransition blink = new FadeTransition(Duration.seconds(0.25), en.node);
        blink.setFromValue(0.4);
        blink.setToValue(1);
        blink.play();
    }

    // ---------- 이미지 ----------

    private static Image image(String path) {
        URL url = SceneView.class.getResource(path);
        if (url == null) {
            System.out.println("[장면] 이미지 없음: " + path);
            return null;
        }
        return new Image(url.toExternalForm());
    }

    private static boolean[][] mask(Image img) {
        int w = (int) img.getWidth();
        int h = (int) img.getHeight();
        boolean[][] m = new boolean[h][w];
        PixelReader r = img.getPixelReader();
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                m[y][x] = ((r.getArgb(x, y) >>> 24) & 0xFF) > 0;
            }
        }
        return m;
    }
}
