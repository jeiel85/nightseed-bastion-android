# CHANGELOG.md

## Unreleased

### Added
- `New Run` 버튼에서 기본 Moonwell Bastion 런을 시작하고 mock `GameRoot`로 진입
- P0-003용 `GameRoot` mock 화면, 상태 디버그 오버레이, 수동 phase 진행 버튼
- Night mock 결과를 승리/패배로 처리하는 RunStateMachine 연결
- 프로토타입 이미지 자산 9종을 `assets/art/` 하위 폴더로 정리
- `assets/art/README.md`에 자산 출처, 용도, 크기, 사용 주의사항 기록

### Documentation
- P0-003 백로그 완료 상태, 작업 이력, mock GameRoot 결정 기록
- `docs/08_ART_AUDIO_GUIDE.md`에 프로토타입 이미지 자산 인벤토리 안내 추가

### Verification
- `godot --headless --path . --quit` 실행 시도 실패: 현재 환경에서 `godot` 명령을 찾을 수 없음

## v1.1.1 - 2026-12-27

versionCode 14. v1.1.0은 출시 작업의 시험에서 멈춰 Play에 올라가지 않았고, 그 내용은 이 버전에 모두 들어 있음.

### Fixed
- 앱이 저장된 판을 읽는 동안 새 판을 시작하면 밤 도중에 낮 화면으로 돌아가던 것

## v1.1.0 - 2026-12-27

versionCode 13. 그림·전투·소리 전면 개편과 고를 수 있는 보상형 광고.

### Added
- 전장을 그어 베는 전투 — 지나간 길의 적을 모두 베고, 이어 벨수록 연격 배수가 오름. 25연격마다 전장 전체를 치는 달빛 폭발
- 고를 수 있는 보상형 광고(진 밤 다시 치르기, 씨앗재 한 번 더, 새벽 보상 다시 뽑기)와 광고 제거 구매. 띠 광고와 전면 광고는 없음
- 달의 축복 14종 — 달빛을 모으면 셋 중 하나를 고름. 같은 축복은 겹치고, 정해진 두 축복이 모이면 혜성·월식으로 합쳐짐
- 예고된 자리를 내리치는 우두머리(3·5·6번째 밤)와 보스
- 월상 난이도 0~10 — 한 번 깰 때마다 다음 월상이 열리고, 적이 강해지는 만큼 씨앗재도 늘어남
- 효과음 21종, 낮·밤 음악, 진동과 각각의 설정 스위치

### Changed
- 모든 화면을 새로 그림 — 적·영웅·건물·전장·아이콘을 채색 그림으로 바꾸고, 도형으로 그리던 `BattleSprites`를 지움
- 적이 무리로 몰려오고 밤마다 약 27%씩 단단해짐. 가만히 두면 대개 여섯째 밤 전에 무너짐
- 영어 버튼의 대문자 표기를 일반 표기로 통일

### Fixed
- 등불의 맹세로 그 밤에 바로 들어오는 정예만 밤별 체력 보정을 받지 않던 것

## v1.0.9 - 2026-12-26

versionCode 12. 완성도 점검(2026-12-25)에서 나온 결함을 고친 버전. 새 콘텐츠·밸런스 재설계는 없음.

### Added
- 메인 메뉴 `이어하기` — 저장된 런이 있으면 몇 번째 밤인지와 함께 보이고, `방어 작전 시작`은 저장된 런을 지우기 전에 확인을 받음. 전에는 메뉴로 나갔다 돌아올 방법이 없고 시작 버튼이 저장을 바로 덮어썼음
- 메인 메뉴 `플레이 방법`(낮·황혼·밤·새벽 규칙 요약)과 첫째 밤 전장의 이동 안내 한 줄

### Fixed
- 새벽 보상 화면이나 황혼에서 프로세스가 죽어도 진행이 유지됨(#5) — 보상 대기 상태와 제시된 보상, 그 밤의 황혼 계약 후보와 계약 여부를 저장. 전에는 이긴 밤을 다시 치르거나 계약을 다시 뽑아 한 번 더 받을 수 있었음. 세이브는 기존 `runLogJson` 칸을 쓰며 Room 스키마 버전은 그대로(1)
- 새벽 보상을 연달아 눌러 두 번 받을 수 있던 것
- 등불의 맹세가 설명만 있고 이득이 없던 것 — 스킬 잿불 소모 30% 감소(월광참 15→10, 표식 20→14)를 구현. 정예 3체는 계약한 그 밤부터 들어오고, 설명에 없던 적 출현 간격 단축은 없앰
- 파수자의 표식이 보스에게만 듣던 것 — 정예(랜턴 이터·그레이브 브루트·헥스 아처)와 보스에게 적용. 대상이 없으면 버튼이 꺼지고 잿불을 쓰지 않음
- 무덤 올가미가 가운데 칸에서만 작동하던 것 — 어느 칸에서나 작동
- 잿불 화로 강화가 효과 없던 것 — 레벨마다 잿불 획득 25% 증가. 효과가 없는 종 사당 2레벨은 없앰
- 건물 강화 후 칸 카드가 옛 레벨로 남던 것
- 돈을 내는 건물 수리 버튼 제거 — 밤을 버틴 건물은 새벽에 무료로 모두 회복되므로 쓸 이유가 없었음. 승리 직후 화면에도 회복된 HP가 보임
- 이미 유지 중인 계약(피의 박격포·굶주린 장벽·등불의 맹세)이 다시 제시돼 대가만 한 번 더 치르던 것
- 전투 떠오르는 글자가 고정 dp 위치라 태블릿·가로 화면에서 어긋나던 것 — 전장 실제 크기에 맞춰 배치
- 가로 화면 메인 메뉴에서 씨앗재 대장간을 열면 스크롤 안의 LazyColumn 때문에 측정이 실패하던 구조

### Changed
- 설명과 수치를 동작에 맞춤: 월광 우물 +25 → 레벨당 +20, 감시탑 15 → 16(레벨당 +4), `버틴 밤 n / 6` → `/ 7`, 화로·랜턴 이터 설명, 방어탑 사거리 보상 단위, 굶주린 장벽 대가(출현 +25% → 적 이동 속도 +25%), 계약 기간(오늘 밤 → 작전이 끝날 때까지)
- 메인 메뉴 버전 줄에서 `Powered by AI Studio` 제거

## v1.0.8 - 2026-12-25

versionCode 11. v1.0.7 뒤 main에 머지된 변경과 새 아이콘을 묶은 버전.

### Changed
- 앱 아이콘을 새로 그림(보라색 성탑과 나이트시드 결정) — 적응형 아이콘 전경 `ic_launcher_art`·배경색 `ic_launcher_art_bg`, 구형 런처용 `mipmap-*/ic_launcher*.webp` 교체. 원본은 `art/icon-1024.png`·`art/icon-512.png`
- 랜딩 페이지 파비콘 `docs/icon-512.png`을 새 아이콘으로 교체

### Fixed
- 앱이 백그라운드로 가면(통화·화면 꺼짐·앱 전환) 밤 전투를 멈추고, 돌아오면 이어서 진행 — 전에는 보이지 않는 사이 전투가 계속 돌아 런을 잃을 수 있었음
- 밤 7 보스(Nightseed Herald)의 뿌리 공격으로 코어 HP가 0이 되면 바로 패배 처리 — 전에는 HP 0인 채로 남은 적을 다 잡으면 승리로 넘어갔음
- 이어하기 시 저장된 건물 칸 키 하나가 잘못돼도 나머지 건물은 유지 — 전에는 전부 사라지고 다음 자동 저장이 빈 상태로 덮어썼음
- 테마 아이콘(Android 13 이상)이 단색 원으로 보이던 것을 성탑 모양으로 — 단색 레이어 `ic_launcher_mono` 추가(성탑 윤곽에서 문·창·흉벽 아래 그림자를 파내고 문 안의 결정은 남김), 원형으로 잘려 있던 옛 `ic_launcher_foreground.png` 삭제

### Release
- Play 업로드 자동화: 태그 `v*`를 push하면 GitHub Actions가 시험 → AAB 빌드 → 업로드 키 지문 확인 → Play 비공개 테스트(alpha) 업로드까지 진행 (`.github/workflows/play-release.yml`)

### CI
- PR·main 푸시마다 단위 시험 + 디버그 APK 빌드 (`.github/workflows/ci.yml`, 릴리스 서명 키 미사용)

### Documentation
- README의 랜딩 링크와 `docs/PLAY_CONSOLE_FIRST_REGISTRATION.md`의 개인정보처리방침·웹사이트 주소가 옛 저장소 이름이라 404였던 것을 현재 주소로 고침
- README의 버전·Play 트랙 표기를 v1.0.8 (vc11)·비공개 테스트(alpha)로 맞춤

## v0.1.1 - 2026-05-17

### Added
- 공개용 README 재작성 (키 비주얼, 배지, 코어 루프 다이어그램, 문서 인덱스)
- GitHub Pages 사이트 (`docs/index.md` + `docs/_config.yml` + cayman 테마)
- Godot 4.x 프로젝트 셸 (`project.godot`, autoload 7종 등록)
- Autoload 스크립트 스텁: AppConfig · SceneRouter · SaveManager · DataRegistry · LocalizationService · AudioBus · InputService · RunManager
- 코어 스크립트: EventBus, RunStateMachine, Boot, CombatResolver
- 플레이스홀더 씬: `Boot.tscn`, `MainMenu.tscn`
- 부트 스모크 테스트 체크리스트 (`tests/manual/smoke_boot.md`)

### Documentation
- `docs/20_DECISION_LOG.md`에 Pages 호스팅 및 Godot 셸 결정 기록

### Verification
- 파일 구조 및 스크립트 컴파일은 Godot 실 엔진에서 아직 검증되지 않음 (후속 작업)

## v0.1.0 - 2026-05-17

### Added
- Nightseed Bastion 전용 제품 방향, 게임 설계서, 시스템 설계서, 기술 설계서 초안 추가
- Godot 4.x Android-first 개발을 위한 저장소 스켈레톤 정의
- 낮/황혼/밤/새벽 루프, 성채 건설, 영웅 조작, 웨이브 방어, Dusk Bargain 시스템 정의
- 구현 가능한 JSON 데이터 샘플과 저장 데이터 버전 정책 추가
- GitHub 이슈/PR 템플릿, 릴리즈 노트, Play Store 초안 추가
- 생성형 콘셉트 아트 `assets/concept/main_menu_concept_generated.png` 추가

### Documentation
- `README.md`, `AGENTS.md`, `HISTORY.md`, `docs/*` 초기 구성

### Verification
- 문서 패키지 생성 및 ZIP 구조 확인
- 실제 Godot 빌드/테스트는 아직 실행하지 않음
