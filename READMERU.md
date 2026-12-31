# JQuests

Этапный квестовый плагин для Paper и Folia 26.2 (Java 25).

## Возможности
- 14 этапов по 50 квестов (700 заданий, 3 081 строка наград) в `quests/quests_1.yml .. quests_14.yml`.
- Разделённые конфиги: техчасть в `config.yml`, тексты в `message.yml`.
- Переключение режима открытия: строго по порядку (`N -> N+1`, этап `50/50`) или порог `32/50` из файлов этапов.
- Боссбар с прогрессом (авто-трек, закрепление ПКМ / `/quest track`, авто-скрытие), ActionBar, Title, звуки и частицы.
- Очередь наград (`/quest rewards`) с разбиением по стакам и защитой от повторной выдачи по `(season, uuid, reward_id)`.
- Анти-дюп GUI (`SafeMenu`), персистентный анти-абуз (поставленные руды, уникальные координаты/UUID, кулдауны порталов и дойки).
- Хранилище SQLite WAL по умолчанию и опциональный MySQL/MariaDB через HikariCP.
- Softdepend-хуки: `PlaceholderAPI` (`%jquests_...%`) и `Vault` (`[money]`).

## Команды
- `/quest`, `/quests` - меню этапов
- `/quest track <id|off>` - закрепить или снять квест с боссбара
- `/quest rewards` - очередь невыданных наград
- `/quest top` - топ сезона
- `/quest toggle <bossbar|actionbar|sounds|auto>` - личные настройки
- `/jq reload|info|progress|complete|reset|reward|season|update` - админ-команды (`jquests.admin`, `jquests.update`)
- `/jq update [check|apply]` - проверка релизов GitHub и скачивание обновления в `plugins/update/`

## Сайт
- Документация и релизы: https://javaroot1337.github.io/JQuests/

## Сборка
```bash
.\gradlew.bat clean build
```

[English version](README.md)
