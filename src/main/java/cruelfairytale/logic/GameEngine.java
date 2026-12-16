package cruelfairytale.logic;

import cruelfairytale.model.Case;
import cruelfairytale.model.Clue;
import cruelfairytale.model.GameState;
import cruelfairytale.model.Question;
import cruelfairytale.model.Suspect;
import cruelfairytale.model.Truth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** 게임 규칙: 질문 O/X 판정, 단서 획득·제시, 타임라인, 범인 지목. UI와 무관하다. */
public class GameEngine {
    private final Case gameCase;
    private final GameState state;

    public GameEngine(Case gameCase) {
        this.gameCase = gameCase;
        this.state = new GameState(gameCase.getPlaces().get(0).getId());
    }

    public Case getCase() { return gameCase; }
    public GameState getState() { return state; }

    /**
     * 질문을 던진다. 4명(전원)의 O/X 반응을 용의자 순서대로 돌려준다.
     * O = 이 질문으로 그 용의자의 진실이 열렸다. 횟수가 1 차감된다.
     */
    public Map<String, Boolean> ask(String questionId) {
        if (state.getRemainingQuestions() <= 0) {
            throw new IllegalStateException("질문 횟수를 모두 사용했습니다.");
        }
        if (state.hasAsked(questionId)) {
            throw new IllegalStateException("이미 한 질문입니다.");
        }
        Question question = gameCase.findQuestion(questionId);

        Map<String, Boolean> reactions = new LinkedHashMap<>();
        for (Suspect s : gameCase.getSuspects()) {
            reactions.put(s.getId(), false);
        }
        for (Question.Unlock u : question.getUnlocks()) {
            gameCase.findSuspect(u.getSuspectId()).findTruth(u.getTruthId()).unlock();
            reactions.put(u.getSuspectId(), true);
        }
        state.consumeQuestion(questionId);
        return reactions;
    }

    public void moveTo(String placeId) {
        gameCase.findPlace(placeId); // 존재 확인
        state.setCurrentPlaceId(placeId);
    }

    /** 현재 장소의 단서를 줍는다. 새로 얻었으면 true, 이미 갖고 있으면 false. */
    public boolean collectClue(String clueId) {
        Clue clue = gameCase.findClue(clueId);
        if (!clue.getPlaceId().equals(state.getCurrentPlaceId())) {
            throw new IllegalStateException("현재 장소에 없는 단서입니다.");
        }
        return state.addClue(clueId);
    }

    /** 단서를 용의자에게 제시한다. 맞는 용의자면 열린 진실을, 아니면 빈 값을 돌려준다. 횟수는 차감하지 않는다. */
    public Optional<Truth> presentClue(String clueId, String suspectId) {
        if (!state.hasClue(clueId)) {
            throw new IllegalStateException("획득하지 않은 단서입니다.");
        }
        Clue clue = gameCase.findClue(clueId);
        if (!clue.getTargetSuspectId().equals(suspectId)) {
            return Optional.empty();
        }
        Truth truth = gameCase.findSuspect(suspectId).findTruth(clue.getTargetTruthId());
        truth.unlock();
        return Optional.of(truth);
    }

    /** 열린 진실 중 시각이 있는 것을 시간순(자정 이후는 맨 뒤)으로 정리한다. */
    public List<TimelineEntry> timeline() {
        List<TimelineEntry> entries = new ArrayList<>();
        for (Suspect s : gameCase.getSuspects()) {
            for (Truth t : s.getTruths()) {
                if (t.isUnlocked() && t.getTime() != null) {
                    entries.add(new TimelineEntry(t.getTime(), s.getName(), t.getText()));
                }
            }
        }
        entries.sort(Comparator.comparingInt(e -> minutesOf(e.time())));
        return entries;
    }

    /** 범인 지목. 맞으면 true. */
    public boolean accuse(String suspectId) {
        gameCase.findSuspect(suspectId);
        return gameCase.getCulpritId().equals(suspectId);
    }

    /** "HH:mm" → 분. 06시 이전은 자정 넘김으로 보고 하루를 더한다. */
    private static int minutesOf(String time) {
        String[] p = time.split(":");
        int h = Integer.parseInt(p[0]);
        int m = Integer.parseInt(p[1]);
        if (h < 6) {
            h += 24;
        }
        return h * 60 + m;
    }
}
