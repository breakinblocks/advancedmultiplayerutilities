package com.breakinblocks.amu.commands.cheat;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class PlayerInventoryView implements Container {
    private final ServerPlayer target;

    public PlayerInventoryView(ServerPlayer target) {
        this.target = target;
    }

    private boolean active() {
        return target.isAlive()
                && !target.isRemoved()
                && target.level().getServer().getPlayerList().getPlayer(target.getUUID()) == target;
    }

    private static boolean blocked(int index) {
        return index >= 4 && index < 8;
    }

    private static int slot(int index) {
        if (index == 8) {
            return 40;
        }
        if (index >= 0 && index <= 3) {
            return 39 - index;
        }
        if (index >= 9 && index <= 35) {
            return index;
        }
        if (index >= 36 && index <= 44) {
            return index - 36;
        }
        return -1;
    }

    @Override
    public int getContainerSize() {
        return 45;
    }

    @Override
    public boolean isEmpty() {
        return !active() || target.getInventory().isEmpty();
    }

    @Override
    public ItemStack getItem(int index) {
        int slot = !active() || blocked(index) ? -1 : slot(index);
        return slot == -1 ? ItemStack.EMPTY : target.getInventory().getItem(slot);
    }

    @Override
    public ItemStack removeItem(int index, int count) {
        int slot = !active() || blocked(index) ? -1 : slot(index);
        return slot == -1 ? ItemStack.EMPTY : target.getInventory().removeItem(slot, count);
    }

    @Override
    public ItemStack removeItemNoUpdate(int index) {
        int slot = !active() || blocked(index) ? -1 : slot(index);
        return slot == -1 ? ItemStack.EMPTY : target.getInventory().removeItemNoUpdate(slot);
    }

    @Override
    public void setItem(int index, ItemStack stack) {
        int slot = !active() || blocked(index) ? -1 : slot(index);
        if (slot != -1) {
            target.getInventory().setItem(slot, stack);
            setChanged();
        }
    }

    @Override
    public int getMaxStackSize() {
        return target.getInventory().getMaxStackSize();
    }

    @Override
    public void setChanged() {
        if (!active()) {
            return;
        }
        target.getInventory().setChanged();
        target.containerMenu.broadcastChanges();
    }

    @Override
    public boolean stillValid(Player player) {
        return active();
    }

    @Override
    public boolean canPlaceItem(int index, ItemStack stack) {
        int slot = !active() || blocked(index) ? -1 : slot(index);
        return slot != -1 && target.getInventory().canPlaceItem(slot, stack);
    }

    @Override
    public void clearContent() {
        if (active()) {
            target.getInventory().clearContent();
        }
    }
}
