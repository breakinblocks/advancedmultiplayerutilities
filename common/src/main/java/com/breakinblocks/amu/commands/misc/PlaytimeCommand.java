package com.breakinblocks.amu.commands.misc;

import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.util.Leaderboard;
import com.breakinblocks.amu.util.TimeFormat;
import com.breakinblocks.amu.util.Translations;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;

public final class PlaytimeCommand implements AMUCommand {
    public PlaytimeCommand() {}

    @Override
    public boolean enabled() {
        return AMUConfig.get().misc.playtime.enabled;
    }

    @Override
    public List<LiteralArgumentBuilder<CommandSourceStack>> build() {
        return List.of(Commands.literal("playtime")
                .executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    return show(ctx.getSource(), player.getGameProfile().getName(), player.getUUID());
                })
                .then(Commands.argument("player", GameProfileArgument.gameProfile())
                        .requires(source -> source.hasPermission(2))
                        .executes(ctx -> {
                            GameProfile profile = GameProfileArgument.getGameProfiles(ctx, "player")
                                    .iterator()
                                    .next();
                            return show(ctx.getSource(), profile.getName(), profile.getId());
                        })));
    }

    private static int show(CommandSourceStack source, String name, UUID uuid) {
        long ticks = Leaderboard.statsFor(source.getServer(), uuid).getValue(Stats.CUSTOM.get(Stats.PLAY_TIME));
        String formatted = TimeFormat.ticksToPlaytime(ticks);
        source.sendSuccess(
                () -> Translations.translatable("amu.playtime.line", name, formatted)
                        .withStyle(ChatFormatting.AQUA),
                false);
        return 1;
    }
}
