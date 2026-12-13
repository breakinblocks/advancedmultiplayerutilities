package com.breakinblocks.amu.commands.misc;

import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.commands.AMUCommandBase;
import com.breakinblocks.amu.commands.cheat.InventoryCommands;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.util.Translations;
import java.util.Collections;
import java.util.List;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommand;
import net.minecraft.command.ICommandSender;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.server.MinecraftServer;

public final class TrashCanCommand implements AMUCommand {
    @Override
    public boolean enabled() {
        return AMUConfig.get().misc.trashcan.enabled;
    }

    @Override
    public List<ICommand> build() {
        return Collections.singletonList(new AMUCommandBase("trashcan", 0, "trash") {
            @Override
            protected void run(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
                InventoryCommands.openChest(
                        requirePlayer(sender),
                        new InventoryBasic("amu.trashcan.title", true, 36),
                        Translations.translatable("amu.trashcan.title"),
                        false);
            }
        });
    }
}
