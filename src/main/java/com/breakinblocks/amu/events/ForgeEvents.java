package com.breakinblocks.amu.events;

import com.breakinblocks.amu.data.PlayerData;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.social.Messaging;
import com.breakinblocks.amu.util.Players;
import com.breakinblocks.amu.util.Text;
import com.breakinblocks.amu.util.Translations;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.EnumChatFormatting;
import net.minecraftforge.event.CommandEvent;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.EntityInteractEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.event.world.WorldEvent;

public final class ForgeEvents {
    private static final Set<String> MESSAGE_COMMANDS = new HashSet<>(Arrays.asList("tell", "msg", "w"));
    private static final Set<String> TELEPORT_COMMANDS = new HashSet<>(Arrays.asList("tp", "teleport"));

    @SubscribeEvent
    public void onWorldSave(WorldEvent.Save event) {
        MinecraftServer server = MinecraftServer.getServer();
        if (server != null && !event.world.isRemote) {
            ServerEvents.onLevelSave(server);
        }
    }

    @SubscribeEvent
    public void onPlayerJoin(cpw.mods.fml.common.gameevent.PlayerEvent.PlayerLoggedInEvent event) {
        if (event.player instanceof EntityPlayerMP) {
            ServerEvents.onPlayerJoin((EntityPlayerMP) event.player);
        }
    }

    @SubscribeEvent
    public void onPlayerQuit(cpw.mods.fml.common.gameevent.PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.player instanceof EntityPlayerMP) {
            ServerEvents.onPlayerQuit((EntityPlayerMP) event.player);
        }
    }

    @SubscribeEvent
    public void onRespawn(cpw.mods.fml.common.gameevent.PlayerEvent.PlayerRespawnEvent event) {
        if (event.player instanceof EntityPlayerMP) {
            ServerEvents.onRespawn((EntityPlayerMP) event.player);
        }
    }

    @SubscribeEvent
    public void onChangedDimension(cpw.mods.fml.common.gameevent.PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.player instanceof EntityPlayerMP) {
            ServerEvents.onChangedDimension((EntityPlayerMP) event.player);
        }
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
        if (event.phase == TickEvent.Phase.END && server != null) {
            ServerEvents.onServerTick(server);
        }
    }

    @SubscribeEvent
    public void onChat(ServerChatEvent event) {
        if (!ServerEvents.onChat(event.player, event.message)) {
            event.setCanceled(true);
            return;
        }
        EntityPlayerMP sender = event.player;
        boolean anyIgnoring = false;
        for (EntityPlayerMP other : Players.all(sender.mcServer)) {
            if (other != sender && Messaging.isIgnoring(other.getUniqueID(), sender.getUniqueID())) {
                anyIgnoring = true;
                break;
            }
        }
        if (!anyIgnoring) {
            return;
        }
        event.setCanceled(true);
        sender.mcServer.addChatMessage(event.component);
        for (EntityPlayerMP other : Players.all(sender.mcServer)) {
            if (other == sender || !Messaging.isIgnoring(other.getUniqueID(), sender.getUniqueID())) {
                other.addChatMessage(event.component);
            }
        }
    }

    @SubscribeEvent
    public void onCommand(CommandEvent event) {
        if (!(event.sender instanceof EntityPlayerMP)) {
            return;
        }
        EntityPlayerMP player = (EntityPlayerMP) event.sender;
        String name = event.command.getCommandName();
        String full = event.parameters.length == 0 ? name : name + " " + String.join(" ", event.parameters);
        if (!ServerEvents.onCommand(player, full)) {
            event.setCanceled(true);
            return;
        }
        if (MESSAGE_COMMANDS.contains(name)) {
            if (PlayerDataStore.get(player.getUniqueID())
                    .map(PlayerData::isMuted)
                    .orElse(false)) {
                player.addChatMessage(
                        Text.color(Translations.translatable("amu.mute.you_are_muted"), EnumChatFormatting.RED));
                event.setCanceled(true);
                return;
            }
            if (event.parameters.length > 0) {
                EntityPlayerMP target = Players.byName(player.mcServer, event.parameters[0]);
                if (target != null && target != player) {
                    if (Messaging.isIgnoring(target.getUniqueID(), player.getUniqueID())) {
                        player.addChatMessage(Text.color(
                                new ChatComponentTranslation(
                                        "commands.message.display.outgoing",
                                        target.func_145748_c_(),
                                        String.join(
                                                " ", Arrays.copyOfRange(event.parameters, 1, event.parameters.length))),
                                EnumChatFormatting.GRAY));
                        event.setCanceled(true);
                        return;
                    }
                    Messaging.recordPartner(target.getUniqueID(), player.getUniqueID());
                }
            }
        }
        if (TELEPORT_COMMANDS.contains(name)) {
            ServerEvents.onForeignTeleport(player);
        }
    }

    @SubscribeEvent
    public void onDeath(LivingDeathEvent event) {
        if (event.entityLiving instanceof EntityPlayerMP) {
            ServerEvents.onDeath((EntityPlayerMP) event.entityLiving);
        }
    }

    @SubscribeEvent
    public void onHurt(LivingHurtEvent event) {
        if (event.entityLiving instanceof EntityPlayerMP) {
            ServerEvents.onHurt((EntityPlayerMP) event.entityLiving, event.ammount);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onNameFormatFirst(PlayerEvent.NameFormat event) {
        if (event.entityPlayer instanceof EntityPlayerMP) {
            ServerEvents.nicknameFor((EntityPlayerMP) event.entityPlayer).ifPresent(nick -> event.displayname = nick);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onNameFormatLast(PlayerEvent.NameFormat event) {
        if (event.entityPlayer instanceof EntityPlayerMP) {
            ServerEvents.markerFor((EntityPlayerMP) event.entityPlayer)
                    .ifPresent(marker -> event.displayname = marker + event.displayname);
        }
    }

    @SubscribeEvent
    public void onBlockBreak(BlockEvent.BreakEvent event) {
        if (event.getPlayer() instanceof EntityPlayerMP
                && !ServerEvents.onInteract((EntityPlayerMP) event.getPlayer())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onBlockPlace(BlockEvent.PlaceEvent event) {
        if (event.player instanceof EntityPlayerMP && !ServerEvents.onInteract((EntityPlayerMP) event.player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onInteract(PlayerInteractEvent event) {
        if (event.entityPlayer instanceof EntityPlayerMP
                && !ServerEvents.onInteract((EntityPlayerMP) event.entityPlayer)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onEntityInteract(EntityInteractEvent event) {
        if (event.entityPlayer instanceof EntityPlayerMP
                && !ServerEvents.onInteract((EntityPlayerMP) event.entityPlayer)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onAttackEntity(AttackEntityEvent event) {
        if (event.entityPlayer instanceof EntityPlayerMP
                && !ServerEvents.onInteract((EntityPlayerMP) event.entityPlayer)) {
            event.setCanceled(true);
        }
    }
}
