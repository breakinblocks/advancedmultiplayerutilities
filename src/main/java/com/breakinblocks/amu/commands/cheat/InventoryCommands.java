package com.breakinblocks.amu.commands.cheat;

import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.commands.AMUCommandBase;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.util.Translations;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommand;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ContainerChest;
import net.minecraft.inventory.IInventory;
import net.minecraft.network.play.server.S2DPacketOpenWindow;
import net.minecraft.server.MinecraftServer;

public final class InventoryCommands implements AMUCommand {
    @Override
    public boolean enabled() {
        return AMUConfig.get().admin.invsee.enabled || AMUConfig.get().misc.enderchest.enabled;
    }

    @Override
    public List<ICommand> build() {
        List<ICommand> commands = new ArrayList<>();
        if (AMUConfig.get().admin.invsee.enabled) {
            commands.add(new AMUCommandBase("invsee", 2) {
                @Override
                public String getUsage(ICommandSender sender) {
                    return "/invsee <player>";
                }

                @Override
                protected void run(MinecraftServer server, ICommandSender sender, String[] args)
                        throws CommandException {
                    if (args.length == 0) {
                        throw new CommandException(getUsage(sender));
                    }
                    EntityPlayerMP viewer = requirePlayer(sender);
                    EntityPlayerMP target = getPlayer(server, sender, args[0]);
                    openChest(viewer, new PlayerInventoryView(target), target.getDisplayName(), false);
                }

                @Override
                protected List<String> complete(MinecraftServer server, ICommandSender sender, String[] args) {
                    return args.length == 1 ? players(server, args) : Collections.<String>emptyList();
                }
            });
        }
        if (AMUConfig.get().misc.enderchest.enabled) {
            commands.add(new AMUCommandBase("enderchest", 0) {
                @Override
                public String getUsage(ICommandSender sender) {
                    return "/enderchest [player]";
                }

                @Override
                protected void run(MinecraftServer server, ICommandSender sender, String[] args)
                        throws CommandException {
                    EntityPlayerMP viewer = requirePlayer(sender);
                    EntityPlayerMP target = viewer;
                    if (args.length > 0) {
                        if (!isAdmin(sender)) {
                            throw new CommandException("commands.generic.permission");
                        }
                        target = getPlayer(server, sender, args[0]);
                    }
                    String title = Translations.text("container.enderchest");
                    if (!viewer.getUniqueID().equals(target.getUniqueID())) {
                        title = title + " (" + target.getDisplayName() + ")";
                    }
                    openChest(viewer, target.getInventoryEnderChest(), title, false);
                }

                @Override
                protected List<String> complete(MinecraftServer server, ICommandSender sender, String[] args) {
                    return args.length == 1 && isAdmin(sender)
                            ? players(server, args)
                            : Collections.<String>emptyList();
                }
            });
        }
        return commands;
    }

    public static String clampTitle(String title) {
        return title.length() <= 32 ? title : title.substring(0, 32);
    }

    public static void openChest(EntityPlayerMP viewer, IInventory inventory, String title, boolean readOnly) {
        if (viewer.openContainer != viewer.inventoryContainer) {
            viewer.closeScreen();
        }
        viewer.getNextWindowId();
        viewer.playerNetServerHandler.sendPacket(new S2DPacketOpenWindow(
                viewer.currentWindowId, 0, clampTitle(title), inventory.getSizeInventory(), true));
        Container container = readOnly
                ? new ReadOnlyChestContainer(viewer.inventory, inventory)
                : new ContainerChest(viewer.inventory, inventory);
        container.windowId = viewer.currentWindowId;
        container.addCraftingToCrafters(viewer);
        viewer.openContainer = container;
    }
}
