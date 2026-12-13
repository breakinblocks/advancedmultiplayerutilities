package com.breakinblocks.amu.mixin;

import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.moderation.VanishManager;
import com.breakinblocks.amu.social.TabList;
import com.breakinblocks.amu.util.Players;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.network.NetworkManager;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.management.ServerConfigurationManager;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.IChatComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerConfigurationManager.class)
public abstract class ServerConfigurationManagerMixin {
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
        TabList.register(player);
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

    @Inject(method = "sendChatMsgImpl(Lnet/minecraft/util/IChatComponent;Z)V", at = @At("HEAD"), cancellable = true)
    private void amu$hideVanishedJoinQuit(IChatComponent message, boolean chat, CallbackInfo ci) {
        if (!(message instanceof ChatComponentTranslation)) {
            return;
        }
        ChatComponentTranslation contents = (ChatComponentTranslation) message;
        if (!AMU_JOIN_QUIT_KEYS.contains(contents.getKey())) {
            return;
        }
        Object[] args = contents.getFormatArgs();
        if (args.length == 0 || !(args[0] instanceof IChatComponent)) {
            return;
        }
        String shown = ((IChatComponent) args[0]).getUnformattedText();
        MinecraftServer server = MinecraftServer.getServer();
        EntityPlayerMP vanished = null;
        if (!contents.getKey().equals("multiplayer.player.left")
                && amu$joiningPlayer != null
                && amu$joiningPlayer.getDisplayName().equals(shown)
                && VanishManager.isVanished(amu$joiningPlayer.getUniqueID())) {
            vanished = amu$joiningPlayer;
        }
        for (EntityPlayerMP player : Players.all(server)) {
            if (VanishManager.isVanished(player.getUniqueID())
                    && player.getDisplayName().equals(shown)) {
                vanished = player;
                break;
            }
        }
        if (vanished == null) {
            return;
        }
        ci.cancel();
        for (EntityPlayerMP player : Players.all(server)) {
            if (player == vanished || player.canCommandSenderUseCommand(2, "")) {
                player.addChatMessage(message);
            }
        }
    }
}
