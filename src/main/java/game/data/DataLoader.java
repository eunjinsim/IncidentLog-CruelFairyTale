package game.data;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import game.model.Clue;
import game.model.Dialogue;
import game.model.Ending;
import game.model.Question;
import game.model.Suspect;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.List;

/** resources/data/*.json 을 읽어 GameData로 만든다. 참조가 깨져 있으면 어디가 문제인지 알려 주며 실패한다. */
public final class DataLoader {
    private static final Gson GSON = new Gson();

    private DataLoader() {}

    public static GameData load() {
        return load("/data/");
    }

    /** @param dir 클래스패스 아래 폴더(끝에 / 포함). 테스트에서 다른 데이터를 쓸 때 바꾼다. */
    public static GameData load(String dir) {
        GameData data = new GameData(
                read(dir + "clues.json", new TypeToken<List<Clue>>() {}.getType()),
                read(dir + "questions.json", new TypeToken<List<Question>>() {}.getType()),
                read(dir + "suspects.json", new TypeToken<List<Suspect>>() {}.getType()),
                read(dir + "endings.json", new TypeToken<List<Ending>>() {}.getType()),
                read(dir + "dialogue.json", Dialogue.class));

        List<String> problems = data.validate();
        if (!problems.isEmpty()) {
            throw new IllegalStateException("게임 데이터 오류:\n - " + String.join("\n - ", problems));
        }
        return data;
    }

    private static <T> T read(String path, Type type) {
        try (InputStream in = DataLoader.class.getResourceAsStream(path)) {
            if (in == null) {
                throw new IllegalArgumentException("데이터 파일을 찾을 수 없습니다: " + path);
            }
            try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                return GSON.fromJson(reader, type);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
