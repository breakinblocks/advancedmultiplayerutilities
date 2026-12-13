package com.breakinblocks.amu.platform;

import java.nio.file.Path;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

public interface PlatformService {
    String name();

    boolean isModLoaded(String modId);

    Path configDir();

    boolean isFakePlayer(Player player);

    void curePotionEffects(ServerPlayer player);

    void refreshDisplayName(ServerPlayer player);
}
