package com.breakinblocks.amu.commands.teleport;

import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.commands.AMUCommandBase;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.data.TeleportPos;
import com.breakinblocks.amu.util.Dimensions;
import com.breakinblocks.amu.util.Text;
import com.breakinblocks.amu.util.TimeFormat;
import com.breakinblocks.amu.util.Translations;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommand;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.EnumChatFormatting;

public final class BackCommands implements AMUCommand {
    @Override
    public boolean enabled() {
        return AMUConfig.get().teleportation.back.enabled || AMUConfig.get().teleportation.backtodeath.enabled;
    }

    @Override
    public List<ICommand> build() {
        List<ICommand> commands = new ArrayList<>();
        if (AMUConfig.get().teleportation.back.enabled) {
            commands.add(new AMUCommandBase("back", 0) {
                @Override
                protected void run(MinecraftServer server, ICommandSender sender, String[] args)
                        throws CommandException {
                    EntityPlayerMP player = requirePlayer(sender);
                    PlayerDataStore.getOrCreate(player).ifPresent(data -> {
                        if (data.teleportHistory().isEmpty()) {
                            player.addChatMessage(Text.color(
                                    Translations.translatable("amu.back.history_empty"), EnumChatFormatting.RED));
                            return;
                        }
                        data.backTeleporter
                                .teleport(
                                        player,
                                        p -> Optional.of(
                                                data.teleportHistory().getLast().safeFor(p)))
                                .report(player);
                    });
                }
            });
        }
        if (AMUConfig.get().teleportation.backtodeath.enabled) {
            commands.add(new AMUCommandBase("deathpoint", 0) {
                @Override
                protected void run(MinecraftServer server, ICommandSender sender, String[] args)
                        throws CommandException {
                    EntityPlayerMP player = requirePlayer(sender);
                    PlayerDataStore.getOrCreate(player).ifPresent(data -> {
                        TeleportPos death = data.lastDeath();
                        if (death == null) {
                            player.addChatMessage(
                                    Text.color(Translations.translatable("amu.death.none"), EnumChatFormatting.RED));
                            return;
                        }
                        String where = death.dimension() == player.dimension
                                ? death.posAsString()
                                : Dimensions.label(death.dimension()) + " " + death.posAsString();
                        player.addChatMessage(Text.color(
                                Translations.translatable(
                                        "amu.death.point", where, TimeFormat.ago(data.lastDeathTime())),
                                EnumChatFormatting.GOLD));
                    });
                }
            });
            commands.add(new AMUCommandBase("backtodeath", 0) {
                @Override
                protected void run(MinecraftServer server, ICommandSender sender, String[] args)
                        throws CommandException {
                    EntityPlayerMP player = requirePlayer(sender);
                    PlayerDataStore.getOrCreate(player).ifPresent(data -> {
                        TeleportPos death = data.lastDeath();
                        if (death == null) {
                            player.addChatMessage(
                                    Text.color(Translations.translatable("amu.death.none"), EnumChatFormatting.RED));
                            return;
                        }
                        data.backToDeathTeleporter
                                .teleport(player, p -> Optional.of(death.safeFor(p)))
                                .report(player);
                    });
                }
            });
        }
        return commands;
    }
}
