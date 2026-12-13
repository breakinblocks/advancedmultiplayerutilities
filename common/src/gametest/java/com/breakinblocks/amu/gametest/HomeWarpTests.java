package com.breakinblocks.amu.gametest;

import com.breakinblocks.amu.data.PlayerData;
import com.breakinblocks.amu.data.SavedTeleportManager;
import com.breakinblocks.amu.data.TeleportPos;
import com.breakinblocks.amu.data.WorldData;
import java.util.UUID;
import net.minecraft.commands.ServerPlayerSuggestionContext;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;

public final class HomeWarpTests {
    private HomeWarpTests() {}

    static void register(TestRegistrar tests) {
        tests.add("home_limit_enforced_and_overwrite_allowed", HomeWarpTests::homeLimit);
        tests.add("home_names_case_insensitive", HomeWarpTests::homeNames);
        tests.add("home_teleport_through_manager", HomeWarpTests::homeTeleport);
        tests.add("sethome_and_home_commands", HomeWarpTests::homeCommands);
        tests.add("warp_nbt_round_trip", HomeWarpTests::warpRoundTrip);
        tests.add("player_data_nbt_round_trip", HomeWarpTests::playerDataRoundTrip);
    }

    private static TeleportPos at(GameTestHelper helper, int x, int z) {
        return new TeleportPos(helper.getLevel().dimension(), helper.absolutePos(new BlockPos(x, 1, z)));
    }

    private static void homeLimit(GameTestHelper helper) {
        TestPlayer player = TestPlayer.join(helper);
        PlayerData data = player.data();
        data.homes().add("first", at(helper, 1, 1), player.player());
        boolean refused = false;
        try {
            data.homes().add("second", at(helper, 2, 2), player.player());
        } catch (SavedTeleportManager.TooManyDestinationsException e) {
            refused = true;
        }
        Check.isTrue(helper, refused, "second home should exceed the default limit of one");
        data.homes().add("first", at(helper, 3, 3), player.player());
        Check.equal(helper, 1, data.homes().size(), "overwriting keeps a single home");
        Check.equal(
                helper,
                helper.absolutePos(new BlockPos(3, 1, 3)),
                data.homes().get("first").orElseThrow().pos(),
                "overwritten home position");
        helper.succeed();
    }

    private static void homeNames(GameTestHelper helper) {
        TestPlayer player = TestPlayer.join(helper);
        PlayerData data = player.data();
        data.homes().add("Base", at(helper, 1, 1), player.player());
        Check.isTrue(helper, data.homes().get("base").isPresent(), "lower-case lookup");
        Check.isTrue(helper, data.homes().names().contains("base"), "stored name is lower-case");
        Check.isTrue(helper, data.homes().delete("BASE"), "delete ignores case");
        Check.equal(helper, 0, data.homes().size(), "home removed");
        helper.succeed();
    }

    private static void homeTeleport(GameTestHelper helper) {
        TestPlayer player = TestPlayer.join(helper);
        PlayerData data = player.data();
        TeleportPos home = at(helper, 4, 2);
        data.homes().add("spot", home, player.player());
        Check.isTrue(
                helper,
                data.homes()
                        .teleportTo("spot", player.player(), data.homeTeleporter)
                        .isSuccess(),
                "home teleport");
        Check.isTrue(helper, player.isAt(home.pos()), "player at home");
        Check.isFalse(
                helper,
                data.homes()
                        .teleportTo("missing", player.player(), data.homeTeleporter)
                        .isSuccess(),
                "unknown home refused");
        helper.succeed();
    }

    private static void homeCommands(GameTestHelper helper) {
        TestPlayer player = TestPlayer.join(helper);
        BlockPos origin = player.player().blockPosition();
        player.run("sethome cmdhome");
        Check.isTrue(helper, player.data().homes().get("cmdhome").isPresent(), "/sethome stored the home");
        var suggestions = player.server()
                .getCommands()
                .suggestionBox()
                .parse("home cmd", new ServerPlayerSuggestionContext(player.player()))
                .computeSuggestions()
                .join();
        Check.isTrue(
                helper,
                suggestions.getList().stream().anyMatch(entry -> entry.getText().equals("cmdhome")),
                "/home suggests the caller's saved homes");
        player.moveTo(helper, new BlockPos(5, 1, 5));
        player.run("home cmdhome");
        Check.isTrue(helper, player.isAt(origin), "/home returned the player");
        player.run("delhome cmdhome");
        Check.isFalse(helper, player.data().homes().get("cmdhome").isPresent(), "/delhome removed the home");
        helper.succeed();
    }

    private static void warpRoundTrip(GameTestHelper helper) {
        TestCleanup cleanup = TestCleanup.attach(helper);
        TestPlayer player = TestPlayer.join(helper);
        String name = "gametest_warp";
        WorldData.warps().add(name, at(helper, 2, 2), player.player());
        cleanup.onFinish(() -> WorldData.warps().delete(name));
        CompoundTag written = WorldData.warps().write();
        SavedTeleportManager.WarpManager copy = new SavedTeleportManager.WarpManager();
        copy.read(written);
        Check.isTrue(helper, copy.names().contains(name), "warp survives the NBT round trip");
        Check.equal(
                helper,
                helper.absolutePos(new BlockPos(2, 1, 2)),
                copy.get(name).orElseThrow().pos(),
                "warp position after round trip");
        helper.succeed();
    }

    private static void playerDataRoundTrip(GameTestHelper helper) {
        TestPlayer player = TestPlayer.join(helper);
        PlayerData data = player.data();
        UUID other = UUID.randomUUID();
        data.setNick("Tester");
        data.setMuted(true);
        data.setGod(true);
        data.setCanFly(true);
        data.setRecording(PlayerData.RecordingStatus.STREAMING);
        data.homes().add("home", at(helper, 1, 1), player.player());
        data.pushHistory(player.player(), at(helper, 2, 2));
        data.ignored().add(other);
        data.tpaAutoAccept().add(other);
        data.setTpaDisabled(true);
        data.setClientTime(6000L);
        data.setClientWeather(PlayerData.WeatherOverride.RAIN);
        data.setFrozen(true, at(helper, 3, 3));
        data.setVanished(true);
        data.setCommandSpy(true);
        data.setLastDeath(at(helper, 4, 4), 1234L);
        data.setKitUseTime("kit_a", 99L);
        CompoundTag tag = data.write();
        PlayerData copy = new PlayerData(data.uuid(), data.name());
        copy.read(tag);
        Check.equal(helper, "Tester", copy.nick(), "nick");
        Check.isTrue(helper, copy.isMuted() && copy.isGod() && copy.canFly(), "flags");
        Check.equal(helper, PlayerData.RecordingStatus.STREAMING, copy.recording(), "recording");
        Check.isTrue(helper, copy.homes().get("home").isPresent(), "home");
        Check.equal(helper, 1, copy.teleportHistory().size(), "history");
        Check.isTrue(helper, copy.ignored().contains(other), "ignored");
        Check.isTrue(helper, copy.tpaAutoAccept().contains(other), "auto accept");
        Check.isTrue(helper, copy.tpaDisabled(), "tpa disabled");
        Check.equal(helper, 6000L, copy.clientTime(), "client time");
        Check.equal(helper, PlayerData.WeatherOverride.RAIN, copy.clientWeather(), "client weather");
        Check.isTrue(helper, copy.isFrozen() && copy.frozenPos() != null, "frozen");
        Check.isTrue(helper, copy.isVanished() && copy.commandSpy(), "vanished and command spy");
        Check.notNull(helper, copy.lastDeath(), "last death");
        Check.equal(helper, 1234L, copy.lastDeathTime(), "last death time");
        Check.equal(helper, 99L, copy.kitUseTime("kit_a"), "kit use time");
        data.setFrozen(false, null);
        data.setVanished(false);
        helper.succeed();
    }
}
