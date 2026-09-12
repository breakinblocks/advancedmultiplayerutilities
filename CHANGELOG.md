# Changelog

## Unreleased

- Honor FTB Ranks integer overrides and enforce mute on vanilla private-message aliases.
- Hide vanished login announcements and keep personal weather overrides during vanilla weather transitions.
- Recheck teleport costs after warm-ups and preserve respawn-anchor charges for `/playerspawn`.
- Make NeoForge kit insertion cumulative and atomic; reject inventory handlers without rollback support.
- Provide English translation fallbacks for vanilla clients.
- Correct namespaced action links, command-spy exclusions, frozen-player messaging, and AFK toggling.
- Keep manual backup labels separate from death snapshots and invalidate stale inventory views.
- Save player and world NBT through atomic replacement with retained backups and recovery; refuse to overwrite unreadable records.

## 1.0.0

- Initial release.
- Teleportation: homes, warps, spawn, playerspawn, back, rtp, tpa, teleport_last, tpx, jump, tp_offline, deathpoint, backtodeath, tptoggle, tpauto, teleport costs.
- Admin: heal, feed, extinguish, fly, god, speed, invsee, enderchest, virtual stations, mute, tempban, freeze, vanish, whois, broadcast, announcements, clearinv, clearground, wipe_player, commandspy, staffchat.
- Kits with cooldowns, one-time grants and auto-grant on login.
- Nicknames, recording and streaming status, AFK detection, private messaging with reply and ignore, per-player time and weather, MOTD, rules, playtime, leaderboards, near, first-join actions.
- Inventory snapshots on death, logout and interval, with restore.
