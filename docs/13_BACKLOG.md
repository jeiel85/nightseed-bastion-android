# 13_BACKLOG

Use this document as the initial GitHub issue source. Convert each item into an issue when implementation begins.

## P0 - Repository and Core Loop

### P0-001 - Create Godot project shell

**Type:** chore  
**Goal:** Initialize Godot 4.x project in repository root.

Acceptance criteria:

- `project.godot` exists.
- Portrait resolution configured.
- Empty boot scene loads.
- `.gitignore` confirmed.
- `HISTORY.md` updated.

### P0-002 - Add autoload managers

**Type:** feat  
**Goal:** Add autoloads defined in `docs/10_SCENE_SCRIPT_CONTRACTS.md`.

Acceptance criteria:

- `AppConfig`, `SceneRouter`, `SaveManager`, `DataRegistry`, `RunManager` autoloads registered.
- Boot scene loads `DataRegistry.load_all()`.
- Missing data produces readable debug error.

### P0-003 - Implement run state machine

**Type:** feat  
**Goal:** Create full phase transition skeleton.
**Status:** Done - mock `GameRoot` manual flow added on 2026-05-17.

Acceptance criteria:

- All core states exist.
- Invalid transitions are rejected.
- Debug overlay shows current state.
- Manual buttons can step through Day -> Dusk -> Night -> Dawn.

### P0-004 - Load and validate JSON gameplay data

**Type:** feat  
**Goal:** Load `data/*.json` into runtime dictionaries.

Acceptance criteria:

- Buildings, enemies, heroes, maps, waves, bargains load.
- Duplicate IDs fail validation.
- Missing references fail validation.
- Validation result is visible during boot.

### P0-005 - Implement first map blockout

**Type:** feat  
**Goal:** Create `moonwell_bastion` blockout.

Acceptance criteria:

- Core visible.
- 3 lanes visible.
- Build slots visible.
- Enemy spawn points visible in debug mode.

### P0-006 - Implement hero movement

**Type:** feat  
**Goal:** Add Vagrant Warden movement.

Acceptance criteria:

- Touch joystick placeholder works.
- Keyboard fallback works for desktop testing.
- Hero collision does not pass through major blockers.

### P0-007 - Implement enemy lane movement

**Type:** feat  
**Goal:** Spawn enemies and move them along waypoints.

Acceptance criteria:

- Enemies move from lane spawn to core.
- Enemies damage core on contact/attack.
- Core destruction triggers run loss.

### P0-008 - Implement building placement

**Type:** feat  
**Goal:** Place Watchtower and Thorn Wall during Day.

Acceptance criteria:

- Build card selects building.
- Valid slot highlights.
- Cost is deducted.
- Invalid placement shows reason.

### P0-009 - Implement basic tower combat

**Type:** feat  
**Goal:** Watchtower attacks enemies during Night.

Acceptance criteria:

- Tower finds target.
- Damage is applied through `CombatResolver`.
- Enemy death emits reward signal.

### P0-010 - Implement wave director

**Type:** feat  
**Goal:** Spawn Night 1 waves from JSON.

Acceptance criteria:

- Wave timing follows `data/waves.json`.
- All enemies cleared triggers night completion.
- Spawn queue handles pause/resume safely.

## P1 - Vertical Slice Completion

- P1-001: Dusk Omen overlay
- P1-002: Dusk Bargain card selection
- P1-003: Dawn Reward selection
- P1-004: Save/load profile and active run
- P1-005: Nights 1-7 content pass
- P1-006: Nightseed Herald boss prototype
- P1-007: Main menu and settings
- P1-008: Korean/English localization pipeline
- P1-009: Android debug APK export
- P1-010: Internal AAB export checklist

## P2 - Release Candidate

- P2-001: 3 heroes
- P2-002: 3 maps
- P2-003: Meta progression tree
- P2-004: Codex
- P2-005: Audio integration
- P2-006: Performance pass
- P2-007: QA regression checklist
- P2-008: Play Store listing assets
- P2-009: Privacy policy and store questionnaire
- P2-010: v1.0.0 release candidate tag
- P2-011: Play upload via GitHub Actions (`.github/workflows/play-release.yml`, tag `v*` → alpha) — Done 2026-11-27; first real upload on the next release tag
- P2-012: PR CI (`.github/workflows/ci.yml`, unit tests + assembleDebug) — Done 2026-12-03 (#4)
- P2-013: Hardening fixes — pause night battle while the Activity is stopped, loss check after Herald root hits the core, per-slot building restore on resume — Done 2026-12-03 (#4)
- P2-014: Save state for pending Dawn reward / bargain taken this night — Done 2026-12-26 (#5); stored as JSON in the existing `active_run.runLogJson` column, Room schema stays at version 1
- P2-015: Redrawn launcher icon (adaptive foreground `ic_launcher_art`, legacy mipmaps, `docs/icon-512.png`) and v1.0.8 (vc11) release prep — Done 2026-12-25 (#6)
- P2-016: Dedicated monochrome layer for the themed icon (`ic_launcher_mono`: the tower's outline with the doorway, windows and the shadow under the battlements cut out); the old round-cropped `ic_launcher_foreground.png`, which made themed icons a solid disc, is removed — Done 2026-12-25 (#6)
- P2-017: Completeness fixes and v1.0.9 (vc12) release prep — continue / confirm-new-run on the main menu, how-to-play, Lantern Oath benefit, Warden's Mark on elites, Grave Snare in every slot, Ember Brazier level effect, paid building repair removed, text and numbers matched to the code, floating text placed by arena size — Done 2026-12-26
- P2-018: Left out of P2-017 on purpose (product decisions, not defects) — sound and music, orientation lock, new content, balance pass: Done with v1.1.0 and v2.0.0. More permanent Seed Ash upgrades; the Godot-era docs (`docs/00`–`19`) that no longer describe the Android app — Open
- P2-019: Tonight's wave is not saved; after a process death at Dusk the bargains are kept but the wave is rolled again, so the omen numbers can differ from the ones first shown — Done 2027-01-02: the run keeps a seed and every night is drawn from it
- P2-020: Warden's Mark has no target on nights 1–2 (the first elite, Lantern Eater, appears on night 3); the button shows "no elite in sight" there. Decide whether the skill should unlock later or get an early-night effect — Open (the same in v2.0.0)
- P2-021: Visual, combat and audio overhaul — painted sprites and arenas, slash combat with combos, 14 blessings, telegraphed champion strikes, moon tiers 0–10, synthesised sound and music — Done 2026-12-27; version bump and tag not made. Covers the sound part of P2-018
- P2-022: Play the overhaul on a real device (slash feel, frame rate, volume, difficulty for a person rather than the bot) — Replaced by P2-027
- P2-023: Run the balance bot on moon tiers above 0 — Done 2026-12-27 (two runs each, no upgrades: tiers 1, 3 and 6 are won, tier 10 falls on night 6 or 7; no tuning needed)
- P2-025: Rewarded extras (retry a lost night once per run, double Seed Ash, redraw dawn rewards) and the one-time `remove_ads` purchase — Done 2026-12-27 in code with Google's sample ad ids
- P2-026: Before a release with ads: real AdMob ids, EU consent message, Play declarations, the `remove_ads` product and a licence-tester purchase (`docs/MONETIZATION.md`) — Open
- P2-024: Replace store screenshots, feature graphic and the landing page images, which still show the old graphics — Done 2027-01-02 for v2.0.0, in the repository and in the Play Console
- P2-027: Play v2.0.0 on real devices: feel of the cut, frame rate and heat over a whole run, volume and haptics, difficulty for a person — Open. So far only tests, pictures drawn on a PC and the CI emulators
- P2-028: Put the v2.0.0 texts and pictures (`docs/PLAY_STORE_SUBMISSION.md`) into the Play Console together with the upload — Done 2027-01-02 (submitted for review with v2.0.0)
- P2-029: Code shrinking (R8) is off. Turning it on needs keep rules for the saved classes, which Moshi reads by name; `SavesTest` runs on unshrunk code and would not notice, the CI emulator check would — Open
- P2-030: Real AdMob ids, EU consent message and a licence-tester purchase are still missing (P2-026) — Open
