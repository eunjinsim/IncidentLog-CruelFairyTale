package cruelfairytale.model;

import java.util.List;

public class Suspect {
    private String id;
    private String name;
    /** images/ 아래 파일명 (예: suspect_cinderella.png) */
    private String image;
    private String description;
    private List<Truth> truths;

    public String getId() { return id; }
    public String getName() { return name; }
    public String getImage() { return image; }
    public String getDescription() { return description; }
    public List<Truth> getTruths() { return truths; }

    public Truth findTruth(String truthId) {
        return truths.stream()
                .filter(t -> t.getId().equals(truthId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("알 수 없는 진실: " + truthId));
    }
}
