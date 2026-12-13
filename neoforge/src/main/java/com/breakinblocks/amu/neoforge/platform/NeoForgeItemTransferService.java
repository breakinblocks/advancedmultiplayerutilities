package com.breakinblocks.amu.neoforge.platform;

import com.breakinblocks.amu.platform.ItemTransferService;
import com.breakinblocks.amu.util.ContainerTransfer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

public final class NeoForgeItemTransferService implements ItemTransferService {
    @Override
    public boolean hasInventory(Level level, BlockPos pos, Direction side) {
        return level.getCapability(Capabilities.Item.BLOCK, pos, side) != null
                || ContainerTransfer.find(level, pos) != null;
    }

    @Override
    public List<ItemStack> getItems(Level level, BlockPos pos, Direction side) {
        ResourceHandler<ItemResource> handler = level.getCapability(Capabilities.Item.BLOCK, pos, side);
        if (handler == null) {
            Container container = ContainerTransfer.find(level, pos);
            return container == null ? List.of() : ContainerTransfer.items(container, side);
        }
        List<ItemStack> items = new ArrayList<>();
        for (int slot = 0; slot < handler.size(); slot++) {
            ItemResource resource = handler.getResource(slot);
            long remaining = handler.getAmountAsLong(slot);
            if (!resource.isEmpty()) {
                int max = resource.toStack().getMaxStackSize();
                while (remaining > 0) {
                    int count = (int) Math.min(max, remaining);
                    items.add(resource.toStack(count));
                    remaining -= count;
                }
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
        ResourceHandler<ItemResource> handler = level.getCapability(Capabilities.Item.BLOCK, pos, side);
        if (handler == null) {
            Container container = ContainerTransfer.find(level, pos);
            return container != null && ContainerTransfer.insertAll(items, container, side, simulate);
        }
        return insert(handler, items, simulate);
    }

    static boolean insert(ResourceHandler<ItemResource> handler, List<ItemStack> items, boolean simulate) {
        try (Transaction transaction = Transaction.openRoot()) {
            for (ItemStack stack : items) {
                if (!stack.isEmpty()
                        && handler.insert(ItemResource.of(stack), stack.getCount(), transaction) != stack.getCount()) {
                    return false;
                }
            }
            if (!simulate) {
                transaction.commit();
            }
            return true;
        }
    }
}
