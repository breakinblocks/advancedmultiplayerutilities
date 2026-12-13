package com.breakinblocks.amu.commands.teleport;

import com.breakinblocks.amu.api.TeleportResult;
import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.commands.AMUCommandBase;
import com.breakinblocks.amu.commands.CommandNames;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.PlayerData;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.data.TeleportPos;
import com.breakinblocks.amu.integration.Permissions;
import com.breakinblocks.amu.moderation.VanishManager;
import com.breakinblocks.amu.teleport.TeleportRequests;
import com.breakinblocks.amu.util.Players;
import com.breakinblocks.amu.util.Text;
import com.breakinblocks.amu.util.Translations;
import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommand;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;

public final class TpaCommands implements AMUCommand {
    @Override
    public boolean enabled() {
        return AMUConfig.get().teleportation.tpa.enabled;
    }

    @Override
    public List<ICommand> build() {
        return Arrays.asList(
                new AMUCommandBase("tpa", 0) {
                    @Override
                    protected void run(MinecraftServer server, ICommandSender sender, String[] args)
                            throws CommandException {
                        if (args.length == 0) {
                            throw new CommandException(getUsage(sender) + " <player>");
                        }
                        request(requirePlayer(sender), getPlayer(server, sender, args[0]), false);
                    }

                    @Override
                    protected List<String> complete(MinecraftServer server, ICommandSender sender, String[] args) {
                        return args.length == 1 ? players(server, args) : Collections.<String>emptyList();
                    }
                },
                new AMUCommandBase("tpahere", 0) {
                    @Override
                    protected void run(MinecraftServer server, ICommandSender sender, String[] args)
                            throws CommandException {
                        if (args.length == 0) {
                            throw new CommandException(getUsage(sender) + " <player>");
                        }
                        request(requirePlayer(sender), getPlayer(server, sender, args[0]), true);
                    }

                    @Override
                    protected List<String> complete(MinecraftServer server, ICommandSender sender, String[] args) {
                        return args.length == 1 ? players(server, args) : Collections.<String>emptyList();
                    }
                },
                new AMUCommandBase("tpaccept", 0) {
                    @Override
                    protected void run(MinecraftServer server, ICommandSender sender, String[] args)
                            throws CommandException {
                        if (args.length == 0) {
                            throw new CommandException(getUsage(sender) + " <id>");
                        }
                        accept(requirePlayer(sender), args[0]);
                    }
                },
                new AMUCommandBase("tpdeny", 0) {
                    @Override
                    protected void run(MinecraftServer server, ICommandSender sender, String[] args)
                            throws CommandException {
                        if (args.length == 0) {
                            throw new CommandException(getUsage(sender) + " <id>");
                        }
                        deny(requirePlayer(sender), args[0]);
                    }
                },
                new AMUCommandBase("tptoggle", 0) {
                    @Override
                    protected void run(MinecraftServer server, ICommandSender sender, String[] args)
                            throws CommandException {
                        EntityPlayerMP player = requirePlayer(sender);
                        PlayerDataStore.getOrCreate(player).ifPresent(data -> {
                            data.setTpaDisabled(!data.tpaDisabled());
                            player.addChatMessage(Translations.translatable(
                                    data.tpaDisabled() ? "amu.tpa.toggle_off" : "amu.tpa.toggle_on"));
                        });
                    }
                },
                new AMUCommandBase("tpauto", 0) {
                    @Override
                    protected void run(MinecraftServer server, ICommandSender sender, String[] args)
                            throws CommandException {
                        EntityPlayerMP player = requirePlayer(sender);
                        if (args.length == 0) {
                            listAuto(player);
                        } else {
                            toggleAuto(player, profile(server, args[0]));
                        }
                    }

                    @Override
                    protected List<String> complete(MinecraftServer server, ICommandSender sender, String[] args) {
                        return args.length == 1 ? players(server, args) : Collections.<String>emptyList();
                    }
                });
    }

    private static void request(EntityPlayerMP source, EntityPlayerMP target, boolean here) {
        PlayerData sourceData = PlayerDataStore.getOrCreate(source).orElse(null);
        PlayerData targetData = PlayerDataStore.getOrCreate(target).orElse(null);
        if (sourceData == null || targetData == null) {
            return;
        }
        if (!VanishManager.canSee(source, target.getUniqueID())) {
            source.addChatMessage(
                    Text.color(Translations.translatable("amu.tpa.player_not_found"), EnumChatFormatting.RED));
            return;
        }
        if (source == target) {
            source.addChatMessage(Text.color(Translations.translatable("amu.tpa.self"), EnumChatFormatting.RED));
            return;
        }
        if (targetData.tpaDisabled() && !Permissions.getBool(source, false, "amu.tpa.bypass_toggle")) {
            source.addChatMessage(
                    Text.color(Translations.translatable("amu.tpa.not_accepting"), EnumChatFormatting.RED));
            return;
        }
        if (TeleportRequests.find(source.getUniqueID(), target.getUniqueID()).isPresent()) {
            source.addChatMessage(
                    Text.color(Translations.translatable("amu.tpa.already_sent"), EnumChatFormatting.RED));
            return;
        }
        TeleportResult cooldown =
                here ? targetData.tpaTeleporter.checkCooldown(target) : sourceData.tpaTeleporter.checkCooldown(source);
        if (!cooldown.isSuccess()) {
            cooldown.report(source);
            return;
        }
        TeleportRequests.Request request = TeleportRequests.create(source.getUniqueID(), target.getUniqueID(), here);
        if (targetData.tpaAutoAccept().contains(source.getUniqueID())) {
            TeleportResult result = perform(request, source, target);
            if (result.isSuccess()) {
                TeleportRequests.remove(request.id());
                source.addChatMessage(Text.color(
                        Translations.translatable("amu.tpa.auto_accepted", target.func_145748_c_()),
                        EnumChatFormatting.GREEN));
                target.addChatMessage(Text.color(
                        Translations.translatable("amu.tpa.auto_accepted_notice", source.getDisplayName()),
                        EnumChatFormatting.GREEN));
            }
            result.report(source);
            return;
        }
        EntityPlayerMP mover = here ? target : source;
        EntityPlayerMP destination = here ? source : target;
        target.addChatMessage(Translations.translatable(
                "amu.tpa.notify",
                Text.color(mover.func_145748_c_(), EnumChatFormatting.YELLOW),
                Text.color(destination.func_145748_c_(), EnumChatFormatting.YELLOW)));
        IChatComponent accept =
                Text.bold(Text.color(Translations.translatable("amu.tpa.accept"), EnumChatFormatting.GREEN));
        Text.runCommand(accept, CommandNames.action("tpaccept " + request.id()));
        Text.hover(accept, Translations.translatable("amu.tpa.accept.tooltip"));
        IChatComponent deny = Text.bold(Text.color(Translations.translatable("amu.tpa.deny"), EnumChatFormatting.RED));
        Text.runCommand(deny, CommandNames.action("tpdeny " + request.id()));
        Text.hover(deny, Translations.translatable("amu.tpa.deny.tooltip"));
        target.addChatMessage(Text.join(Translations.translatable("amu.tpa.click_one"), accept, " | ", deny, " |"));
        source.addChatMessage(Translations.translatable("amu.tpa.request_sent"));
    }

    private static TeleportResult perform(
            TeleportRequests.Request request, EntityPlayerMP source, EntityPlayerMP target) {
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

    private static Optional<TeleportRequests.Request> requestFor(EntityPlayerMP player, String id) {
        UUID uuid;
        try {
            uuid = UUID.fromString(id);
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
        return TeleportRequests.get(uuid).filter(request -> request.target().equals(player.getUniqueID()));
    }

    private static void accept(EntityPlayerMP player, String id) {
        TeleportRequests.Request request = requestFor(player, id).orElse(null);
        if (request == null) {
            player.addChatMessage(
                    Text.color(Translations.translatable("amu.tpa.invalid_request"), EnumChatFormatting.RED));
            return;
        }
        EntityPlayerMP source = Players.byUuid(player.mcServer, request.source());
        if (source == null) {
            player.addChatMessage(
                    Text.color(Translations.translatable("amu.tpa.gone_offline"), EnumChatFormatting.GOLD));
            return;
        }
        TeleportResult result = perform(request, source, player);
        if (result.isSuccess()) {
            TeleportRequests.remove(request.id());
        }
        result.report(player);
    }

    private static void deny(EntityPlayerMP player, String id) {
        TeleportRequests.Request request = requestFor(player, id).orElse(null);
        if (request == null) {
            player.addChatMessage(
                    Text.color(Translations.translatable("amu.tpa.invalid_request"), EnumChatFormatting.RED));
            return;
        }
        TeleportRequests.remove(request.id());
        player.addChatMessage(Translations.translatable("amu.tpa.denied"));
        EntityPlayerMP source = Players.byUuid(player.mcServer, request.source());
        if (source != null) {
            source.addChatMessage(Translations.translatable("amu.tpa.denied_by", player.func_145748_c_()));
        }
    }

    private static void listAuto(EntityPlayerMP player) {
        PlayerDataStore.getOrCreate(player).ifPresent(data -> {
            if (data.tpaAutoAccept().isEmpty()) {
                player.addChatMessage(Translations.translatable("amu.tpa.auto_list_empty"));
                return;
            }
            List<String> names = new ArrayList<>();
            for (UUID uuid : data.tpaAutoAccept()) {
                names.add(nameOf(player, uuid));
            }
            player.addChatMessage(Translations.translatable("amu.tpa.auto_list", String.join(", ", names)));
        });
    }

    private static String nameOf(EntityPlayerMP viewer, UUID uuid) {
        GameProfile profile = Players.cachedProfile(viewer.mcServer, uuid);
        return profile == null ? uuid.toString() : profile.getName();
    }

    private static void toggleAuto(EntityPlayerMP player, GameProfile profile) {
        PlayerDataStore.getOrCreate(player).ifPresent(data -> {
            boolean added;
            if (data.tpaAutoAccept().contains(profile.getId())) {
                data.tpaAutoAccept().remove(profile.getId());
                added = false;
            } else {
                data.tpaAutoAccept().add(profile.getId());
                added = true;
            }
            data.markDirty();
            player.addChatMessage(Translations.translatable(
                    added ? "amu.tpa.auto_added" : "amu.tpa.auto_removed", profile.getName()));
        });
    }
}
