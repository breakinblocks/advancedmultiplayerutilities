package com.breakinblocks.amu.neoforge.platform;

import com.breakinblocks.amu.gametest.Check;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

public final class ItemTransferRegressionTests {
    public static void run(GameTestHelper helper) {
        AtomicBoolean reject = new AtomicBoolean(false);
        ItemStacksResourceHandler handler = new ItemStacksResourceHandler(2) {
            @Override
            public int insert(int slot, ItemResource resource, int amount, TransactionContext transaction) {
                return slot == 1 && reject.get() ? 0 : super.insert(slot, resource, amount, transaction);
            }
        };
        var kit = List.of(new ItemStack(Items.DIAMOND, 64), new ItemStack(Items.GOLD_INGOT, 64));
        Check.isTrue(helper, NeoForgeItemTransferService.insert(handler, kit, true), "Kit passes complete simulation");
        Check.equal(helper, 0L, handler.getAmountAsLong(0), "Simulation rolls back");
        reject.set(true);
        Check.isFalse(
                helper, NeoForgeItemTransferService.insert(handler, kit, false), "Second stack rejected during commit");
        Check.equal(helper, 0L, handler.getAmountAsLong(0), "Failed transaction rolls back first stack");
        var stacking = new ItemStacksResourceHandler(1);
        stacking.set(0, ItemResource.of(Items.DIAMOND), 32);
        var split = List.of(new ItemStack(Items.DIAMOND, 16), new ItemStack(Items.DIAMOND, 16));
        Check.isTrue(
                helper,
                NeoForgeItemTransferService.insert(stacking, split, true),
                "Repeated stacks simulate cumulatively");
        Check.equal(helper, 32L, stacking.getAmountAsLong(0), "Simulation preserves count");
        Check.isTrue(
                helper, NeoForgeItemTransferService.insert(stacking, split, false), "Cumulative insertion commits");
        Check.equal(helper, 64L, stacking.getAmountAsLong(0), "Exact count committed");
        helper.succeed();
    }
}
