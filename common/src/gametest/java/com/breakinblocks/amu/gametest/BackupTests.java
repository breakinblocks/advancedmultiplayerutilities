package com.breakinblocks.amu.gametest;

import com.breakinblocks.amu.backup.InventoryBackups;
import com.breakinblocks.amu.backup.InventorySnapshot;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.events.ServerEvents;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.LevelResource;

public final class BackupTests {
    private BackupTests() {}

    static void register(TestRegistrar tests) {
        tests.add("snapshot_capture_and_restore", BackupTests::captureAndRestore);
        tests.addIsolated("snapshot_retention_limits", BackupTests::retention);
        tests.add("death_snapshot_and_death_point", BackupTests::death);
        tests.add("offline_restore_rewrites_player_file", BackupTests::offlineRestore);
        tests.add("invbackup_commands_save_and_restore", BackupTests::commands);
    }

    private static void captureAndRestore(GameTestHelper helper) {
        TestCleanup cleanup = TestCleanup.attach(helper);
        TestPlayer player = TestPlayer.join(helper);
        cleanup.onFinish(() -> InventoryBackups.deleteAll(player.id()));
        player.give(0, new ItemStack(Items.DIAMOND, 9));
        player.player().getInventory().setItem(36 + 3, new ItemStack(Items.IRON_HELMET));
        player.player().getEnderChestInventory().setItem(2, new ItemStack(Items.ENDER_PEARL, 4));
        player.player().setExperienceLevels(5);
        Path file =
                InventoryBackups.snapshot(player.player(), "manual", "gametest").orElse(null);
        Check.notNull(helper, file, "snapshot file");
        player.player().getInventory().clearContent();
        player.player().getEnderChestInventory().clearContent();
        player.player().setExperienceLevels(0);
        InventorySnapshot snapshot =
                InventoryBackups.load(file, player.player().registryAccess()).orElse(null);
        Check.notNull(helper, snapshot, "loaded snapshot");
        Check.equal(helper, "manual", snapshot.reason(), "snapshot reason");
        snapshot.applyInventory(player.player());
        snapshot.applyEnderChest(player.player());
        Check.equal(helper, 9, player.countOf(Items.DIAMOND), "diamonds restored");
        Check.isTrue(helper, player.player().getInventory().getItem(36 + 3).is(Items.IRON_HELMET), "helmet restored");
        Check.isTrue(
                helper,
                player.player().getEnderChestInventory().getItem(2).is(Items.ENDER_PEARL),
                "ender chest restored");
        Check.equal(helper, 5, player.player().experienceLevel, "xp restored");
        helper.succeed();
    }

    private static void retention(GameTestHelper helper) {
        TestCleanup cleanup = TestCleanup.attach(helper);
        AMUConfig.InventoryBackup config = AMUConfig.get().admin.inventoryBackup;
        int originalMax = config.maxPerPlayer;
        int originalDeaths = config.maxDeathsPerPlayer;
        config.maxPerPlayer = 2;
        config.maxDeathsPerPlayer = 1;
        cleanup.onFinish(() -> {
            config.maxPerPlayer = originalMax;
            config.maxDeathsPerPlayer = originalDeaths;
        });
        TestPlayer player = TestPlayer.join(helper);
        cleanup.onFinish(() -> InventoryBackups.deleteAll(player.id()));
        for (int i = 0; i < 4; i++) {
            InventoryBackups.snapshot(player.player(), "manual", "n" + i);
        }
        InventoryBackups.snapshot(player.player(), "death", "");
        InventoryBackups.snapshot(player.player(), "death", "");
        List<Path> files = InventoryBackups.list(player.id());
        long deaths = files.stream().filter(InventoryBackups::isDeathFile).count();
        Check.equal(helper, 1L, deaths, "death snapshots retained");
        Check.equal(helper, 2L, files.size() - deaths, "non-death snapshots retained");
        helper.succeed();
    }

    private static void death(GameTestHelper helper) {
        TestCleanup cleanup = TestCleanup.attach(helper);
        TestPlayer player = TestPlayer.join(helper);
        cleanup.onFinish(() -> InventoryBackups.deleteAll(player.id()));
        player.give(0, new ItemStack(Items.GOLD_INGOT, 2));
        ServerEvents.onDeath(player.player());
        Check.notNull(helper, player.data().lastDeath(), "death point recorded");
        Check.equal(
                helper,
                player.player().blockPosition(),
                player.data().lastDeath().pos(),
                "death point position");
        Check.equal(helper, 1, player.data().teleportHistory().size(), "death pushed to history");
        List<Path> files = InventoryBackups.list(player.id());
        Check.equal(helper, 1, files.size(), "one snapshot after death");
        Check.isTrue(helper, InventoryBackups.isDeathFile(files.get(0)), "snapshot flagged as death");
        helper.succeed();
    }

    private static void offlineRestore(GameTestHelper helper) {
        TestCleanup cleanup = TestCleanup.attach(helper);
        TestPlayer player = TestPlayer.join(helper);
        cleanup.onFinish(() -> InventoryBackups.deleteAll(player.id()));
        player.give(4, new ItemStack(Items.NETHERITE_INGOT, 3));
        player.give(39, new ItemStack(Items.IRON_HELMET));
        player.give(40, new ItemStack(Items.SHIELD));
        player.player().getEnderChestInventory().setItem(0, new ItemStack(Items.SHULKER_SHELL, 2));
        Path file =
                InventoryBackups.snapshot(player.player(), "manual", "offline").orElseThrow();
        InventorySnapshot snapshot =
                InventoryBackups.load(file, player.player().registryAccess()).orElseThrow();
        player.player().getInventory().clearContent();
        player.player().getEnderChestInventory().clearContent();
        player.server().getPlayerList().saveAll();
        Check.isTrue(
                helper,
                InventoryBackups.restoreOffline(player.server(), player.id(), snapshot, true, true),
                "offline restore reported success");
        Path dat = player.server().getWorldPath(LevelResource.PLAYER_DATA_DIR).resolve(player.id() + ".dat");
        try {
            CompoundTag tag = NbtIo.readCompressed(dat, NbtAccounter.unlimitedHeap());
            Check.equal(
                    helper, 1, tag.getListOrEmpty("Inventory").size(), "inventory entries written to the player file");
            Check.equal(
                    helper,
                    1,
                    tag.getListOrEmpty("EnderItems").size(),
                    "ender chest entries written to the player file");
            player.player()
                    .load(net.minecraft.world.level.storage.TagValueInput.create(
                            net.minecraft.util.ProblemReporter.DISCARDING,
                            player.player().registryAccess(),
                            tag));
            Check.equal(
                    helper,
                    3,
                    player.countOf(Items.NETHERITE_INGOT),
                    "Restored main inventory loads through vanilla serialization");
            Check.isTrue(
                    helper,
                    player.player().getInventory().getItem(39).is(Items.IRON_HELMET),
                    "Restored armor loads from equipment record");
            Check.isTrue(
                    helper,
                    player.player().getInventory().getItem(40).is(Items.SHIELD),
                    "Restored offhand loads from equipment record");
        } catch (IOException e) {
            helper.fail("could not read the player file: " + e.getMessage());
            return;
        }
        helper.succeed();
    }

    private static void commands(GameTestHelper helper) {
        TestCleanup cleanup = TestCleanup.attach(helper);
        TestPlayer admin = TestPlayer.join(helper);
        admin.op();
        TestPlayer target = TestPlayer.join(helper);
        cleanup.onFinish(() -> InventoryBackups.deleteAll(target.id()));
        target.give(0, new ItemStack(Items.COPPER_INGOT, 6));
        admin.run("invbackup save @a[name=" + target.name() + "] before");
        Check.equal(helper, 1, InventoryBackups.list(target.id()).size(), "/invbackup save wrote a snapshot");
        target.player().getInventory().clearContent();
        admin.run("invbackup restore @a[name=" + target.name() + "] 1");
        Check.equal(helper, 6, target.countOf(Items.COPPER_INGOT), "/invbackup restore returned the items");
        Check.equal(helper, 2, InventoryBackups.list(target.id()).size(), "restore took a pre_restore snapshot first");
        helper.succeed();
    }
}
