package game.ui;

import javafx.scene.control.Button;
import javafx.scene.image.Image;

/**
 * 상태별 이미지로 그리는 버튼. base가 "ui_btn_s"이면
 * 기본 ui_btn_s / 올림 ui_btn_s_hover / 누름 ui_btn_s_pressed / 쓸 수 없음 ui_btn_s_disabled / 선택됨 ui_btn_s_active.
 * 없는 상태 이미지는 기본 이미지로 대신하고(쓸 수 없음은 반투명), 기본 이미지까지 없으면 예전 색 버튼 모양으로 그린다.
 * 기능은 일반 Button과 같다(setOnAction, setDisable, getText, fire).
 */
public final class ImageButton extends Button {
    private final String base;
    private final Image normal;
    private boolean active;
    private String forced;
    private String textColor;
    private boolean row;

    public ImageButton(String text, String base) {
        super(text);
        this.base = base;
        this.normal = UiAssets.image(base);
        if (normal != null) {
            setPrefSize(normal.getWidth(), normal.getHeight());
            setMinSize(normal.getWidth(), normal.getHeight());
            setMaxSize(normal.getWidth(), normal.getHeight());
        }
        hoverProperty().addListener(o -> refreshSkin());
        pressedProperty().addListener(o -> refreshSkin());
        disabledProperty().addListener(o -> refreshSkin());
        refreshSkin();
    }

    public ImageButton(String text, String base, Runnable action) {
        this(text, base);
        setOnAction(e -> action.run());
    }

    /** 선택된 상태(금색)로 표시한다. 현재 장소 버튼 등에 쓴다. */
    public void setActive(boolean active) {
        this.active = active;
        refreshSkin();
    }

    public boolean isActive() {
        return active;
    }

    /**
     * 목록 줄처럼 쓸 때: 글자는 왼쪽 정렬·보통 굵기. suffix가 있으면 그 상태 이미지로 고정한다
     * (예: "_selected", "_done", "_locked", "_new"). null이면 일반 상태(올림/누름/쓸 수 없음)를 따른다.
     */
    public void setRowLook(String suffix, String textColor) {
        this.row = true;
        this.forced = suffix;
        this.textColor = textColor;
        refreshSkin();
    }

    /** 지금 상태에 쓸 이미지 이름. 이미지가 없으면 null. (테스트에서 확인용) */
    String currentSkin() {
        if (normal == null) {
            return null;
        }
        if (forced != null && UiAssets.has(base + forced)) {
            return base + forced;
        }
        String[] order = isDisabled() ? new String[] {"_disabled"}
                : active ? new String[] {"_active"}
                : isPressed() ? new String[] {"_pressed"}
                : isHover() ? new String[] {"_hover"}
                : new String[0];
        for (String suffix : order) {
            if (UiAssets.has(base + suffix)) {
                return base + suffix;
            }
        }
        return base;
    }

    private void refreshSkin() {
        String skin = currentSkin();
        if (skin == null) {
            setStyle(Ui.buttonStyle(active) + (row ? " -fx-alignment: center-left;" : ""));
            return;
        }
        String color = textColor != null ? textColor : active ? UiAssets.ON_GOLD : UiAssets.BODY;
        boolean missingDisabled = isDisabled() && forced == null && !UiAssets.has(base + "_disabled");
        setStyle("-fx-background-color: transparent; -fx-background-insets: 0; -fx-background-radius: 0;"
                + " -fx-padding: 0; -fx-cursor: hand; -fx-faint-focus-color: transparent; -fx-focus-color: transparent;"
                + " -fx-background-image: url('" + UiAssets.url(skin) + "');"
                + " -fx-background-repeat: no-repeat; -fx-background-position: center center;"
                + " -fx-font-size: 16px; -fx-font-weight: normal; -fx-text-fill: " + color + ";"
                + (row ? " -fx-alignment: center-left; -fx-padding: 0 0 0 14;" : "")
                + (missingDisabled ? " -fx-opacity: 0.5;" : ""));
    }
}
