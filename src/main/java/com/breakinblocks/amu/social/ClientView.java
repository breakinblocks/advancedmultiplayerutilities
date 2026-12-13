package com.breakinblocks.amu.social;

import com.breakinblocks.amu.data.PlayerData;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.mixin.SPacketChangeGameStateAccessor;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.SPacketChangeGameState;
import net.minecraft.network.play.server.SPacketTimeUpdate;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.WorldServer;

public final class ClientView {
    public static final int RAIN_START = 1;
    public static final int RAIN_STOP = 2;
    public static final int RAIN_STRENGTH = 7;
    public static final int THUNDER_STRENGTH = 8;

    private ClientView() {}

    public static void setTime(EntityPlayerMP player, long dayTime) {
        PlayerDataStore.getOrCreate(player).ifPresent(data -> {
            data.setClientTime(dayTime);
            sendTime(player, data);
        });
    }

    public static void setWeather(EntityPlayerMP player, PlayerData.WeatherOverride weather) {
        PlayerDataStore.getOrCreate(player).ifPresent(data -> {
            data.setClientWeather(weather);
            sendWeather(player, data);
        });
    }

    public static void onJoin(EntityPlayerMP player, PlayerData data) {
        if (data.clientTime() >= 0L) {
            sendTime(player, data);
        }
        if (data.clientWeather() != PlayerData.WeatherOverride.NONE) {
            sendWeather(player, data);
        }
    }

    public static void tick(MinecraftServer server) {
        if (server.getTickCounter() % 20 == 0) {
            for (EntityPlayerMP player : server.getPlayerList().getPlayers()) {
                PlayerDataStore.get(player.getUniqueID()).ifPresent(data -> onJoin(player, data));
            }
        }
    }

    public static Packet<?> overrideWeatherPacket(EntityPlayerMP player, Packet<?> packet) {
        if (!(packet instanceof SPacketChangeGameState)) {
            return packet;
        }
        PlayerData.WeatherOverride weather = PlayerDataStore.get(player.getUniqueID())
                .map(PlayerData::clientWeather)
                .orElse(PlayerData.WeatherOverride.NONE);
        if (weather == PlayerData.WeatherOverride.NONE) {
            return packet;
        }
        boolean rain = weather != PlayerData.WeatherOverride.CLEAR;
        int state = ((SPacketChangeGameStateAccessor) packet).amu$state();
        if (state == RAIN_STRENGTH) {
            return new SPacketChangeGameState(state, rain ? 1.0F : 0.0F);
        }
        if (state == THUNDER_STRENGTH) {
            return new SPacketChangeGameState(state, weather == PlayerData.WeatherOverride.THUNDER ? 1.0F : 0.0F);
        }
        if (state == RAIN_START || state == RAIN_STOP) {
            return new SPacketChangeGameState(rain ? RAIN_START : RAIN_STOP, 0.0F);
        }
        return packet;
    }

    public static void sendTime(EntityPlayerMP player, PlayerData data) {
        WorldServer world = player.getServerWorld();
        if (data.clientTime() < 0L) {
            boolean cycle = world.getGameRules().getBoolean("doDaylightCycle");
            player.connection.sendPacket(new SPacketTimeUpdate(world.getTotalWorldTime(), world.getWorldTime(), cycle));
        } else {
            player.connection.sendPacket(new SPacketTimeUpdate(world.getTotalWorldTime(), data.clientTime(), false));
        }
    }

    public static void sendWeather(EntityPlayerMP player, PlayerData data) {
        WorldServer world = player.getServerWorld();
        boolean rain;
        boolean thunder;
        switch (data.clientWeather()) {
            case CLEAR:
                rain = false;
                thunder = false;
                break;
            case RAIN:
                rain = true;
                thunder = false;
                break;
            case THUNDER:
                rain = true;
                thunder = true;
                break;
            default:
                rain = world.isRaining();
                thunder = world.isThundering();
                break;
        }
        player.connection.sendPacket(new SPacketChangeGameState(rain ? RAIN_START : RAIN_STOP, 0.0F));
        player.connection.sendPacket(new SPacketChangeGameState(RAIN_STRENGTH, rain ? 1.0F : 0.0F));
        player.connection.sendPacket(new SPacketChangeGameState(THUNDER_STRENGTH, thunder ? 1.0F : 0.0F));
    }
}
