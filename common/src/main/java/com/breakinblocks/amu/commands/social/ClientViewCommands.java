package com.breakinblocks.amu.commands.social;

import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.PlayerData;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.social.ClientView;
import com.breakinblocks.amu.util.Translations;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;

public final class ClientViewCommands implements AMUCommand {
    public ClientViewCommands() {}

    @Override
    public boolean enabled() {
        return AMUConfig.get().misc.ptime.enabled || AMUConfig.get().misc.pweather.enabled;
    }

    @Override
    public List<LiteralArgumentBuilder<CommandSourceStack>> build() {
        List<LiteralArgumentBuilder<CommandSourceStack>> builders = new ArrayList<>();
        if (AMUConfig.get().misc.ptime.enabled) {
            builders.add(Commands.literal("ptime")
                    .executes(ctx -> reportTime(ctx.getSource().getPlayerOrException()))
                    .then(Commands.literal("day")
                            .executes(ctx -> setTime(ctx.getSource().getPlayerOrException(), 1000L)))
                    .then(Commands.literal("noon")
                            .executes(ctx -> setTime(ctx.getSource().getPlayerOrException(), 6000L)))
                    .then(Commands.literal("night")
                            .executes(ctx -> setTime(ctx.getSource().getPlayerOrException(), 13000L)))
                    .then(Commands.literal("midnight")
                            .executes(ctx -> setTime(ctx.getSource().getPlayerOrException(), 18000L)))
                    .then(Commands.literal("reset")
                            .executes(ctx -> setTime(ctx.getSource().getPlayerOrException(), -1L)))
                    .then(Commands.argument("ticks", IntegerArgumentType.integer(0, 24000))
                            .executes(ctx -> setTime(
                                    ctx.getSource().getPlayerOrException(),
                                    IntegerArgumentType.getInteger(ctx, "ticks")))));
        }
        if (AMUConfig.get().misc.pweather.enabled) {
            builders.add(Commands.literal("pweather")
                    .executes(ctx -> reportWeather(ctx.getSource().getPlayerOrException()))
                    .then(Commands.literal("clear")
                            .executes(ctx -> setWeather(
                                    ctx.getSource().getPlayerOrException(), PlayerData.WeatherOverride.CLEAR)))
                    .then(Commands.literal("rain")
                            .executes(ctx -> setWeather(
                                    ctx.getSource().getPlayerOrException(), PlayerData.WeatherOverride.RAIN)))
                    .then(Commands.literal("thunder")
                            .executes(ctx -> setWeather(
                                    ctx.getSource().getPlayerOrException(), PlayerData.WeatherOverride.THUNDER)))
                    .then(Commands.literal("reset")
                            .executes(ctx -> setWeather(
                                    ctx.getSource().getPlayerOrException(), PlayerData.WeatherOverride.NONE))));
        }
        return builders;
    }

    private static int setTime(ServerPlayer player, long ticks) {
        ClientView.setTime(player, ticks);
        if (ticks < 0L) {
            player.displayClientMessage(
                    Translations.translatable("amu.ptime.reset").withStyle(ChatFormatting.GREEN), false);
        } else {
            player.displayClientMessage(
                    Translations.translatable("amu.ptime.set", ticks).withStyle(ChatFormatting.GREEN), false);
        }
        return 1;
    }

    private static int reportTime(ServerPlayer player) {
        long current = PlayerDataStore.get(player.getUUID())
                .map(PlayerData::clientTime)
                .orElse(-1L);
        if (current < 0L) {
            player.displayClientMessage(
                    Translations.translatable("amu.ptime.none").withStyle(ChatFormatting.GRAY), false);
        } else {
            player.displayClientMessage(
                    Translations.translatable("amu.ptime.current", current).withStyle(ChatFormatting.GRAY), false);
        }
        return 1;
    }

    private static int setWeather(ServerPlayer player, PlayerData.WeatherOverride weather) {
        ClientView.setWeather(player, weather);
        if (weather == PlayerData.WeatherOverride.NONE) {
            player.displayClientMessage(
                    Translations.translatable("amu.pweather.reset").withStyle(ChatFormatting.GREEN), false);
        } else {
            player.displayClientMessage(
                    Translations.translatable("amu.pweather.set", weather.name().toLowerCase())
                            .withStyle(ChatFormatting.GREEN),
                    false);
        }
        return 1;
    }

    private static int reportWeather(ServerPlayer player) {
        PlayerData.WeatherOverride current = PlayerDataStore.get(player.getUUID())
                .map(PlayerData::clientWeather)
                .orElse(PlayerData.WeatherOverride.NONE);
        if (current == PlayerData.WeatherOverride.NONE) {
            player.displayClientMessage(
                    Translations.translatable("amu.pweather.none").withStyle(ChatFormatting.GRAY), false);
        } else {
            player.displayClientMessage(
                    Translations.translatable(
                                    "amu.pweather.current", current.name().toLowerCase())
                            .withStyle(ChatFormatting.GRAY),
                    false);
        }
        return 1;
    }
}
