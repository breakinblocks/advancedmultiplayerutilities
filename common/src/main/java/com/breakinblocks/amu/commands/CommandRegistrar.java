package com.breakinblocks.amu.commands;

import com.breakinblocks.amu.AMU;
import com.breakinblocks.amu.config.AMUConfig;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;

import java.util.ArrayList;
import java.util.List;

public final class CommandRegistrar {
    private CommandRegistrar() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        AMUConfig config = AMUConfig.get();
        LiteralArgumentBuilder<CommandSourceStack> namespace = Commands.literal(AMU.MOD_ID);
        List<LiteralArgumentBuilder<CommandSourceStack>> registered = new ArrayList<>();
        for (AMUCommand command : AMUCommands.all()) {
            if (!command.enabled()) {
                continue;
            }
            for (LiteralArgumentBuilder<CommandSourceStack> builder : command.build()) {
                if (config.registerToNamespace) {
                    namespace.then(builder);
                    registered.add(builder);
                } else {
                    dispatcher.register(builder);
                }
            }
        }
        if (config.registerToNamespace) {
            if (config.registerAliasAsWellAsNamespace) {
                registered.forEach(dispatcher::register);
            }
            dispatcher.register(namespace);
        }
    }
}
