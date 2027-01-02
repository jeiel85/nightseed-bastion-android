# 20_DECISION_LOG

## 2026-05-17 - Android-first Godot project

Decision:

- Build Nightseed Bastion as Android-first using Godot 4.x and GDScript.

Reason:

- User has Windows/Galaxy development environment and Android device access.
- Godot is suitable for 2D pixel games and solo development.
- Android-first release is more realistic than immediate iOS release without Mac/iPhone workflow.

Status: Accepted

## 2026-05-17 - Build-slot placement for first version

Decision:

- Use fixed build slots for the first implementation instead of freeform RTS building placement.

Reason:

- Faster to implement.
- Easier touch UX.
- Easier balance and lane readability.
- Avoids early pathfinding complexity.

Status: Accepted

## 2026-05-17 - No forced ads in initial design

Decision:

- Do not design forced ads into the core loop for the first release plan.

Reason:

- Tactical premium feel is a core product goal.
- Forced ads can damage retention and trust in strategy games.
- Store and SDK complexity should be avoided until the core game is validated.

Status: Accepted

## 2026-05-17 - GitHub Pages from /docs branch=main

Decision:

- Serve the public project site from `/docs` on the `main` branch using GitHub Pages with the `pages-themes/cayman` remote theme.

Reason:

- All design markdown already lives in `/docs`; Pages can render them with zero duplication.
- Remote theme keeps the repository free of vendored Jekyll assets.
- Single source of truth for both contributors (README) and external readers (Pages).

Status: Accepted

## 2026-05-17 - Initial Godot 4.x project shell created

Decision:

- Land the Godot project skeleton (`project.godot` + autoload stubs + Boot/MainMenu scenes) together with the design package so P0-001 starts from a verifiable baseline.

Reason:

- AGENTS.md and `docs/13_BACKLOG.md` make P0-001 the first task; landing the shell now means subsequent backlog items only add behavior, not structural setup.
- Autoload contracts in `docs/10_SCENE_SCRIPT_CONTRACTS.md` are now executable code, not just specification text.

Status: Accepted

## 2026-05-17 - Mock GameRoot drives first phase flow

Decision:

- Use a temporary `GameRoot` mock screen to own `RunStateMachine` and expose manual debug buttons for the first Day -> Dusk -> Night -> Dawn loop.

Reason:

- P0-003 needs the full run flow to be visible before map, hero, building, and wave systems exist.
- Keeping the mock controller in `scenes/game/GameRoot.tscn` lets later P0 items replace placeholders incrementally without changing menu routing.

Status: Accepted

## 2026-11-27 - Play upload runs in GitHub Actions

Decision:

- Build the Play AAB and upload it to the closed-testing (`alpha`) track from `.github/workflows/play-release.yml` on `v*` tag push, instead of dragging the AAB into Play Console by hand.
- Secrets (upload keystore, passwords, alias, Play service account) live only in the GitHub environment `play`, which accepts only `main` and `v*` tags. No approval (2026-11-28 user decision: the run starts together with the git release).
- The workflow pins the upload certificate SHA-256 (`95:0B:E1:...:35:80:28`) and refuses to upload a bundle signed with any other key (e.g. the debug fallback).

Reason:

- Manual uploads let the Play track fall behind GitHub tags; CI makes every tag land on the same track.
- `alpha` is the only Play track in use (2026-11-27: alpha vc10 / 1.0.7, internal empty); production is not automated.

Status: Accepted

## 2026-12-25 - Launcher icon redrawn as a single emblem

Decision:

- Replace the launcher icon with a redrawn emblem (a purple keep with the Nightseed crystal in its gate) on a flat `#1A0833` ground: `@drawable/ic_launcher_art` over `@color/ic_launcher_art_bg`, with the legacy `mipmap-*` bitmaps redrawn from the same layer. Source art is kept in `art/`.
- Give the themed icon its own `<monochrome>` layer, `@drawable/ic_launcher_mono`: the tower's outline taken from the same art at the same placement, with the doorway, the windows and the shadow under the battlements cut out and the crystal left standing in the doorway. The old `ic_launcher_foreground.png` is removed.

Reason:

- The old icon was a detailed painting that blurred at launcher sizes, and it was pre-cropped to a circle, which doubled up with the launcher and store masks (2026-12-25 Play audit).
- That same round-cropped painting was also the monochrome layer. A themed icon is tinted from alpha alone, so it showed a plain disc.

Status: Accepted

## 2026-12-26 - Run phase state is stored in the existing `runLogJson` column

Decision:

- Keep the Room schema at version 1. The pending Dawn reward, the Dusk bargain roll and the bargain-taken flag are stored as one JSON object (`RunPhaseSaveModel`) in `active_run.runLogJson`, a TEXT column that was never read or written with real data.
- Saves written before v1.0.9 hold `"[]"` there. That, or any value that does not parse, means "no phase state" and resumes to the Day screen as before.
- Tonight's wave is not stored; it is rolled again at Dusk.

Reason:

- The database uses `fallbackToDestructiveMigration`, so a version bump without a migration would erase every existing run and all Seed Ash. Reusing the column fixes issue #5 without any migration.

Status: Accepted

## 2026-12-26 - Rule fixes where text and behaviour disagreed

Decision:

- Bargains last for the rest of the run (the behaviour); the text no longer says "tonight". Run-long bargains already in force are not offered again. Ashen Tithe stays a repeatable one-off trade.
- Lantern Oath: skills cost 30% less Ember (new, it had no benefit); three elites join every wave from the night it is taken; the undocumented shorter spawn interval is removed.
- Hungry Walls: the cost text now says what the code does, enemies march 25% faster.
- Warden's Mark follows the design document ("elite or boss"): towers deal triple damage to Lantern Eater, Grave Brute, Hex Archer and the boss. Without such a target the skill cannot be cast and costs nothing.
- Grave Snare works in every slot, as the build list always offered.
- Paid building repair is removed and the free full restore at dawn stays. Making repair matter would need damage to carry over between nights, which is a balance change.
- Ember Brazier gains 25% Ember rate per level. Bell Shrine stops at level 1 because a second level had no effect.

Reason:

- 2026-12-25 completeness audit. Where it was unclear which side was intended, the text was changed to match the behaviour so that balance stays as tested.

Status: Accepted (the repair and Warden's Mark choices are the ones most worth a second look)

## 2026-12-27 - The hero fights by slashing, and runs scale by moon tier

Decision:

- The player draws slashes across the field. Hits build a combo; every 25th hit damages everything on the field. Towers support this and do not win a run on their own.
- Moonlight from kills offers three blessings. Two fixed pairs fuse (burst + frost, twin + edge).
- Difficulty beyond the first clear comes from moon tiers (0–10), each adding 20% enemy HP and 25% Seed Ash, opened one per cleared run.
- Blessings and tier are stored in `RunPhaseSaveModel` inside `runLogJson`. Saves without them read as no blessings and tier 0.
- `BalanceBotTest` guards the balance: a slashing bot must win, an idle one must lose.

Reason:

- Before this the player mostly watched towers work. The request was for a game that is far more fun to play, not only better looking.
- Tiers reuse the existing seven nights, so there is a reason to start another run without new maps.

## 2026-12-27 - Optional rewarded ads and one purchase

Decision:

- Offer extras by rewarded ads the player chooses, in three places, and one purchase that gives the same extras without ads. No banners, no interstitials, nothing sold that makes a run stronger.
- The same ten extras a day for everyone, with or without the purchase.

Reason:

- Approved by the user on 2026-12-27.
- Forced ads break the pace of a night, and the project does not sell power.

Status: Accepted

## 2027-01-02 - The night becomes one castle wall, drawn by our own OpenGL ES 3.0 renderer

Decision:

- The game is seen head on: one wall, the core on top, foes climbing it. Cutting a climber makes it fall and sweep the ones below.
- The scene is drawn with OpenGL ES 3.0 by a small renderer of our own (`world/`), behind Compose screens. No game engine. `uses-feature glEsVersion 3.0` is required.
- The rules of the night (`siege/`) are plain Kotlin at 60 steps a second, without Android and without clocks, and tell what happened through `Happening`.
- Figures, works and the wall are modelled and baked in Blender by scripts in `tools/world`; sounds are computed by `tools/audio`.

Reason:

- The studio-quality bar could not be met by painted sprites on a Canvas, and falling bodies need depth.
- libGDX, Godot or Unity would each replace the activity, the saves, the billing and the ads around the game, and add megabytes. What is needed is one fixed view of one wall.
- The same scene code runs on a PC (`tools/desk`), so every picture can be looked at without a device, and bots can play whole runs in seconds.
- OpenGL ES 2.0 alone lacks the texture formats and instancing used here. Nearly every device on Android 7 or later has 3.0.

Status: Accepted

## 2027-01-02 - Saves keep their format; the run gets a seed

Decision:

- Database name, tables, version 1, keys and preference names stay as in 1.1.1. `RunPhaseSaveModel` gains `seed`.
- Foes, dusk offers and dawn rewards are drawn from the seed and the night.

Reason:

- Runs, Seed Ash, Forge upgrades and the purchase must survive the update. `SavesTest` opens files written by the real 1.1.1 code.
- What is shown at dusk must be what comes, also after the app was killed (P2-019).

Status: Accepted

## 2027-01-02 - Phones stay upright, tablets turn freely; the title asks before it continues

Decision:

- On phones the activity is fixed to portrait. On large screens it follows the device, and a low wide window puts the controls at the right.
- The app opens on the title with "Continue", instead of jumping into the saved run.

Reason:

- The wall is taller than wide, and a run is played with one hand. Large screens may not be locked by an app that targets API 36.
- A night must not start before the player is ready, and the title is the picture the game is known by.

Status: Accepted

## 2027-01-02 - Gradle 9.4.1

Decision:

- The wrapper moves from 9.3.1 to 9.4.1.

Reason:

- On the development PC 9.3.1 fails to compile `settings.gradle.kts`; 9.4.1 does not. CI builds with both (1.1.1 is still built with 9.3.1 for the upgrade check).

Status: Accepted
