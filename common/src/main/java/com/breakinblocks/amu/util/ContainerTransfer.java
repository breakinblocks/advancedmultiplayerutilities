package com.breakinblocks.amu.util;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import org.jetbrains.annotations.Nullable;

public final class ContainerTransfer {
    private ContainerTransfer() {}

    @Nullable
    public static Container find(Level level, BlockPos pos) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity == null) {
            return null;
        }
        return HopperBlockEntity.getContainerAt(level, pos);
    }

    public static List<ItemStack> items(Container container, Direction side) {
        List<ItemStack> items = new ArrayList<>();
        for (int slot : slots(container, side)) {
            ItemStack stack = container.getItem(slot);
            if (!stack.isEmpty()) {
                items.add(stack);
            }
        }
        return items;
    }

    public static boolean insertAll(List<ItemStack> items, Container container, Direction side, boolean simulate) {
        List<ItemStack> working = new ArrayList<>();
        int[] slots = slots(container, side);
        ItemStack[] contents = new ItemStack[container.getContainerSize()];
        for (int i = 0; i < contents.length; i++) {
            contents[i] = container.getItem(i).copy();
        }
        for (ItemStack item : items) {
            ItemStack remaining = item.copy();
            for (int slot : slots) {
                if (remaining.isEmpty()) {
                    break;
                }
                if (container instanceof WorldlyContainer worldly
                        && !worldly.canPlaceItemThroughFace(slot, remaining, side)) {
                    continue;
                }
                if (!container.canPlaceItem(slot, remaining)) {
                    continue;
                }
                ItemStack existing = contents[slot];
                int limit = Math.min(container.getMaxStackSize(), remaining.getMaxStackSize());
                if (existing.isEmpty()) {
                    int moved = Math.min(limit, remaining.getCount());
                    contents[slot] = ContainerTransfer.withCount(remaining, moved);
                    remaining.shrink(moved);
                } else if (ItemStack.isSameItemSameTags(existing, remaining) && existing.getCount() < limit) {
                    int moved = Math.min(limit - existing.getCount(), remaining.getCount());
                    existing.grow(moved);
                    remaining.shrink(moved);
                }
            }
            if (!remaining.isEmpty()) {
                return false;
            }
            working.add(item);
        }
        if (!simulate) {
            for (int i = 0; i < contents.length; i++) {
                container.setItem(i, contents[i]);
            }
            container.setChanged();
        }
        return true;
    }

    public static ItemStack withCount(ItemStack stack, int count) {
        ItemStack copy = stack.copy();
        copy.setCount(count);
        return copy;
    }

    private static int[] slots(Container container, Direction side) {
        if (container instanceof WorldlyContainer worldly) {
            return worldly.getSlotsForFace(side);
        }
        int[] slots = new int[container.getContainerSize()];
        for (int i = 0; i < slots.length; i++) {
            slots[i] = i;
        }
        return slots;
    }
}
