package game.model;

/**
 * 현장에서 줍는 단서. 놓이는 위치는 각 장면 폴더의 layout.json이 정한다.
 * description은 획득 때 뜨는 한 줄, notebookText는 수첩에 적히는 한 줄, spot은 찾은 자리(수첩 단서 탭).
 */
public record Clue(
        String id,
        Place place,
        String name,
        boolean required,
        String description,
        String notebookText,
        String spot) {}
