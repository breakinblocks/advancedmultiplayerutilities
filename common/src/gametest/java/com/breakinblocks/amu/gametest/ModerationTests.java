package com.breakinblocks.amu.gametest;

import com.breakinblocks.amu.data.PlayerData;
import com.breakinblocks.amu.data.WorldData;
import com.breakinblocks.amu.events.ServerEvents;
import com.breakinblocks.amu.moderation.FreezeManager;
import com.breakinblocks.amu.moderation.VanishManager;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.monster.zombie.Zombie;

public final class ModerationTests {
    private ModerationTests() {}

    static void register(TestRegistrar tests) {
        tests.add("freeze_anchors_player", ModerationTests::freezeAnchors);
        tests.add("frozen_player_commands_refused", ModerationTests::frozenCommands);
        tests.add("vanished_player_not_targeted_by_mobs", ModerationTests::vanishTargeting);
        tests.add("mute_blocks_chat_and_expires", 400, ModerationTests::muteExpires);
        tests.add("tempban_command_adds_ban_entry", ModerationTests::tempban);
        tests.add("nickname_changes_display_name", ModerationTests::nickname);
        tests.add("staffchat_mode_redirects_chat", ModerationTests::staffChat);
    }

    private static void freezeAnchors(GameTestHelper helper) {
        TestCleanup cleanup = TestCleanup.attach(helper);
        TestPlayer player = TestPlayer.join(helper);
        BlockPos anchor = player.player().blockPosition();
        FreezeManager.freeze(player.player());
        cleanup.onFinish(() -> FreezeManager.unfreeze(player.player()));
        Check.isTrue(helper, FreezeManager.isFrozen(player.player()), "player flagged frozen");
        player.moveTo(helper, new BlockPos(4, 1, 0));
        helper.runAfterDelay(3, () -> {
            Check.isTrue(helper, player.isAt(anchor), "frozen player pulled back to the anchor");
            FreezeManager.unfreeze(player.player());
            player.moveTo(helper, new BlockPos(4, 1, 0));
            helper.runAfterDelay(3, () -> {
                Check.isTrue(
                        helper, player.isAt(helper.absolutePos(new BlockPos(4, 1, 0))), "unfrozen player can move");
                helper.succeed();
            });
        });
    }

    private static void frozenCommands(GameTestHelper helper) {
        TestCleanup cleanup = TestCleanup.attach(helper);
        TestPlayer player = TestPlayer.join(helper);
        FreezeManager.freeze(player.player());
        cleanup.onFinish(() -> FreezeManager.unfreeze(player.player()));
        Check.isFalse(helper, ServerEvents.onCommand(player.player(), "home"), "frozen player cannot run /home");
        Check.isTrue(
                helper, ServerEvents.onCommand(player.player(), "msg someone hi"), "frozen player can still message");
        Check.isFalse(helper, ServerEvents.onInteract(player.player()), "frozen player interaction refused");
        FreezeManager.unfreeze(player.player());
        Check.isTrue(helper, ServerEvents.onCommand(player.player(), "home"), "unfrozen player can run /home");
        helper.succeed();
    }

    private static void vanishTargeting(GameTestHelper helper) {
        TestCleanup cleanup = TestCleanup.attach(helper);
        TestPlayer player = TestPlayer.join(helper);
        Zombie zombie = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(0, 1, 2));
        zombie.setNoAi(true);
        TargetingConditions conditions = TargetingConditions.forCombat();
        Check.isTrue(
                helper,
                conditions.test(helper.getLevel(), zombie, player.player()),
                "visible player is a valid target (canAttack=" + zombie.canAttack(player.player())
                        + " seenAsEnemy=" + player.player().canBeSeenAsEnemy() + " invulnerable="
                        + player.player().getAbilities().invulnerable
                        + " difficulty=" + helper.getLevel().getDifficulty() + " alive="
                        + player.player().isAlive() + " spectator="
                        + player.player().isSpectator()
                        + " vanished=" + VanishManager.isVanished(player.player())
                        + " allied=" + zombie.isAlliedTo(player.player()) + " nullAttacker="
                        + conditions.test(helper.getLevel(), null, player.player()) + ")");
        VanishManager.setVanished(player.player(), true);
        cleanup.onFinish(() -> VanishManager.setVanished(player.player(), false));
        Check.isFalse(
                helper,
                conditions.test(helper.getLevel(), zombie, player.player()),
                "vanished player is not a valid target");
        VanishManager.setVanished(player.player(), false);
        Check.isTrue(
                helper,
                conditions.test(helper.getLevel(), zombie, player.player()),
                "target valid again after unvanish");
        helper.succeed();
    }

    private static void muteExpires(GameTestHelper helper) {
        TestPlayer player = TestPlayer.join(helper);
        PlayerData data = player.data();
        data.setMuted(true);
        WorldData.setMuteTimeout(player.id(), System.currentTimeMillis() + 500L);
        Check.isFalse(helper, ServerEvents.onChat(player.player(), "hello"), "muted chat blocked");
        helper.succeedWhen(() -> {
            helper.assertFalse(data.isMuted(), "mute should expire");
            helper.assertTrue(ServerEvents.onChat(player.player(), "hello again"), "chat allowed after expiry");
        });
    }

    private static void tempban(GameTestHelper helper) {
        TestCleanup cleanup = TestCleanup.attach(helper);
        TestPlayer admin = TestPlayer.join(helper);
        admin.op();
        TestPlayer victim = TestPlayer.join(helper);
        cleanup.onFinish(() ->
                admin.server().getPlayerList().getBans().remove(victim.player().nameAndId()));
        admin.run("tempban @a[name=" + victim.name() + "] 1h gametest");
        Check.isTrue(
                helper,
                admin.server()
                        .getPlayerList()
                        .getBans()
                        .isBanned(victim.player().nameAndId()),
                "ban list entry created");
        helper.succeed();
    }

    private static void nickname(GameTestHelper helper) {
        TestPlayer player = TestPlayer.join(helper);
        player.run("nickname Shadow");
        Check.equal(helper, "Shadow", player.data().nick(), "nick stored");
        Check.equal(helper, "Shadow", player.player().getDisplayName().getString(), "display name uses the nick");
        player.run("nickname");
        Check.equal(helper, "", player.data().nick(), "nick cleared");
        Check.equal(helper, player.name(), player.player().getDisplayName().getString(), "display name restored");
        helper.succeed();
    }

    private static void staffChat(GameTestHelper helper) {
        TestPlayer admin = TestPlayer.join(helper);
        admin.op();
        admin.data().setStaffChatMode(true);
        Check.isFalse(helper, ServerEvents.onChat(admin.player(), "secret"), "staff chat mode redirects chat");
        admin.data().setStaffChatMode(false);
        Check.isTrue(helper, ServerEvents.onChat(admin.player(), "public"), "normal chat passes");
        helper.succeed();
    }
}
