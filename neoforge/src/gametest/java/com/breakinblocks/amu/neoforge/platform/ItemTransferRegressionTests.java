package com.breakinblocks.amu.neoforge.platform;

import com.breakinblocks.amu.gametest.Check;
import java.util.List;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

public final class ItemTransferRegressionTests {
    public static void run(GameTestHelper helper) {
        ItemStackHandler handler = new ItemStackHandler(2) {
            @Override
            public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                if (slot == 1 && !simulate) {
                    return stack;
                }
                return super.insertItem(slot, stack, simulate);
            }
        };
        List<ItemStack> kit = List.of(new ItemStack(Items.DIAMOND, 64), new ItemStack(Items.GOLD_INGOT, 64));
        Check.isTrue(helper, NeoForgeItemTransferService.insert(handler, kit, true), "Kit passes handler simulation");
        Check.isFalse(
                helper,
                NeoForgeItemTransferService.insert(handler, kit, false),
                "Handler rejects second stack during commit");
        Check.isTrue(
                helper,
                handler.getStackInSlot(0).isEmpty() && handler.getStackInSlot(1).isEmpty(),
                "Failed commit rolls back previously inserted stack");
        ItemStackHandler stacking = new ItemStackHandler(1);
        stacking.setStackInSlot(0, new ItemStack(Items.DIAMOND, 32));
        List<ItemStack> split = List.of(new ItemStack(Items.DIAMOND, 16), new ItemStack(Items.DIAMOND, 16));
        Check.isTrue(
                helper,
                NeoForgeItemTransferService.insert(stacking, split, true),
                "Repeated item stacks simulate cumulatively");
        Check.equal(helper, 32, stacking.getStackInSlot(0).getCount(), "Simulation does not mutate target");
        Check.isTrue(helper, NeoForgeItemTransferService.insert(stacking, split, false), "Cumulative plan commits");
        Check.equal(helper, 64, stacking.getStackInSlot(0).getCount(), "Exact planned count inserted");
        IItemHandler irreversible = new IItemHandler() {
            public int getSlots() {
                return 1;
            }

            public ItemStack getStackInSlot(int slot) {
                return ItemStack.EMPTY;
            }

            public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                throw new AssertionError("Irreversible handler must never be mutated");
            }

            public ItemStack extractItem(int slot, int count, boolean simulate) {
                return ItemStack.EMPTY;
            }

            public int getSlotLimit(int slot) {
                return 64;
            }

            public boolean isItemValid(int slot, ItemStack stack) {
                return true;
            }
        };
        Check.isFalse(
                helper,
                NeoForgeItemTransferService.insert(irreversible, kit, false),
                "Handler without rollback support is rejected safely");
        helper.succeed();
    }
}
