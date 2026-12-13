package com.breakinblocks.amu.forge.net;

import com.breakinblocks.amu.AMU;
import com.breakinblocks.amu.forge.client.AMUForgeClient;
import com.breakinblocks.amu.net.UpdateTabNamePayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class AMUForgeNetwork {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.ChannelBuilder.named(AMU.id("main"))
            .networkProtocolVersion(() -> PROTOCOL)
            .clientAcceptedVersions(version -> true)
            .serverAcceptedVersions(version -> true)
            .simpleChannel();

    private AMUForgeNetwork() {}

    public static void register() {
        CHANNEL.messageBuilder(UpdateTabNamePayload.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(UpdateTabNamePayload::write)
                .decoder(UpdateTabNamePayload::read)
                .consumer((payload, context) -> {
                    context.get()
                            .enqueueWork(() -> DistExecutor.unsafeRunWhenOn(
                                    Dist.CLIENT, () -> () -> AMUForgeClient.handleTabName(payload)));
                    context.get().setPacketHandled(true);
                })
                .add();
    }

    public static boolean canSend(ServerPlayer player) {
        return player.connection != null && CHANNEL.isRemotePresent(player.connection.connection);
    }

    public static void send(ServerPlayer player, UpdateTabNamePayload payload) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), payload);
    }
}
