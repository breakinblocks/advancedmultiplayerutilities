package com.breakinblocks.amu.util;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntityHopper;
import net.minecraft.world.World;

public final class ContainerTransfer {
    private ContainerTransfer() {}

    public static ItemStack withCount(ItemStack stack, int count) {
        ItemStack copy = stack.copy();
        copy.stackSize = count;
        return copy;
    }

    public static boolean sameItem(ItemStack a, ItemStack b) {
        return a.isItemEqual(b) && ItemStack.areItemStackTagsEqual(a, b);
    }

    @Nullable
    public static IInventory find(World world, int x, int y, int z) {
        if (world.getTileEntity(x, y, z) == null) {
            return null;
        }
        return TileEntityHopper.func_145893_b(world, x, y, z);
    }

    public static boolean hasInventory(World world, int x, int y, int z, int side) {
        return find(world, x, y, z) != null;
    }

    public static boolean supportsAtomicInsertion(World world, int x, int y, int z, int side) {
        return true;
    }

    public static List<ItemStack> getItems(World world, int x, int y, int z, int side) {
        IInventory inventory = find(world, x, y, z);
        return inventory == null ? Collections.<ItemStack>emptyList() : items(inventory, side);
    }

    public static boolean canInsertAll(List<ItemStack> items, World world, int x, int y, int z, int side) {
        IInventory inventory = find(world, x, y, z);
        return inventory != null && insertAll(items, inventory, side, true);
    }

    public static boolean insertAll(List<ItemStack> items, World world, int x, int y, int z, int side) {
        IInventory inventory = find(world, x, y, z);
        return inventory != null && insertAll(items, inventory, side, false);
    }

    public static List<ItemStack> items(IInventory inventory, int side) {
        List<ItemStack> items = new ArrayList<>();
        for (int slot : slots(inventory, side)) {
            ItemStack stack = inventory.getStackInSlot(slot);
            if (stack != null && stack.stackSize > 0) {
                items.add(stack);
            }
        }
        return items;
    }

    public static boolean insertAll(List<ItemStack> items, IInventory inventory, int side, boolean simulate) {
        int[] slots = slots(inventory, side);
        ItemStack[] contents = new ItemStack[inventory.getSizeInventory()];
        for (int i = 0; i < contents.length; i++) {
            ItemStack stack = inventory.getStackInSlot(i);
            contents[i] = stack == null ? null : stack.copy();
        }
        for (ItemStack item : items) {
            ItemStack remaining = item.copy();
            for (int slot : slots) {
                if (remaining.stackSize <= 0) {
                    break;
                }
                if (inventory instanceof ISidedInventory
                        && !((ISidedInventory) inventory).canInsertItem(slot, remaining, side)) {
                    continue;
                }
                if (!inventory.isItemValidForSlot(slot, remaining)) {
                    continue;
                }
                ItemStack existing = contents[slot];
                int limit = Math.min(inventory.getInventoryStackLimit(), remaining.getMaxStackSize());
                if (existing == null) {
                    int moved = Math.min(limit, remaining.stackSize);
                    contents[slot] = withCount(remaining, moved);
                    remaining.stackSize -= moved;
                } else if (sameItem(existing, remaining) && existing.stackSize < limit) {
                    int moved = Math.min(limit - existing.stackSize, remaining.stackSize);
                    existing.stackSize += moved;
                    remaining.stackSize -= moved;
                }
            }
            if (remaining.stackSize > 0) {
                return false;
            }
        }
        if (!simulate) {
            for (int i = 0; i < contents.length; i++) {
                inventory.setInventorySlotContents(i, contents[i]);
            }
            inventory.markDirty();
        }
        return true;
    }

    private static int[] slots(IInventory inventory, int side) {
        if (inventory instanceof ISidedInventory) {
            return ((ISidedInventory) inventory).getAccessibleSlotsFromSide(side);
        }
        int[] slots = new int[inventory.getSizeInventory()];
        for (int i = 0; i < slots.length; i++) {
            slots[i] = i;
        }
        return slots;
    }
}
