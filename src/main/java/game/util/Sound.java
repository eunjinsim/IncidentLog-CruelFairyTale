package game.util;

import java.net.URL;
import java.util.HashMap;
import java.util.Map;
import javafx.scene.media.AudioClip;

/**
 * resources/sound/ 의 효과음을 재생한다. 파일이 없거나 오디오를 쓸 수 없으면 아무 일도 하지 않는다(소리 없이도 게임이 돈다).
 * 같은 이름의 파일을 넣으면 코드 수정 없이 소리가 난다. 이름: clue, ask (.wav 또는 .mp3).
 */
public final class Sound {
    private static final String[] EXTENSIONS = {".wav", ".mp3"};
    private static final Map<String, AudioClip> CACHE = new HashMap<>();
    private static boolean broken;

    private Sound() {}

    /** 이 이름의 효과음 파일이 있는가. */
    public static boolean exists(String name) {
        return find(name) != null;
    }

    public static void play(String name) {
        if (broken) {
            return;
        }
        try {
            AudioClip clip = CACHE.computeIfAbsent(name, n -> {
                URL url = find(n);
                return url == null ? null : new AudioClip(url.toExternalForm());
            });
            if (clip != null) {
                clip.play();
            }
        } catch (Throwable t) {
            broken = true; // 오디오 장치/모듈이 없으면 이후로는 조용히 건너뛴다.
        }
    }

    private static URL find(String name) {
        for (String ext : EXTENSIONS) {
            URL url = Sound.class.getResource("/sound/" + name + ext);
            if (url != null) {
                return url;
            }
        }
        return null;
    }
}
