package com.breakinblocks.amu.commands.cheat;

import com.breakinblocks.amu.util.Players;
import javax.annotation.Nullable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;

public final class PlayerInventoryView implements IInventory {
    private final EntityPlayerMP target;

    public PlayerInventoryView(EntityPlayerMP target) {
        this.target = target;
    }

    private boolean active() {
        return target.isEntityAlive()
                && !target.isDead
                && Players.byUuid(target.mcServer, target.getUniqueID()) == target;
    }

    private static boolean blocked(int index) {
        return index >= 4 && index < 9;
    }

    private static int slot(int index) {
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
    public int getSizeInventory() {
        return 45;
    }

    @Override
    @Nullable
    public ItemStack getStackInSlot(int index) {
        int slot = !active() || blocked(index) ? -1 : slot(index);
        return slot == -1 ? null : target.inventory.getStackInSlot(slot);
    }

    @Override
    @Nullable
    public ItemStack decrStackSize(int index, int count) {
        int slot = !active() || blocked(index) ? -1 : slot(index);
        return slot == -1 ? null : target.inventory.decrStackSize(slot, count);
    }

    @Override
    @Nullable
    public ItemStack getStackInSlotOnClosing(int index) {
        int slot = !active() || blocked(index) ? -1 : slot(index);
        return slot == -1 ? null : target.inventory.getStackInSlotOnClosing(slot);
    }

    @Override
    public void setInventorySlotContents(int index, @Nullable ItemStack stack) {
        int slot = !active() || blocked(index) ? -1 : slot(index);
        if (slot != -1) {
            target.inventory.setInventorySlotContents(slot, stack);
            markDirty();
        }
    }

    @Override
    public String getInventoryName() {
        return target.getDisplayName();
    }

    @Override
    public boolean hasCustomInventoryName() {
        return true;
    }

    @Override
    public int getInventoryStackLimit() {
        return target.inventory.getInventoryStackLimit();
    }

    @Override
    public void markDirty() {
        if (!active()) {
            return;
        }
        target.inventory.markDirty();
        target.openContainer.detectAndSendChanges();
    }

    @Override
    public boolean isUseableByPlayer(EntityPlayer player) {
        return active();
    }

    @Override
    public void openInventory() {}

    @Override
    public void closeInventory() {}

    @Override
    public boolean isItemValidForSlot(int index, ItemStack stack) {
        int slot = !active() || blocked(index) ? -1 : slot(index);
        return slot != -1 && target.inventory.isItemValidForSlot(slot, stack);
    }
}
