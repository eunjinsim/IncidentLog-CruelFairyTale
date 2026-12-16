package cruelfairytale.model;

public class Clue {
    private String id;
    private String name;
    /** images/ 아래 파일명 (예: clue_glass_shoe.png) */
    private String image;
    private String placeId;
    private String description;
    /** 이 단서를 제시했을 때 5번째 진실이 열리는 용의자/진실 */
    private String targetSuspectId;
    private String targetTruthId;

    public String getId() { return id; }
    public String getName() { return name; }
    public String getImage() { return image; }
    public String getPlaceId() { return placeId; }
    public String getDescription() { return description; }
    public String getTargetSuspectId() { return targetSuspectId; }
    public String getTargetTruthId() { return targetTruthId; }
}
