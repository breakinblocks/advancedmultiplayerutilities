package com.breakinblocks.amu.fabric;

import com.breakinblocks.amu.AMU;
import com.breakinblocks.amu.events.ServerEvents;
import com.breakinblocks.amu.net.UpdateTabNamePayload;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;

public final class AMUFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        AMU.init();
        PayloadTypeRegistry.playS2C().register(UpdateTabNamePayload.TYPE, UpdateTabNamePayload.STREAM_CODEC);

        ServerLifecycleEvents.SERVER_STARTING.register(ServerEvents::onServerStarting);
        ServerLifecycleEvents.SERVER_STOPPED.register(ServerEvents::onServerStopped);
        ServerLifecycleEvents.BEFORE_SAVE.register((server, flush, force) -> ServerEvents.onLevelSave(server));
        CommandRegistrationCallback.EVENT.register(
                (dispatcher, access, environment) -> ServerEvents.registerCommands(dispatcher));
        ServerPlayConnectionEvents.JOIN.register(
                (handler, sender, server) -> ServerEvents.onPlayerJoin(handler.player));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> ServerEvents.onPlayerQuit(handler.player));
        ServerTickEvents.END_SERVER_TICK.register(ServerEvents::onServerTick);
        ServerMessageEvents.ALLOW_CHAT_MESSAGE.register(
                (message, sender, params) -> ServerEvents.onChat(sender, message.signedContent()));
        ServerPlayerEvents.AFTER_RESPAWN.register(
                (oldPlayer, newPlayer, alive) -> ServerEvents.onRespawn(oldPlayer, newPlayer, !alive));
        ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> {
            if (entity instanceof ServerPlayer player) {
                ServerEvents.onDeath(player);
            }
            return true;
        });
        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseAmount, taken, blocked) -> {
            if (entity instanceof ServerPlayer player) {
                ServerEvents.onHurt(player, taken);
            }
        });
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register(
                (player, origin, destination) -> ServerEvents.onChangedDimension(player));

        PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) ->
                !(player instanceof ServerPlayer sp) || ServerEvents.onInteract(sp));
        UseBlockCallback.EVENT.register(
                (player, level, hand, hit) -> player instanceof ServerPlayer sp && !ServerEvents.onInteract(sp)
                        ? InteractionResult.FAIL
                        : InteractionResult.PASS);
        UseItemCallback.EVENT.register(
                (player, level, hand) -> player instanceof ServerPlayer sp && !ServerEvents.onInteract(sp)
                        ? InteractionResultHolder.fail(player.getItemInHand(hand))
                        : InteractionResultHolder.pass(player.getItemInHand(hand)));
        AttackEntityCallback.EVENT.register(
                (player, level, hand, entity, hit) -> player instanceof ServerPlayer sp && !ServerEvents.onInteract(sp)
                        ? InteractionResult.FAIL
                        : InteractionResult.PASS);
        UseEntityCallback.EVENT.register(
                (player, level, hand, entity, hit) -> player instanceof ServerPlayer sp && !ServerEvents.onInteract(sp)
                        ? InteractionResult.FAIL
                        : InteractionResult.PASS);
    }
}
