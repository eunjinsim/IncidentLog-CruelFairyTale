# 사건파일 : 잔혹동화

신데렐라 동화 속 계모 살인 사건을 수사하는 포인트앤클릭 추리 게임(Java 17 + JavaFX 21).
단서를 모으고, 용의자 4명에게 질문하고, 수첩에 쌓인 알리바이·단서·답을 보고 추리해 범인을 지목한다. 기획 원문은 `PR.txt`.

## 실행 방법

더블클릭으로 실행하려면 `run.bat`(JDK 17 이상 필요).

필요한 것: JDK 17 이상(이 프로젝트는 JDK 25에서 확인). Maven은 포함된 Maven Wrapper를 쓴다.

```powershell
.\mvnw.cmd javafx:run     # 게임 실행
.\mvnw.cmd clean test     # 테스트(111개)
```

> 주의: `\mvnw.cmd`가 아니라 `.\mvnw.cmd`다.
> `src/main/java/cruelfairytale/` 는 예전 12문항 버전으로, 실행 대상이 아니다(실행 대상은 `game.App`).

## 게임 흐름

`타이틀 → 프롤로그 → 현장(2분) → 개별 면담(첫 심문 진입 때 1회) → 심문 ⇄ 현장(재방문) → 범인 지목 → 다음 날 신문 → (오답이면) 형사의 결말 → 결과(다시 하기 / 종료)`

- 현장 방문은 최대 2번(첫 조사 + 재방문 1번), 질문은 총 6번. 심문 화면에서 인물마다 "개인 심문"을 한 번씩 할 수 있다(질문 횟수는 쓰지 않는다). 얼굴이 크게 나오고, 처음 질문 3개가 목록에 있다. 하나를 물어 답을 들으면 그 답에서 이어지는 새 질문이 목록 끝에 늘어나고, 이렇게 총 3번 묻는다. 물은 질문과 답변은 수첩 인물 소개에 기록된다. 수첩은 현장과 심문 화면의 "수첩" 버튼으로 연다.
- 수첩은 보기만 한다: 인물 소개(피해자·용의자), 알리바이 주장, 얻은 단서, 질문 로그.
- 현장은 시간이 남아도 "심문실로" 버튼으로 마칠 수 있다.
- 정답은 왕자 한 명뿐이다. 엔딩은 4가지(정답 1 + 오답 3).

## 값 조정: `game/core/Constants.java`

| 상수 | 기본값 | 뜻 |
| --- | --- | --- |
| `FIELD_SECONDS` | 120 | 현장 조사 시간(초). 테스트할 때 줄이면 편하다 |
| `MAX_VISITS` | 2 | 현장 방문 횟수(첫 조사 포함, 즉 재방문은 1번) |
| `PERSONAL_QUESTIONS` | 3 | 개인 심문 한 번에 묻는 질문 수(JSON의 처음 질문은 이 수 이상이어야 한다) |
| `MAX_PERSONAL` | 4 | 개인 심문 횟수(용의자 한 명당 한 번, 줄이면 누구와 할지 골라야 한다) |
| `MAX_QUESTIONS` | 6 | 질문 횟수 |
| `TIMER_WARNING_SECONDS` | 10 | 이때 형사 독백이 나온다 |
| `NOTEBOOK_PAUSES_TIMER` | false | true면 수첩이 열린 동안 현장 시간이 멈춘다 |
| `DEBUG_SHOW_HITBOX` | false | true면 단서 클릭 영역에 노란 테두리 |
| `WIDTH` / `HEIGHT` / `PIXEL_SCALE` | 1280 / 720 / 16 | 화면 크기 / 도트 확대 배율 |

## 데이터 파일: `src/main/resources/data/`

내용(글, 단서, 정답)은 전부 JSON이라 코드 수정 없이 바꿀 수 있다. 읽을 때 참조가 틀리면 어디가 틀렸는지 알려 주며 시작이 중단된다.

| 파일 | 내용 |
| --- | --- |
| `clues.json` | 단서 11개: id, 장소(HALL/KITCHEN/TEA), 이름, 필수 여부, 획득 때 한 줄 설명, 수첩 문구, 클릭 영역 x·y·w·h(0~1 비율) |
| `questions.json` | 질문 문장 16개: 문장, 용의자별 O/X 답, 열어 주는 단서(`unlockedBy`, 없으면 처음부터 열림) |
| `suspects.json` | 용의자 4명: 이름, 소개(`intro`), 초상 파일명, 알리바이 항목 id |
| `endings.json` | 지목 대상별 엔딩: 정답 여부, 신문 제목·부제·꼬리말, 형사의 결말 문장, 신문/결말 이미지 파일명 |
| `dialogue.json` | 프롤로그 컷 문장, 면담 대사와 수첩 요약, 형사 독백, 주방 쥐 대사, 개인 심문 질문(`personal`: 용의자별 처음 질문 3개 `questions`, 각 질문의 `answer`, 그 질문을 물으면 목록에 늘어나는 새 질문 `next`), 피해자 소개(`victim`) |

수첩 항목 id: 알리바이 `A_CIN` `A_ANA` `A_DRI` `A_PRI`, 단서 `H1` 등, 질문 로그 `Q:<문장id>:<용의자id>`. 피해자(계모) 소개는 `dialogue.json`의 `victim`에 있다.

## 이미지·소리·글꼴 넣기 (모두 선택)

없으면 색 사각형(이름 라벨)과 무음, 기본 글꼴로 끝까지 플레이된다. 같은 이름의 파일을 아래 폴더에 넣으면 코드 수정 없이 바뀐다.

`src/main/resources/img/` (하위 폴더별)
- `title/` `title.png`(배경), `title2.png`(제목 로고). 연출 숫자는 `TitleScreen` 맨 위 상수
- `prolog/` `prolog1.png`~`prolog6.png`
- `suspect/` `suspect_cinderella|anastasia|drigella|prince.png` (data/suspects.json의 portrait)
- `face/<인물>/` `nervous|defensive|sad|surprised.png` (폴더: cinderella, anastasia, drigella, prince). 범인 지목 확인창에 surprised, 개인 심문 중 답변마다 nervous → defensive → sad
- `news/` `news_<인물>.png` (endings.json의 newsImage), `ending/` `ending_detective_<인물>.png`(오답 결말), `ending_happy.png`(정답 결과 화면 배경)
- `ui/` UI 이미지(`ui_btn_*`, `ui_hud_*`, `ui_modal` 등, 도트 원본 크기 그대로). 읽기는 `UiAssets`, 버튼은 `ImageButton`, 없으면 색 사각형으로 대신한다. 화면은 1280x720 기준이고 창 크기에 맞춰 `ScaledRoot`가 같은 비율로 늘린다
- `img/scenes/<hall|kitchen|tea>/` 현장 배경 `bg.png`, 단서·미끼·가림막 그림, 배치 `layout.json`(좌표는 현장 영역 기준). `interrogation/` 심문실 배경 `bg.png`, 개인 심문 배경 `bg_personal.png`
- `img/clues_popup/` 단서를 얻을 때와 수첩에 뜨는 큰 그림
- `ui/nb_*.png` 수첩(펼친 책) 이미지

`src/main/resources/sound/` : `clue` `ask` `sting`(사건 현장 연출) (`.wav` 또는 `.mp3`)
`src/main/resources/img/fonts/` : `Galmuri11.ttf`, `Galmuri11-Bold.ttf`(갈무리 글꼴, SIL OFL 1.1 — 라이선스 파일 포함)

## 코드 구조

```
game
 ├ App                 화면 연결(배선)만
 ├ core/  GameEngine(규칙 판단은 여기만), GameState, Constants, SceneRouter, FieldTimer, Screen
 ├ model/ Clue, Question, Suspect, Victim, Ending, DialogueLine, Dialogue, Place (불변 record)
 ├ data/  DataLoader(JSON → 모델 + 검증), GameData
 ├ ui/    Title/Prologue/Field/Interview/Interrogation/Notebook/Accuse/Newspaper/Fate/Result View,
 │        DialogueBox, TimerBar, Ui
 └ util/  PixelImage(없으면 placeholder), Sound, FontLoader
```
