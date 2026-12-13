package com.breakinblocks.amu.util;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityHopper;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.IItemHandlerModifiable;

public final class ContainerTransfer {
    private ContainerTransfer() {}

    public static ItemStack withCount(ItemStack stack, int count) {
        ItemStack copy = stack.copy();
        copy.setCount(count);
        return copy;
    }

    public static boolean sameItem(ItemStack a, ItemStack b) {
        return ItemStack.areItemsEqual(a, b) && ItemStack.areItemStackTagsEqual(a, b);
    }

    @Nullable
    public static IItemHandler handler(World world, BlockPos pos, EnumFacing side) {
        TileEntity tile = world.getTileEntity(pos);
        if (tile == null || !tile.hasCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, side)) {
            return null;
        }
        return tile.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, side);
    }

    @Nullable
    public static IInventory find(World world, BlockPos pos) {
        if (world.getTileEntity(pos) == null) {
            return null;
        }
        return TileEntityHopper.getInventoryAtPosition(world, pos.getX(), pos.getY(), pos.getZ());
    }

    public static boolean hasInventory(World world, BlockPos pos, EnumFacing side) {
        return handler(world, pos, side) != null || find(world, pos) != null;
    }

    public static boolean supportsAtomicInsertion(World world, BlockPos pos, EnumFacing side) {
        IItemHandler handler = handler(world, pos, side);
        return handler == null || handler instanceof IItemHandlerModifiable;
    }

    public static List<ItemStack> getItems(World world, BlockPos pos, EnumFacing side) {
        IItemHandler handler = handler(world, pos, side);
        if (handler == null) {
            IInventory inventory = find(world, pos);
            return inventory == null ? Collections.<ItemStack>emptyList() : items(inventory, side);
        }
        List<ItemStack> items = new ArrayList<>();
        for (int slot = 0; slot < handler.getSlots(); slot++) {
            ItemStack stack = handler.getStackInSlot(slot);
            if (!stack.isEmpty()) {
                items.add(stack);
            }
        }
        return items;
    }

    public static boolean canInsertAll(List<ItemStack> items, World world, BlockPos pos, EnumFacing side) {
        return insert(items, world, pos, side, true);
    }

    public static boolean insertAll(List<ItemStack> items, World world, BlockPos pos, EnumFacing side) {
        return insert(items, world, pos, side, false);
    }

    private static boolean insert(List<ItemStack> items, World world, BlockPos pos, EnumFacing side, boolean simulate) {
        IItemHandler handler = handler(world, pos, side);
        if (handler == null) {
            IInventory inventory = find(world, pos);
            return inventory != null && insertAll(items, inventory, side, simulate);
        }
        return insert(handler, items, simulate);
    }

    public static boolean insert(IItemHandler handler, List<ItemStack> items, boolean simulate) {
        if (!(handler instanceof IItemHandlerModifiable)) {
            return false;
        }
        IItemHandlerModifiable modifiable = (IItemHandlerModifiable) handler;
        List<ItemStack> original = new ArrayList<>();
        List<ItemStack> planned = new ArrayList<>();
        for (int slot = 0; slot < handler.getSlots(); slot++) {
            original.add(handler.getStackInSlot(slot).copy());
            planned.add(handler.getStackInSlot(slot).copy());
        }
        for (ItemStack stack : items) {
            int remaining = stack.getCount();
            for (int slot = 0; slot < handler.getSlots() && remaining > 0; slot++) {
                ItemStack current = planned.get(slot);
                if ((!current.isEmpty() && !sameItem(current, stack)) || !handler.isItemValid(slot, stack)) {
                    continue;
                }
                int reserved = current.getCount() - original.get(slot).getCount();
                int requested = Math.min(stack.getMaxStackSize(), remaining + reserved);
                ItemStack rejected = handler.insertItem(slot, withCount(stack, requested), true);
                int accepted = Math.min(remaining, requested - rejected.getCount() - reserved);
                accepted = Math.min(
                        accepted, Math.min(handler.getSlotLimit(slot), stack.getMaxStackSize()) - current.getCount());
                if (accepted > 0) {
                    planned.set(slot, withCount(stack, current.getCount() + accepted));
                    remaining -= accepted;
                }
            }
            if (remaining > 0) {
                return false;
            }
        }
        if (simulate) {
            return true;
        }
        boolean complete = false;
        try {
            for (int slot = 0; slot < handler.getSlots(); slot++) {
                int added = planned.get(slot).getCount() - original.get(slot).getCount();
                if (added > 0
                        && !handler.insertItem(slot, withCount(planned.get(slot), added), false)
                                .isEmpty()) {
                    return false;
                }
            }
            for (int slot = 0; slot < handler.getSlots(); slot++) {
                if (!ItemStack.areItemStacksEqual(planned.get(slot), handler.getStackInSlot(slot))) {
                    return false;
                }
            }
            complete = true;
            return true;
        } finally {
            if (!complete) {
                for (int slot = 0; slot < handler.getSlots(); slot++) {
                    modifiable.setStackInSlot(slot, original.get(slot).copy());
                }
            }
        }
    }

    public static List<ItemStack> items(IInventory inventory, EnumFacing side) {
        List<ItemStack> items = new ArrayList<>();
        for (int slot : slots(inventory, side)) {
            ItemStack stack = inventory.getStackInSlot(slot);
            if (!stack.isEmpty()) {
                items.add(stack);
            }
        }
        return items;
    }

    public static boolean insertAll(List<ItemStack> items, IInventory inventory, EnumFacing side, boolean simulate) {
        int[] slots = slots(inventory, side);
        ItemStack[] contents = new ItemStack[inventory.getSizeInventory()];
        for (int i = 0; i < contents.length; i++) {
            contents[i] = inventory.getStackInSlot(i).copy();
        }
        for (ItemStack item : items) {
            ItemStack remaining = item.copy();
            for (int slot : slots) {
                if (remaining.isEmpty()) {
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
                if (existing.isEmpty()) {
                    int moved = Math.min(limit, remaining.getCount());
                    contents[slot] = withCount(remaining, moved);
                    remaining.shrink(moved);
                } else if (sameItem(existing, remaining) && existing.getCount() < limit) {
                    int moved = Math.min(limit - existing.getCount(), remaining.getCount());
                    existing.grow(moved);
                    remaining.shrink(moved);
                }
            }
            if (!remaining.isEmpty()) {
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

    private static int[] slots(IInventory inventory, EnumFacing side) {
        if (inventory instanceof ISidedInventory) {
            return ((ISidedInventory) inventory).getSlotsForFace(side);
        }
        int[] slots = new int[inventory.getSizeInventory()];
        for (int i = 0; i < slots.length; i++) {
            slots[i] = i;
        }
        return slots;
    }
}
