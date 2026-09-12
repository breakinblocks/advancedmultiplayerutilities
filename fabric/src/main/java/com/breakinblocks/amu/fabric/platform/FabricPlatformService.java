package com.breakinblocks.amu.fabric.platform;

import com.breakinblocks.amu.platform.PlatformService;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.nio.file.Path;

public final class FabricPlatformService implements PlatformService {
    @Override
    public String name() {
        return "Fabric";
    }

    @Override
    public boolean isModLoaded(String modId) {
        return FabricLoader.getInstance().isModLoaded(modId);
    }

    @Override
    public Path configDir() {
        return FabricLoader.getInstance().getConfigDir();
    }

    @Override
    public boolean isFakePlayer(Player player) {
        return player instanceof ServerPlayer serverPlayer && serverPlayer.connection == null;
    }

    @Override
    public void curePotionEffects(ServerPlayer player) {
        player.removeAllEffects();
    }

    @Override
    public void refreshDisplayName(ServerPlayer player) {
    }
}
