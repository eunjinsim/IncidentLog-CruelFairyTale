package game.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 한 판의 진행 상태. 값만 들고 있고 규칙 판단은 GameEngine이 한다.
 * 화면(View)은 읽기만 하며, 값을 바꾸는 메서드는 같은 패키지(GameEngine)에서만 호출할 수 있다.
 * "해금된 문장"은 얻은 단서에서 계산되므로 따로 저장하지 않는다.
 */
public class GameState {

    /** 질문 로그 한 줄: 어떤 문장에 누가 O/X로 답했는가. */
    public record LogEntry(String questionId, String suspectId, boolean answer) {
        /** 수첩 항목 id (질문 로그 한 줄의 id) */
        public String itemId() {
            return "Q:" + questionId + ":" + suspectId;
        }
    }

    private int visitsLeft = Constants.MAX_VISITS;
    private int questionsLeft = Constants.MAX_QUESTIONS;
    private final Set<String> foundClues = new LinkedHashSet<>();
    private final Set<String> askedQuestions = new LinkedHashSet<>();
    private final List<LogEntry> questionLog = new ArrayList<>();
    private final List<String> alibis = new ArrayList<>();
    /** 개인 심문을 시작한 용의자 → 지금까지 물은 질문의 id들(물은 순서, id는 질문이 놓인 자리 "0", "1.0" …) */
    private final Map<String, List<String>> personalPaths = new LinkedHashMap<>();
    private final Set<String> revealedCovers = new LinkedHashSet<>();
    private final Map<String, Integer> coverStage = new HashMap<>();
    private int ratClicks;
    private String accusedId;

    public int visitsLeft() { return visitsLeft; }
    public int questionsLeft() { return questionsLeft; }
    public Set<String> foundClues() { return Collections.unmodifiableSet(foundClues); }
    public Set<String> askedQuestions() { return Collections.unmodifiableSet(askedQuestions); }
    public List<LogEntry> questionLog() { return Collections.unmodifiableList(questionLog); }
    /** 면담으로 기록된 알리바이 항목 id (면담 순서) */
    public List<String> alibis() { return Collections.unmodifiableList(alibis); }
    /** 개인 심문을 시작한 용의자 id (시작 순서) */
    public List<String> personalDone() { return List.copyOf(personalPaths.keySet()); }
    public int personalLeft() { return Constants.MAX_PERSONAL - personalPaths.size(); }
    /** 이 용의자와의 개인 심문에서 물은 질문 id들. 시작 전이면 null */
    public List<String> personalPath(String suspectId) {
        List<String> p = personalPaths.get(suspectId);
        return p == null ? null : Collections.unmodifiableList(p);
    }
    /** 걷어 낸 가림막 id (방문을 넘어서도 유지) */
    public Set<String> revealedCovers() { return Collections.unmodifiableSet(revealedCovers); }
    /** 단계 가림막의 현재 단계(0 = 첫 그림) */
    public int coverStage(String id) { return coverStage.getOrDefault(id, 0); }
    public int ratClicks() { return ratClicks; }
    /** 지목한 용의자 id. 아직 지목 전이면 null */
    public String accusedId() { return accusedId; }

    void useVisit() { visitsLeft--; }
    boolean addClue(String id) { return foundClues.add(id); }

    void recordAsked(String questionId, List<LogEntry> entries) {
        askedQuestions.add(questionId);
        questionLog.addAll(entries);
        questionsLeft--;
    }

    void addAlibi(String alibiId) { alibis.add(alibiId); }
    void startPersonal(String suspectId) { personalPaths.put(suspectId, new ArrayList<>()); }
    void choosePersonal(String suspectId, String questionId) { personalPaths.get(suspectId).add(questionId); }
    boolean revealCover(String id) { return revealedCovers.add(id); }
    int advanceCover(String id) { return coverStage.merge(id, 1, Integer::sum); }
    void addRatClick() { ratClicks++; }
    void setAccused(String suspectId) { accusedId = suspectId; }
}
