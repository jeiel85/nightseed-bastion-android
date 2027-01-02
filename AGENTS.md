# AGENTS.md

This document defines how AI coding agents should work in this repository.

## 1. Project Settings

```text
Project Name: Nightseed Bastion (Korean: 나이트시드 배스천)
Repository: https://github.com/jeiel85/nightseed-bastion-android
Main Branch: main
Application ID: com.jeiel85.nightseedbastion (fixed, on Google Play)
Stack: Kotlin, Jetpack Compose, OpenGL ES 3.0 drawn by our own renderer, Room
Structure: README.md, section "구조"
Task Document: docs/13_BACKLOG.md
Decision Log: docs/20_DECISION_LOG.md
Version: app/build.gradle.kts (versionCode, versionName), docs/release-notes/
Build: ./gradlew :app:assembleDebug
Test: ./gradlew :app:testDebugUnitTest (JDK 21)
CI: .github/workflows/ci.yml (tests, builds, emulators), play-release.yml (tag v* -> Play closed testing, without an approval step)
Locales: ko, en
```

`project.godot`, `scenes/`, `data/*.json`, `scripts/{autoload,core,game,ui}` and `docs/00`-`docs/19` (except 11, 13 and 18) are the plan for an earlier Godot version. The app does not use them. Do not build on them and do not "fix" them.

## 2. Operating Principle

Default behavior is **finish the requested scoped task without unnecessary confirmation**. Ask for confirmation only when a task can cause data loss, security exposure, cost, store-policy risk, license conflict, or irreversible release damage.

Pushing a `v*` tag uploads to Google Play at once. Do it only when the user asked for a release.

## 3. Before Changing Anything

Look at `git status` and at other worktrees first; do not overwrite or commit changes you did not make. Then read the README's structure section, the decision log and the code you are going to touch.

## 4. Scope Control

Work on one backlog item at a time. Do not perform broad refactors, unrelated UI redesigns, dependency migrations, or file cleanups unless the backlog item explicitly requires them.

## 5. Implementation Rules

- The rules (`siege/`, `game/`, `data/`) know nothing of Android views or of the scene. `world/` draws only through the `Gl` interface, so that the same code runs on a PC.
- The night is deterministic: 60 steps a second, chance only from the run's seed. No clock, no global random.
- After changing a number in `siege/`, `data/` or `game/`, run the bots (`docs/BALANCE.md`) and update the table.
- Saves must keep opening. Do not change table columns, the database version, or the names of saved fields and preferences; new fields get a default (`docs/11_DATA_SCHEMA.md`). `SavesTest` opens files written by 1.1.1.
- Every text exists in `values/strings.xml` and `values-ko/strings.xml`. Korean screen texts end in "-요" and say only names, numbers and what to do.
- Look at what you changed: `tools/desk/desk.sh` draws the scene on a PC, and the screen tests leave pictures with `-Proborazzi.test.record=true`.
- After changing how the game looks, run `tools/desk/store.sh` so that the store and the web page show the real game.

## 6. IP and Clone Guardrails

Do not copy any existing game's exact:

- title or naming pattern
- iconography
- color identity
- map layout
- building list
- upgrade text
- screen composition
- unit silhouettes
- economy values
- marketing claims

Reference genre patterns only. Implement original Nightseed-specific systems, names, tuning, presentation, UI, and content.

## 7. Approval Required

Stop and report before doing any of these:

- `git reset --hard`
- `git clean -fd`
- `git push --force`
- remote branch or tag deletion
- release key / keystore / certificate changes
- analytics, ads, login, payment, remote config, or crash reporting SDK addition
- network permissions
- collection or transmission of user data
- store submission using real credentials
- destructive save-data migration

## 8. Documentation Rules

Any gameplay, architecture, release, or content change must update the relevant documents:

- `HISTORY.md` for work history
- `CHANGELOG.md` for public-facing change summary
- `docs/13_BACKLOG.md` for task state
- `docs/20_DECISION_LOG.md` for meaningful technical/product decisions
- `docs/11_DATA_SCHEMA.md` if JSON/save schema changes

Never record a test, build, export, or CI status as successful unless it was actually executed.

## 9. Commit Rules

Use Korean commit summaries by default:

```bash
git add <files>
git commit -m "feat: 낮/밤 상태 머신 추가"
git push origin <branch>
```

Allowed prefixes:

- `feat:` feature
- `fix:` bug fix
- `docs:` documentation
- `refactor:` structure change without behavior change
- `test:` tests
- `chore:` project or build setup
- `balance:` gameplay tuning
- `art:` art or asset integration

## 10. Final Report Format

```text
작업 요약:
- 

변경 파일:
- 

검증:
- 로컬:
- CI:
- 생략한 검증:

커밋:
- 

푸시:
- 

후속 작업:
- 
```
