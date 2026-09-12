package com.breakinblocks.amu.forge.platform;

import com.breakinblocks.amu.platform.PlatformService;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLPaths;

import java.nio.file.Path;

public final class ForgePlatformService implements PlatformService {
    @Override
    public String name() {
        return "Forge";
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
        player.curePotionEffects(new ItemStack(Items.MILK_BUCKET));
    }

    @Override
    public void refreshDisplayName(ServerPlayer player) {
        player.refreshDisplayName();
    }
}
