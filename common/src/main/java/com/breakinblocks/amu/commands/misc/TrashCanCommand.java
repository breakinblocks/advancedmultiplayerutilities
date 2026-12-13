package com.breakinblocks.amu.commands.misc;

import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.util.Translations;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;

public final class TrashCanCommand implements AMUCommand {
    public TrashCanCommand() {}

    @Override
    public boolean enabled() {
        return AMUConfig.get().misc.trashcan.enabled;
    }

    @Override
    public List<LiteralArgumentBuilder<CommandSourceStack>> build() {
        return List.of(Commands.literal("trashcan").executes(ctx -> {
            ServerPlayer player = ctx.getSource().getPlayerOrException();
            player.openMenu(new SimpleMenuProvider(
                    (id, inventory, p) ->
                            new ChestMenu(MenuType.GENERIC_9x4, id, inventory, new SimpleContainer(36), 4),
                    Translations.translatable("amu.trashcan.title")));
            return 1;
        }));
    }
}
