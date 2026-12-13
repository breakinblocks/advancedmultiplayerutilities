package com.breakinblocks.amu.mixin;

import com.breakinblocks.amu.moderation.VanishManager;
import com.breakinblocks.amu.social.ClientView;
import io.netty.channel.ChannelFutureListener;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerCommonPacketListenerImpl;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.server.permissions.Permissions;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerCommonPacketListenerImpl.class)
public abstract class PacketListenerVanishMixin {
    @ModifyVariable(
            method = "send(Lnet/minecraft/network/protocol/Packet;Lio/netty/channel/ChannelFutureListener;)V",
            at = @At("HEAD"),
            argsOnly = true)
    private Packet<?> amu$personalWeather(Packet<?> packet) {
        if ((Object) this instanceof ServerGamePacketListenerImpl game && game.player != null) {
            return ClientView.overridePacket(game.player, packet);
        }
        return packet;
    }

    @Inject(
            method = "send(Lnet/minecraft/network/protocol/Packet;Lio/netty/channel/ChannelFutureListener;)V",
            at = @At("HEAD"),
            cancellable = true)
    private void amu$filterPlayerInfo(Packet<?> packet, @Nullable ChannelFutureListener listener, CallbackInfo ci) {
        if (!(packet instanceof ClientboundPlayerInfoUpdatePacket info)) {
            return;
        }
        if (!((Object) this instanceof ServerGamePacketListenerImpl game)) {
            return;
        }
        ServerPlayer viewer = game.player;
        if (viewer == null || viewer.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)) {
            return;
        }
        boolean hidden = false;
        List<ServerPlayer> visible = new ArrayList<>();
        for (ClientboundPlayerInfoUpdatePacket.Entry entry : info.entries()) {
            if (VanishManager.canSee(viewer, entry.profileId())) {
                ServerPlayer target = viewer.level().getServer().getPlayerList().getPlayer(entry.profileId());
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
            game.send(new ClientboundPlayerInfoUpdatePacket(info.actions(), visible));
        }
    }
}
