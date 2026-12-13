package com.breakinblocks.amu.gametest;

import com.breakinblocks.amu.api.TeleportResult;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.PlayerData;
import com.breakinblocks.amu.data.TeleportPos;
import com.breakinblocks.amu.events.ServerEvents;
import com.breakinblocks.amu.teleport.DimensionFilter;
import com.breakinblocks.amu.teleport.RtpSearch;
import com.breakinblocks.amu.teleport.Teleporter;
import com.breakinblocks.amu.util.DurationInfo;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.commands.ParseBox;
import net.minecraft.commands.ParseContext;
import net.minecraft.commands.ServerPlayerSuggestionContext;
import net.minecraft.commands.SuggestionBox;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.Level;

public final class TeleportTests {
    private TeleportTests() {}

    static void register(TestRegistrar tests) {
        tests.add("teleport_moves_player_and_keeps_xp", TeleportTests::movesPlayer);
        tests.add("cooldown_blocks_second_use", TeleportTests::cooldownBlocks);
        tests.addIsolated("warmup_completes_after_delay", TeleportTests::warmupCompletes);
        tests.addIsolated("warmup_cancelled_by_movement", TeleportTests::warmupCancelledByMovement);
        tests.addIsolated("warmup_cancelled_by_damage", TeleportTests::warmupCancelledByDamage);
        tests.addIsolated("dimension_blacklist_refuses_non_admin", TeleportTests::blacklistRefuses);
        tests.addIsolated("dimension_blacklist_exempts_admin", TeleportTests::blacklistExemptsAdmin);
        tests.addIsolated("xp_cost_charged_only_on_success", TeleportTests::xpCost);
        tests.add("history_pushed_and_back_pops", TeleportTests::historyAndBack);
        tests.add("back_command_returns_player", TeleportTests::backCommand);
        tests.add("rtp_finds_position_in_range", TeleportTests::rtpFinds);
        tests.addIsolated("rtp_dimension_filters", TeleportTests::rtpFilters);
        tests.addIsolated("rtp_command_permissions", TeleportTests::rtpCommandPermissions);
        tests.add("duration_parsing", TeleportTests::durationParsing);
    }

    private static TeleportPos at(GameTestHelper helper, int x, int z) {
        return new TeleportPos(helper.getLevel().dimension(), helper.absolutePos(new BlockPos(x, 1, z)));
    }

    private static void movesPlayer(GameTestHelper helper) {
        TestPlayer player = TestPlayer.join(helper);
        player.player().setExperienceLevels(7);
        TeleportPos target = at(helper, 5, 5);
        TeleportResult result = target.teleport(player.player());
        Check.isTrue(helper, result.isSuccess(), "teleport should succeed");
        Check.isTrue(helper, player.isAt(target.pos()), "player should be at the target");
        Check.equal(helper, 7, player.player().experienceLevel, "xp level after teleport");
        helper.succeed();
    }

    private static void cooldownBlocks(GameTestHelper helper) {
        TestPlayer player = TestPlayer.join(helper);
        PlayerData data = player.data();
        TeleportPos first = at(helper, 3, 0);
        TeleportPos second = at(helper, 6, 0);
        Check.isTrue(
                helper,
                data.homeTeleporter
                        .teleport(player.player(), p -> Optional.of(first))
                        .isSuccess(),
                "first teleport");
        TeleportResult again = data.homeTeleporter.teleport(player.player(), p -> Optional.of(second));
        Check.isFalse(helper, again.isSuccess(), "second teleport should be on cooldown");
        Check.isTrue(helper, player.isAt(first.pos()), "player should still be at the first target");
        helper.succeed();
    }

    private static void warmupCompletes(GameTestHelper helper) {
        TestCleanup cleanup = TestCleanup.attach(helper);
        AMUConfig.Timed warp = AMUConfig.get().teleportation.warp;
        int original = warp.warmup;
        warp.warmup = 1;
        cleanup.onFinish(() -> warp.warmup = original);
        TestPlayer player = TestPlayer.join(helper);
        TeleportPos target = at(helper, 4, 4);
        Check.isTrue(
                helper,
                player.data()
                        .warpTeleporter
                        .teleport(player.player(), p -> Optional.of(target))
                        .isSuccess(),
                "warm-up queued");
        Check.isFalse(helper, player.isAt(target.pos()), "player should not move before the warm-up ends");
        helper.succeedWhen(
                () -> helper.assertTrue(player.isAt(target.pos()), "player should arrive after the warm-up"));
    }

    private static void warmupCancelledByMovement(GameTestHelper helper) {
        TestCleanup cleanup = TestCleanup.attach(helper);
        AMUConfig.Timed warp = AMUConfig.get().teleportation.warp;
        int original = warp.warmup;
        warp.warmup = 2;
        cleanup.onFinish(() -> warp.warmup = original);
        TestPlayer player = TestPlayer.join(helper);
        TeleportPos target = at(helper, 4, 4);
        player.data().warpTeleporter.teleport(player.player(), p -> Optional.of(target));
        Check.isTrue(helper, Teleporter.hasPendingWarmup(player.id()), "warm-up pending before movement");
        player.moveTo(helper, new BlockPos(3, 1, 0));
        helper.runAfterDelay(25, () -> {
            Check.isFalse(helper, Teleporter.hasPendingWarmup(player.id()), "movement should cancel the warm-up");
            Check.isFalse(helper, player.isAt(target.pos()), "player must not have been teleported");
            helper.succeed();
        });
    }

    private static void warmupCancelledByDamage(GameTestHelper helper) {
        TestCleanup cleanup = TestCleanup.attach(helper);
        AMUConfig.Timed warp = AMUConfig.get().teleportation.warp;
        int original = warp.warmup;
        warp.warmup = 2;
        cleanup.onFinish(() -> warp.warmup = original);
        TestPlayer player = TestPlayer.join(helper);
        TeleportPos target = at(helper, 4, 4);
        player.data().warpTeleporter.teleport(player.player(), p -> Optional.of(target));
        Check.isTrue(helper, Teleporter.hasPendingWarmup(player.id()), "warm-up pending before damage");
        ServerEvents.onHurt(player.player(), 1.0F);
        helper.runAfterDelay(25, () -> {
            Check.isFalse(helper, Teleporter.hasPendingWarmup(player.id()), "damage should cancel the warm-up");
            Check.isFalse(helper, player.isAt(target.pos()), "player must not have been teleported");
            helper.succeed();
        });
    }

    private static void blacklistRefuses(GameTestHelper helper) {
        TestCleanup cleanup = TestCleanup.attach(helper);
        AMUConfig.Blacklists blacklists = AMUConfig.get().teleportation.blacklists;
        List<String> original = blacklists.to;
        blacklists.to = new ArrayList<>(
                List.of(helper.getLevel().dimension().identifier().toString()));
        cleanup.onFinish(() -> blacklists.to = original);
        cleanup.dimensionFilters();
        TestPlayer player = TestPlayer.join(helper);
        TeleportPos target = at(helper, 4, 4);
        TeleportResult result = player.data().warpTeleporter.teleport(player.player(), p -> Optional.of(target));
        Check.isFalse(helper, result.isSuccess(), "blacklisted destination should be refused");
        Check.isFalse(helper, player.isAt(target.pos()), "player should not have moved");
        helper.succeed();
    }

    private static void blacklistExemptsAdmin(GameTestHelper helper) {
        TestCleanup cleanup = TestCleanup.attach(helper);
        AMUConfig.Blacklists blacklists = AMUConfig.get().teleportation.blacklists;
        List<String> original = blacklists.to;
        blacklists.to = new ArrayList<>(
                List.of(helper.getLevel().dimension().identifier().toString()));
        cleanup.onFinish(() -> blacklists.to = original);
        cleanup.dimensionFilters();
        TestPlayer admin = TestPlayer.join(helper);
        admin.op();
        TeleportPos target = at(helper, 4, 4);
        TeleportResult result = admin.data().warpTeleporter.teleport(admin.player(), p -> Optional.of(target));
        Check.isTrue(helper, result.isSuccess(), "admins should be exempt from the blacklist");
        Check.isTrue(helper, admin.isAt(target.pos()), "admin should have moved");
        helper.succeed();
    }

    private static void xpCost(GameTestHelper helper) {
        TestCleanup cleanup = TestCleanup.attach(helper);
        AMUConfig.Timed warp = AMUConfig.get().teleportation.warp;
        int original = warp.costXpLevels;
        warp.costXpLevels = 2;
        cleanup.onFinish(() -> warp.costXpLevels = original);
        TestPlayer poor = TestPlayer.join(helper);
        poor.player().setExperienceLevels(1);
        TeleportPos target = at(helper, 4, 4);
        Check.isFalse(
                helper,
                poor.data()
                        .warpTeleporter
                        .teleport(poor.player(), p -> Optional.of(target))
                        .isSuccess(),
                "insufficient xp should be refused");
        Check.equal(helper, 1, poor.player().experienceLevel, "no xp charged on refusal");
        TestPlayer rich = TestPlayer.join(helper);
        rich.player().setExperienceLevels(5);
        Check.isTrue(
                helper,
                rich.data()
                        .warpTeleporter
                        .teleport(rich.player(), p -> Optional.of(target))
                        .isSuccess(),
                "teleport with enough xp");
        Check.equal(helper, 3, rich.player().experienceLevel, "xp charged on success");
        helper.succeed();
    }

    private static void historyAndBack(GameTestHelper helper) {
        TestPlayer player = TestPlayer.join(helper);
        PlayerData data = player.data();
        BlockPos origin = player.player().blockPosition();
        TeleportPos target = at(helper, 5, 0);
        Check.isTrue(
                helper,
                data.warpTeleporter
                        .teleport(player.player(), p -> Optional.of(target))
                        .isSuccess(),
                "warp teleport");
        Check.equal(helper, 1, data.teleportHistory().size(), "history size after teleport");
        Check.equal(helper, origin, data.teleportHistory().getLast().pos(), "history entry position");
        TeleportPos safe = data.teleportHistory().getLast().safeFor(player.player());
        TeleportResult back = data.backTeleporter.teleport(player.player(), p -> Optional.of(safe));
        Check.isTrue(helper, back.isSuccess(), "back teleport");
        Check.isTrue(
                helper,
                player.isAt(origin),
                "player should be back at the origin " + origin + " but is at "
                        + player.player().blockPosition() + ", safe target " + safe.pos() + ", block at origin "
                        + helper.getLevel().getBlockState(origin));
        Check.equal(helper, 0, data.teleportHistory().size(), "history popped by back");
        helper.succeed();
    }

    private static void backCommand(GameTestHelper helper) {
        TestPlayer player = TestPlayer.join(helper);
        BlockPos origin = player.player().blockPosition();
        TeleportPos target = at(helper, 5, 0);
        player.data().warpTeleporter.teleport(player.player(), p -> Optional.of(target));
        player.run("back");
        Check.isTrue(
                helper,
                player.isAt(origin),
                "/back should return the player to " + origin + " but is at "
                        + player.player().blockPosition());
        helper.succeed();
    }

    private static void rtpFinds(GameTestHelper helper) {
        TestPlayer player = TestPlayer.join(helper);
        Optional<TeleportPos> found = RtpSearch.find(helper.getLevel(), player.player(), 5, 20);
        Check.isTrue(helper, found.isPresent(), "rtp should find a position in a flat world");
        BlockPos pos = found.get().pos();
        double distance = Math.sqrt((double) pos.getX() * pos.getX() + (double) pos.getZ() * pos.getZ());
        Check.isTrue(helper, distance <= 22.0D, "rtp position should be within the requested range, was " + distance);
        Check.isTrue(helper, pos.getY() > helper.getLevel().getMinY(), "rtp position should be above the world floor");
        helper.succeed();
    }

    private static void rtpFilters(GameTestHelper helper) {
        TestCleanup cleanup = TestCleanup.attach(helper);
        AMUConfig.Rtp rtp = AMUConfig.get().teleportation.rtp;
        List<String> originalWhitelist = rtp.dimensionWhitelist;
        List<String> originalBlacklist = rtp.dimensionBlacklist;
        cleanup.onFinish(() -> {
            rtp.dimensionWhitelist = originalWhitelist;
            rtp.dimensionBlacklist = originalBlacklist;
        });
        cleanup.dimensionFilters();
        Check.isFalse(helper, DimensionFilter.isRtpAllowed(Level.END), "the end is blacklisted by default");
        Check.isTrue(helper, DimensionFilter.isRtpAllowed(Level.OVERWORLD), "overworld allowed by default");
        rtp.dimensionWhitelist = new ArrayList<>(List.of("minecraft:the_nether"));
        DimensionFilter.clearCaches();
        Check.isFalse(helper, DimensionFilter.isRtpAllowed(Level.OVERWORLD), "overworld refused when not whitelisted");
        Check.isTrue(helper, DimensionFilter.isRtpAllowed(Level.NETHER), "nether allowed by whitelist");
        rtp.dimensionWhitelist = new ArrayList<>();
        rtp.dimensionBlacklist = new ArrayList<>(List.of("minecraft:*"));
        DimensionFilter.clearCaches();
        Check.isFalse(
                helper, DimensionFilter.isRtpAllowed(Level.OVERWORLD), "wildcard blacklist refuses the overworld");
        helper.succeed();
    }

    private static void rtpCommandPermissions(GameTestHelper helper) {
        TestPlayer player = TestPlayer.join(helper);
        AMUConfig.Rtp rtp = AMUConfig.get().teleportation.rtp;
        boolean original = rtp.allowOtherDimension;
        TestCleanup.attach(helper).onFinish(() -> rtp.allowOtherDimension = original);
        var commands = player.server().getCommands();
        var suggestions = new ServerPlayerSuggestionContext(player.player());
        String command = "rtp dimension minecraft:overworld";
        for (boolean allowed : List.of(false, true)) {
            rtp.allowOtherDimension = allowed;
            Check.equal(
                    helper,
                    allowed,
                    parses(commands.parseBox().parse(command, ParseContext.of(player.player()))),
                    "player packet respects the dimension permission");
            Check.equal(
                    helper,
                    allowed,
                    parses(commands.parseBox()
                            .parse(command, ParseContext.of(player.player().createCommandSourceStack()))),
                    "command source respects the dimension permission");
            var clientTree = SuggestionBox.fromPacket(commands.suggestionBox().toPacket(player.player()));
            Check.equal(
                    helper,
                    allowed,
                    clientTree.parse("rtp dim", suggestions).computeSuggestions().join().getList().stream()
                            .anyMatch(entry -> entry.getText().equals("dimension")),
                    "visible RTP arguments");
        }
        helper.succeed();
    }

    private static boolean parses(ParseBox.Result result) {
        try {
            result.unpack();
            return true;
        } catch (CommandSyntaxException e) {
            return false;
        }
    }

    private static void durationParsing(GameTestHelper helper) {
        try {
            Check.equal(helper, 300L, DurationInfo.parseSeconds("5m"), "5m in seconds");
            Check.equal(helper, 5400L, DurationInfo.parseSeconds("1.5h"), "1.5h in seconds");
            Check.equal(helper, -1L, DurationInfo.parseSeconds("*"), "indefinite");
            Check.isTrue(helper, DurationInfo.parse("").isIndefinite(), "empty is indefinite");
        } catch (CommandSyntaxException e) {
            helper.fail("valid durations should parse: " + e.getMessage());
        }
        boolean rejected = false;
        try {
            DurationInfo.parse("abc");
        } catch (CommandSyntaxException e) {
            rejected = true;
        }
        Check.isTrue(helper, rejected, "invalid duration should be rejected");
        helper.succeed();
    }
}
