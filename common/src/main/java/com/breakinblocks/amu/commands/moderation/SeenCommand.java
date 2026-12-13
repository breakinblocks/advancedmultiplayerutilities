package com.breakinblocks.amu.commands.moderation;

import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.PlayerData;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.data.TeleportPos;
import com.breakinblocks.amu.moderation.VanishManager;
import com.breakinblocks.amu.util.TimeFormat;
import com.breakinblocks.amu.util.Translations;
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
import net.minecraft.server.permissions.Permissions;
import net.minecraft.server.players.NameAndId;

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

    private static int seen(CommandSourceStack source, NameAndId profile) throws CommandSyntaxException {
        PlayerData data =
                PlayerDataStore.getOrCreate(source.getServer(), profile.id()).orElse(null);
        if (data == null) {
            source.sendFailure(Translations.translatable("amu.unknown_player", profile.name()));
            return 0;
        }
        boolean admin = source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
        ServerPlayer online = source.getServer().getPlayerList().getPlayer(profile.id());
        boolean visibleOnline = online != null && (admin || !VanishManager.isVanished(profile.id()));
        if (visibleOnline) {
            source.sendSuccess(
                    () -> Translations.translatable("amu.seen.online", profile.name())
                            .withStyle(ChatFormatting.GREEN),
                    false);
        } else {
            long logout = data.lastLogoutTime();
            source.sendSuccess(
                    () -> Translations.translatable(
                                    "amu.seen.offline",
                                    profile.name(),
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
                    .withClickEvent(new ClickEvent.RunCommand(
                            "/execute in " + pos.dimension().identifier() + " run tp @s " + pos.posAsString()))
                    .withHoverEvent(new HoverEvent.ShowText(Translations.translatable("amu.click_to_teleport"))));
            source.sendSuccess(() -> line, false);
        }
        return 1;
    }
}
