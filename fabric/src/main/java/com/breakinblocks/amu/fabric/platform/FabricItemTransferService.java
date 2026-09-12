package com.breakinblocks.amu.fabric.platform;

import com.breakinblocks.amu.platform.ItemTransferService;
import com.breakinblocks.amu.util.ContainerTransfer;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

public final class FabricItemTransferService implements ItemTransferService {
    @Override
    public boolean hasInventory(Level level, BlockPos pos, Direction side) {
        return ItemStorage.SIDED.find(level, pos, side) != null || ContainerTransfer.find(level, pos) != null;
    }

    @Override
    public List<ItemStack> getItems(Level level, BlockPos pos, Direction side) {
        Storage<ItemVariant> storage = ItemStorage.SIDED.find(level, pos, side);
        if (storage == null) {
            Container container = ContainerTransfer.find(level, pos);
            return container == null ? List.of() : ContainerTransfer.items(container, side);
        }
        List<ItemStack> items = new ArrayList<>();
        try (Transaction transaction = Transaction.openOuter()) {
            for (StorageView<ItemVariant> view : storage.iterable(transaction)) {
                if (!view.isResourceBlank() && view.getAmount() > 0) {
                    long remaining = view.getAmount();
                    ItemVariant variant = view.getResource();
                    int max = variant.getItem().getMaxStackSize();
                    while (remaining > 0) {
                        int count = (int) Math.min(max, remaining);
                        items.add(variant.toStack(count));
                        remaining -= count;
                    }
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
        Storage<ItemVariant> storage = ItemStorage.SIDED.find(level, pos, side);
        if (storage == null) {
            Container container = ContainerTransfer.find(level, pos);
            return container != null && ContainerTransfer.insertAll(items, container, side, simulate);
        }
        try (Transaction transaction = Transaction.openOuter()) {
            for (ItemStack stack : items) {
                long inserted = storage.insert(ItemVariant.of(stack), stack.getCount(), transaction);
                if (inserted < stack.getCount()) {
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
