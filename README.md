# Advanced Multiplayer Utilities

Server utility commands for Minecraft 1.7.10 on Forge: homes, warps, spawn, back, random teleport, teleport requests, kits, moderation, nicknames, AFK, private messaging, per-player time and weather, inventory backups and more.

Mod id `amu`.

## Build

Requires Java 8 for the mod and Java 25 for the Gradle daemon (RetroFuturaGradle 2.x is compiled for Java 25; `gradle/gradle-daemon-jvm.properties` selects it and the toolchain resolver downloads it when missing). This branch targets Forge 10.13.4.1614 with MCP `stable_12`. The `1.12.2`, `1.18.2`, `1.20.1`, `1.21.1` and `26.1.2` branches carry the newer ports; there is no Fabric build for 1.7.10.

```bash
./gradlew build            # release jar in build/libs/amu-1.7.10-<version>.jar
./gradlew runServer
./gradlew runClient
```

The release jar bundles SpongePowered Mixin 0.7.11 and is reobfuscated to SRG names; `publishMods` uploads that jar. The `-dev` jar keeps MCP names and the `-thin` jar has no bundled Mixin and no `TweakClass` (it is what the dev runs put on the classpath). In production Mixin is started by the `MixinTweaker` named in the release jar manifest; in dev `AMUCoreMod` bootstraps it as a coremod.

Messages are resolved on the server from the bundled English strings, so vanilla clients see readable text; keys that AMU does not define (vanilla ones) are still sent as translatable components. The build also writes an `en_US.lang` file from the JSON strings for 1.7.10 clients. Nicknames, AFK greying and recording markers reach the tab list through server-side player list packets, so vanilla clients see them without a client mod; 1.7.10 limits tab list names to 16 characters, so long nicknames are cut there.

## Tests

1.7.10 has no GameTest framework, so the branch ships a self test harness in `src/selftest` that runs inside a headless dedicated server. It joins fake players over an embedded channel, runs every command through the real command handler, checks the outcome and shuts the server down:

```bash
./gradlew runServer -PamuSelftest=true
```

The task writes `eula.txt`, `server.properties` and a test config into `runs/1.7.10/server`, then prints `AMU SELFTEST RESULT: <passed> passed, <failed> failed` in the server log. The harness is not part of the release jar.

## Config

`config/amu.json`, created with defaults on first start. A `defaultconfigs/amu.json` in the instance is copied in when the config file is missing. Permission nodes are read from the config only on this version; there is no LuckPerms or FTB Ranks integration for 1.7.10.

## Saved data

AMU stores player records in `<world>/amu/playerdata/` and shared data in `<world>/amu/data.dat`. Saves use a temporary file and atomic replacement, retaining the previous record as `.dat_old`. Missing or unreadable primary records recover from that backup. If neither copy can be read, loading fails without replacing the record with defaults. Player wipes remove both copies.

Putting a kit into a block works with any `IInventory` or `ISidedInventory` block (1.7.10 has no item handler capability); the insertion is simulated first and rejected when the kit does not fit.

## Differences from the newer ports

- Virtual stations are limited to `/open anvil`, `/open crafting` and `/open enchanting`; the other work stations do not exist in 1.7.10.
- Dimensions are numeric ids (`0`, `-1`, `1`), and admin teleport links use `/tpx <dim> <x> <y> <z>`.
- Command permission checks use the vanilla op level.
- There is no off-hand slot, no action bar (teleport countdowns and status notices go to chat, once per second) and no world border check for `/rtp`.
- Inventory backups store the main and armour slots plus the ender chest; snapshots from newer branches are not interchangeable.
