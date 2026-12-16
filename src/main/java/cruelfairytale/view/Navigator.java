package cruelfairytale.view;

import cruelfairytale.logic.GameEngine;

/** 화면 전환 + 현재 게임 엔진 접근. 각 View는 이것만 알면 된다. */
public interface Navigator {
    GameEngine engine();

    void toTitle();
    void toExplore();
    void toQuestion();
    void toNotebook();
    void toAccuse();
    void toEnding(String accusedSuspectId);

    /** 사건을 처음부터 다시 시작한다. */
    void restart();
}
