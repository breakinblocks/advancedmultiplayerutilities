package com.breakinblocks.amu.commands.social;

import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.commands.AMUCommandBase;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.PlayerData;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.social.ClientView;
import com.breakinblocks.amu.util.Translations;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommand;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.EnumChatFormatting;

public final class ClientViewCommands implements AMUCommand {
    @Override
    public boolean enabled() {
        return AMUConfig.get().misc.ptime.enabled || AMUConfig.get().misc.pweather.enabled;
    }

    @Override
    public List<ICommand> build() {
        List<ICommand> commands = new ArrayList<>();
        if (AMUConfig.get().misc.ptime.enabled) {
            commands.add(new AMUCommandBase("ptime", 0) {
                @Override
                public String getUsage(ICommandSender sender) {
                    return "/ptime [day|noon|night|midnight|reset|<ticks>]";
                }

                @Override
                protected void run(MinecraftServer server, ICommandSender sender, String[] args)
                        throws CommandException {
                    EntityPlayerMP player = requirePlayer(sender);
                    if (args.length == 0) {
                        reportTime(player);
                        return;
                    }
                    switch (args[0].toLowerCase(Locale.ROOT)) {
                        case "day":
                            setTime(player, 1000L);
                            break;
                        case "noon":
                            setTime(player, 6000L);
                            break;
                        case "night":
                            setTime(player, 13000L);
                            break;
                        case "midnight":
                            setTime(player, 18000L);
                            break;
                        case "reset":
                            setTime(player, -1L);
                            break;
                        default:
                            setTime(player, parseInt(args[0], 0, 24000));
                    }
                }

                @Override
                protected List<String> complete(MinecraftServer server, ICommandSender sender, String[] args) {
                    return args.length == 1
                            ? matching(args, "day", "noon", "night", "midnight", "reset")
                            : Collections.<String>emptyList();
                }
            });
        }
        if (AMUConfig.get().misc.pweather.enabled) {
            commands.add(new AMUCommandBase("pweather", 0) {
                @Override
                public String getUsage(ICommandSender sender) {
                    return "/pweather [clear|rain|thunder|reset]";
                }

                @Override
                protected void run(MinecraftServer server, ICommandSender sender, String[] args)
                        throws CommandException {
                    EntityPlayerMP player = requirePlayer(sender);
                    if (args.length == 0) {
                        reportWeather(player);
                        return;
                    }
                    switch (args[0].toLowerCase(Locale.ROOT)) {
                        case "clear":
                            setWeather(player, PlayerData.WeatherOverride.CLEAR);
                            break;
                        case "rain":
                            setWeather(player, PlayerData.WeatherOverride.RAIN);
                            break;
                        case "thunder":
                            setWeather(player, PlayerData.WeatherOverride.THUNDER);
                            break;
                        case "reset":
                            setWeather(player, PlayerData.WeatherOverride.NONE);
                            break;
                        default:
                            throw new CommandException(getUsage(sender));
                    }
                }

                @Override
                protected List<String> complete(MinecraftServer server, ICommandSender sender, String[] args) {
                    return args.length == 1
                            ? matching(args, "clear", "rain", "thunder", "reset")
                            : Collections.<String>emptyList();
                }
            });
        }
        return commands;
    }

    private static void setTime(EntityPlayerMP player, long ticks) {
        ClientView.setTime(player, ticks);
        if (ticks < 0L) {
            AMUCommandBase.reply(player, Translations.translatable("amu.ptime.reset"), EnumChatFormatting.GREEN);
        } else {
            AMUCommandBase.reply(player, Translations.translatable("amu.ptime.set", ticks), EnumChatFormatting.GREEN);
        }
    }

    private static void reportTime(EntityPlayerMP player) {
        long current = PlayerDataStore.get(player.getUniqueID())
                .map(PlayerData::clientTime)
                .orElse(-1L);
        if (current < 0L) {
            AMUCommandBase.reply(player, Translations.translatable("amu.ptime.none"), EnumChatFormatting.GRAY);
        } else {
            AMUCommandBase.reply(
                    player, Translations.translatable("amu.ptime.current", current), EnumChatFormatting.GRAY);
        }
    }

    private static void setWeather(EntityPlayerMP player, PlayerData.WeatherOverride weather) {
        ClientView.setWeather(player, weather);
        if (weather == PlayerData.WeatherOverride.NONE) {
            AMUCommandBase.reply(player, Translations.translatable("amu.pweather.reset"), EnumChatFormatting.GREEN);
        } else {
            AMUCommandBase.reply(
                    player,
                    Translations.translatable("amu.pweather.set", weather.name().toLowerCase(Locale.ROOT)),
                    EnumChatFormatting.GREEN);
        }
    }

    private static void reportWeather(EntityPlayerMP player) {
        PlayerData.WeatherOverride current = PlayerDataStore.get(player.getUniqueID())
                .map(PlayerData::clientWeather)
                .orElse(PlayerData.WeatherOverride.NONE);
        if (current == PlayerData.WeatherOverride.NONE) {
            AMUCommandBase.reply(player, Translations.translatable("amu.pweather.none"), EnumChatFormatting.GRAY);
        } else {
            AMUCommandBase.reply(
                    player,
                    Translations.translatable(
                            "amu.pweather.current", current.name().toLowerCase(Locale.ROOT)),
                    EnumChatFormatting.GRAY);
        }
    }
}
