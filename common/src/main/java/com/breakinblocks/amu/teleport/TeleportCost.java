package com.breakinblocks.amu.teleport;

import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.util.Translations;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class TeleportCost {
    private TeleportCost() {}

    public static Optional<Component> check(ServerPlayer player, AMUConfig.Timed config) {
        int xp = config.costXp(player);
        if (xp > 0 && player.experienceLevel < xp) {
            return Optional.of(Translations.translatable("amu.teleport.cost_xp", xp));
        }
        Optional<Item> item = config.costItem();
        if (item.isPresent() && count(player, item.get()) < config.costItemCount) {
            return Optional.of(Translations.translatable(
                    "amu.teleport.cost_item", config.costItemCount, new ItemStack(item.get()).getHoverName()));
        }
        return Optional.empty();
    }

    public static void charge(ServerPlayer player, AMUConfig.Timed config) {
        int xp = config.costXp(player);
        if (xp > 0) {
            player.giveExperienceLevels(-xp);
        }
        Optional<Item> item = config.costItem();
        if (item.isPresent()) {
            int remaining = config.costItemCount;
            for (int slot = 0; slot < player.getInventory().getContainerSize() && remaining > 0; slot++) {
                ItemStack stack = player.getInventory().getItem(slot);
                if (stack.is(item.get())) {
                    int take = Math.min(remaining, stack.getCount());
                    stack.shrink(take);
                    remaining -= take;
                }
            }
            player.getInventory().setChanged();
        }
    }

    private static int count(ServerPlayer player, Item item) {
        int total = 0;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.is(item)) {
                total += stack.getCount();
            }
        }
        return total;
    }
}
