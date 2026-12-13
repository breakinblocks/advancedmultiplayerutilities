package com.breakinblocks.amu.commands.cheat;

import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.commands.AMUCommandBase;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.util.Translations;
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
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ContainerEnchantment;
import net.minecraft.inventory.ContainerRepair;
import net.minecraft.inventory.ContainerWorkbench;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.world.IInteractionObject;

public final class VirtualStationCommands implements AMUCommand {
    private interface ContainerFactory {
        Container create(InventoryPlayer inventory, EntityPlayerMP player);
    }

    private static final class Station {
        final String guiId;
        final String titleKey;
        final ContainerFactory factory;

        Station(String guiId, String titleKey, ContainerFactory factory) {
            this.guiId = guiId;
            this.titleKey = titleKey;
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
            stations.put("anvil", new Station("minecraft:anvil", "container.repair", VirtualAnvil::new));
        }
        if (misc.crafting.enabled) {
            stations.put(
                    "crafting", new Station("minecraft:crafting_table", "container.crafting", VirtualWorkbench::new));
        }
        if (misc.enchanting.enabled) {
            stations.put(
                    "enchanting",
                    new Station("minecraft:enchanting_table", "container.enchant", VirtualEnchantment::new));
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
                player.displayGui(new StationObject(station, player));
            }

            @Override
            protected List<String> complete(MinecraftServer server, ICommandSender sender, String[] args) {
                return args.length == 1 ? matching(args, stations.keySet()) : Collections.<String>emptyList();
            }
        });
        return commands;
    }

    private static final class StationObject implements IInteractionObject {
        private final Station station;
        private final EntityPlayerMP player;

        StationObject(Station station, EntityPlayerMP player) {
            this.station = station;
            this.player = player;
        }

        @Override
        public Container createContainer(InventoryPlayer playerInventory, EntityPlayer playerIn) {
            return station.factory.create(playerInventory, player);
        }

        @Override
        public String getGuiID() {
            return station.guiId;
        }

        @Override
        public String getName() {
            return station.titleKey;
        }

        @Override
        public boolean hasCustomName() {
            return false;
        }

        @Override
        public ITextComponent getDisplayName() {
            return Translations.translatable(station.titleKey);
        }
    }

    private static final class VirtualAnvil extends ContainerRepair {
        VirtualAnvil(InventoryPlayer inventory, EntityPlayerMP player) {
            super(inventory, player.world, player.getPosition(), player);
        }

        @Override
        public boolean canInteractWith(EntityPlayer player) {
            return true;
        }
    }

    private static final class VirtualWorkbench extends ContainerWorkbench {
        VirtualWorkbench(InventoryPlayer inventory, EntityPlayerMP player) {
            super(inventory, player.world, player.getPosition());
        }

        @Override
        public boolean canInteractWith(EntityPlayer player) {
            return true;
        }
    }

    private static final class VirtualEnchantment extends ContainerEnchantment {
        VirtualEnchantment(InventoryPlayer inventory, EntityPlayerMP player) {
            super(inventory, player.world, player.getPosition());
        }

        @Override
        public boolean canInteractWith(EntityPlayer player) {
            return true;
        }
    }
}
