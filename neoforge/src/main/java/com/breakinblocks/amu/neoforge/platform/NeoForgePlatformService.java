package com.breakinblocks.amu.neoforge.platform;

import com.breakinblocks.amu.platform.PlatformService;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.EffectCures;
import net.neoforged.neoforge.common.util.FakePlayer;

import java.nio.file.Path;

public final class NeoForgePlatformService implements PlatformService {
    @Override
    public String name() {
        return "NeoForge";
    }

    @Override
    public boolean isModLoaded(String modId) {
        return ModList.get().isLoaded(modId);
    }

    @Override
    public Path configDir() {
        return FMLPaths.CONFIGDIR.get();
    }

    @Override
    public boolean isFakePlayer(Player player) {
        return player instanceof FakePlayer;
    }

    @Override
    public void curePotionEffects(ServerPlayer player) {
        player.removeEffectsCuredBy(EffectCures.MILK);
    }

    @Override
    public void refreshDisplayName(ServerPlayer player) {
        player.refreshDisplayName();
    }
}
