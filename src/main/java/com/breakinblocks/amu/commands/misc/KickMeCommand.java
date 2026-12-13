package com.breakinblocks.amu.commands.misc;

import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.commands.AMUCommandBase;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.util.Translations;
import java.util.Collections;
import java.util.List;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommand;
import net.minecraft.command.ICommandSender;
import net.minecraft.server.MinecraftServer;

public final class KickMeCommand implements AMUCommand {
    @Override
    public boolean enabled() {
        return AMUConfig.get().misc.kickme.enabled;
    }

    @Override
    public List<ICommand> build() {
        return Collections.singletonList(new AMUCommandBase("kickme", 0) {
            @Override
            protected void run(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
                requirePlayer(sender)
                        .playerNetServerHandler
                        .kickPlayerFromServer(Translations.text("amu.kickme.message"));
            }
        });
    }
}
