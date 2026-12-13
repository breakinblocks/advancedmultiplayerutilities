package com.breakinblocks.amu.commands.misc;

import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.config.AMUConfig;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

public final class HatCommand implements AMUCommand {
    public HatCommand() {}

    @Override
    public boolean enabled() {
        return AMUConfig.get().misc.hat.enabled;
    }

    @Override
    public List<LiteralArgumentBuilder<CommandSourceStack>> build() {
        return List.of(Commands.literal("hat")
                .requires(source -> source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
                .executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    ItemStack head = player.getItemBySlot(EquipmentSlot.HEAD);
                    ItemStack hand = player.getItemBySlot(EquipmentSlot.MAINHAND);
                    player.setItemSlot(EquipmentSlot.HEAD, hand);
                    player.setItemSlot(EquipmentSlot.MAINHAND, head);
                    player.inventoryMenu.broadcastChanges();
                    return 1;
                }));
    }
}
