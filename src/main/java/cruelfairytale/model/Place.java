package cruelfairytale.model;

import java.util.List;

public class Place {
    private String id;
    private String name;
    /** images/ 아래 배경 파일명 (예: bg_ballroom.png) */
    private String background;
    private String description;
    private List<String> clueIds;

    public String getId() { return id; }
    public String getName() { return name; }
    public String getBackground() { return background; }
    public String getDescription() { return description; }
    public List<String> getClueIds() { return clueIds; }
}
