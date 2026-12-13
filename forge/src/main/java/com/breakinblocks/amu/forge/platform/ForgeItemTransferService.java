package com.breakinblocks.amu.forge.platform;

import com.breakinblocks.amu.platform.ItemTransferService;
import com.breakinblocks.amu.util.ContainerTransfer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.IItemHandlerModifiable;
import org.jetbrains.annotations.Nullable;

public final class ForgeItemTransferService implements ItemTransferService {
    @Nullable
    private static IItemHandler handler(Level level, BlockPos pos, Direction side) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity == null) {
            return null;
        }
        return blockEntity
                .getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, side)
                .resolve()
                .orElse(null);
    }

    @Override
    public boolean hasInventory(Level level, BlockPos pos, Direction side) {
        return handler(level, pos, side) != null || ContainerTransfer.find(level, pos) != null;
    }

    @Override
    public List<ItemStack> getItems(Level level, BlockPos pos, Direction side) {
        IItemHandler handler = handler(level, pos, side);
        if (handler == null) {
            Container container = ContainerTransfer.find(level, pos);
            return container == null ? List.of() : ContainerTransfer.items(container, side);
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

    @Override
    public boolean canInsertAll(List<ItemStack> items, Level level, BlockPos pos, Direction side) {
        return insert(items, level, pos, side, true);
    }

    @Override
    public boolean insertAll(List<ItemStack> items, Level level, BlockPos pos, Direction side) {
        return insert(items, level, pos, side, false);
    }

    private static boolean insert(List<ItemStack> items, Level level, BlockPos pos, Direction side, boolean simulate) {
        IItemHandler handler = handler(level, pos, side);
        if (handler == null) {
            Container container = ContainerTransfer.find(level, pos);
            return container != null && ContainerTransfer.insertAll(items, container, side, simulate);
        }
        return insert(handler, items, simulate);
    }

    static boolean insert(IItemHandler handler, List<ItemStack> items, boolean simulate) {
        if (!(handler instanceof IItemHandlerModifiable modifiable)) {
            return false;
        }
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
                if ((!current.isEmpty() && !ItemStack.isSameItemSameTags(current, stack))
                        || !handler.isItemValid(slot, stack)) {
                    continue;
                }
                int reserved = current.getCount() - original.get(slot).getCount();
                int requested = Math.min(stack.getMaxStackSize(), remaining + reserved);
                ItemStack rejected = handler.insertItem(slot, ContainerTransfer.withCount(stack, requested), true);
                int accepted = Math.min(remaining, requested - rejected.getCount() - reserved);
                accepted = Math.min(
                        accepted, Math.min(handler.getSlotLimit(slot), stack.getMaxStackSize()) - current.getCount());
                if (accepted > 0) {
                    planned.set(slot, ContainerTransfer.withCount(stack, current.getCount() + accepted));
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
                        && !handler.insertItem(slot, ContainerTransfer.withCount(planned.get(slot), added), false)
                                .isEmpty()) {
                    return false;
                }
            }
            for (int slot = 0; slot < handler.getSlots(); slot++) {
                if (!ItemStack.matches(planned.get(slot), handler.getStackInSlot(slot))) {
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

    @Override
    public boolean supportsAtomicInsertion(Level level, BlockPos pos, Direction side) {
        IItemHandler handler = handler(level, pos, side);
        return handler == null || handler instanceof IItemHandlerModifiable;
    }
}
