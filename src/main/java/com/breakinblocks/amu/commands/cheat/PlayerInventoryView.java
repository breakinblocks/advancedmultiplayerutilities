package com.breakinblocks.amu.commands.cheat;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.ITextComponent;

public final class PlayerInventoryView implements IInventory {
    private final EntityPlayerMP target;

    public PlayerInventoryView(EntityPlayerMP target) {
        this.target = target;
    }

    private boolean active() {
        return target.isEntityAlive()
                && !target.isDead
                && target.getServer().getPlayerList().getPlayerByUUID(target.getUniqueID()) == target;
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
    public int getSizeInventory() {
        return 45;
    }

    @Override
    public boolean isEmpty() {
        return !active() || target.inventory.isEmpty();
    }

    @Override
    public ItemStack getStackInSlot(int index) {
        int slot = !active() || blocked(index) ? -1 : slot(index);
        return slot == -1 ? ItemStack.EMPTY : target.inventory.getStackInSlot(slot);
    }

    @Override
    public ItemStack decrStackSize(int index, int count) {
        int slot = !active() || blocked(index) ? -1 : slot(index);
        return slot == -1 ? ItemStack.EMPTY : target.inventory.decrStackSize(slot, count);
    }

    @Override
    public ItemStack removeStackFromSlot(int index) {
        int slot = !active() || blocked(index) ? -1 : slot(index);
        return slot == -1 ? ItemStack.EMPTY : target.inventory.removeStackFromSlot(slot);
    }

    @Override
    public void setInventorySlotContents(int index, ItemStack stack) {
        int slot = !active() || blocked(index) ? -1 : slot(index);
        if (slot != -1) {
            target.inventory.setInventorySlotContents(slot, stack);
            markDirty();
        }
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
    public boolean isUsableByPlayer(EntityPlayer player) {
        return active();
    }

    @Override
    public void openInventory(EntityPlayer player) {}

    @Override
    public void closeInventory(EntityPlayer player) {}

    @Override
    public boolean isItemValidForSlot(int index, ItemStack stack) {
        int slot = !active() || blocked(index) ? -1 : slot(index);
        return slot != -1 && target.inventory.isItemValidForSlot(slot, stack);
    }

    @Override
    public int getField(int id) {
        return 0;
    }

    @Override
    public void setField(int id, int value) {}

    @Override
    public int getFieldCount() {
        return 0;
    }

    @Override
    public void clear() {
        if (active()) {
            target.inventory.clear();
        }
    }

    @Override
    public String getName() {
        return target.getDisplayNameString();
    }

    @Override
    public boolean hasCustomName() {
        return true;
    }

    @Override
    public ITextComponent getDisplayName() {
        return target.getDisplayName();
    }
}
