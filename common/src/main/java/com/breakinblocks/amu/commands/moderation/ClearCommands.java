package com.breakinblocks.amu.commands.moderation;

import com.breakinblocks.amu.backup.InventoryBackups;
import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.util.Translations;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

public final class ClearCommands implements AMUCommand {
    @Override
    public boolean enabled() {
        return AMUConfig.get().admin.clear.enabled;
    }

    @Override
    public List<LiteralArgumentBuilder<CommandSourceStack>> build() {
        return List.of(
                Commands.literal("clearinv")
                        .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx ->
                                        clearInventory(ctx.getSource(), EntityArgument.getPlayer(ctx, "player")))),
                Commands.literal("clearground")
                        .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
                        .executes(ctx -> clearGround(ctx.getSource(), 64))
                        .then(Commands.argument("radius", IntegerArgument.integer(1, 512))
                                .executes(ctx ->
                                        clearGround(ctx.getSource(), IntegerArgument.getInteger(ctx, "radius")))));
    }

    private static int clearInventory(CommandSourceStack source, ServerPlayer target) {
        InventoryBackups.snapshot(target, "pre_restore", "");
        int removed = 0;
        for (int slot = 0; slot < target.getInventory().getContainerSize(); slot++) {
            ItemStack stack = target.getInventory().getItem(slot);
            if (!stack.isEmpty()) {
                removed++;
            }
        }
        target.getInventory().clearContent();
        target.inventoryMenu.broadcastChanges();
        target.sendSystemMessage(
                Translations.translatable("amu.clear.inventory_cleared_by_admin")
                        .withStyle(ChatFormatting.RED),
                false);
        int count = removed;
        source.sendSuccess(
                () -> Translations.translatable("amu.clear.inventory_cleared", target.getDisplayName(), count), true);
        return count;
    }

    private static int clearGround(CommandSourceStack source, int radius) {
        AABB box = new AABB(source.getPosition(), source.getPosition()).inflate(radius);
        List<ItemEntity> items = source.getLevel().getEntitiesOfClass(ItemEntity.class, box);
        items.forEach(ItemEntity::discard);
        int count = items.size();
        source.sendSuccess(() -> Translations.translatable("amu.clear.ground_cleared", count, radius), true);
        return count;
    }
}
