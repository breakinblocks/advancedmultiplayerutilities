# All The Multiplayer Utilities

Server utility commands for Minecraft 1.21.1 on NeoForge and Fabric: homes, warps, spawn, back, random teleport, teleport requests, kits, moderation, nicknames, AFK, private messaging, per-player time and weather, inventory backups and more.

Mod id `amu`. Behaviour is specified in `SPEC.md`.

## Build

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

Each run starts a test server, executes every test and exits non-zero on failure.

## Config

`config/amu.json`, created with defaults on first start. A `defaultconfigs/amu.json` in the instance is copied in when the config file is missing.


## Saved data

AMU stores player records in `<world>/amu/playerdata/` and shared data in `<world>/amu/data.dat`. Saves use a temporary file and atomic replacement, retaining the previous record as `.dat_old`. Missing or unreadable primary records recover from that backup. If neither copy can be read, loading fails without replacing the record with defaults. Player wipes remove both copies.

On NeoForge, putting a kit into a block requires an inventory handler with rollback support. Unsupported handlers are rejected before inserting items.
