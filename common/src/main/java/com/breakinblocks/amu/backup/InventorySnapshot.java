package com.breakinblocks.amu.backup;

import com.breakinblocks.amu.util.ItemNbt;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public final class InventorySnapshot {
    public static final int MAIN_SIZE = 36;
    public static final int ARMOR_SIZE = 4;

    private final long time;
    private final String reason;
    private final String label;
    private final String playerName;
    private final String dimension;
    private final int x;
    private final int y;
    private final int z;
    private final List<ItemStack> main;
    private final List<ItemStack> armor;
    private final ItemStack offhand;
    private final List<ItemStack> enderChest;
    private final int xpLevel;
    private final float xpProgress;
    private final int xpTotal;

    private InventorySnapshot(
            long time,
            String reason,
            String label,
            String playerName,
            String dimension,
            int x,
            int y,
            int z,
            List<ItemStack> main,
            List<ItemStack> armor,
            ItemStack offhand,
            List<ItemStack> enderChest,
            int xpLevel,
            float xpProgress,
            int xpTotal) {
        this.time = time;
        this.reason = reason;
        this.label = label;
        this.playerName = playerName;
        this.dimension = dimension;
        this.x = x;
        this.y = y;
        this.z = z;
        this.main = main;
        this.armor = armor;
        this.offhand = offhand;
        this.enderChest = enderChest;
        this.xpLevel = xpLevel;
        this.xpProgress = xpProgress;
        this.xpTotal = xpTotal;
    }

    public static InventorySnapshot capture(ServerPlayer player, String reason, String label) {
        return capture(player, reason, label, System.currentTimeMillis());
    }

    public static InventorySnapshot capture(ServerPlayer player, String reason, String label, long time) {
        List<ItemStack> main = new ArrayList<>();
        for (int i = 0; i < MAIN_SIZE; i++) {
            main.add(player.getInventory().getItem(i).copy());
        }
        List<ItemStack> armor = new ArrayList<>();
        for (int i = 0; i < ARMOR_SIZE; i++) {
            armor.add(player.getInventory().getItem(36 + i).copy());
        }
        List<ItemStack> ender = new ArrayList<>();
        for (int i = 0; i < player.getEnderChestInventory().getContainerSize(); i++) {
            ender.add(player.getEnderChestInventory().getItem(i).copy());
        }
        return new InventorySnapshot(
                time,
                reason,
                label,
                player.getGameProfile().name(),
                player.level().dimension().identifier().toString(),
                player.getBlockX(),
                player.getBlockY(),
                player.getBlockZ(),
                main,
                armor,
                player.getInventory().getItem(40).copy(),
                ender,
                player.experienceLevel,
                player.experienceProgress,
                player.totalExperience);
    }

    public long time() {
        return time;
    }

    public String reason() {
        return reason;
    }

    public String label() {
        return label;
    }

    public String playerName() {
        return playerName;
    }

    public String dimension() {
        return dimension;
    }

    public String position() {
        return x + " " + y + " " + z;
    }

    public List<ItemStack> main() {
        return main;
    }

    public List<ItemStack> armor() {
        return armor;
    }

    public ItemStack offhand() {
        return offhand;
    }

    public List<ItemStack> enderChest() {
        return enderChest;
    }

    public int xpLevel() {
        return xpLevel;
    }

    public float xpProgress() {
        return xpProgress;
    }

    public int xpTotal() {
        return xpTotal;
    }

    public boolean isDeath() {
        return "death".equals(reason);
    }

    public int itemCount() {
        int count = 0;
        for (ItemStack stack : main) {
            if (!stack.isEmpty()) {
                count++;
            }
        }
        for (ItemStack stack : armor) {
            if (!stack.isEmpty()) {
                count++;
            }
        }
        return offhand.isEmpty() ? count : count + 1;
    }

    public int enderItemCount() {
        int count = 0;
        for (ItemStack stack : enderChest) {
            if (!stack.isEmpty()) {
                count++;
            }
        }
        return count;
    }

    public String fileName() {
        String safeLabel = label == null || label.isBlank() ? "" : "-" + label.replaceAll("[^A-Za-z0-9_-]", "_");
        return time + "-" + reason + safeLabel + ".dat";
    }

    public void applyInventory(ServerPlayer player) {
        for (int i = 0; i < MAIN_SIZE; i++) {
            player.getInventory().setItem(i, i < main.size() ? main.get(i).copy() : ItemStack.EMPTY);
        }
        for (int i = 0; i < ARMOR_SIZE; i++) {
            player.getInventory()
                    .setItem(36 + i, i < armor.size() ? armor.get(i).copy() : ItemStack.EMPTY);
        }
        player.getInventory().setItem(40, offhand.copy());
        player.experienceLevel = xpLevel;
        player.experienceProgress = xpProgress;
        player.totalExperience = xpTotal;
        player.getInventory().setChanged();
        player.inventoryMenu.broadcastChanges();
        player.giveExperiencePoints(0);
    }

    public void applyEnderChest(ServerPlayer player) {
        int size = player.getEnderChestInventory().getContainerSize();
        for (int i = 0; i < size; i++) {
            player.getEnderChestInventory()
                    .setItem(i, i < enderChest.size() ? enderChest.get(i).copy() : ItemStack.EMPTY);
        }
        player.getEnderChestInventory().setChanged();
    }

    public CompoundTag write(HolderLookup.Provider provider) {
        CompoundTag tag = new CompoundTag();
        tag.putLong("time", time);
        tag.putString("reason", reason);
        tag.putString("label", label == null ? "" : label);
        tag.putString("player_name", playerName);
        tag.putString("dimension", dimension);
        tag.putInt("x", x);
        tag.putInt("y", y);
        tag.putInt("z", z);
        tag.put("main", writeList(main, provider));
        tag.put("armor", writeList(armor, provider));
        tag.put("offhand", ItemNbt.write(offhand, provider));
        tag.put("ender_chest", writeList(enderChest, provider));
        tag.putInt("xp_level", xpLevel);
        tag.putFloat("xp_progress", xpProgress);
        tag.putInt("xp_total", xpTotal);
        return tag;
    }

    public static InventorySnapshot read(CompoundTag tag, HolderLookup.Provider provider) {
        return new InventorySnapshot(
                tag.getLongOr("time", 0L),
                tag.getStringOr("reason", ""),
                tag.getStringOr("label", ""),
                tag.getStringOr("player_name", ""),
                tag.getStringOr("dimension", ""),
                tag.getIntOr("x", 0),
                tag.getIntOr("y", 0),
                tag.getIntOr("z", 0),
                readList(tag.getListOrEmpty("main"), provider),
                readList(tag.getListOrEmpty("armor"), provider),
                ItemNbt.read(provider, tag.getCompoundOrEmpty("offhand")),
                readList(tag.getListOrEmpty("ender_chest"), provider),
                tag.getIntOr("xp_level", 0),
                tag.getFloatOr("xp_progress", 0.0F),
                tag.getIntOr("xp_total", 0));
    }

    private static ListTag writeList(List<ItemStack> stacks, HolderLookup.Provider provider) {
        ListTag list = new ListTag();
        for (ItemStack stack : stacks) {
            list.add(ItemNbt.write(stack, provider));
        }
        return list;
    }

    private static List<ItemStack> readList(ListTag list, HolderLookup.Provider provider) {
        List<ItemStack> stacks = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            stacks.add(ItemNbt.read(provider, list.getCompoundOrEmpty(i)));
        }
        return stacks;
    }

    public ListTag vanillaInventoryTag(HolderLookup.Provider provider) {
        ListTag list = new ListTag();
        for (int slot = 0; slot < MAIN_SIZE && slot < main.size(); slot++) {
            ItemStack stack = main.get(slot);
            if (!stack.isEmpty()) {
                CompoundTag entry = ItemNbt.write(stack, provider);
                entry.putByte("Slot", (byte) slot);
                list.add(entry);
            }
        }
        return list;
    }

    public CompoundTag vanillaEquipmentTag(HolderLookup.Provider provider) {
        CompoundTag equipment = new CompoundTag();
        String[] slots = {"feet", "legs", "chest", "head"};
        for (int i = 0; i < ARMOR_SIZE && i < armor.size(); i++) {
            if (!armor.get(i).isEmpty()) {
                equipment.put(slots[i], ItemNbt.write(armor.get(i), provider));
            }
        }
        if (!offhand.isEmpty()) {
            equipment.put("offhand", ItemNbt.write(offhand, provider));
        }
        return equipment;
    }

    public ListTag vanillaEnderTag(HolderLookup.Provider provider) {
        ListTag list = new ListTag();
        for (int slot = 0; slot < enderChest.size(); slot++) {
            ItemStack stack = enderChest.get(slot);
            if (!stack.isEmpty()) {
                CompoundTag entry = new CompoundTag();
                entry.putByte("Slot", (byte) slot);
                list.add(entry.merge(ItemNbt.write(stack, provider)));
            }
        }
        return list;
    }
}
