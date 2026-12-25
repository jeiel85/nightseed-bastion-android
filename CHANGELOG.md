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
