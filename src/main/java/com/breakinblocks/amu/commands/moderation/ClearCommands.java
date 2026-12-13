package com.breakinblocks.amu.commands.moderation;

import com.breakinblocks.amu.backup.InventoryBackups;
import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.commands.AMUCommandBase;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.util.Translations;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommand;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.EnumChatFormatting;

public final class ClearCommands implements AMUCommand {
    @Override
    public boolean enabled() {
        return AMUConfig.get().admin.clear.enabled;
    }

    @Override
    public List<ICommand> build() {
        return Arrays.asList(
                new AMUCommandBase("clearinv", 2) {
                    @Override
                    public String getUsage(ICommandSender sender) {
                        return "/clearinv <player>";
                    }

                    @Override
                    protected void run(MinecraftServer server, ICommandSender sender, String[] args)
                            throws CommandException {
                        if (args.length == 0) {
                            throw new CommandException(getUsage(sender));
                        }
                        clearInventory(server, sender, getPlayer(server, sender, args[0]));
                    }

                    @Override
                    protected List<String> complete(MinecraftServer server, ICommandSender sender, String[] args) {
                        return args.length == 1 ? players(server, args) : Collections.<String>emptyList();
                    }
                },
                new AMUCommandBase("clearground", 2) {
                    @Override
                    public String getUsage(ICommandSender sender) {
                        return "/clearground [radius]";
                    }

                    @Override
                    protected void run(MinecraftServer server, ICommandSender sender, String[] args)
                            throws CommandException {
                        int radius = args.length > 0 ? parseInt(args[0], 1, 512) : 64;
                        clearGround(server, sender, radius);
                    }
                });
    }

    private static void clearInventory(MinecraftServer server, ICommandSender sender, EntityPlayerMP target) {
        InventoryBackups.snapshot(target, "pre_restore", "");
        int removed = 0;
        for (int slot = 0; slot < target.inventory.getSizeInventory(); slot++) {
            ItemStack stack = target.inventory.getStackInSlot(slot);
            if (stack != null) {
                removed++;
            }
        }
        for (int slot = 0; slot < target.inventory.getSizeInventory(); slot++) {
            target.inventory.setInventorySlotContents(slot, null);
        }
        target.inventoryContainer.detectAndSendChanges();
        AMUCommandBase.reply(
                target, Translations.translatable("amu.clear.inventory_cleared_by_admin"), EnumChatFormatting.RED);
        AMUCommandBase.announce(
                server,
                sender,
                Translations.translatable("amu.clear.inventory_cleared", target.func_145748_c_(), removed));
    }

    private static void clearGround(MinecraftServer server, ICommandSender sender, int radius) {
        ChunkCoordinates center = sender.getPlayerCoordinates();
        AxisAlignedBB box = AxisAlignedBB.getBoundingBox(
                        center.posX, center.posY, center.posZ, center.posX + 1, center.posY + 1, center.posZ + 1)
                .expand(radius, radius, radius);
        List<EntityItem> items = sender.getEntityWorld().getEntitiesWithinAABB(EntityItem.class, box);
        items.forEach(EntityItem::setDead);
        AMUCommandBase.announce(
                server, sender, Translations.translatable("amu.clear.ground_cleared", items.size(), radius));
    }
}
