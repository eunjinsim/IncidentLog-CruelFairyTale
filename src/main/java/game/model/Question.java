package game.model;

import java.util.Map;

/**
 * 심문 질문 문장. answers: 용의자 id → O(true)/X(false).
 * unlockedBy: 이 문장을 여는 단서 id. null이면 처음부터 열린 기본 문장.
 */
public record Question(String id, String text, Map<String, Boolean> answers, String unlockedBy) {

    public boolean isBasic() {
        return unlockedBy == null;
    }
}
