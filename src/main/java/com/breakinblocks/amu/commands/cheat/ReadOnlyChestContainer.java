package com.breakinblocks.amu.commands.cheat;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.ContainerChest;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

public final class ReadOnlyChestContainer extends ContainerChest {
    public ReadOnlyChestContainer(IInventory playerInventory, IInventory chestInventory) {
        super(playerInventory, chestInventory);
    }

    @Override
    public ItemStack slotClick(int slotId, int clickedButton, int mode, EntityPlayer player) {
        return null;
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        return null;
    }

    @Override
    public boolean canDragIntoSlot(Slot slot) {
        return false;
    }

    @Override
    public boolean func_94530_a(ItemStack stack, Slot slot) {
        return false;
    }
}
