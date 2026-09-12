package com.breakinblocks.amu.commands;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;

import java.util.List;

public interface AMUCommand {
    boolean enabled();

    List<LiteralArgumentBuilder<CommandSourceStack>> build();
}
