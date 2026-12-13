package com.breakinblocks.amu.gametest;

import com.breakinblocks.amu.data.Kit;
import com.breakinblocks.amu.data.KitManager;
import com.breakinblocks.amu.platform.Services;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;

public final class KitTests {
    private KitTests() {}

    static void register(TestRegistrar tests) {
        tests.add("kit_from_inventory_and_give", KitTests::fromInventory);
        tests.add("kit_cooldown_and_one_time", KitTests::cooldowns);
        tests.add("kit_block_inventory_round_trip", KitTests::blockInventory);
        tests.add("kit_nbt_round_trip", KitTests::nbtRoundTrip);
        tests.add("kit_commands_create_and_claim", KitTests::commands);
    }

    private static void deleteQuietly(String name) {
        try {
            KitManager.delete(name);
        } catch (CommandSyntaxException ignored) {
        }
    }

    private static void fromInventory(GameTestHelper helper) {
        TestCleanup cleanup = TestCleanup.attach(helper);
        String name = "gt_kit_inv";
        cleanup.onFinish(() -> deleteQuietly(name));
        TestPlayer player = TestPlayer.join(helper);
        player.give(0, new ItemStack(Items.DIAMOND, 3));
        player.give(10, new ItemStack(Items.STONE, 64));
        try {
            KitManager.createFromPlayer(name, player.player(), 0L, false);
            player.player().getInventory().clearContent();
            KitManager.give(name, player.player());
        } catch (CommandSyntaxException e) {
            helper.fail("kit operations failed: " + e.getMessage());
            return;
        }
        Check.equal(helper, 3, player.countOf(Items.DIAMOND), "diamonds from kit");
        Check.equal(helper, 64, player.countOf(Items.STONE), "stone from kit");
        Check.equal(helper, 2, KitManager.get(name).orElseThrow().items().size(), "kit stack count");
        helper.succeed();
    }

    private static void cooldowns(GameTestHelper helper) {
        TestCleanup cleanup = TestCleanup.attach(helper);
        String name = "gt_kit_cd";
        cleanup.onFinish(() -> deleteQuietly(name));
        TestPlayer player = TestPlayer.join(helper);
        try {
            KitManager.put(new Kit(name, List.of(new ItemStack(Items.APPLE)), 60L, false), true);
            KitManager.give(name, player.player());
        } catch (CommandSyntaxException e) {
            helper.fail("first give failed: " + e.getMessage());
            return;
        }
        Check.isTrue(helper, thrown(() -> KitManager.give(name, player.player())), "second give should be on cooldown");
        Check.equal(helper, 1, player.countOf(Items.APPLE), "only one apple given");
        player.data().setKitUseTime(name, 0L);
        Check.isFalse(
                helper, thrown(() -> KitManager.give(name, player.player())), "reset cooldown allows another give");
        try {
            KitManager.put(KitManager.require(name).withCooldown(-1L), true);
        } catch (CommandSyntaxException e) {
            helper.fail("cooldown change failed");
            return;
        }
        player.data().setKitUseTime(name, 0L);
        Check.isFalse(helper, thrown(() -> KitManager.give(name, player.player())), "one-time kit first give");
        Check.isTrue(helper, thrown(() -> KitManager.give(name, player.player())), "one-time kit second give refused");
        helper.succeed();
    }

    private static boolean thrown(KitAction action) {
        try {
            action.run();
            return false;
        } catch (CommandSyntaxException e) {
            return true;
        }
    }

    @FunctionalInterface
    private interface KitAction {
        void run() throws CommandSyntaxException;
    }

    private static void blockInventory(GameTestHelper helper) {
        TestCleanup cleanup = TestCleanup.attach(helper);
        String name = "gt_kit_block";
        cleanup.onFinish(() -> deleteQuietly(name));
        BlockPos sourceRel = new BlockPos(1, 1, 0);
        BlockPos targetRel = new BlockPos(2, 1, 0);
        helper.setBlock(sourceRel, Blocks.CHEST);
        helper.setBlock(targetRel, Blocks.CHEST);
        ChestBlockEntity source = helper.getBlockEntity(sourceRel, ChestBlockEntity.class);
        source.setItem(0, new ItemStack(Items.GOLD_INGOT, 5));
        source.setItem(3, new ItemStack(Items.IRON_INGOT, 7));
        try {
            KitManager.createFromBlock(name, helper.getLevel(), helper.absolutePos(sourceRel), Direction.UP, 0L);
        } catch (CommandSyntaxException e) {
            helper.fail("creating a kit from a chest failed: " + e.getMessage());
            return;
        }
        Kit kit = KitManager.get(name).orElseThrow();
        Check.equal(helper, 2, kit.items().size(), "kit stacks from chest");
        BlockPos targetAbs = helper.absolutePos(targetRel);
        Check.isTrue(
                helper,
                Services.ITEMS.canInsertAll(kit.items(), helper.getLevel(), targetAbs, Direction.UP),
                "simulated insert fits");
        Check.isTrue(
                helper,
                Services.ITEMS.insertAll(kit.items(), helper.getLevel(), targetAbs, Direction.UP),
                "real insert");
        ChestBlockEntity target = helper.getBlockEntity(targetRel, ChestBlockEntity.class);
        int gold = 0;
        int iron = 0;
        for (int slot = 0; slot < target.getContainerSize(); slot++) {
            ItemStack stack = target.getItem(slot);
            if (stack.is(Items.GOLD_INGOT)) {
                gold += stack.getCount();
            }
            if (stack.is(Items.IRON_INGOT)) {
                iron += stack.getCount();
            }
        }
        Check.equal(helper, 5, gold, "gold in target chest");
        Check.equal(helper, 7, iron, "iron in target chest");
        helper.succeed();
    }

    private static void nbtRoundTrip(GameTestHelper helper) {
        Kit kit = new Kit(
                "gt_kit_nbt", List.of(new ItemStack(Items.DIAMOND_SWORD), new ItemStack(Items.BREAD, 12)), 3600L, true);
        Kit copy = Kit.read(
                kit.name(),
                kit.write(helper.getLevel().registryAccess()),
                helper.getLevel().registryAccess());
        Check.equal(helper, 2, copy.items().size(), "items after round trip");
        Check.isTrue(
                helper,
                copy.items().get(1).is(Items.BREAD) && copy.items().get(1).getCount() == 12,
                "bread stack preserved");
        Check.equal(helper, 3600L, copy.cooldown(), "cooldown preserved");
        Check.isTrue(helper, copy.autoGrant(), "auto grant preserved");
        helper.succeed();
    }

    private static void commands(GameTestHelper helper) {
        TestCleanup cleanup = TestCleanup.attach(helper);
        String name = "gtcmdkit";
        cleanup.onFinish(() -> deleteQuietly(name));
        TestPlayer admin = TestPlayer.join(helper);
        admin.op();
        admin.give(0, new ItemStack(Items.EMERALD, 4));
        admin.run("kit create_from_player_hotbar " + name);
        Check.isTrue(helper, KitManager.get(name).isPresent(), "/kit create_from_player_hotbar stored the kit");
        TestPlayer receiver = TestPlayer.join(helper);
        admin.run("kit give " + receiver.name() + " " + name);
        Check.equal(helper, 4, receiver.countOf(Items.EMERALD), "/kit give delivered the items");
        admin.run("kit delete " + name);
        Check.isTrue(helper, KitManager.get(name).isEmpty(), "/kit delete removed the kit");
        helper.succeed();
    }
}
