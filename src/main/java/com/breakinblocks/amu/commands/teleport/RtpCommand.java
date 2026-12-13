package com.breakinblocks.amu.commands.teleport;

import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.commands.AMUCommandBase;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.teleport.DimensionFilter;
import com.breakinblocks.amu.teleport.RtpSearch;
import com.breakinblocks.amu.util.Dimensions;
import com.breakinblocks.amu.util.Text;
import com.breakinblocks.amu.util.Translations;
import java.util.Collections;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommand;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.world.WorldServer;

public final class RtpCommand implements AMUCommand {
    @Override
    public boolean enabled() {
        return AMUConfig.get().teleportation.rtp.enabled;
    }

    @Override
    public List<ICommand> build() {
        return Collections.singletonList(new AMUCommandBase("rtp", 0) {
            @Override
            protected void run(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
                AMUConfig.Rtp rtp = AMUConfig.get().teleportation.rtp;
                EntityPlayerMP player = requirePlayer(sender);
                WorldServer target = null;
                int index = 0;
                if (args.length > 0 && args[0].equalsIgnoreCase("dimension")) {
                    if (!rtp.otherDimension(player)) {
                        throw new CommandException("commands.generic.permission");
                    }
                    if (args.length < 2) {
                        throw new CommandException("/rtp dimension <dimension> [max] | [min max]");
                    }
                    Integer dim = Dimensions.parse(args[1]);
                    target = dim == null ? null : Dimensions.world(server, dim);
                    if (target == null) {
                        throw new CommandException(Translations.text("amu.teleport.dimension_not_found"));
                    }
                    index = 2;
                }
                int min = rtp.minDistance;
                int max = rtp.maxDistance;
                int remaining = args.length - index;
                if (remaining == 1) {
                    if (!rtp.customMax(player)) {
                        throw new CommandException("commands.generic.permission");
                    }
                    max = parseInt(args[index], rtp.minDistance, rtp.maxDistance);
                } else if (remaining >= 2) {
                    if (!rtp.customMinMax(player)) {
                        throw new CommandException("commands.generic.permission");
                    }
                    min = parseInt(args[index], 0, rtp.maxDistance);
                    max = parseInt(args[index + 1], 0, rtp.maxDistance);
                }
                rtp(player, target, min, max);
            }

            @Override
            protected List<String> complete(MinecraftServer server, ICommandSender sender, String[] args) {
                if (args.length == 1) {
                    return matching(args, "dimension");
                }
                return Collections.emptyList();
            }
        });
    }

    private static void rtp(EntityPlayerMP player, @Nullable WorldServer target, int minDistance, int maxDistance) {
        WorldServer world = target == null ? player.getServerForPlayer() : target;
        if (maxDistance < minDistance) {
            player.addChatMessage(
                    Text.color(Translations.translatable("amu.rtp.max_less_than_min"), EnumChatFormatting.RED));
            return;
        }
        boolean exempt = player.canCommandSenderUseCommand(2, "")
                && AMUConfig.get().teleportation.adminsExemptDimensionBlacklists;
        if (!exempt && !DimensionFilter.isRtpAllowed(world.provider.dimensionId)) {
            player.addChatMessage(Text.color(Translations.translatable("amu.rtp.not_here"), EnumChatFormatting.RED));
            return;
        }
        PlayerDataStore.getOrCreate(player)
                .ifPresent(data -> data.rtpTeleporter
                        .teleport(player, p -> {
                            p.addChatMessage(Translations.translatable("amu.rtp.looking"));
                            return RtpSearch.find(world, p, minDistance, maxDistance);
                        })
                        .report(player));
    }
}
