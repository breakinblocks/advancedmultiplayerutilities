package com.breakinblocks.amu.commands;

import com.breakinblocks.amu.AMU;
import com.breakinblocks.amu.config.AMUConfig;
import net.minecraft.command.ICommand;
import net.minecraft.command.ICommandSender;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import net.minecraftforge.server.command.CommandTreeBase;

import java.util.ArrayList;
import java.util.List;

public final class CommandRegistrar {
    private CommandRegistrar() {
    }

    public static List<ICommand> collect() {
        List<ICommand> result = new ArrayList<>();
        for (AMUCommand command : AMUCommands.all()) {
            if (command.enabled()) {
                result.addAll(command.build());
            }
        }
        return result;
    }

    public static void register(FMLServerStartingEvent event) {
        AMUConfig config = AMUConfig.get();
        List<ICommand> commands = collect();
        if (!config.registerToNamespace) {
            for (ICommand command : commands) {
                event.registerServerCommand(command);
            }
            return;
        }
        CommandTreeBase namespace = new CommandTreeBase() {
            @Override
            public String getName() {
                return AMU.MOD_ID;
            }

            @Override
            public String getUsage(ICommandSender sender) {
                return "/" + AMU.MOD_ID + " <command>";
            }

            @Override
            public int getRequiredPermissionLevel() {
                return 0;
            }
        };
        for (ICommand command : commands) {
            namespace.addSubcommand(command);
            if (config.registerAliasAsWellAsNamespace) {
                event.registerServerCommand(command);
            }
        }
        event.registerServerCommand(namespace);
    }
}
