package com.breakinblocks.amu.teleport;

import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.util.Translations;
import java.util.Optional;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.ITextComponent;

public final class TeleportCost {
    private TeleportCost() {}

    public static Optional<ITextComponent> check(EntityPlayerMP player, AMUConfig.Timed config) {
        int xp = config.costXp(player);
        if (xp > 0 && player.experienceLevel < xp) {
            return Optional.of(Translations.translatable("amu.teleport.cost_xp", xp));
        }
        Optional<Item> item = config.costItem();
        if (item.isPresent() && count(player, item.get()) < config.costItemCount) {
            return Optional.of(Translations.translatable(
                    "amu.teleport.cost_item", config.costItemCount, new ItemStack(item.get()).getTextComponent()));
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
                if (stack.getItem() == item.get()) {
                    int take = Math.min(remaining, stack.getCount());
                    stack.shrink(take);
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
            if (stack.getItem() == item) {
                total += stack.getCount();
            }
        }
        return total;
    }
}
