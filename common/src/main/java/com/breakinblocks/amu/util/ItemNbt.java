package com.breakinblocks.amu.util;

import com.mojang.serialization.Dynamic;
import net.minecraft.SharedConstants;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.util.datafix.fixes.References;
import net.minecraft.world.item.ItemStack;

public final class ItemNbt {
    private ItemNbt() {}

    public static CompoundTag write(ItemStack stack, HolderLookup.Provider provider) {
        CompoundTag tag = (CompoundTag) ItemStack.OPTIONAL_CODEC
                .encodeStart(provider.createSerializationContext(NbtOps.INSTANCE), stack)
                .getOrThrow();
        if (!stack.isEmpty()) {
            tag.putInt(
                    "DataVersion",
                    SharedConstants.getCurrentVersion().dataVersion().version());
        }
        return tag;
    }

    public static ItemStack read(HolderLookup.Provider provider, CompoundTag tag) {
        if (tag.isEmpty()) {
            return ItemStack.EMPTY;
        }
        int current = SharedConstants.getCurrentVersion().dataVersion().version();
        int saved = tag.getIntOr("DataVersion", 3955);
        if (saved > current) {
            throw new IllegalArgumentException("Item data was saved by a newer Minecraft version");
        }
        if (saved < current) {
            tag = (CompoundTag) DataFixers.getDataFixer()
                    .update(References.ITEM_STACK, new Dynamic<>(NbtOps.INSTANCE, tag), saved, current)
                    .getValue();
        }
        return ItemStack.OPTIONAL_CODEC
                .parse(provider.createSerializationContext(NbtOps.INSTANCE), tag)
                .getOrThrow();
    }
}
