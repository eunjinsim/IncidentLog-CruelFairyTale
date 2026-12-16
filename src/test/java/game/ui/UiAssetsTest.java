package game.ui;

import static game.ui.FxTestSupport.*;
import static org.junit.jupiter.api.Assertions.*;

import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import org.junit.jupiter.api.Test;

class UiAssetsTest {
    @Test
    void 있는_이미지는_읽고_없는_이미지는_null() {
        fx(() -> {
            assertNotNull(UiAssets.image("ui_btn_s"));
            assertEquals(120, UiAssets.image("ui_btn_s").getWidth());
            assertSame(UiAssets.image("ui_btn_s"), UiAssets.image("ui_btn_s"), "한 번만 읽는다");
            assertNull(UiAssets.image("없는_이미지"));
            assertNull(UiAssets.url("없는_이미지"));
        });
    }

    @Test
    void 이미지_버튼은_상태에_맞는_이미지를_고르고_크기는_원본_그대로() {
        fx(() -> {
            ImageButton b = new ImageButton("묻는다", "ui_btn_l");
            assertEquals(300, b.getPrefWidth());
            assertEquals(44, b.getPrefHeight());
            assertEquals("ui_btn_l", b.currentSkin());
            b.setDisable(true);
            assertEquals("ui_btn_l_disabled", b.currentSkin());
            b.setDisable(false);
            b.setActive(true);
            assertEquals("묻는다", b.getText());

            ImageButton nav = new ImageButton("메인 홀", "ui_btn_nav");
            nav.setActive(true);
            assertEquals("ui_btn_nav_active", nav.currentSkin());
        });
    }

    @Test
    void 상태_이미지가_없으면_기본_이미지로_대신하고_눌러도_동작한다() {
        fx(() -> {
            int[] n = {0};
            ImageButton danger = new ImageButton("범인 지목", "ui_btn_danger", () -> n[0]++);
            danger.setDisable(true);
            assertEquals("ui_btn_danger", danger.currentSkin(), "disabled 이미지가 없으면 기본");
            danger.setDisable(false);
            danger.fire();
            assertEquals(1, n[0]);
        });
    }

    @Test
    void 이미지가_아예_없으면_예전_색_버튼으로_그린다() {
        fx(() -> {
            ImageButton b = new ImageButton("확인", "ui_없는버튼");
            assertNull(b.currentSkin());
            assertTrue(b.getStyle().contains("-fx-background-color"));
            assertTrue(b.getPrefWidth() < 0 || b.getPrefWidth() == javafx.scene.layout.Region.USE_COMPUTED_SIZE);
        });
    }

    @Test
    void 바깥틀은_창에_맞춰_같은_비율로_늘린다() {
        fx(() -> {
            ScaledRoot frame = new ScaledRoot();
            StackPane screen = new StackPane();
            frame.setScreen(screen);
            frame.resize(2560, 1440);
            frame.layout();
            assertEquals(2.0, frame.factor(), 0.001);
            assertEquals(1280, screen.getWidth(), 0.001);

            frame.resize(1920, 720);   // 가로가 남는 창: 세로 기준 1.0배, 가운데 정렬
            frame.layout();
            assertEquals(1.0, frame.factor(), 0.001);
            assertEquals(320, screen.getLayoutX(), 0.001);
            new Pane();
        });
    }
}
