# Advanced Multiplayer Utilities

Server utility commands for Minecraft 26.1.2 on NeoForge and Fabric: homes, warps, spawn, back, random teleport, teleport requests, kits, moderation, nicknames, AFK, private messaging, per-player time and weather, inventory backups and more.

Mod id `amu`. Behaviour is specified in `SPEC.md`.

## Build

Requires Java 25. This branch uses NeoForge 26.1.2.109 and Fabric API 0.155.3+26.1.2. The `1.21.1` branch preserves the reviewed pre-port baseline.

```bash
./gradlew build            # jars in neoforge/build/libs and fabric/build/libs
./gradlew :neoforge:runServer
./gradlew :fabric:runServer
```

## Tests

GameTests are shared in `common/src/gametest` and run on both loaders:

```bash
./gradlew :neoforge:runGameTestServer
./gradlew :fabric:runGametest
```

Each run starts a test server, executes every test and exits non-zero on failure. Shared test bodies are paired with native `test_instance` and `test_environment` JSON in `common/src/gametest/resources`; registration validates that each definition matches its name, batch, and timeout. Loader-specific test definitions stay in the loader subproject.

## Config

`config/amu.json`, created with defaults on first start. A `defaultconfigs/amu.json` in the instance is copied in when the config file is missing.


## Saved data

AMU stores player records in `<world>/amu/playerdata/` and shared data in `<world>/amu/data.dat`. Saves use a temporary file and atomic replacement, retaining the previous record as `.dat_old`. Missing or unreadable primary records recover from that backup. If neither copy can be read, loading fails without replacing the record with defaults. Player wipes remove both copies.

NeoForge kit insertion uses the transactional resource API; Fabric uses its transfer transactions. A failed insertion rolls back the entire kit.

Existing 1.21.1 kits and snapshots are migrated through Minecraft data fixers when read. New item records store their data version. Offline player edits upgrade vanilla data before applying inventory, equipment, or position changes.
