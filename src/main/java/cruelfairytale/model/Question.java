package cruelfairytale.model;

import java.util.List;

public class Question {
    private String id;
    private String text;
    /** 이 질문을 던졌을 때 열리는 (용의자, 진실) 목록. 비어 있으면 모두 X 반응. */
    private List<Unlock> unlocks;

    public String getId() { return id; }
    public String getText() { return text; }
    public List<Unlock> getUnlocks() { return unlocks == null ? List.of() : unlocks; }

    public static class Unlock {
        private String suspectId;
        private String truthId;

        public String getSuspectId() { return suspectId; }
        public String getTruthId() { return truthId; }
    }
}
