package com.breakinblocks.amu.mixin;

import com.breakinblocks.amu.moderation.VanishManager;
import com.breakinblocks.amu.social.ClientView;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S38PacketPlayerListItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(NetHandlerPlayServer.class)
public abstract class NetHandlerPlayServerMixin {
    @Shadow
    public EntityPlayerMP playerEntity;

    @ModifyVariable(method = "sendPacket", at = @At("HEAD"), argsOnly = true)
    private Packet amu$personalWeather(Packet packet) {
        if (playerEntity != null) {
            return ClientView.overrideWeatherPacket(playerEntity, packet);
        }
        return packet;
    }

    @Inject(method = "sendPacket", at = @At("HEAD"), cancellable = true)
    private void amu$filterPlayerInfo(Packet packet, CallbackInfo ci) {
        if (!(packet instanceof S38PacketPlayerListItem) || playerEntity == null) {
            return;
        }
        Packet replacement = VanishManager.filterPlayerList(playerEntity, (S38PacketPlayerListItem) packet);
        if (replacement == packet) {
            return;
        }
        ci.cancel();
        if (replacement != null) {
            ((NetHandlerPlayServer) (Object) this).sendPacket(replacement);
        }
    }
}
