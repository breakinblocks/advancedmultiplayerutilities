package com.breakinblocks.amu.commands;

import java.util.List;
import net.minecraft.command.ICommand;

public interface AMUCommand {
    boolean enabled();

    List<ICommand> build();
}
