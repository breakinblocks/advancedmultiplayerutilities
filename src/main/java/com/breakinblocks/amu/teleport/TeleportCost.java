package com.breakinblocks.amu.teleport;

import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.util.Translations;
import java.util.Optional;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IChatComponent;

public final class TeleportCost {
    private TeleportCost() {}

    public static Optional<IChatComponent> check(EntityPlayerMP player, AMUConfig.Timed config) {
        int xp = config.costXp(player);
        if (xp > 0 && player.experienceLevel < xp) {
            return Optional.of(Translations.translatable("amu.teleport.cost_xp", xp));
        }
        Optional<Item> item = config.costItem();
        if (item.isPresent() && count(player, item.get()) < config.costItemCount) {
            return Optional.of(Translations.translatable(
                    "amu.teleport.cost_item", config.costItemCount, new ItemStack(item.get()).func_151000_E()));
        }
        return Optional.empty();
    }

    public static void charge(EntityPlayerMP player, AMUConfig.Timed config) {
        int xp = config.costXp(player);
        if (xp > 0) {
            player.addExperienceLevel(-xp);
        }
        Optional<Item> item = config.costItem();
        if (item.isPresent()) {
            int remaining = config.costItemCount;
            for (int slot = 0; slot < player.inventory.getSizeInventory() && remaining > 0; slot++) {
                ItemStack stack = player.inventory.getStackInSlot(slot);
                if (stack != null && stack.getItem() == item.get()) {
                    int take = Math.min(remaining, stack.stackSize);
                    stack.stackSize -= take;
                    if (stack.stackSize <= 0) {
                        player.inventory.setInventorySlotContents(slot, null);
                    }
                    remaining -= take;
                }
            }
            player.inventory.markDirty();
            player.inventoryContainer.detectAndSendChanges();
        }
    }

    private static int count(EntityPlayerMP player, Item item) {
        int total = 0;
        for (int slot = 0; slot < player.inventory.getSizeInventory(); slot++) {
            ItemStack stack = player.inventory.getStackInSlot(slot);
            if (stack != null && stack.getItem() == item) {
                total += stack.stackSize;
            }
        }
        return total;
    }
}
