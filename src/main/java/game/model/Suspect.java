package game.model;

/** 용의자. alibiId는 면담 후 수첩에 생기는 "알리바이 주장" 항목의 id. */
public record Suspect(String id, String name, String intro, String portrait, String alibiId) {}
