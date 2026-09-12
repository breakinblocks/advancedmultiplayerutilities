package com.breakinblocks.amu.platform;

import com.breakinblocks.amu.net.UpdateTabNamePayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public interface NetworkService {
    void sendToPlayer(ServerPlayer player, UpdateTabNamePayload payload);

    void sendToAll(MinecraftServer server, UpdateTabNamePayload payload);
}
