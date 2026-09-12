package com.breakinblocks.amu.commands.moderation;

import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.commands.AMUCommandBase;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.moderation.VanishManager;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommand;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;

import java.util.Collections;
import java.util.List;

public final class VanishCommand implements AMUCommand {
    @Override
    public boolean enabled() {
        return AMUConfig.get().admin.vanish.enabled;
    }

    @Override
    public List<ICommand> build() {
        return Collections.singletonList(new AMUCommandBase("vanish", 2) {
            @Override
            protected void run(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
                EntityPlayerMP player = requirePlayer(sender);
                VanishManager.setVanished(player, !VanishManager.isVanished(player.getUniqueID()));
            }
        });
    }
}
