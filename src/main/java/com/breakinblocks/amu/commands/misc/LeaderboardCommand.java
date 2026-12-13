package com.breakinblocks.amu.commands.misc;

import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.commands.AMUCommandBase;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.PlayerData;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.util.Leaderboard;
import com.breakinblocks.amu.util.Text;
import com.breakinblocks.amu.util.Translations;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.stream.Collectors;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommand;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.stats.StatisticsFile;
import net.minecraft.util.EnumChatFormatting;

public final class LeaderboardCommand implements AMUCommand {
    @Override
    public boolean enabled() {
        return AMUConfig.get().misc.leaderboard.enabled;
    }

    @Override
    public List<ICommand> build() {
        List<String> names = Leaderboard.all().stream().map(Leaderboard::name).collect(Collectors.toList());
        return Collections.singletonList(new AMUCommandBase("leaderboard", 0) {
            @Override
            public String getUsage(ICommandSender sender) {
                return "/leaderboard <" + String.join("|", names) + ">";
            }

            @Override
            protected void run(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
                Leaderboard<?> leaderboard = null;
                if (args.length > 0) {
                    String wanted = args[0].toLowerCase(Locale.ROOT);
                    for (Leaderboard<?> candidate : Leaderboard.all()) {
                        if (candidate.name().equals(wanted)) {
                            leaderboard = candidate;
                        }
                    }
                }
                if (leaderboard == null) {
                    throw new CommandException(getUsage(sender));
                }
                show(server, sender, leaderboard);
            }

            @Override
            protected List<String> complete(MinecraftServer server, ICommandSender sender, String[] args) {
                return args.length == 1 ? matching(args, names) : Collections.<String>emptyList();
            }
        });
    }

    private static <N extends Number> void show(
            MinecraftServer server, ICommandSender sender, Leaderboard<N> leaderboard) {
        AMUCommandBase.reply(
                sender,
                Text.join(
                        Text.literal("== "),
                        Translations.translatable("amu.leaderboard.header", leaderboard.title()),
                        Text.colored(" ==", EnumChatFormatting.DARK_GREEN)));
        if (!Leaderboard.statsDirectory(server).isDirectory()) {
            AMUCommandBase.reply(sender, Translations.translatable("amu.leaderboard.no_data"), EnumChatFormatting.GRAY);
            return;
        }
        List<Entry<N>> entries = new ArrayList<>();
        for (UUID uuid : PlayerDataStore.allKnownPlayers()) {
            PlayerData data = PlayerDataStore.getOrCreate(server, uuid).orElse(null);
            if (data == null) {
                continue;
            }
            StatisticsFile stats = Leaderboard.statsFor(server, uuid);
            N value = leaderboard.valueOf(stats);
            if (leaderboard.include(value)) {
                entries.add(new Entry<>(data, value));
            }
        }
        entries.sort(Comparator.comparingDouble((Entry<N> entry) -> entry.value.doubleValue())
                .reversed());
        if (entries.isEmpty()) {
            AMUCommandBase.reply(sender, Translations.translatable("amu.leaderboard.no_data"), EnumChatFormatting.GRAY);
            return;
        }
        EntityPlayerMP self = AMUCommandBase.player(sender);
        UUID selfId = self == null ? null : self.getUniqueID();
        for (int i = 0; i < Math.min(20, entries.size()); i++) {
            Entry<N> entry = entries.get(i);
            String rank = String.format(Locale.ROOT, "#%02d ", i + 1);
            EnumChatFormatting rankColor;
            switch (i) {
                case 0:
                    rankColor = EnumChatFormatting.GOLD;
                    break;
                case 1:
                    rankColor = EnumChatFormatting.AQUA;
                    break;
                case 2:
                    rankColor = EnumChatFormatting.RED;
                    break;
                default:
                    rankColor = EnumChatFormatting.GRAY;
            }
            boolean isSelf = entry.data.uuid().equals(selfId);
            AMUCommandBase.reply(
                    sender,
                    Text.color(
                            Text.join(
                                    Text.colored(rank, rankColor),
                                    Text.colored(
                                            entry.data.name(),
                                            isSelf ? EnumChatFormatting.GREEN : EnumChatFormatting.YELLOW),
                                    ": ",
                                    Text.colored(leaderboard.format(entry.value), EnumChatFormatting.WHITE)),
                            EnumChatFormatting.GRAY));
        }
    }

    private static final class Entry<N extends Number> {
        final PlayerData data;
        final N value;

        Entry(PlayerData data, N value) {
            this.data = data;
            this.value = value;
        }
    }
}
