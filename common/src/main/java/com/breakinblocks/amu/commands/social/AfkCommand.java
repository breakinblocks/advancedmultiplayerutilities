package com.breakinblocks.amu.commands.social;

import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.social.AfkTracker;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;

import java.util.List;

public final class AfkCommand implements AMUCommand {
    public AfkCommand() {
    }

    @Override
    public boolean enabled() {
        return AMUConfig.get().misc.afk.enabled;
    }

    @Override
    public List<LiteralArgumentBuilder<CommandSourceStack>> build() {
        return List.of(Commands.literal("afk").executes(ctx -> {
            AfkTracker.toggle(ctx.getSource().getPlayerOrException());
            return 1;
        }));
    }
}
