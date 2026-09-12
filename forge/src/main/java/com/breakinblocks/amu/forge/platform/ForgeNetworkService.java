package com.breakinblocks.amu.forge.platform;

import com.breakinblocks.amu.forge.net.AMUForgeNetwork;
import com.breakinblocks.amu.net.UpdateTabNamePayload;
import com.breakinblocks.amu.platform.NetworkService;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class ForgeNetworkService implements NetworkService {
    @Override
    public void sendToPlayer(ServerPlayer player, UpdateTabNamePayload payload) {
        if (AMUForgeNetwork.canSend(player)) {
            AMUForgeNetwork.send(player, payload);
        }
    }

    @Override
    public void sendToAll(MinecraftServer server, UpdateTabNamePayload payload) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            sendToPlayer(player, payload);
        }
    }
}
