package game.data;

import game.core.Constants;
import game.model.Clue;
import game.model.Dialogue;
import game.model.DialogueLine;
import game.model.Ending;
import game.model.PersonalTalk;
import game.model.Question;
import game.model.Suspect;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;

/** JSON 5종을 읽어 만든 게임 내용 전체(읽기 전용). */
public record GameData(
        List<Clue> clues,
        List<Question> questions,
        List<Suspect> suspects,
        List<Ending> endings,
        Dialogue dialogue) {

    public Clue clue(String id) {
        return find(clues, c -> c.id().equals(id), "단서", id);
    }

    public Question question(String id) {
        return find(questions, q -> q.id().equals(id), "질문", id);
    }

    public Suspect suspect(String id) {
        return find(suspects, s -> s.id().equals(id), "용의자", id);
    }

    public Ending ending(String accusedId) {
        return find(endings, e -> e.accusedId().equals(accusedId), "엔딩", accusedId);
    }

    private static <T> T find(List<T> list, Predicate<T> match, String kind, String id) {
        return list.stream().filter(match).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("알 수 없는 " + kind + ": " + id));
    }

    /** JSON을 고치다 생긴 깨진 참조를 찾는다. 비어 있으면 정상. */
    public List<String> validate() {
        List<String> problems = new ArrayList<>();
        checkUnique(problems, "단서", clues, Clue::id);
        checkUnique(problems, "질문", questions, Question::id);
        checkUnique(problems, "용의자", suspects, Suspect::id);

        Set<String> suspectIds = new HashSet<>();
        suspects.forEach(s -> suspectIds.add(s.id()));

        for (Question q : questions) {
            if (!q.isBasic() && clues.stream().noneMatch(c -> c.id().equals(q.unlockedBy()))) {
                problems.add("질문 " + q.id() + "을(를) 여는 단서가 없음: " + q.unlockedBy());
            }
            if (!q.answers().keySet().equals(suspectIds)) {
                problems.add("질문 " + q.id() + "의 답이 용의자 전원과 맞지 않음");
            }
        }
        for (DialogueLine l : dialogue.interview()) {
            if (!suspectIds.contains(l.suspectId())) {
                problems.add("면담 대사의 용의자를 알 수 없음: " + l.suspectId());
            }
            if (suspects.stream().noneMatch(s -> s.alibiId().equals(l.alibiId()))) {
                problems.add("면담 대사의 알리바이 id를 알 수 없음: " + l.alibiId());
            }
        }
        Set<String> talked = new HashSet<>();
        for (PersonalTalk t : dialogue.personalTalks()) {
            if (!suspectIds.contains(t.suspectId())) {
                problems.add("개인 심문의 용의자를 알 수 없음: " + t.suspectId());
            }
            if (!talked.add(t.suspectId())) {
                problems.add("개인 심문이 중복됨: " + t.suspectId());
            }
            checkPersonal(problems, t);
        }
        for (Ending e : endings) {
            if (!suspectIds.contains(e.accusedId())) {
                problems.add("엔딩의 지목 대상을 알 수 없음: " + e.accusedId());
            }
        }
        return problems;
    }

    /**
     * 개인 심문 질문: 처음 질문이 PERSONAL_QUESTIONS개 이상 있어야 하고(그래야 횟수만큼 물을 수 있다),
     * 모든 질문과 답변에 글이 있어야 한다. next는 그 질문을 물으면 목록에 새로 생기는 질문이다.
     */
    private static void checkPersonal(List<String> problems, PersonalTalk t) {
        if (t.questions() == null || t.questions().size() < Constants.PERSONAL_QUESTIONS) {
            problems.add("개인 심문 " + t.suspectId() + "의 처음 질문이 " + Constants.PERSONAL_QUESTIONS + "개보다 적음");
            return;
        }
        checkBranchTexts(problems, t.suspectId(), t.questions());
    }

    private static void checkBranchTexts(List<String> problems, String suspectId, List<PersonalTalk.Branch> branches) {
        for (PersonalTalk.Branch b : branches) {
            if (b.question() == null || b.question().isBlank() || b.answer() == null || b.answer().isBlank()) {
                problems.add("개인 심문 " + suspectId + "에 질문 또는 답변이 비어 있음");
            }
            checkBranchTexts(problems, suspectId, b.followUps());
        }
    }
    private static <T> void checkUnique(List<String> problems, String kind, List<T> list, Function<T, String> id) {
        Set<String> seen = new HashSet<>();
        for (T t : list) {
            if (!seen.add(id.apply(t))) {
                problems.add("중복된 " + kind + " id: " + id.apply(t));
            }
        }
    }
}
