package com.breakinblocks.amu.data;

import com.breakinblocks.amu.integration.Permissions;
import com.breakinblocks.amu.util.ItemNbt;
import com.breakinblocks.amu.util.TimeFormat;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public final class Kit {
    private final String name;
    private final List<ItemStack> items;
    private final long cooldown;
    private final boolean autoGrant;

    public Kit(String name, Collection<ItemStack> items, long cooldown, boolean autoGrant) {
        this.name = name;
        this.items = List.copyOf(items);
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

    public CompoundTag write(HolderLookup.Provider provider) {
        CompoundTag tag = new CompoundTag();
        ListTag list = new ListTag();
        items.forEach(stack -> list.add(ItemNbt.write(stack, provider)));
        tag.put("items", list);
        tag.putLong("cooldown", cooldown);
        tag.putBoolean("auto_grant", autoGrant);
        return tag;
    }

    public static Kit read(String name, CompoundTag tag, HolderLookup.Provider provider) {
        List<ItemStack> items = new ArrayList<>();
        ListTag list = tag.getListOrEmpty("items");
        for (int i = 0; i < list.size(); i++) {
            items.add(ItemNbt.read(provider, list.getCompoundOrEmpty(i)));
        }
        return new Kit(name, items, tag.getLongOr("cooldown", 0L), tag.getBooleanOr("auto_grant", false));
    }

    public boolean playerCanClaim(@Nullable ServerPlayer player) {
        return player == null
                || player.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER)
                || hasPermissionNode(player, name);
    }

    public static boolean hasPermissionNode(ServerPlayer player, String kitName) {
        return Permissions.getBool(player, false, "amu.give_me_kit." + kitName);
    }

    public void giveTo(ServerPlayer player, PlayerData data, boolean throwOnCooldown) throws CommandSyntaxException {
        giveTo(player, data, throwOnCooldown, false);
    }

    public void giveTo(ServerPlayer player, PlayerData data, boolean throwOnCooldown, boolean ignoreCooldown)
            throws CommandSyntaxException {
        long now = System.currentTimeMillis();
        if (!ignoreCooldown && onCooldown(player, data, now, throwOnCooldown)) {
            return;
        }
        for (ItemStack stack : items) {
            ItemStack copy = stack.copy();
            if (!player.getInventory().add(copy)) {
                ItemEntity dropped = player.drop(copy, false, Prediction.SERVER_ONLY);
                if (dropped != null) {
                    dropped.setNoPickUpDelay();
                    dropped.setTarget(player.getUUID());
                }
            }
        }
        if (cooldown != 0L) {
            data.setKitUseTime(name, now);
        }
    }

    private boolean onCooldown(ServerPlayer player, PlayerData data, long now, boolean throwOnCooldown)
            throws CommandSyntaxException {
        if (cooldown == 0L) {
            return false;
        }
        long lastUsed = data.kitUseTime(name);
        if (cooldown < 0L) {
            if (lastUsed == 0L) {
                return false;
            }
            if (throwOnCooldown) {
                throw KitManager.ONE_TIME_ONLY.create(
                        name, player.getGameProfile().name());
            }
            return true;
        }
        long elapsed = (now - lastUsed) / 1000L;
        if (elapsed < cooldown) {
            if (throwOnCooldown) {
                throw KitManager.ON_COOLDOWN.create(name, TimeFormat.pretty(cooldown - elapsed));
            }
            return true;
        }
        return false;
    }
}
