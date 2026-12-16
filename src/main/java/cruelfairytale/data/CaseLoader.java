package cruelfairytale.data;

import com.google.gson.Gson;
import cruelfairytale.model.Case;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

/** resources 아래 JSON 시나리오를 Case로 읽어 온다. */
public final class CaseLoader {
    private CaseLoader() {}

    /** @param resourcePath 예: "/data/cinderella.json" */
    public static Case load(String resourcePath) {
        try (InputStream in = CaseLoader.class.getResourceAsStream(resourcePath)) {
            if (in == null) {
                throw new IllegalArgumentException("시나리오 파일을 찾을 수 없습니다: " + resourcePath);
            }
            try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                return new Gson().fromJson(reader, Case.class);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
