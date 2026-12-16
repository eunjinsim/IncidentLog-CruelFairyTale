package game.util;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/** 이미지·소리·글꼴 파일이 없어도 동작하고, 같은 이름의 파일을 넣으면 쓰인다는 것을 확인한다. */
class PixelImageTest {

    @Test
    void 없는_이미지는_null이고_소리와_글꼴도_조용히_없는_것으로_처리된다() {
        assertNull(PixelImage.load("없는_파일.png"));
        assertNull(PixelImage.load(null));
        assertFalse(Sound.exists("없는_소리"));
        Sound.play("없는_소리"); // 예외 없이 지나가야 한다
    }

    @Test
    void 같은_이름의_파일을_넣으면_읽힌다() throws Exception {
        Path classes = Path.of(PixelImageTest.class.getResource("/").toURI());
        Path dir = Files.createDirectories(classes.resolve("img"));
        Path png = dir.resolve("__pixel_test.png");
        try {
            ImageIO.write(new BufferedImage(2, 2, BufferedImage.TYPE_INT_ARGB), "png", png.toFile());
            assertNotNull(PixelImage.load("__pixel_test.png"));
        } finally {
            Files.deleteIfExists(png);
        }
    }
}
