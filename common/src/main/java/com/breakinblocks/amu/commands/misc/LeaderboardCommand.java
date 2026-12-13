package com.breakinblocks.amu.commands.misc;

import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.PlayerData;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.util.Leaderboard;
import com.breakinblocks.amu.util.Translations;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.ServerStatsCounter;
import net.minecraft.world.level.storage.LevelResource;

public final class LeaderboardCommand implements AMUCommand {
    private static final TextColor SILVER = TextColor.fromRgb(0xB0D9FF);
    private static final TextColor BRONZE = TextColor.fromRgb(0xCD7F32);
    private static final TextColor PLAIN = TextColor.fromRgb(0xB4B4B4);

    public LeaderboardCommand() {}

    @Override
    public boolean enabled() {
        return AMUConfig.get().misc.leaderboard.enabled;
    }

    @Override
    public List<LiteralArgumentBuilder<CommandSourceStack>> build() {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("leaderboard");
        for (Leaderboard<?> leaderboard : Leaderboard.all()) {
            root.then(Commands.literal(leaderboard.name()).executes(ctx -> show(ctx.getSource(), leaderboard)));
        }
        return List.of(root);
    }

    private static <N extends Number> int show(CommandSourceStack source, Leaderboard<N> leaderboard) {
        MinecraftServer server = source.getServer();
        source.sendSuccess(
                () -> Component.literal("== ")
                        .append(Translations.translatable("amu.leaderboard.header", leaderboard.title()))
                        .append(Component.literal(" ==").withStyle(ChatFormatting.DARK_GREEN)),
                false);
        if (Files.notExists(server.getWorldPath(LevelResource.PLAYER_STATS_DIR))) {
            source.sendSuccess(
                    () -> Translations.translatable("amu.leaderboard.no_data").withStyle(ChatFormatting.GRAY), false);
            return 1;
        }
        List<Entry<N>> entries = new ArrayList<>();
        for (UUID uuid : PlayerDataStore.allKnownPlayers()) {
            PlayerData data = PlayerDataStore.getOrCreate(server, uuid).orElse(null);
            if (data == null) {
                continue;
            }
            ServerStatsCounter stats = Leaderboard.statsFor(server, uuid);
            N value = leaderboard.valueOf(stats);
            if (leaderboard.include(value)) {
                entries.add(new Entry<>(data, value));
            }
        }
        entries.sort(
                Comparator.comparingDouble((Entry<N> entry) -> entry.value().doubleValue())
                        .reversed());
        if (entries.isEmpty()) {
            source.sendSuccess(
                    () -> Translations.translatable("amu.leaderboard.no_data").withStyle(ChatFormatting.GRAY), false);
            return 1;
        }
        UUID self = source.getEntity() instanceof ServerPlayer player ? player.getUUID() : null;
        for (int i = 0; i < Math.min(20, entries.size()); i++) {
            Entry<N> entry = entries.get(i);
            String rank = String.format("#%02d ", i + 1);
            Style rankStyle =
                    switch (i) {
                        case 0 -> Style.EMPTY.withColor(ChatFormatting.GOLD);
                        case 1 -> Style.EMPTY.withColor(SILVER);
                        case 2 -> Style.EMPTY.withColor(BRONZE);
                        default -> Style.EMPTY.withColor(PLAIN);
                    };
            boolean isSelf = entry.data().uuid().equals(self);
            MutableComponent line = Component.literal("")
                    .withStyle(ChatFormatting.GRAY)
                    .append(Component.literal(rank).withStyle(rankStyle))
                    .append(Component.literal(entry.data().name())
                            .withStyle(isSelf ? ChatFormatting.GREEN : ChatFormatting.YELLOW))
                    .append(Component.literal(": "))
                    .append(Component.literal(leaderboard.format(entry.value())).withStyle(ChatFormatting.WHITE));
            source.sendSuccess(() -> line, false);
        }
        return 1;
    }

    private record Entry<N extends Number>(PlayerData data, N value) {}
}
