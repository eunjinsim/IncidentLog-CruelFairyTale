package game.model;

/** 피해자(죽은 계모) 소개. 수첩의 인물 소개 탭 맨 위에 나온다. dialogue.json의 victim. */
public record Victim(String name, String intro, String portrait, java.util.List<String> summary) {
    /** 사건 개요 항목들(없으면 빈 목록). */
    public java.util.List<String> summaryOrEmpty() {
        return summary == null ? java.util.List.of() : summary;
    }
}
