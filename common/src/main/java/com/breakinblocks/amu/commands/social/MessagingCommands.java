package com.breakinblocks.amu.commands.social;

import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.PlayerData;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.social.Messaging;
import com.breakinblocks.amu.util.Translations;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.server.players.NameAndId;

public final class MessagingCommands implements AMUCommand {
    public MessagingCommands() {}

    @Override
    public boolean enabled() {
        return AMUConfig.get().misc.messaging.enabled;
    }

    @Override
    public List<LiteralArgumentBuilder<CommandSourceStack>> build() {
        return List.of(
                privateMessage("pm"),
                privateMessage("m"),
                Commands.literal("r")
                        .then(Commands.argument("message", StringArgumentType.greedyString())
                                .executes(ctx -> reply(
                                        ctx.getSource().getPlayerOrException(),
                                        StringArgumentType.getString(ctx, "message")))),
                Commands.literal("ignore")
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> ignore(
                                        ctx.getSource().getPlayerOrException(),
                                        EntityArgument.getPlayer(ctx, "player")))),
                Commands.literal("ignorelist")
                        .executes(ctx -> ignoreList(ctx.getSource().getPlayerOrException())));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> privateMessage(String literal) {
        return Commands.literal(literal)
                .then(Commands.argument("player", EntityArgument.player())
                        .then(Commands.argument("message", StringArgumentType.greedyString())
                                .executes(ctx -> send(
                                        ctx.getSource().getPlayerOrException(),
                                        EntityArgument.getPlayer(ctx, "player"),
                                        StringArgumentType.getString(ctx, "message")))));
    }

    private static boolean muted(ServerPlayer sender) {
        if (PlayerDataStore.get(sender.getUUID()).map(PlayerData::isMuted).orElse(false)) {
            sender.sendSystemMessage(
                    Translations.translatable("amu.mute.you_are_muted").withStyle(ChatFormatting.RED), false);
            return true;
        }
        return false;
    }

    private static int send(ServerPlayer sender, ServerPlayer receiver, String message) {
        if (muted(sender)) {
            return 0;
        }
        Messaging.sendPrivate(sender, receiver, message);
        return 1;
    }

    private static int reply(ServerPlayer sender, String message) {
        if (muted(sender)) {
            return 0;
        }
        UUID partner = PlayerDataStore.get(sender.getUUID())
                .map(PlayerData::lastMessagePartner)
                .orElse(null);
        if (partner == null) {
            sender.sendSystemMessage(
                    Translations.translatable("amu.pm.nobody_to_reply").withStyle(ChatFormatting.RED), false);
            return 0;
        }
        ServerPlayer receiver = sender.level().getServer().getPlayerList().getPlayer(partner);
        if (receiver == null) {
            sender.sendSystemMessage(
                    Translations.translatable("amu.pm.partner_offline").withStyle(ChatFormatting.RED), false);
            return 0;
        }
        Messaging.sendPrivate(sender, receiver, message);
        return 1;
    }

    private static int ignore(ServerPlayer player, ServerPlayer target) {
        if (target.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)) {
            player.sendSystemMessage(
                    Translations.translatable("amu.ignore.cannot").withStyle(ChatFormatting.RED), false);
            return 0;
        }
        boolean added = Messaging.toggleIgnore(player, target.getUUID());
        player.sendSystemMessage(
                Translations.translatable(added ? "amu.ignore.added" : "amu.ignore.removed", target.getDisplayName())
                        .withStyle(ChatFormatting.GRAY),
                false);
        return 1;
    }

    private static int ignoreList(ServerPlayer player) {
        PlayerData data = PlayerDataStore.getOrCreate(player).orElse(null);
        if (data == null || data.ignored().isEmpty()) {
            player.sendSystemMessage(
                    Translations.translatable("amu.ignore.list_empty").withStyle(ChatFormatting.GRAY), false);
            return 1;
        }
        MinecraftServer server = player.level().getServer();
        player.sendSystemMessage(
                Translations.translatable(
                                "amu.ignore.list_header", data.ignored().size())
                        .withStyle(ChatFormatting.GOLD),
                false);
        for (UUID uuid : data.ignored()) {
            String name = server.services().nameToIdCache() == null
                    ? uuid.toString()
                    : server.services()
                            .nameToIdCache()
                            .get(uuid)
                            .map(NameAndId::name)
                            .orElse(uuid.toString());
            player.sendSystemMessage(Component.literal("• " + name).withStyle(ChatFormatting.AQUA), false);
        }
        return 1;
    }
}
