package com.breakinblocks.amu.social;

import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.util.TextUtil;
import net.minecraft.server.level.ServerPlayer;

public final class Motd {
    private Motd() {
    }

    public static void send(ServerPlayer player) {
        AMUConfig.Motd config = AMUConfig.get().misc.motd;
        if (!config.enabled) {
            return;
        }
        for (String line : config.lines) {
            player.sendSystemMessage(TextUtil.formatted(line, player.level().getServer(), player), false);
        }
    }
}
