package com.breakinblocks.amu.commands.cheat;

import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.commands.AMUCommandBase;
import com.breakinblocks.amu.config.AMUConfig;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommand;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ContainerEnchantment;
import net.minecraft.inventory.ContainerRepair;
import net.minecraft.inventory.ContainerWorkbench;
import net.minecraft.network.play.server.S2DPacketOpenWindow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.MathHelper;

public final class VirtualStationCommands implements AMUCommand {
    private interface ContainerFactory {
        Container create(EntityPlayerMP player);
    }

    private static final class Station {
        final int guiType;
        final String title;
        final ContainerFactory factory;

        Station(int guiType, String title, ContainerFactory factory) {
            this.guiType = guiType;
            this.title = title;
            this.factory = factory;
        }
    }

    @Override
    public boolean enabled() {
        AMUConfig.Misc misc = AMUConfig.get().misc;
        return misc.anvil.enabled || misc.crafting.enabled || misc.enchanting.enabled;
    }

    @Override
    public List<ICommand> build() {
        AMUConfig.Misc misc = AMUConfig.get().misc;
        Map<String, Station> stations = new LinkedHashMap<>();
        if (misc.anvil.enabled) {
            stations.put("anvil", new Station(8, "Repairing", VirtualAnvil::new));
        }
        if (misc.crafting.enabled) {
            stations.put("crafting", new Station(1, "Crafting", VirtualWorkbench::new));
        }
        if (misc.enchanting.enabled) {
            stations.put("enchanting", new Station(4, "", VirtualEnchantment::new));
        }
        List<ICommand> commands = new ArrayList<>();
        commands.add(new AMUCommandBase("open", 2) {
            @Override
            public String getUsage(ICommandSender sender) {
                return "/open <" + String.join("|", stations.keySet()) + ">";
            }

            @Override
            protected void run(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
                Station station = args.length == 0 ? null : stations.get(args[0].toLowerCase(Locale.ROOT));
                if (station == null) {
                    throw new CommandException(getUsage(sender));
                }
                EntityPlayerMP player = requirePlayer(sender);
                open(player, station);
            }

            @Override
            protected List<String> complete(MinecraftServer server, ICommandSender sender, String[] args) {
                return args.length == 1 ? matching(args, stations.keySet()) : Collections.<String>emptyList();
            }
        });
        return commands;
    }

    private static void open(EntityPlayerMP player, Station station) {
        if (player.openContainer != player.inventoryContainer) {
            player.closeScreen();
        }
        player.getNextWindowId();
        player.playerNetServerHandler.sendPacket(new S2DPacketOpenWindow(
                player.currentWindowId, station.guiType, station.title, 9, !station.title.isEmpty()));
        Container container = station.factory.create(player);
        container.windowId = player.currentWindowId;
        container.addCraftingToCrafters(player);
        player.openContainer = container;
    }

    private static int x(EntityPlayerMP player) {
        return MathHelper.floor_double(player.posX);
    }

    private static int y(EntityPlayerMP player) {
        return MathHelper.floor_double(player.posY);
    }

    private static int z(EntityPlayerMP player) {
        return MathHelper.floor_double(player.posZ);
    }

    private static final class VirtualAnvil extends ContainerRepair {
        VirtualAnvil(EntityPlayerMP player) {
            super(player.inventory, player.worldObj, x(player), y(player), z(player), player);
        }

        @Override
        public boolean canInteractWith(EntityPlayer player) {
            return true;
        }
    }

    private static final class VirtualWorkbench extends ContainerWorkbench {
        VirtualWorkbench(EntityPlayerMP player) {
            super(player.inventory, player.worldObj, x(player), y(player), z(player));
        }

        @Override
        public boolean canInteractWith(EntityPlayer player) {
            return true;
        }
    }

    private static final class VirtualEnchantment extends ContainerEnchantment {
        VirtualEnchantment(EntityPlayerMP player) {
            super(player.inventory, player.worldObj, x(player), y(player), z(player));
        }

        @Override
        public boolean canInteractWith(EntityPlayer player) {
            return true;
        }
    }
}
