package game.util;

import javafx.scene.Node;
import javafx.scene.paint.Color;

/**
 * 인물별 표정 이미지(img/face/&lt;폴더&gt;/&lt;표정&gt;.png). 표정: nervous, defensive, sad, surprised.
 * 폴더 이름이 id와 다르거나(DRIZELLA → drigella) 파일명이 "suprised"로 적힌 경우도 찾아 준다.
 */
public final class Faces {
    private Faces() {}

    static String folder(String suspectId) {
        return switch (suspectId) {
            case "DRIZELLA" -> "drigella";
            default -> suspectId.toLowerCase();
        };
    }

    /** 실제로 있는 파일 경로(img/ 기준). 없으면 기본 경로를 돌려준다. */
    public static String file(String suspectId, String mood) {
        String base = "face/" + folder(suspectId) + "/";
        String main = base + mood + ".png";
        if (PixelImage.load(main) == null && "surprised".equals(mood) && PixelImage.load(base + "suprised.png") != null) {
            return base + "suprised.png";
        }
        return main;
    }

    /** size x size 정사각형으로 그린다. 파일이 없으면 라벨이 적힌 색 사각형. */
    public static Node node(String suspectId, String mood, String label, double size) {
        return PixelImage.node(file(suspectId, mood), label, size, size, Color.web("#4a3d63"));
    }
}
