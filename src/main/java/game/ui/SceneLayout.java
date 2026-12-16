package game.ui;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import game.model.Place;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;

/** 장면 폴더의 layout.json을 읽어 항목 목록으로 만든다. 폴더를 옮기면 아래 두 상수만 고치면 된다. */
public final class SceneLayout {
    public static final String SCENE_ROOT = "/img/img/scenes/";
    public static final String POPUP_ROOT = "/img/img/clues_popup/";

    /** kind: clue / decoy / cover / spot. x, y는 현장 영역 왼쪽 위 기준. */
    public record Item(String id, String file, double x, double y, double w, double h, String kind,
                       String name, String desc, String text, String cover, String note,
                       List<String> stages, List<String> lines) {
        /** 여러 번 눌러 단계별로 치우는 가림막인가. */
        public boolean staged() {
            return stages != null && stages.size() > 1;
        }

        public boolean is(String k) {
            return k.equals(kind);
        }
    }

    private SceneLayout() {}

    public static String folder(Place place) {
        return place.name().toLowerCase(Locale.ROOT);
    }

    /** 장면의 항목들(json에 적힌 순서). 파일이 없거나 깨졌으면 빈 목록. */
    public static List<Item> load(Place place) {
        String path = SCENE_ROOT + folder(place) + "/layout.json";
        try (InputStream in = SceneLayout.class.getResourceAsStream(path)) {
            if (in == null) {
                System.out.println("[장면] layout.json 없음: " + path);
                return List.of();
            }
            List<Item> items = new Gson().fromJson(new InputStreamReader(in, StandardCharsets.UTF_8),
                    new TypeToken<List<Item>>() {}.getType());
            return items == null ? List.of() : items;
        } catch (Exception e) {
            System.out.println("[장면] layout.json 읽기 실패: " + path + " (" + e.getMessage() + ")");
            return List.of();
        }
    }

    /** 단서 id의 큰 그림 파일 이름(장면 폴더의 단서 파일과 같다). 없으면 null. */
    public static String popupFile(String clueId) {
        for (Place p : Place.values()) {
            for (Item it : load(p)) {
                if (it.is("clue") && clueId.equals(it.id())) {
                    return it.file();
                }
            }
        }
        return null;
    }
}
