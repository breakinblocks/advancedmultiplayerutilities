package com.breakinblocks.amu.commands.misc;

import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.commands.AMUCommandBase;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.integration.Permissions;
import com.breakinblocks.amu.moderation.VanishManager;
import com.breakinblocks.amu.util.Players;
import com.breakinblocks.amu.util.Text;
import com.breakinblocks.amu.util.Translations;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommand;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.EnumChatFormatting;

public final class NearCommand implements AMUCommand {
    private static final int DEFAULT_RADIUS = 200;
    private static final int DEFAULT_MAX_RADIUS = 16;

    @Override
    public boolean enabled() {
        return AMUConfig.get().misc.near.enabled;
    }

    @Override
    public List<ICommand> build() {
        return Collections.singletonList(new AMUCommandBase("near", 0) {
            @Override
            public String getUsage(ICommandSender sender) {
                return "/near [radius] or /near <player> [radius]";
            }

            @Override
            protected void run(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
                EntityPlayerMP target;
                int radius = DEFAULT_RADIUS;
                int index = 0;
                if (args.length > 0 && !isNumber(args[0])) {
                    if (!isAdmin(sender)) {
                        throw new CommandException("commands.generic.permission");
                    }
                    target = getPlayer(server, sender, args[0]);
                    index = 1;
                } else {
                    target = requirePlayer(sender);
                }
                if (args.length > index) {
                    radius = parseInt(args[index], 1);
                }
                show(server, sender, target, radius);
            }

            @Override
            protected List<String> complete(MinecraftServer server, ICommandSender sender, String[] args) {
                return args.length == 1 && isAdmin(sender) ? players(server, args) : Collections.<String>emptyList();
            }
        });
    }

    private static boolean isNumber(String text) {
        try {
            Integer.parseInt(text);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private static void show(
            MinecraftServer server, ICommandSender sender, EntityPlayerMP target, int requestedRadius) {
        int radius = requestedRadius;
        boolean admin = AMUCommandBase.isAdmin(sender);
        EntityPlayerMP self = AMUCommandBase.player(sender);
        if (!admin && self != null) {
            int max = Permissions.getInt(self, DEFAULT_MAX_RADIUS, "amu.near.max_radius");
            if (radius > max) {
                AMUCommandBase.reply(
                        sender, Translations.translatable("amu.near.limit_radius", max), EnumChatFormatting.GOLD);
                radius = max;
            }
        }
        int radiusSquared = radius * radius;
        List<EntityPlayerMP> nearby = Players.all(server).stream()
                .filter(other -> other != target)
                .filter(other -> other.worldObj == target.worldObj)
                .filter(other -> admin || !VanishManager.isVanished(other.getUniqueID()))
                .filter(other -> other.getDistanceSqToEntity(target) < radiusSquared)
                .sorted(Comparator.comparingDouble(other -> other.getDistanceSqToEntity(target)))
                .collect(Collectors.toList());
        AMUCommandBase.reply(
                sender,
                Translations.translatable("amu.near.players_within", nearby.size(), radius),
                EnumChatFormatting.YELLOW);
        for (EntityPlayerMP other : nearby) {
            String distance = String.format(Locale.ROOT, "%.2f", other.getDistanceToEntity(target));
            AMUCommandBase.reply(
                    sender,
                    Text.color(
                            Text.join(Text.literal("• "), other.func_145748_c_(), " - " + distance + "m"),
                            EnumChatFormatting.AQUA));
        }
    }
}
