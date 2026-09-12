package com.breakinblocks.amu.commands.social;

import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.social.Motd;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;

import java.util.List;

public final class MotdCommand implements AMUCommand {
    public MotdCommand() {
    }

    @Override
    public boolean enabled() {
        return AMUConfig.get().misc.motd.enabled;
    }

    @Override
    public List<LiteralArgumentBuilder<CommandSourceStack>> build() {
        return List.of(Commands.literal("motd").executes(ctx -> {
            Motd.send(ctx.getSource().getPlayerOrException());
            return 1;
        }));
    }
}
