package cruelfairytale.model;

import java.util.LinkedHashSet;
import java.util.Set;

/** 플레이 중 변하는 상태: 남은 질문 횟수, 획득 단서, 현재 위치. */
public class GameState {
    public static final int INITIAL_QUESTIONS = 12;

    private int remainingQuestions = INITIAL_QUESTIONS;
    private final Set<String> foundClueIds = new LinkedHashSet<>();
    private final Set<String> askedQuestionIds = new LinkedHashSet<>();
    private String currentPlaceId;

    public GameState(String startPlaceId) {
        this.currentPlaceId = startPlaceId;
    }

    public int getRemainingQuestions() { return remainingQuestions; }
    public String getCurrentPlaceId() { return currentPlaceId; }
    public void setCurrentPlaceId(String placeId) { this.currentPlaceId = placeId; }

    public Set<String> getFoundClueIds() { return foundClueIds; }
    public boolean hasClue(String clueId) { return foundClueIds.contains(clueId); }
    public boolean addClue(String clueId) { return foundClueIds.add(clueId); }

    public boolean hasAsked(String questionId) { return askedQuestionIds.contains(questionId); }

    /** 질문 1회를 소모한다. */
    public void consumeQuestion(String questionId) {
        askedQuestionIds.add(questionId);
        remainingQuestions--;
    }
}
