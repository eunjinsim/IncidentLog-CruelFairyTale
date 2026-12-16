package cruelfairytale.model;

import java.util.List;

/** 하나의 사건(예: 신데렐라편) 전체 데이터. */
public class Case {
    private String id;
    private String title;
    private String intro;
    private String culpritId;
    /** 결말 화면에 보여줄 진상 설명 */
    private String solution;
    private List<Place> places;
    private List<Suspect> suspects;
    private List<Clue> clues;
    private List<Question> questions;

    public String getId() { return id; }
    public String getTitle() { return title; }
    public String getIntro() { return intro; }
    public String getCulpritId() { return culpritId; }
    public String getSolution() { return solution; }
    public List<Place> getPlaces() { return places; }
    public List<Suspect> getSuspects() { return suspects; }
    public List<Clue> getClues() { return clues; }
    public List<Question> getQuestions() { return questions; }

    public Place findPlace(String id) {
        return find(places, p -> p.getId().equals(id), "장소", id);
    }

    public Suspect findSuspect(String id) {
        return find(suspects, s -> s.getId().equals(id), "용의자", id);
    }

    public Clue findClue(String id) {
        return find(clues, c -> c.getId().equals(id), "단서", id);
    }

    public Question findQuestion(String id) {
        return find(questions, q -> q.getId().equals(id), "질문", id);
    }

    private static <T> T find(List<T> list, java.util.function.Predicate<T> match, String kind, String id) {
        return list.stream().filter(match).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("알 수 없는 " + kind + ": " + id));
    }
}
