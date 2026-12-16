package game.model;

import java.util.List;

/**
 * 개인 심문: 한 용의자와의 갈래 대화. questions가 첫 질문 후보이고, 고른 질문의 답변마다
 * 다음 질문 후보(next)가 달려 있다. 총 Constants.PERSONAL_QUESTIONS번 묻는다.
 */
public record PersonalTalk(String suspectId, List<Branch> questions) {

    /** 질문 하나와 그 답변, 그리고 이 답변 뒤에 새로 생기는 질문 후보(없으면 null 또는 빈 목록). */
    public record Branch(String question, String answer, List<Branch> next) {
        public List<Branch> followUps() {
            return next == null ? List.of() : next;
        }
    }
}
