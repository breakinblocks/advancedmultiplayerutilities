package com.breakinblocks.amu.commands.moderation;

import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.PlayerData;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.data.TeleportPos;
import com.breakinblocks.amu.moderation.VanishManager;
import com.breakinblocks.amu.util.TimeFormat;
import com.breakinblocks.amu.util.Translations;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerPlayer;

public final class SeenCommand implements AMUCommand {
    @Override
    public boolean enabled() {
        return AMUConfig.get().misc.seen.enabled;
    }

    @Override
    public List<LiteralArgumentBuilder<CommandSourceStack>> build() {
        return List.of(Commands.literal("seen")
                .then(Commands.argument("player", GameProfileArgument.gameProfile())
                        .executes(ctx -> seen(
                                ctx.getSource(),
                                GameProfileArgument.getGameProfiles(ctx, "player")
                                        .iterator()
                                        .next()))));
    }

    private static int seen(CommandSourceStack source, GameProfile profile) throws CommandSyntaxException {
        PlayerData data =
                PlayerDataStore.getOrCreate(source.getServer(), profile.getId()).orElse(null);
        if (data == null) {
            source.sendFailure(Translations.translatable("amu.unknown_player", profile.getName()));
            return 0;
        }
        boolean admin = source.hasPermission(2);
        ServerPlayer online = source.getServer().getPlayerList().getPlayer(profile.getId());
        boolean visibleOnline = online != null && (admin || !VanishManager.isVanished(profile.getId()));
        if (visibleOnline) {
            source.sendSuccess(
                    () -> Translations.translatable("amu.seen.online", profile.getName())
                            .withStyle(ChatFormatting.GREEN),
                    false);
        } else {
            long logout = data.lastLogoutTime();
            source.sendSuccess(
                    () -> Translations.translatable(
                                    "amu.seen.offline",
                                    profile.getName(),
                                    TimeFormat.dateTime(logout),
                                    TimeFormat.ago(logout))
                            .withStyle(ChatFormatting.YELLOW),
                    false);
        }
        long first = data.firstJoinTime();
        source.sendSuccess(
                () -> Translations.translatable("amu.seen.first_join", TimeFormat.dateTime(first))
                        .withStyle(ChatFormatting.GRAY),
                false);
        if (admin) {
            TeleportPos pos = online != null ? TeleportPos.of(online) : data.lastSeen();
            MutableComponent line = Translations.translatable(
                            "amu.seen.position", pos.dimensionLabel(), pos.posAsString())
                    .withStyle(ChatFormatting.AQUA);
            line.withStyle(Style.EMPTY
                    .withColor(ChatFormatting.AQUA)
                    .withClickEvent(new ClickEvent(
                            ClickEvent.Action.RUN_COMMAND,
                            "/execute in " + pos.dimension().location() + " run tp @s " + pos.posAsString()))
                    .withHoverEvent(new HoverEvent(
                            HoverEvent.Action.SHOW_TEXT, Translations.translatable("amu.click_to_teleport"))));
            source.sendSuccess(() -> line, false);
        }
        return 1;
    }
}
