package com.breakinblocks.amu.commands.misc;

import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.commands.AMUCommandBase;
import com.breakinblocks.amu.config.AMUConfig;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommand;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;

import java.util.Collections;
import java.util.List;

public final class HatCommand implements AMUCommand {
    @Override
    public boolean enabled() {
        return AMUConfig.get().misc.hat.enabled;
    }

    @Override
    public List<ICommand> build() {
        return Collections.singletonList(new AMUCommandBase("hat", 2) {
            @Override
            protected void run(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
                EntityPlayerMP player = requirePlayer(sender);
                ItemStack head = player.getItemStackFromSlot(EntityEquipmentSlot.HEAD);
                ItemStack hand = player.getItemStackFromSlot(EntityEquipmentSlot.MAINHAND);
                player.setItemStackToSlot(EntityEquipmentSlot.HEAD, hand);
                player.setItemStackToSlot(EntityEquipmentSlot.MAINHAND, head);
                player.inventoryContainer.detectAndSendChanges();
            }
        });
    }
}
