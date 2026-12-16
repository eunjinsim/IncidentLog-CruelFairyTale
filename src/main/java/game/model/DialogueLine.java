package game.model;

/** 개별 면담 대사: 말하는 용의자, 대사 원문, 수첩에 적힐 한 줄 요약, 알리바이 항목 id. */
public record DialogueLine(String suspectId, String alibiId, String line, String summary) {}
