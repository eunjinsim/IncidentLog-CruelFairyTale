package game.core;

import game.data.GameData;
import game.model.DialogueLine;
import game.model.Ending;
import game.model.PersonalTalk;
import game.model.Question;
import game.model.Suspect;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 게임 규칙의 유일한 판단 주체. 화면은 여기를 호출하고 GameState를 읽어 그리기만 한다.
 * 규칙을 어기는 호출(이미 한 질문, 없는 항목 등)은 IllegalStateException으로 막는다.
 * 타이머는 화면(현장) 쪽 일이라 여기에 없다.
 */
public class GameEngine {
    /** 쥐 대사를 끝까지 보면 얻는 단서 */
    public static final String RAT_CLUE_ID = "K5";

    private final GameData data;
    private final GameState state = new GameState();

    public GameEngine(GameData data) {
        this.data = data;
    }

    public GameData data() { return data; }
    public GameState state() { return state; }

    // ---------- 현장 방문 ----------

    /** 현장 조사를 시작한다(첫 조사 포함 1회 소모). 몇 번째 방문인지 돌려준다. */
    public int startVisit() {
        if (state.visitsLeft() <= 0) {
            throw new IllegalStateException("현장 방문 횟수를 모두 사용했습니다.");
        }
        state.useVisit();
        return Constants.MAX_VISITS - state.visitsLeft();
    }

    public boolean canRevisit() {
        return state.visitsLeft() > 0;
    }

    // ---------- 단서 / 쥐 ----------

    /** 단서를 얻는다. 새로 얻었으면 true, 이미 있으면 false. 연결된 질문 문장은 자동으로 열린다. */
    public boolean collectClue(String clueId) {
        data.clue(clueId); // 존재 확인
        return state.addClue(clueId);
    }

    /** 가림막을 걷는다. 처음이면 true. */
    public boolean revealCover(String coverId) {
        return state.revealCover(coverId);
    }

    /** 단계 가림막을 한 단계 올린다. 새 단계를 돌려준다. */
    public int advanceCover(String coverId) {
        return state.advanceCover(coverId);
    }

    public record RatResult(String line, boolean gotClue) {}

    /** 쥐를 클릭한다. 대사를 순서대로 보여 주고, 마지막 대사를 처음 보면 K5를 준다. 끝난 뒤에는 마지막 대사를 반복한다. */
    public RatResult clickRat() {
        List<String> rat = data.dialogue().rat();
        int idx = Math.min(state.ratClicks(), rat.size() - 1);
        state.addRatClick();
        boolean gotClue = idx == rat.size() - 1 && collectClue(RAT_CLUE_ID);
        return new RatResult(rat.get(idx), gotClue);
    }

    // ---------- 개별 면담 ----------

    /** 아직 면담하지 않은 용의자가 남았는가. */
    public boolean hasInterviewsLeft() {
        return state.alibis().size() < data.dialogue().interview().size();
    }

    /** 다음 용의자와 면담한다(질문 횟수 소모 없음). 알리바이 주장이 수첩에 기록된다. 4명을 다 했으면 빈 값. */
    public Optional<DialogueLine> nextInterview() {
        List<DialogueLine> lines = data.dialogue().interview();
        int idx = state.alibis().size();
        if (idx >= lines.size()) {
            return Optional.empty();
        }
        DialogueLine line = lines.get(idx);
        state.addAlibi(line.alibiId());
        return Optional.of(line);
    }

    // ---------- 개인 심문 ----------

    /** 이 용의자와 개인 심문을 할 수 있는가: 대화가 있고, 아직 안 했고, 횟수가 남아 있다. */
    public boolean canTalkPersonally(String suspectId) {
        return state.personalLeft() > 0 && !state.personalDone().contains(suspectId)
                && data.dialogue().personalTalks().stream().anyMatch(t -> t.suspectId().equals(suspectId));
    }

    /** 개인 심문을 시작한다(별도 횟수 1 소모, 질문 횟수는 쓰지 않는다). 처음 물을 수 있는 질문들을 돌려준다. */
    public List<PersonalTalk.Branch> startPersonal(String suspectId) {
        if (!canTalkPersonally(suspectId)) {
            throw new IllegalStateException("개인 심문을 할 수 없습니다: " + suspectId);
        }
        state.startPersonal(suspectId);
        return personalOptions(suspectId);
    }

    /**
     * 질문 목록의 한 줄. asked: 이미 물었다. optionIndex: askPersonal에 넘길 번호(이미 물었거나 횟수를 다 썼으면 -1).
     * newlyAdded: 가장 최근에 물은 질문의 답변 때문에 목록에 새로 생겼다.
     */
    public record PersonalEntry(PersonalTalk.Branch branch, boolean asked, int optionIndex, boolean newlyAdded) {}

    /**
     * 이 용의자에 대해 지금까지 목록에 오른 질문 전부. 처음 질문들이 먼저 있고,
     * 질문을 하나 물어 답을 들을 때마다 그 답에서 이어지는 새 질문이 목록 끝에 늘어난다.
     */
    public List<PersonalEntry> personalEntries(String suspectId) {
        List<String> askedIds = state.personalPath(suspectId);
        if (askedIds == null) {
            return List.of();
        }
        List<PersonalTalk.Branch> top = personalTalk(suspectId).questions();
        List<Map.Entry<String, PersonalTalk.Branch>> known = new ArrayList<>();
        for (int i = 0; i < top.size(); i++) {
            known.add(Map.entry(String.valueOf(i), top.get(i)));
        }
        String latest = askedIds.isEmpty() ? null : askedIds.get(askedIds.size() - 1);
        java.util.Set<String> fresh = new java.util.HashSet<>();
        for (String id : askedIds) {
            List<PersonalTalk.Branch> next = resolve(suspectId, id).followUps();
            for (int j = 0; j < next.size(); j++) {
                String childId = id + "." + j;
                known.add(Map.entry(childId, next.get(j)));
                if (id.equals(latest)) {
                    fresh.add(childId);
                }
            }
        }
        boolean canAsk = askedIds.size() < Constants.PERSONAL_QUESTIONS;
        List<PersonalEntry> entries = new ArrayList<>();
        int option = 0;
        for (Map.Entry<String, PersonalTalk.Branch> k : known) {
            boolean asked = askedIds.contains(k.getKey());
            int index = !asked && canAsk ? option++ : -1;
            entries.add(new PersonalEntry(k.getValue(), asked, index, fresh.contains(k.getKey())));
        }
        return entries;
    }

    /** 지금 물을 수 있는 질문들. 시작 전이거나 PERSONAL_QUESTIONS번을 다 물었으면 빈 목록. */
    public List<PersonalTalk.Branch> personalOptions(String suspectId) {
        return personalEntries(suspectId).stream().filter(e -> e.optionIndex() >= 0)
                .map(PersonalEntry::branch).toList();
    }

    /** 목록의 질문 하나를 물어 답을 듣는다. 질문과 답변을 돌려주고, 새 질문은 personalEntries에 늘어난다. */
    public PersonalTalk.Branch askPersonal(String suspectId, int optionIndex) {
        List<String> askedIds = state.personalPath(suspectId);
        List<PersonalEntry> entries = personalEntries(suspectId);
        PersonalEntry picked = entries.stream().filter(e -> e.optionIndex() == optionIndex && optionIndex >= 0)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("고를 수 없는 개인 심문 질문입니다: " + suspectId + " #" + optionIndex));
        // 목록에서 몇 번째 줄인지 알아내 id로 바꾼다(id는 질문이 놓인 자리: "0", "1.0" …).
        state.choosePersonal(suspectId, idOf(suspectId, entries.indexOf(picked), askedIds));
        return picked.branch();
    }

    /** 이 용의자에게 지금까지 물은 질문과 답변을 물은 순서대로(수첩에 적힌다). 시작 전이면 빈 목록. */
    public List<PersonalTalk.Branch> personalRecord(String suspectId) {
        List<String> askedIds = state.personalPath(suspectId);
        List<PersonalTalk.Branch> record = new ArrayList<>();
        if (askedIds != null) {
            askedIds.forEach(id -> record.add(resolve(suspectId, id)));
        }
        return record;
    }

    /** 목록의 line번째 줄에 해당하는 질문 id (personalEntries와 같은 순서 규칙). */
    private String idOf(String suspectId, int line, List<String> askedIds) {
        int topSize = personalTalk(suspectId).questions().size();
        if (line < topSize) {
            return String.valueOf(line);
        }
        int rest = line - topSize;
        for (String id : askedIds) {
            int n = resolve(suspectId, id).followUps().size();
            if (rest < n) {
                return id + "." + rest;
            }
            rest -= n;
        }
        throw new IllegalStateException("질문 목록을 찾을 수 없습니다: " + suspectId + " #" + line);
    }

    private PersonalTalk.Branch resolve(String suspectId, String id) {
        String[] parts = id.split("\\.");
        List<PersonalTalk.Branch> level = personalTalk(suspectId).questions();
        PersonalTalk.Branch b = null;
        for (String part : parts) {
            b = level.get(Integer.parseInt(part));
            level = b.followUps();
        }
        return b;
    }

    private PersonalTalk personalTalk(String suspectId) {
        return data.dialogue().personalTalks().stream()
                .filter(t -> t.suspectId().equals(suspectId)).findFirst().orElseThrow();
    }
    // ---------- 질문 ----------

    /** 지금 열려 있는 질문 문장(기본 + 얻은 단서로 열린 것). 설계서 순서를 유지한다. */
    public List<Question> unlockedQuestions() {
        return data.questions().stream().filter(this::isUnlocked).toList();
    }

    public boolean isUnlocked(Question q) {
        return q.isBasic() || state.foundClues().contains(q.unlockedBy());
    }

    /** answers: 용의자 순서대로의 O/X. monologueKey: 보여 줄 형사 독백 키(없으면 null). */
    public record AskResult(Map<String, Boolean> answers, String monologueKey) {}

    /** 질문을 던진다. 횟수 1 소모, 4명의 답을 모두 로그에 쌓는다. */
    public AskResult ask(String questionId) {
        if (state.questionsLeft() <= 0) {
            throw new IllegalStateException("질문 횟수를 모두 사용했습니다.");
        }
        Question q = data.question(questionId);
        if (!isUnlocked(q)) {
            throw new IllegalStateException("아직 열리지 않은 질문입니다: " + questionId);
        }
        if (state.askedQuestions().contains(questionId)) {
            throw new IllegalStateException("이미 한 질문입니다: " + questionId);
        }

        Map<String, Boolean> answers = new LinkedHashMap<>();
        List<GameState.LogEntry> entries = new ArrayList<>();
        for (Suspect s : data.suspects()) {
            boolean answer = q.answers().get(s.id());
            answers.put(s.id(), answer);
            entries.add(new GameState.LogEntry(questionId, s.id(), answer));
        }
        state.recordAsked(questionId, entries);

        String monologue = switch (state.questionsLeft()) {
            case 1 -> "questionLast";
            case 0 -> "questionEmpty";
            default -> null;
        };
        return new AskResult(answers, monologue);
    }

    // ---------- 지목 ----------

    public boolean canAccuse() {
        return state.accusedId() == null;
    }

    /** 범인을 지목한다(한 번만). 지목한 인물의 엔딩을 돌려준다. correct()가 정답 여부다. */
    public Ending accuse(String suspectId) {
        if (!canAccuse()) {
            throw new IllegalStateException("이미 범인을 지목했습니다.");
        }
        Ending ending = data.ending(suspectId);
        state.setAccused(suspectId);
        return ending;
    }
}
