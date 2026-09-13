package com.breakinblocks.amu.social;

import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.util.TextUtil;
import net.minecraft.entity.player.EntityPlayerMP;

public final class Motd {
    private Motd() {
    }

    public static void send(EntityPlayerMP player) {
        AMUConfig.Motd config = AMUConfig.get().misc.motd;
        if (!config.enabled) {
            return;
        }
        for (String line : config.lines) {
            player.addChatMessage(TextUtil.formatted(line, player.mcServer, player));
        }
    }
}
