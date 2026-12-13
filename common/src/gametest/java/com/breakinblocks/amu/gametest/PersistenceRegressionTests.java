package com.breakinblocks.amu.gametest;

import com.breakinblocks.amu.data.PlayerData;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.util.NbtFiles;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;

public final class PersistenceRegressionTests {
    static void register(TestRegistrar tests) {
        tests.add("item_nbt_migrates_1211_components", helper -> {
            CompoundTag legacy = new CompoundTag();
            legacy.putString("id", "minecraft:diamond_sword");
            legacy.putInt("count", 1);
            CompoundTag components = new CompoundTag();
            CompoundTag unbreakable = new CompoundTag();
            unbreakable.putBoolean("show_in_tooltip", true);
            components.put("minecraft:unbreakable", unbreakable);
            components.putString("minecraft:custom_name", "\"Legacy blade\"");
            legacy.put("components", components);
            var stack =
                    com.breakinblocks.amu.util.ItemNbt.read(helper.getLevel().registryAccess(), legacy);
            Check.isTrue(
                    helper, stack.is(net.minecraft.world.item.Items.DIAMOND_SWORD), "Legacy item identity preserved");
            Check.isTrue(
                    helper,
                    stack.has(net.minecraft.core.component.DataComponents.UNBREAKABLE),
                    "Legacy component migrated");
            Check.equal(
                    helper, "Legacy blade", stack.getHoverName().getString(), "Legacy JSON component name migrated");
            var saved = com.breakinblocks.amu.util.ItemNbt.write(
                    stack, helper.getLevel().registryAccess());
            Check.equal(
                    helper,
                    net.minecraft.SharedConstants.getCurrentVersion()
                            .dataVersion()
                            .version(),
                    saved.getIntOr("DataVersion", 0),
                    "New snapshots record their data version");
            helper.succeed();
        });
        tests.add("regression_nbt_recovery_and_failed_write", helper -> {
            Path file = PlayerDataStore.playerFile(UUID.randomUUID());
            Path backup = NbtFiles.backup(file);
            TestCleanup.attach(helper).onFinish(() -> {
                try {
                    Files.deleteIfExists(file);
                    Files.deleteIfExists(backup.resolve("blocked"));
                    Files.deleteIfExists(backup);
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            });
            try {
                CompoundTag first = new CompoundTag();
                first.putString("value", "retained");
                NbtFiles.save(file, first);
                CompoundTag second = new CompoundTag();
                second.putString("value", "latest");
                NbtFiles.save(file, second);
                Check.equal(
                        helper,
                        "retained",
                        NbtIo.readCompressed(backup, NbtAccounter.unlimitedHeap())
                                .getStringOr("value", ""),
                        "Previous valid record retained");
                Files.writeString(file, "interrupted write");
                NbtFiles.load(
                        file,
                        tag -> Check.equal(
                                helper, "retained", tag.getStringOr("value", ""), "Corrupt primary recovers backup"));
                Check.equal(
                        helper,
                        "retained",
                        NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap()).getStringOr("value", ""),
                        "Recovered primary is valid");
                Files.delete(backup);
                Files.createDirectory(backup);
                Files.writeString(backup.resolve("blocked"), "prevent replacement");
                boolean failed = false;
                try {
                    NbtFiles.save(file, second);
                } catch (IOException expected) {
                    failed = true;
                }
                Check.isTrue(helper, failed, "Induced backup replacement failure is reported");
                Check.equal(
                        helper,
                        "retained",
                        NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap()).getStringOr("value", ""),
                        "Failed write preserves primary");
                helper.succeed();
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        });
        tests.add("regression_player_backup_recovery_and_wipe", helper -> {
            UUID id = UUID.randomUUID();
            Path file = PlayerDataStore.playerFile(id);
            TestCleanup.attach(helper).onFinish(() -> PlayerDataStore.deleteFile(id));
            try {
                PlayerData data = new PlayerData(id, "recovery_test");
                data.setMuted(true);
                data.saveIfChanged();
                data.setVanished(true);
                data.saveIfChanged();
                Files.delete(file);
                Check.isTrue(helper, PlayerDataStore.hasFile(id), "Backup counts as existing player");
                Check.isTrue(
                        helper, PlayerDataStore.allKnownPlayers().contains(id), "Backup-only player is discoverable");
                PlayerData restored = new PlayerData(id, "recovery_test");
                restored.load();
                Check.isTrue(helper, restored.isMuted(), "Player recovers moderation state");
                PlayerDataStore.deleteFile(id);
                Check.isFalse(helper, PlayerDataStore.hasFile(id), "Wipe removes primary and backup");
                Files.writeString(file, "corrupt primary");
                Files.writeString(NbtFiles.backup(file), "corrupt backup");
                boolean refused = false;
                try {
                    new PlayerData(id, "recovery_test").load();
                } catch (IllegalStateException expected) {
                    refused = true;
                }
                Check.isTrue(helper, refused, "Unreadable records never load as defaults");
                Check.equal(helper, "corrupt primary", Files.readString(file), "Unreadable record preserved");
                helper.succeed();
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        });
    }
}
