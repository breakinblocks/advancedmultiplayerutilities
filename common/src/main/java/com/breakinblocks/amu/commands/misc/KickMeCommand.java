package com.breakinblocks.amu.commands.misc;

import com.breakinblocks.amu.util.Translations;
import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.config.AMUConfig;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

public final class KickMeCommand implements AMUCommand {
    public KickMeCommand() {
    }

    @Override
    public boolean enabled() {
        return AMUConfig.get().misc.kickme.enabled;
    }

    @Override
    public List<LiteralArgumentBuilder<CommandSourceStack>> build() {
        return List.of(Commands.literal("kickme").executes(ctx -> {
            ServerPlayer player = ctx.getSource().getPlayerOrException();
            player.connection.disconnect(Translations.translatable("amu.kickme.message"));
            return 1;
        }));
    }
}
