package com.breakinblocks.amu.commands.moderation;

import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.commands.AMUCommandBase;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.util.Translations;
import java.util.Collections;
import java.util.List;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommand;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.EnumChatFormatting;

public final class CommandSpyCommand implements AMUCommand {
    @Override
    public boolean enabled() {
        return AMUConfig.get().admin.commandspy.enabled;
    }

    @Override
    public List<ICommand> build() {
        return Collections.singletonList(new AMUCommandBase("commandspy", 2) {
            @Override
            protected void run(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
                EntityPlayerMP player = requirePlayer(sender);
                PlayerDataStore.getOrCreate(player).ifPresent(data -> {
                    boolean enabled = !data.commandSpy();
                    data.setCommandSpy(enabled);
                    reply(
                            player,
                            Translations.translatable(enabled ? "amu.commandspy.enabled" : "amu.commandspy.disabled"),
                            EnumChatFormatting.GRAY);
                });
            }
        });
    }
}
