package com.breakinblocks.amu.commands.cheat;

import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.util.Translations;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;

public final class InventoryCommands implements AMUCommand {
    public InventoryCommands() {}

    @Override
    public boolean enabled() {
        return AMUConfig.get().admin.invsee.enabled || AMUConfig.get().misc.enderchest.enabled;
    }

    @Override
    public List<LiteralArgumentBuilder<CommandSourceStack>> build() {
        List<LiteralArgumentBuilder<CommandSourceStack>> builders = new ArrayList<>();
        if (AMUConfig.get().admin.invsee.enabled) {
            builders.add(Commands.literal("invsee")
                    .requires(source -> source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
                    .then(Commands.argument("player", EntityArgument.player())
                            .executes(context -> invsee(
                                    context.getSource().getPlayerOrException(),
                                    EntityArgument.getPlayer(context, "player")))));
        }
        if (AMUConfig.get().misc.enderchest.enabled) {
            builders.add(Commands.literal("enderchest")
                    .executes(context ->
                            enderChest(context.getSource(), context.getSource().getPlayerOrException()))
                    .then(Commands.argument("player", EntityArgument.player())
                            .requires(source -> source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
                            .executes(context ->
                                    enderChest(context.getSource(), EntityArgument.getPlayer(context, "player")))));
        }
        return builders;
    }

    private static int invsee(ServerPlayer viewer, ServerPlayer target) {
        PlayerInventoryView view = new PlayerInventoryView(target);
        viewer.openMenu(new SimpleMenuProvider(
                (id, inventory, player) -> new ChestMenu(MenuType.GENERIC_9x5, id, inventory, view, 5),
                target.getDisplayName()));
        return 1;
    }

    private static int enderChest(CommandSourceStack source, ServerPlayer target) {
        ServerPlayer viewer = source.getPlayer();
        if (viewer == null) {
            source.sendFailure(Translations.translatable("amu.enderchest.unable"));
            return 0;
        }
        MutableComponent title = Translations.translatable("container.enderchest");
        if (!viewer.getUUID().equals(target.getUUID())) {
            title.append(" × ").append(target.getDisplayName());
        }
        viewer.openMenu(new SimpleMenuProvider(
                (id, inventory, player) -> ChestMenu.threeRows(id, inventory, target.getEnderChestInventory()), title));
        return 1;
    }
}
