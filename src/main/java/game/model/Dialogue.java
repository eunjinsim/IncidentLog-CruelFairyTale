package game.model;

import java.util.List;
import java.util.Map;

/**
 * dialogue.json 전체.
 * prologue: 컷별 문장, interview: 면담 순서대로, monologue: 상황 키 → 형사 독백, rat: 주방 쥐 대사(클릭 순서),
 * victim: 수첩 인물 소개에 나오는 피해자(없어도 된다), personal: 개인 심문 대화(용의자당 하나, 없어도 된다).
 */
public record Dialogue(
        List<String> prologue,
        List<DialogueLine> interview,
        Map<String, String> monologue,
        List<String> rat,
        Victim victim,
        List<PersonalTalk> personal) {

    /** personal이 JSON에 없으면 빈 목록으로 본다. */
    public List<PersonalTalk> personalTalks() {
        return personal == null ? List.of() : personal;
    }
}
