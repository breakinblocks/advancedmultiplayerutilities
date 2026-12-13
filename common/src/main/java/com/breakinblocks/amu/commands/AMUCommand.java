package com.breakinblocks.amu.commands;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;

public interface AMUCommand {
    boolean enabled();

    List<LiteralArgumentBuilder<CommandSourceStack>> build();
}
