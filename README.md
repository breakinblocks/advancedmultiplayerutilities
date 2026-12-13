# Advanced Multiplayer Utilities

Advanced Multiplayer Utilities (AMU) adds player and admin commands to Minecraft servers. AMU has Fabric, Forge, and NeoForge builds depending on the Minecraft version. Players can use every command available to them with a vanilla client. The optional client mod shows nicknames, AFK status, and recording or streaming indicators in the Tab player list.

## Getting around

- Mark your base with `/sethome` and return with `/home`. You can also name a home, such as `/sethome mine`, and return to it with `/home mine`.
- Use `/back` to return to the spot you teleported from. After you die, `/deathpoint` shows your last death location and `/backtodeath` takes you there. Server owners can also limit `/back` to death locations.
- Visit a warp set by an admin with `/warp <name>`, return to spawn with `/spawn`, or use `/rtp` to explore a random location.
- Ask to teleport to a friend with `/tpa <player>`, or invite them to you with `/tpahere <player>`. They can accept or deny the request in chat.

## Chat and personal settings

Send a private message with `/pm <player> <message>` and reply with `/r <message>`. You can also ignore a player, set a nickname, or mark yourself AFK when you step away. If you want daylight or clear skies while you build, `/ptime day` and `/pweather clear` change what you see while everyone else keeps their own view.

## Running a server

- **Starter kits.** Fill a chest with the items you want new players to receive. Look at the chest and run `/kit create_from_block_inv starter` to save its contents as a kit. You can grant kits automatically at login, limit a kit to one claim per player, or set a cooldown between claims.
- **Moderation.** Staff can talk privately in staff chat, freeze a player in place, inspect their inventory, or issue a timed mute or ban.
- **Inventory recovery.** Choose when AMU saves player inventories. It can take snapshots on death, at logout, or at regular intervals. Staff can preview a snapshot and restore the inventory, the ender chest, or both, even while the player is offline.

AMU creates `config/amu.json` on first start. Use it to set the number of homes a player can save, adjust teleport warmups and cooldowns, or charge XP levels for a teleport. On builds with FTB Ranks or LuckPerms integration, you can set home limits and cooldowns by rank.

## Saved data

AMU stores player records in `<world>/amu/playerdata/` and shared data in `<world>/amu/data.dat`. Saves use a temporary file and atomic replacement, retaining the previous record as `.dat_old`. Missing or unreadable primary records recover from that backup. If neither copy can be read, loading fails without replacing the record with defaults. Player wipes remove both copies.
