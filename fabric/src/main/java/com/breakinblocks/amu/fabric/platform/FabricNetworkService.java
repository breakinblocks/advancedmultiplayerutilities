package com.breakinblocks.amu.fabric.platform;

import com.breakinblocks.amu.net.UpdateTabNamePayload;
import com.breakinblocks.amu.platform.NetworkService;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class FabricNetworkService implements NetworkService {
    @Override
    public void sendToPlayer(ServerPlayer player, UpdateTabNamePayload payload) {
        if (player.connection != null && ServerPlayNetworking.canSend(player, UpdateTabNamePayload.ID)) {
            FriendlyByteBuf buf = PacketByteBufs.create();
            UpdateTabNamePayload.write(payload, buf);
            ServerPlayNetworking.send(player, UpdateTabNamePayload.ID, buf);
        }
    }

    @Override
    public void sendToAll(MinecraftServer server, UpdateTabNamePayload payload) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            sendToPlayer(player, payload);
        }
    }
}
