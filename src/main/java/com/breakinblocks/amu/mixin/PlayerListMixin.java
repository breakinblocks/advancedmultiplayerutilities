package com.breakinblocks.amu.mixin;

import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.moderation.VanishManager;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.network.NetworkManager;
import net.minecraft.server.management.PlayerList;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentTranslation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerList.class)
public abstract class PlayerListMixin {
    private static final Set<String> AMU_JOIN_QUIT_KEYS = new HashSet<>(
            Arrays.asList("multiplayer.player.joined", "multiplayer.player.joined.renamed", "multiplayer.player.left"));

    @Unique
    private EntityPlayerMP amu$joiningPlayer;

    @Inject(
            method =
                    "initializeConnectionToPlayer(Lnet/minecraft/network/NetworkManager;Lnet/minecraft/entity/player/EntityPlayerMP;Lnet/minecraft/network/NetHandlerPlayServer;)V",
            at = @At("HEAD"),
            remap = false)
    private void amu$loadJoiningPlayer(
            NetworkManager manager, EntityPlayerMP player, NetHandlerPlayServer handler, CallbackInfo ci) {
        PlayerDataStore.getOrCreate(player);
        amu$joiningPlayer = player;
    }

    @Inject(
            method =
                    "initializeConnectionToPlayer(Lnet/minecraft/network/NetworkManager;Lnet/minecraft/entity/player/EntityPlayerMP;Lnet/minecraft/network/NetHandlerPlayServer;)V",
            at = @At("RETURN"),
            remap = false)
    private void amu$clearJoiningPlayer(
            NetworkManager manager, EntityPlayerMP player, NetHandlerPlayServer handler, CallbackInfo ci) {
        amu$joiningPlayer = null;
    }

    @Inject(method = "sendMessage(Lnet/minecraft/util/text/ITextComponent;Z)V", at = @At("HEAD"), cancellable = true)
    private void amu$hideVanishedJoinQuit(ITextComponent message, boolean system, CallbackInfo ci) {
        if (!(message instanceof TextComponentTranslation)) {
            return;
        }
        TextComponentTranslation contents = (TextComponentTranslation) message;
        if (!AMU_JOIN_QUIT_KEYS.contains(contents.getKey())) {
            return;
        }
        Object[] args = contents.getFormatArgs();
        if (args.length == 0 || !(args[0] instanceof ITextComponent)) {
            return;
        }
        String shown = ((ITextComponent) args[0]).getUnformattedText();
        PlayerList self = (PlayerList) (Object) this;
        EntityPlayerMP vanished = null;
        if (!contents.getKey().equals("multiplayer.player.left")
                && amu$joiningPlayer != null
                && amu$joiningPlayer.getDisplayName().getUnformattedText().equals(shown)
                && VanishManager.isVanished(amu$joiningPlayer.getUniqueID())) {
            vanished = amu$joiningPlayer;
        }
        for (EntityPlayerMP player : self.getPlayers()) {
            if (VanishManager.isVanished(player.getUniqueID())
                    && player.getDisplayName().getUnformattedText().equals(shown)) {
                vanished = player;
                break;
            }
        }
        if (vanished == null) {
            return;
        }
        ci.cancel();
        for (EntityPlayerMP player : self.getPlayers()) {
            if (player == vanished || player.canUseCommand(2, "")) {
                player.sendMessage(message);
            }
        }
    }
}
