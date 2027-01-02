# 11_DATA_SCHEMA

All gameplay data should be JSON-first where practical.

## ID Rules

- Use lowercase snake_case.
- IDs are immutable after release.
- Display names are localization keys, not hardcoded text.

## Building Schema

```json
{
  "id": "watchtower",
  "name_key": "building.watchtower.name",
  "description_key": "building.watchtower.desc",
  "tags": ["tower", "physical"],
  "base_cost": 35,
  "max_level": 3,
  "levels": [
    {"level": 1, "hp": 45, "damage": 8, "range": 150, "cooldown": 0.9},
    {"level": 2, "hp": 60, "damage": 13, "range": 165, "cooldown": 0.82},
    {"level": 3, "hp": 80, "damage": 19, "range": 180, "cooldown": 0.75}
  ]
}
```

## Enemy Schema

```json
{
  "id": "huskling",
  "name_key": "enemy.huskling.name",
  "role": "swarm",
  "hp": 18,
  "speed": 62,
  "damage": 4,
  "armor": 0,
  "attack_range": 18,
  "attack_cooldown": 1.1,
  "targeting": "core",
  "reward": {"ember": 1}
}
```

## Wave Schema

```json
{
  "map_id": "moonwell_bastion",
  "night_index": 1,
  "waves": [
    {
      "wave_id": "n1_w1",
      "spawn_time": 0.0,
      "lane_id": "east_hollow",
      "enemy_id": "huskling",
      "count": 8,
      "interval": 0.8,
      "modifiers": {}
    }
  ]
}
```

## Save Schema v1

```json
{
  "schema_version": 1,
  "app_version": "0.1.0",
  "profile": {
    "seed_ash": 0,
    "unlocked_heroes": ["vagrant_warden"],
    "unlocked_maps": ["moonwell_bastion"],
    "codex_seen": []
  },
  "current_run": null,
  "settings": {
    "language": "ko",
    "camera_shake": true,
    "music_volume": 0.8,
    "sfx_volume": 0.9
  }
}
```

## Android Save (Room, schema version 1)

The Android app stores its state in Room database `nightseed_bastion_db`, tables `account_state` and `active_run` (`data/GameEntities.kt`). The JSON document above is the earlier design and is not used by the Android app.

`active_run` JSON columns:

- `placedBuildingsJson`: map of `"<LANE>_<POSITION>"` to `{id, typeId, level, maxHp, currentHp}`.
- `activeBargainsJson`: list of bargain ids in force for the run.
- `runLogJson`: since v1.0.9 the run's phase state, `{duskNight, duskBargainIds, bargainTakenNight, dawnPendingNight, dawnRewardIds}`; since v1.1.0 also blessings, moon tier and the extras already used. A night number of `-1`, a night other than `currentNight`, `"[]"` (every save before v1.0.9) or an unreadable value all mean "no phase state".
- `runLogJson.seed` (v2.0.0): the seed of the run. Night *n* is drawn from seed and *n*, so the foes shown at dusk are the ones that come, also after the app was killed. A save without it (`0`, every save before v2.0.0) is given a new seed when it is opened.

Nothing else changed in v2.0.0: same database name, same tables, same version, same keys. Files that the real 1.1.1 code wrote are kept in `app/src/test/resources/saves/1.1.1` (made by `tools/saves/MakeSaves111.kt`), and `SavesTest` opens each of them. Do not raise the database version without a migration: `fallbackToDestructiveMigration` would erase every run and all Seed Ash.

Preferences: `settings` holds `sound`, `music`, `haptics`, and since v2.0.0 `shake` and `wall_detail` (the detail the device could draw, chosen by the app). `store` holds `noads`, `extras_day`, `extras_used`.

## Migration Policy

When save schema changes:

1. Add a migration function.
2. Keep previous schema loading.
3. Add a manual test case.
4. Update this document.
5. Record the change in `HISTORY.md` and `CHANGELOG.md` if user-impacting.
