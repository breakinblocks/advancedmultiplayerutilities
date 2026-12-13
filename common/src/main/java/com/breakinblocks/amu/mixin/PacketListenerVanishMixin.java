package com.breakinblocks.amu.mixin;

import com.breakinblocks.amu.moderation.VanishManager;
import com.breakinblocks.amu.social.ClientView;
import io.netty.util.concurrent.Future;
import io.netty.util.concurrent.GenericFutureListener;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class PacketListenerVanishMixin {
    @ModifyVariable(
            method = "send(Lnet/minecraft/network/protocol/Packet;Lio/netty/util/concurrent/GenericFutureListener;)V",
            at = @At("HEAD"),
            argsOnly = true)
    private Packet<?> amu$personalWeather(Packet<?> packet) {
        ServerGamePacketListenerImpl game = (ServerGamePacketListenerImpl) (Object) this;
        if (game.player != null) {
            return ClientView.overrideWeatherPacket(game.player, packet);
        }
        return packet;
    }

    @Inject(
            method = "send(Lnet/minecraft/network/protocol/Packet;Lio/netty/util/concurrent/GenericFutureListener;)V",
            at = @At("HEAD"),
            cancellable = true)
    private void amu$filterPlayerInfo(
            Packet<?> packet,
            @Nullable GenericFutureListener<? extends Future<? super Void>> listener,
            CallbackInfo ci) {
        if (!(packet instanceof ClientboundPlayerInfoPacket info)
                || info.getAction() == ClientboundPlayerInfoPacket.Action.REMOVE_PLAYER) {
            return;
        }
        ServerGamePacketListenerImpl game = (ServerGamePacketListenerImpl) (Object) this;
        ServerPlayer viewer = game.player;
        if (viewer == null || viewer.hasPermissions(2)) {
            return;
        }
        boolean hidden = false;
        List<ServerPlayer> visible = new ArrayList<>();
        for (ClientboundPlayerInfoPacket.PlayerUpdate entry : info.getEntries()) {
            if (VanishManager.canSee(viewer, entry.getProfile().getId())) {
                ServerPlayer target = viewer.getServer()
                        .getPlayerList()
                        .getPlayer(entry.getProfile().getId());
                if (target != null) {
                    visible.add(target);
                }
            } else {
                hidden = true;
            }
        }
        if (!hidden) {
            return;
        }
        ci.cancel();
        if (!visible.isEmpty()) {
            game.send(new ClientboundPlayerInfoPacket(info.getAction(), visible));
        }
    }
}
