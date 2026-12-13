package com.breakinblocks.amu.social;

import com.breakinblocks.amu.data.PlayerData;
import com.breakinblocks.amu.data.PlayerDataStore;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundGameEventPacket;
import net.minecraft.network.protocol.game.ClientboundSetTimePacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameRules;

public final class ClientView {

    private ClientView() {}

    public static void setTime(ServerPlayer player, long dayTime) {
        PlayerDataStore.getOrCreate(player).ifPresent(data -> {
            data.setClientTime(dayTime);
            sendTime(player, data);
        });
    }

    public static void setWeather(ServerPlayer player, PlayerData.WeatherOverride weather) {
        PlayerDataStore.getOrCreate(player).ifPresent(data -> {
            data.setClientWeather(weather);
            sendWeather(player, data);
        });
    }

    public static void onJoin(ServerPlayer player, PlayerData data) {
        if (data.clientTime() >= 0L) {
            sendTime(player, data);
        }
        if (data.clientWeather() != PlayerData.WeatherOverride.NONE) {
            sendWeather(player, data);
        }
    }

    public static void tick(MinecraftServer server) {
        if (server.getTickCount() % 20 == 0) {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                PlayerDataStore.get(player.getUUID()).ifPresent(data -> onJoin(player, data));
            }
        }
    }

    public static Packet<?> overrideWeatherPacket(ServerPlayer player, Packet<?> packet) {
        if (!(packet instanceof ClientboundGameEventPacket event)) {
            return packet;
        }
        PlayerData.WeatherOverride weather = PlayerDataStore.get(player.getUUID())
                .map(PlayerData::clientWeather)
                .orElse(PlayerData.WeatherOverride.NONE);
        if (weather == PlayerData.WeatherOverride.NONE) {
            return packet;
        }
        boolean rain = weather != PlayerData.WeatherOverride.CLEAR;
        if (event.getEvent() == ClientboundGameEventPacket.RAIN_LEVEL_CHANGE) {
            return new ClientboundGameEventPacket(event.getEvent(), rain ? 1.0F : 0.0F);
        }
        if (event.getEvent() == ClientboundGameEventPacket.THUNDER_LEVEL_CHANGE) {
            return new ClientboundGameEventPacket(
                    event.getEvent(), weather == PlayerData.WeatherOverride.THUNDER ? 1.0F : 0.0F);
        }
        if (event.getEvent() == ClientboundGameEventPacket.START_RAINING
                || event.getEvent() == ClientboundGameEventPacket.STOP_RAINING) {
            return new ClientboundGameEventPacket(
                    rain ? ClientboundGameEventPacket.START_RAINING : ClientboundGameEventPacket.STOP_RAINING, 0.0F);
        }
        return packet;
    }

    public static void sendTime(ServerPlayer player, PlayerData data) {
        ServerLevel level = player.serverLevel();
        if (data.clientTime() < 0L) {
            boolean cycle = level.getGameRules().getBoolean(GameRules.RULE_DAYLIGHT);
            player.connection.send(new ClientboundSetTimePacket(level.getGameTime(), level.getDayTime(), cycle));
        } else {
            player.connection.send(new ClientboundSetTimePacket(level.getGameTime(), data.clientTime(), false));
        }
    }

    public static void sendWeather(ServerPlayer player, PlayerData data) {
        ServerLevel level = player.serverLevel();
        boolean rain;
        boolean thunder;
        switch (data.clientWeather()) {
            case CLEAR -> {
                rain = false;
                thunder = false;
            }
            case RAIN -> {
                rain = true;
                thunder = false;
            }
            case THUNDER -> {
                rain = true;
                thunder = true;
            }
            default -> {
                rain = level.isRaining();
                thunder = level.isThundering();
            }
        }
        player.connection.send(new ClientboundGameEventPacket(
                rain ? ClientboundGameEventPacket.START_RAINING : ClientboundGameEventPacket.STOP_RAINING, 0.0F));
        player.connection.send(
                new ClientboundGameEventPacket(ClientboundGameEventPacket.RAIN_LEVEL_CHANGE, rain ? 1.0F : 0.0F));
        player.connection.send(
                new ClientboundGameEventPacket(ClientboundGameEventPacket.THUNDER_LEVEL_CHANGE, thunder ? 1.0F : 0.0F));
    }
}
