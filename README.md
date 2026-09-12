# Advanced Multiplayer Utilities

Server utility commands for Minecraft 1.18.2 on Forge and Fabric: homes, warps, spawn, back, random teleport, teleport requests, kits, moderation, nicknames, AFK, private messaging, per-player time and weather, inventory backups and more.

Mod id `amu`.

## Build

Requires Java 17. This branch targets Forge 40.3.12 and Fabric API 0.77.0+1.18.2. The `1.20.1`, `1.21.1` and `26.1.2` branches carry the newer ports.

```bash
./gradlew build            # jars in forge/build/libs and fabric/build/libs
./gradlew :forge:runServer
./gradlew :fabric:runServer
```

The Forge jar in `forge/build/libs` is already reobfuscated to SRG names; `publishMods` uploads that jar.

Messages are resolved on the server from the bundled English strings, so vanilla clients see readable text; keys that AMU does not define (vanilla ones) are still sent as translatable components.

## Tests

GameTests are shared in `common/src/gametest` and run on both loaders:

```bash
./gradlew :forge:runGameTestServer
./gradlew :fabric:runGametest
```

Each run starts a test server, executes every test and exits non-zero on failure.

## Config

`config/amu.json`, created with defaults on first start. A `defaultconfigs/amu.json` in the instance is copied in when the config file is missing.


## Saved data

AMU stores player records in `<world>/amu/playerdata/` and shared data in `<world>/amu/data.dat`. Saves use a temporary file and atomic replacement, retaining the previous record as `.dat_old`. Missing or unreadable primary records recover from that backup. If neither copy can be read, loading fails without replacing the record with defaults. Player wipes remove both copies.

On Forge, putting a kit into a block requires an inventory handler with rollback support. Unsupported handlers are rejected before inserting items.
