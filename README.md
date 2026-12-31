# JQuests

Stage-based sequential quest plugin for Paper and Folia 26.2 (Java 25).

## Features
- 14 stages x 50 quests = 700 starter quests with 3,081 vanilla reward rows (`quests/quests_1.yml .. quests_14.yml`).
- Configurable sequential or threshold unlock (`strict-sequential-quests`, `strict-sequential-stages`).
- BossBar progress tracker with manual pinning, auto-track, ActionBar pulse, titles, sounds, and particles.
- Persistent reward queue (`/quest rewards`) with stack splitting and idempotent `(season, uuid, reward_id)` claiming.
- Anti-dupe `InventoryHolder` GUIs and persistent anti-abuse tracking (placed ores, unique positions/UUIDs, portal and milk cooldowns).
- SQLite WAL default storage + optional MySQL/MariaDB via HikariCP.
- Optional `PlaceholderAPI` (`%jquests_...%`) and `Vault` (`[money]`) hooks.

## Commands
- `/quest`, `/quests` - open stages menu
- `/quest track <id|off>` - pin or clear BossBar quest
- `/quest rewards` - open pending reward queue
- `/quest top` - season leaderboard
- `/quest toggle <bossbar|actionbar|sounds|auto>` - personal display toggles
- `/jq reload|info|progress|complete|reset|reward|season|update` - admin controls (`jquests.admin`, `jquests.update`)
- `/jq update [check|apply]` - check GitHub releases and download update to `plugins/update/`

## Docs
- Website: https://javaroot1337.github.io/JQuests/

## Build
```bash
./gradlew clean build
```

[Русская версия](READMERU.md)
