package com.breakinblocks.amu.commands;

import com.breakinblocks.amu.AMU;
import com.breakinblocks.amu.config.AMUConfig;
import cpw.mods.fml.common.event.FMLServerStartingEvent;
import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommand;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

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
        NamespaceCommand namespace = new NamespaceCommand();
        for (ICommand command : commands) {
            namespace.add(command);
            if (config.registerAliasAsWellAsNamespace) {
                event.registerServerCommand(command);
            }
        }
        event.registerServerCommand(namespace);
    }

    private static final class NamespaceCommand extends CommandBase {
        private final Map<String, ICommand> subcommands = new LinkedHashMap<>();

        @SuppressWarnings("unchecked")
        void add(ICommand command) {
            subcommands.put(command.getCommandName().toLowerCase(Locale.ROOT), command);
            List<String> aliases = command.getCommandAliases();
            if (aliases != null) {
                for (String alias : aliases) {
                    subcommands.put(alias.toLowerCase(Locale.ROOT), command);
                }
            }
        }

        @Override
        public String getCommandName() {
            return AMU.MOD_ID;
        }

        @Override
        public String getCommandUsage(ICommandSender sender) {
            return "/" + AMU.MOD_ID + " <command>";
        }

        @Override
        public int getRequiredPermissionLevel() {
            return 0;
        }

        @Override
        public boolean canCommandSenderUseCommand(ICommandSender sender) {
            return true;
        }

        @Override
        public void processCommand(ICommandSender sender, String[] args) {
            ICommand sub = args.length == 0 ? null : subcommands.get(args[0].toLowerCase(Locale.ROOT));
            if (sub == null) {
                throw new WrongUsageException(getCommandUsage(sender));
            }
            if (!sub.canCommandSenderUseCommand(sender)) {
                throw new net.minecraft.command.CommandException("commands.generic.permission");
            }
            sub.processCommand(sender, Arrays.copyOfRange(args, 1, args.length));
        }

        @Override
        @SuppressWarnings("unchecked")
        public List<String> addTabCompletionOptions(ICommandSender sender, String[] args) {
            if (args.length <= 1) {
                List<String> names = new ArrayList<>();
                for (Map.Entry<String, ICommand> entry : subcommands.entrySet()) {
                    if (entry.getValue().canCommandSenderUseCommand(sender)) {
                        names.add(entry.getKey());
                    }
                }
                return getListOfStringsFromIterableMatchingLastWord(args, names);
            }
            ICommand sub = subcommands.get(args[0].toLowerCase(Locale.ROOT));
            return sub == null ? null : sub.addTabCompletionOptions(sender, Arrays.copyOfRange(args, 1, args.length));
        }
    }
}
