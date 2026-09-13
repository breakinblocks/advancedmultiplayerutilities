package com.breakinblocks.amu.commands;

import net.minecraft.command.ICommand;

import java.util.List;

public interface AMUCommand {
    boolean enabled();

    List<ICommand> build();
}
