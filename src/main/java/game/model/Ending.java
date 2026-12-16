package game.model;

/**
 * 지목한 인물별 엔딩. 신문(headline/subtitle/footer)은 항상, 형사의 결말(fate)은 오답일 때만 보여 준다.
 * newsImage/fateImage는 resources/img/ 아래 파일명(없으면 placeholder, 없는 결말 이미지는 null).
 */
public record Ending(
        String accusedId,
        boolean correct,
        String headline,
        String subtitle,
        String footer,
        String fate,
        String newsImage,
        String fateImage) {}
