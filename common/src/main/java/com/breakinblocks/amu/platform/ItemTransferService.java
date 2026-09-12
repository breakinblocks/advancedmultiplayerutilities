package com.breakinblocks.amu.platform;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.List;

public interface ItemTransferService {
    default boolean supportsAtomicInsertion(Level level, BlockPos pos, Direction side) {
        return true;
    }

    boolean hasInventory(Level level, BlockPos pos, Direction side);

    List<ItemStack> getItems(Level level, BlockPos pos, Direction side);

    boolean canInsertAll(List<ItemStack> items, Level level, BlockPos pos, Direction side);

    boolean insertAll(List<ItemStack> items, Level level, BlockPos pos, Direction side);
}
