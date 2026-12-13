package com.breakinblocks.amu.integration;

import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.platform.Services;
import net.minecraft.server.level.ServerPlayer;

public final class TeamBasesIntegration {
    private TeamBasesIntegration() {}

    public static boolean overridesSpawn() {
        return AMUConfig.get().integration.teamBasesSpawnOverride && Services.PLATFORM.isModLoaded("ftbteambases");
    }

    public static void sendToLobby(ServerPlayer player) {
        player.level()
                .getServer()
                .getCommands()
                .performPrefixedCommand(player.createCommandSourceStack(), "ftbteambases lobby");
    }
}
