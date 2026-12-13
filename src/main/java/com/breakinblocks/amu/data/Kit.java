package com.breakinblocks.amu.data;

import com.breakinblocks.amu.integration.Permissions;
import com.breakinblocks.amu.util.TimeFormat;
import com.breakinblocks.amu.util.Translations;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.common.util.Constants;

public final class Kit {
    private final String name;
    private final List<ItemStack> items;
    private final long cooldown;
    private final boolean autoGrant;

    public Kit(String name, Collection<ItemStack> items, long cooldown, boolean autoGrant) {
        this.name = name;
        this.items = Collections.unmodifiableList(new ArrayList<>(items));
        this.cooldown = cooldown;
        this.autoGrant = autoGrant;
    }

    public String name() {
        return name;
    }

    public List<ItemStack> items() {
        return items;
    }

    public long cooldown() {
        return cooldown;
    }

    public boolean autoGrant() {
        return autoGrant;
    }

    public boolean oneTime() {
        return cooldown < 0L;
    }

    public Kit withCooldown(long newCooldown) {
        return new Kit(name, items, newCooldown, autoGrant);
    }

    public Kit withAutoGrant(boolean newAutoGrant) {
        return new Kit(name, items, cooldown, newAutoGrant);
    }

    public NBTTagCompound write() {
        NBTTagCompound tag = new NBTTagCompound();
        NBTTagList list = new NBTTagList();
        for (ItemStack stack : items) {
            list.appendTag(stack.writeToNBT(new NBTTagCompound()));
        }
        tag.setTag("items", list);
        tag.setLong("cooldown", cooldown);
        tag.setBoolean("auto_grant", autoGrant);
        return tag;
    }

    public static Kit read(String name, NBTTagCompound tag) {
        List<ItemStack> items = new ArrayList<>();
        NBTTagList list = tag.getTagList("items", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < list.tagCount(); i++) {
            ItemStack stack = ItemStack.loadItemStackFromNBT(list.getCompoundTagAt(i));
            if (stack != null && stack.stackSize > 0) {
                items.add(stack);
            }
        }
        return new Kit(name, items, tag.getLong("cooldown"), tag.getBoolean("auto_grant"));
    }

    public boolean playerCanClaim(@Nullable EntityPlayerMP player) {
        return player == null || player.canCommandSenderUseCommand(2, "kit") || hasPermissionNode(player, name);
    }

    public static boolean hasPermissionNode(EntityPlayerMP player, String kitName) {
        return Permissions.getBool(player, false, "amu.give_me_kit." + kitName);
    }

    public void giveTo(EntityPlayerMP player, PlayerData data, boolean throwOnCooldown) throws KitException {
        giveTo(player, data, throwOnCooldown, false);
    }

    public void giveTo(EntityPlayerMP player, PlayerData data, boolean throwOnCooldown, boolean ignoreCooldown)
            throws KitException {
        long now = System.currentTimeMillis();
        if (!ignoreCooldown && onCooldown(player, data, now, throwOnCooldown)) {
            return;
        }
        for (ItemStack stack : items) {
            ItemStack copy = stack.copy();
            if (!player.inventory.addItemStackToInventory(copy)) {
                EntityItem dropped = player.dropPlayerItemWithRandomChoice(copy, false);
                if (dropped != null) {
                    dropped.delayBeforeCanPickup = 0;
                    dropped.func_145797_a(player.getCommandSenderName());
                }
            }
        }
        player.inventoryContainer.detectAndSendChanges();
        if (cooldown != 0L) {
            data.setKitUseTime(name, now);
        }
    }

    private boolean onCooldown(EntityPlayerMP player, PlayerData data, long now, boolean throwOnCooldown)
            throws KitException {
        if (cooldown == 0L) {
            return false;
        }
        long lastUsed = data.kitUseTime(name);
        if (cooldown < 0L) {
            if (lastUsed == 0L) {
                return false;
            }
            if (throwOnCooldown) {
                throw new KitException(
                        Translations.translatable("amu.kit.one_time_only", name, player.getCommandSenderName()));
            }
            return true;
        }
        long elapsed = (now - lastUsed) / 1000L;
        if (elapsed < cooldown) {
            if (throwOnCooldown) {
                throw new KitException(
                        Translations.translatable("amu.kit.on_cooldown", name, TimeFormat.pretty(cooldown - elapsed)));
            }
            return true;
        }
        return false;
    }
}
