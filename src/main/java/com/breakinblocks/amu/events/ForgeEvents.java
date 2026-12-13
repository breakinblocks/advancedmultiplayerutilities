package com.breakinblocks.amu.events;

import com.breakinblocks.amu.AMU;
import com.breakinblocks.amu.data.PlayerData;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.social.Messaging;
import com.breakinblocks.amu.util.Text;
import com.breakinblocks.amu.util.Translations;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.event.CommandEvent;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

@Mod.EventBusSubscriber(modid = AMU.MOD_ID)
public final class ForgeEvents {
    private static final Set<String> MESSAGE_COMMANDS = new HashSet<>(Arrays.asList("tell", "msg", "w"));
    private static final Set<String> TELEPORT_COMMANDS = new HashSet<>(Arrays.asList("tp", "teleport"));

    private ForgeEvents() {}

    @SubscribeEvent
    public static void onWorldSave(WorldEvent.Save event) {
        MinecraftServer server = event.getWorld().getMinecraftServer();
        if (server != null && !event.getWorld().isRemote) {
            ServerEvents.onLevelSave(server);
        }
    }

    @SubscribeEvent
    public static void onPlayerJoin(net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerLoggedInEvent event) {
        if (event.player instanceof EntityPlayerMP) {
            ServerEvents.onPlayerJoin((EntityPlayerMP) event.player);
        }
    }

    @SubscribeEvent
    public static void onPlayerQuit(net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.player instanceof EntityPlayerMP) {
            ServerEvents.onPlayerQuit((EntityPlayerMP) event.player);
        }
    }

    @SubscribeEvent
    public static void onRespawn(net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerRespawnEvent event) {
        if (event.player instanceof EntityPlayerMP) {
            ServerEvents.onRespawn((EntityPlayerMP) event.player);
        }
    }

    @SubscribeEvent
    public static void onChangedDimension(
            net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.player instanceof EntityPlayerMP) {
            ServerEvents.onChangedDimension((EntityPlayerMP) event.player);
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
        if (event.phase == TickEvent.Phase.END && server != null) {
            ServerEvents.onServerTick(server);
        }
    }

    @SubscribeEvent
    public static void onChat(ServerChatEvent event) {
        if (!ServerEvents.onChat(event.getPlayer(), event.getMessage())) {
            event.setCanceled(true);
            return;
        }
        EntityPlayerMP sender = event.getPlayer();
        boolean anyIgnoring = false;
        for (EntityPlayerMP other : sender.getServer().getPlayerList().getPlayers()) {
            if (other != sender && Messaging.isIgnoring(other.getUniqueID(), sender.getUniqueID())) {
                anyIgnoring = true;
                break;
            }
        }
        if (!anyIgnoring) {
            return;
        }
        event.setCanceled(true);
        sender.getServer().sendMessage(event.getComponent());
        for (EntityPlayerMP other : sender.getServer().getPlayerList().getPlayers()) {
            if (other == sender || !Messaging.isIgnoring(other.getUniqueID(), sender.getUniqueID())) {
                other.sendMessage(event.getComponent());
            }
        }
    }

    @SubscribeEvent
    public static void onCommand(CommandEvent event) {
        if (!(event.getSender() instanceof EntityPlayerMP)) {
            return;
        }
        EntityPlayerMP player = (EntityPlayerMP) event.getSender();
        String name = event.getCommand().getName();
        String full = event.getParameters().length == 0 ? name : name + " " + String.join(" ", event.getParameters());
        if (!ServerEvents.onCommand(player, full)) {
            event.setCanceled(true);
            return;
        }
        if (MESSAGE_COMMANDS.contains(name)) {
            if (PlayerDataStore.get(player.getUniqueID())
                    .map(PlayerData::isMuted)
                    .orElse(false)) {
                player.sendMessage(Text.color(Translations.translatable("amu.mute.you_are_muted"), TextFormatting.RED));
                event.setCanceled(true);
                return;
            }
            if (event.getParameters().length > 0) {
                EntityPlayerMP target =
                        player.getServer().getPlayerList().getPlayerByUsername(event.getParameters()[0]);
                if (target != null && target != player) {
                    if (Messaging.isIgnoring(target.getUniqueID(), player.getUniqueID())) {
                        player.sendMessage(Text.color(
                                Translations.translatable(
                                        "commands.message.display.outgoing",
                                        target.getDisplayName(),
                                        String.join(
                                                " ",
                                                Arrays.copyOfRange(
                                                        event.getParameters(), 1, event.getParameters().length))),
                                TextFormatting.GRAY));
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
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntityLiving() instanceof EntityPlayerMP) {
            ServerEvents.onDeath((EntityPlayerMP) event.getEntityLiving());
        }
    }

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent event) {
        if (event.getEntityLiving() instanceof EntityPlayerMP) {
            ServerEvents.onHurt((EntityPlayerMP) event.getEntityLiving(), event.getAmount());
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onNameFormatFirst(PlayerEvent.NameFormat event) {
        if (event.getEntityPlayer() instanceof EntityPlayerMP) {
            ServerEvents.nicknameFor((EntityPlayerMP) event.getEntityPlayer())
                    .ifPresent(nick -> event.setDisplayname(nick.getUnformattedText()));
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onNameFormatLast(PlayerEvent.NameFormat event) {
        if (event.getEntityPlayer() instanceof EntityPlayerMP) {
            ServerEvents.markerFor((EntityPlayerMP) event.getEntityPlayer())
                    .ifPresent(marker -> event.setDisplayname(
                            marker.getFormattedText() + TextFormatting.RESET + event.getDisplayname()));
        }
    }

    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (event.getPlayer() instanceof EntityPlayerMP
                && !ServerEvents.onInteract((EntityPlayerMP) event.getPlayer())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onBlockPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof EntityPlayerMP
                && !ServerEvents.onInteract((EntityPlayerMP) event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (event.getEntityPlayer() instanceof EntityPlayerMP
                && !ServerEvents.onInteract((EntityPlayerMP) event.getEntityPlayer())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getEntityPlayer() instanceof EntityPlayerMP
                && !ServerEvents.onInteract((EntityPlayerMP) event.getEntityPlayer())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getEntityPlayer() instanceof EntityPlayerMP
                && !ServerEvents.onInteract((EntityPlayerMP) event.getEntityPlayer())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onAttackEntity(AttackEntityEvent event) {
        if (event.getEntityPlayer() instanceof EntityPlayerMP
                && !ServerEvents.onInteract((EntityPlayerMP) event.getEntityPlayer())) {
            event.setCanceled(true);
        }
    }
}
