package com.breakinblocks.amu.backup;

import com.breakinblocks.amu.util.Dimensions;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.NonNullList;
import net.minecraftforge.common.util.Constants;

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

    public static InventorySnapshot capture(EntityPlayerMP player, String reason, String label) {
        return capture(player, reason, label, System.currentTimeMillis());
    }

    public static InventorySnapshot capture(EntityPlayerMP player, String reason, String label, long time) {
        List<ItemStack> main = new ArrayList<>();
        for (int i = 0; i < MAIN_SIZE; i++) {
            main.add(player.inventory.mainInventory.get(i).copy());
        }
        List<ItemStack> armor = new ArrayList<>();
        for (int i = 0; i < ARMOR_SIZE; i++) {
            armor.add(player.inventory.armorInventory.get(i).copy());
        }
        List<ItemStack> ender = new ArrayList<>();
        for (int i = 0; i < player.getInventoryEnderChest().getSizeInventory(); i++) {
            ender.add(player.getInventoryEnderChest().getStackInSlot(i).copy());
        }
        return new InventorySnapshot(
                time,
                reason,
                label,
                player.getName(),
                Dimensions.name(player.dimension),
                player.getPosition().getX(),
                player.getPosition().getY(),
                player.getPosition().getZ(),
                main,
                armor,
                player.inventory.offHandInventory.get(0).copy(),
                ender,
                player.experienceLevel,
                player.experience,
                player.experienceTotal);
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
        String safeLabel = label == null || label.trim().isEmpty() ? "" : "-" + label.replaceAll("[^A-Za-z0-9_-]", "_");
        return time + "-" + reason + safeLabel + ".dat";
    }

    public void applyInventory(EntityPlayerMP player) {
        for (int i = 0; i < MAIN_SIZE; i++) {
            player.inventory.mainInventory.set(i, i < main.size() ? main.get(i).copy() : ItemStack.EMPTY);
        }
        for (int i = 0; i < ARMOR_SIZE; i++) {
            player.inventory.armorInventory.set(
                    i, i < armor.size() ? armor.get(i).copy() : ItemStack.EMPTY);
        }
        player.inventory.offHandInventory.set(0, offhand.copy());
        player.experienceLevel = xpLevel;
        player.experience = xpProgress;
        player.experienceTotal = xpTotal;
        player.inventory.markDirty();
        player.inventoryContainer.detectAndSendChanges();
        player.addExperience(0);
    }

    public void applyEnderChest(EntityPlayerMP player) {
        int size = player.getInventoryEnderChest().getSizeInventory();
        for (int i = 0; i < size; i++) {
            player.getInventoryEnderChest()
                    .setInventorySlotContents(
                            i, i < enderChest.size() ? enderChest.get(i).copy() : ItemStack.EMPTY);
        }
        player.getInventoryEnderChest().markDirty();
    }

    public NBTTagCompound write() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setLong("time", time);
        tag.setString("reason", reason);
        tag.setString("label", label == null ? "" : label);
        tag.setString("player_name", playerName);
        tag.setString("dimension", dimension);
        tag.setInteger("x", x);
        tag.setInteger("y", y);
        tag.setInteger("z", z);
        tag.setTag("main", writeList(main));
        tag.setTag("armor", writeList(armor));
        tag.setTag("offhand", offhand.writeToNBT(new NBTTagCompound()));
        tag.setTag("ender_chest", writeList(enderChest));
        tag.setInteger("xp_level", xpLevel);
        tag.setFloat("xp_progress", xpProgress);
        tag.setInteger("xp_total", xpTotal);
        return tag;
    }

    public static InventorySnapshot read(NBTTagCompound tag) {
        return new InventorySnapshot(
                tag.getLong("time"),
                tag.getString("reason"),
                tag.getString("label"),
                tag.getString("player_name"),
                tag.getString("dimension"),
                tag.getInteger("x"),
                tag.getInteger("y"),
                tag.getInteger("z"),
                readList(tag.getTagList("main", Constants.NBT.TAG_COMPOUND)),
                readList(tag.getTagList("armor", Constants.NBT.TAG_COMPOUND)),
                new ItemStack(tag.getCompoundTag("offhand")),
                readList(tag.getTagList("ender_chest", Constants.NBT.TAG_COMPOUND)),
                tag.getInteger("xp_level"),
                tag.getFloat("xp_progress"),
                tag.getInteger("xp_total"));
    }

    private static NBTTagList writeList(List<ItemStack> stacks) {
        NBTTagList list = new NBTTagList();
        for (ItemStack stack : stacks) {
            list.appendTag(stack.writeToNBT(new NBTTagCompound()));
        }
        return list;
    }

    private static List<ItemStack> readList(NBTTagList list) {
        List<ItemStack> stacks = new ArrayList<>();
        for (int i = 0; i < list.tagCount(); i++) {
            stacks.add(new ItemStack(list.getCompoundTagAt(i)));
        }
        return stacks;
    }

    public NBTTagList vanillaInventoryTag() {
        NBTTagList list = new NBTTagList();
        NonNullList<ItemStack> all = NonNullList.withSize(MAIN_SIZE + ARMOR_SIZE + 1, ItemStack.EMPTY);
        for (int i = 0; i < MAIN_SIZE && i < main.size(); i++) {
            all.set(i, main.get(i));
        }
        for (int i = 0; i < ARMOR_SIZE && i < armor.size(); i++) {
            all.set(MAIN_SIZE + i, armor.get(i));
        }
        all.set(MAIN_SIZE + ARMOR_SIZE, offhand);
        for (int slot = 0; slot < all.size(); slot++) {
            ItemStack stack = all.get(slot);
            if (!stack.isEmpty()) {
                NBTTagCompound entry = new NBTTagCompound();
                entry.setByte("Slot", (byte)
                        (slot < MAIN_SIZE ? slot : slot < MAIN_SIZE + ARMOR_SIZE ? 100 + (slot - MAIN_SIZE) : 150));
                list.appendTag(stack.writeToNBT(entry));
            }
        }
        return list;
    }

    public NBTTagList vanillaEnderTag() {
        NBTTagList list = new NBTTagList();
        for (int slot = 0; slot < enderChest.size(); slot++) {
            ItemStack stack = enderChest.get(slot);
            if (!stack.isEmpty()) {
                NBTTagCompound entry = new NBTTagCompound();
                entry.setByte("Slot", (byte) slot);
                list.appendTag(stack.writeToNBT(entry));
            }
        }
        return list;
    }
}
