package com.breakinblocks.amu.commands.teleport;

import com.breakinblocks.amu.api.TeleportResult;
import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.commands.CommandNames;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.PlayerData;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.data.TeleportPos;
import com.breakinblocks.amu.integration.Permissions;
import com.breakinblocks.amu.moderation.VanishManager;
import com.breakinblocks.amu.teleport.TeleportRequests;
import com.breakinblocks.amu.util.Translations;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerPlayer;

public final class TpaCommands implements AMUCommand {
    public TpaCommands() {}

    @Override
    public boolean enabled() {
        return AMUConfig.get().teleportation.tpa.enabled;
    }

    @Override
    public List<LiteralArgumentBuilder<CommandSourceStack>> build() {
        return List.of(
                Commands.literal("tpa")
                        .then(Commands.argument("target", EntityArgument.player())
                                .executes(context -> request(
                                        context.getSource().getPlayerOrException(),
                                        EntityArgument.getPlayer(context, "target"),
                                        false))),
                Commands.literal("tpahere")
                        .then(Commands.argument("target", EntityArgument.player())
                                .executes(context -> request(
                                        context.getSource().getPlayerOrException(),
                                        EntityArgument.getPlayer(context, "target"),
                                        true))),
                Commands.literal("tpaccept")
                        .then(Commands.argument("id", StringArgumentType.string())
                                .executes(context -> accept(
                                        context.getSource().getPlayerOrException(),
                                        StringArgumentType.getString(context, "id")))),
                Commands.literal("tpdeny")
                        .then(Commands.argument("id", StringArgumentType.string())
                                .executes(context -> deny(
                                        context.getSource().getPlayerOrException(),
                                        StringArgumentType.getString(context, "id")))),
                Commands.literal("tptoggle")
                        .executes(context -> toggle(context.getSource().getPlayerOrException())),
                Commands.literal("tpauto")
                        .executes(context -> listAuto(context.getSource().getPlayerOrException()))
                        .then(Commands.argument("player", GameProfileArgument.gameProfile())
                                .executes(context -> toggleAuto(
                                        context.getSource().getPlayerOrException(),
                                        GameProfileArgument.getGameProfiles(context, "player")
                                                .iterator()
                                                .next()))));
    }

    private static int request(ServerPlayer source, ServerPlayer target, boolean here) {
        PlayerData sourceData = PlayerDataStore.getOrCreate(source).orElse(null);
        PlayerData targetData = PlayerDataStore.getOrCreate(target).orElse(null);
        if (sourceData == null || targetData == null) {
            return 0;
        }
        if (!VanishManager.canSee(source, target.getUUID())) {
            source.displayClientMessage(
                    Translations.translatable("amu.tpa.player_not_found").withStyle(ChatFormatting.RED), false);
            return 0;
        }
        if (source == target) {
            source.displayClientMessage(
                    Translations.translatable("amu.tpa.self").withStyle(ChatFormatting.RED), false);
            return 0;
        }
        if (targetData.tpaDisabled() && !Permissions.getBool(source, false, "amu.tpa.bypass_toggle")) {
            source.displayClientMessage(
                    Translations.translatable("amu.tpa.not_accepting").withStyle(ChatFormatting.RED), false);
            return 0;
        }
        if (TeleportRequests.find(source.getUUID(), target.getUUID()).isPresent()) {
            source.displayClientMessage(
                    Translations.translatable("amu.tpa.already_sent").withStyle(ChatFormatting.RED), false);
            return 0;
        }
        TeleportResult cooldown =
                here ? targetData.tpaTeleporter.checkCooldown(target) : sourceData.tpaTeleporter.checkCooldown(source);
        if (!cooldown.isSuccess()) {
            return cooldown.report(source);
        }
        TeleportRequests.Request request = TeleportRequests.create(source.getUUID(), target.getUUID(), here);
        if (targetData.tpaAutoAccept().contains(source.getUUID())) {
            TeleportResult result = perform(request, source, target);
            if (result.isSuccess()) {
                TeleportRequests.remove(request.id());
                source.displayClientMessage(
                        Translations.translatable("amu.tpa.auto_accepted", target.getDisplayName())
                                .withStyle(ChatFormatting.GREEN),
                        false);
                target.displayClientMessage(
                        Translations.translatable("amu.tpa.auto_accepted_notice", source.getDisplayName())
                                .withStyle(ChatFormatting.GREEN),
                        false);
            }
            return result.report(source);
        }
        ServerPlayer mover = here ? target : source;
        ServerPlayer destination = here ? source : target;
        target.displayClientMessage(
                Translations.translatable(
                        "amu.tpa.notify",
                        mover.getDisplayName().copy().withStyle(ChatFormatting.YELLOW),
                        destination.getDisplayName().copy().withStyle(ChatFormatting.YELLOW)),
                false);
        MutableComponent line = Translations.translatable("amu.tpa.click_one");
        line.append(Translations.translatable("amu.tpa.accept")
                .setStyle(Style.EMPTY
                        .applyFormat(ChatFormatting.GREEN)
                        .withBold(true)
                        .withClickEvent(new ClickEvent(
                                ClickEvent.Action.RUN_COMMAND, CommandNames.action("tpaccept " + request.id())))
                        .withHoverEvent(new HoverEvent(
                                HoverEvent.Action.SHOW_TEXT, Translations.translatable("amu.tpa.accept.tooltip")))));
        line.append(" | ");
        line.append(Translations.translatable("amu.tpa.deny")
                .setStyle(Style.EMPTY
                        .applyFormat(ChatFormatting.RED)
                        .withBold(true)
                        .withClickEvent(new ClickEvent(
                                ClickEvent.Action.RUN_COMMAND, CommandNames.action("tpdeny " + request.id())))
                        .withHoverEvent(new HoverEvent(
                                HoverEvent.Action.SHOW_TEXT, Translations.translatable("amu.tpa.deny.tooltip")))));
        line.append(" |");
        target.displayClientMessage(line, false);
        source.displayClientMessage(Translations.translatable("amu.tpa.request_sent"), false);
        return 1;
    }

    private static TeleportResult perform(TeleportRequests.Request request, ServerPlayer source, ServerPlayer target) {
        PlayerData sourceData = PlayerDataStore.getOrCreate(source).orElse(null);
        PlayerData targetData = PlayerDataStore.getOrCreate(target).orElse(null);
        if (sourceData == null || targetData == null) {
            return TeleportResult.UNKNOWN_DESTINATION;
        }
        if (request.here()) {
            return targetData.tpaTeleporter.teleport(target, p -> Optional.of(TeleportPos.of(source)));
        }
        return sourceData.tpaTeleporter.teleport(source, p -> Optional.of(TeleportPos.of(target)));
    }

    private static Optional<TeleportRequests.Request> requestFor(ServerPlayer player, String id) {
        UUID uuid;
        try {
            uuid = UUID.fromString(id);
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
        return TeleportRequests.get(uuid).filter(request -> request.target().equals(player.getUUID()));
    }

    private static int accept(ServerPlayer player, String id) {
        TeleportRequests.Request request = requestFor(player, id).orElse(null);
        if (request == null) {
            player.displayClientMessage(
                    Translations.translatable("amu.tpa.invalid_request").withStyle(ChatFormatting.RED), false);
            return 0;
        }
        ServerPlayer source = player.getServer().getPlayerList().getPlayer(request.source());
        if (source == null) {
            player.displayClientMessage(
                    Translations.translatable("amu.tpa.gone_offline").withStyle(ChatFormatting.GOLD), false);
            return 0;
        }
        TeleportResult result = perform(request, source, player);
        if (result.isSuccess()) {
            TeleportRequests.remove(request.id());
        }
        return result.report(player);
    }

    private static int deny(ServerPlayer player, String id) {
        TeleportRequests.Request request = requestFor(player, id).orElse(null);
        if (request == null) {
            player.displayClientMessage(
                    Translations.translatable("amu.tpa.invalid_request").withStyle(ChatFormatting.RED), false);
            return 0;
        }
        TeleportRequests.remove(request.id());
        player.displayClientMessage(Translations.translatable("amu.tpa.denied"), false);
        ServerPlayer source = player.getServer().getPlayerList().getPlayer(request.source());
        if (source != null) {
            source.displayClientMessage(Translations.translatable("amu.tpa.denied_by", player.getDisplayName()), false);
        }
        return 1;
    }

    private static int toggle(ServerPlayer player) {
        return PlayerDataStore.getOrCreate(player)
                .map(data -> {
                    data.setTpaDisabled(!data.tpaDisabled());
                    player.displayClientMessage(
                            Translations.translatable(data.tpaDisabled() ? "amu.tpa.toggle_off" : "amu.tpa.toggle_on"),
                            false);
                    return 1;
                })
                .orElse(0);
    }

    private static int listAuto(ServerPlayer player) {
        return PlayerDataStore.getOrCreate(player)
                .map(data -> {
                    if (data.tpaAutoAccept().isEmpty()) {
                        player.displayClientMessage(Translations.translatable("amu.tpa.auto_list_empty"), false);
                        return 1;
                    }
                    List<String> names = data.tpaAutoAccept().stream()
                            .map(uuid -> nameOf(player, uuid))
                            .toList();
                    player.displayClientMessage(
                            Translations.translatable("amu.tpa.auto_list", String.join(", ", names)), false);
                    return 1;
                })
                .orElse(0);
    }

    private static String nameOf(ServerPlayer viewer, UUID uuid) {
        if (viewer.getServer().getProfileCache() == null) {
            return uuid.toString();
        }
        return viewer.getServer()
                .getProfileCache()
                .get(uuid)
                .map(GameProfile::getName)
                .orElse(uuid.toString());
    }

    private static int toggleAuto(ServerPlayer player, GameProfile profile) {
        return PlayerDataStore.getOrCreate(player)
                .map(data -> {
                    boolean added;
                    if (data.tpaAutoAccept().contains(profile.getId())) {
                        data.tpaAutoAccept().remove(profile.getId());
                        added = false;
                    } else {
                        data.tpaAutoAccept().add(profile.getId());
                        added = true;
                    }
                    data.markDirty();
                    player.displayClientMessage(
                            Translations.translatable(
                                    added ? "amu.tpa.auto_added" : "amu.tpa.auto_removed", profile.getName()),
                            false);
                    return 1;
                })
                .orElse(0);
    }
}
