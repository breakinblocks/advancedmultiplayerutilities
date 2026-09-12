package com.breakinblocks.amu.net;

import com.breakinblocks.amu.AMU;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.handshake.NetworkDispatcher;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

public final class AMUNetwork {
    public static final SimpleNetworkWrapper CHANNEL = NetworkRegistry.INSTANCE.newSimpleChannel(AMU.MOD_ID);

    private AMUNetwork() {
    }

    public static void register() {
        CHANNEL.registerMessage(UpdateTabNameHandler.class, UpdateTabNameMessage.class, 0, Side.CLIENT);
    }

    public static boolean canSend(EntityPlayerMP player) {
        if (player.connection == null) {
            return false;
        }
        NetworkDispatcher dispatcher = NetworkDispatcher.get(player.connection.netManager);
        return dispatcher != null && dispatcher.getConnectionType() == NetworkDispatcher.ConnectionType.MODDED;
    }

    public static void sendToPlayer(EntityPlayerMP player, UpdateTabNameMessage message) {
        if (canSend(player)) {
            CHANNEL.sendTo(message, player);
        }
    }

    public static void sendToAll(MinecraftServer server, UpdateTabNameMessage message) {
        for (EntityPlayerMP player : server.getPlayerList().getPlayers()) {
            sendToPlayer(player, message);
        }
    }
}
