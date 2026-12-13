package com.breakinblocks.amu.commands.teleport;

import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.util.Translations;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.minecraft.ChatFormatting;
import net.minecraft.SharedConstants;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.UuidArgument;
import net.minecraft.commands.arguments.coordinates.Coordinates;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.util.Util;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;

public final class OfflineTeleportCommand implements AMUCommand {
    public OfflineTeleportCommand() {}

    @Override
    public boolean enabled() {
        return AMUConfig.get().admin.tpOffline.enabled;
    }

    @Override
    public List<LiteralArgumentBuilder<CommandSourceStack>> build() {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("tp_offline")
                .requires(source -> source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
                .then(Commands.literal("name")
                        .then(Commands.argument("player", StringArgumentType.word())
                                .then(Commands.argument("pos", Vec3Argument.vec3())
                                        .executes(context -> byName(
                                                context.getSource(),
                                                StringArgumentType.getString(context, "player"),
                                                Vec3Argument.getCoordinates(context, "pos"))))))
                .then(Commands.literal("id")
                        .then(Commands.argument("player_id", UuidArgument.uuid())
                                .then(Commands.argument("pos", Vec3Argument.vec3())
                                        .executes(context -> byId(
                                                context.getSource(),
                                                UuidArgument.getUuid(context, "player_id"),
                                                context.getSource().getLevel(),
                                                Vec3Argument.getCoordinates(context, "pos"))))));
        LiteralArgumentBuilder<CommandSourceStack> alias = Commands.literal("tpo")
                .requires(source -> source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
                .redirect(root.build());
        return List.of(root, alias);
    }

    private static int byName(CommandSourceStack source, String name, Coordinates coordinates) {
        MinecraftServer server = source.getServer();
        if (server.services().nameToIdCache() == null) {
            source.sendFailure(Translations.translatable("amu.player.unknown", name));
            return 0;
        }
        ServerLevel level = source.getLevel();
        CompletableFuture.supplyAsync(() -> server.services().nameToIdCache().get(name))
                .whenComplete((profile, throwable) -> server.executeIfPossible(() -> {
                    if (profile == null || profile.isEmpty()) {
                        source.sendFailure(Translations.translatable("amu.player.unknown", name));
                    } else {
                        byId(source, profile.get().id(), level, coordinates);
                    }
                }));
        return 1;
    }

    private static int byId(CommandSourceStack source, UUID uuid, ServerLevel level, Coordinates coordinates) {
        MinecraftServer server = source.getServer();
        if (server.getPlayerList().getPlayer(uuid) != null) {
            source.sendFailure(Translations.translatable("amu.tp_offline.player_online"));
            return 0;
        }
        Path playerDir = server.getWorldPath(LevelResource.PLAYER_DATA_DIR);
        Path datFile = playerDir.resolve(uuid + ".dat");
        if (Files.notExists(datFile)) {
            source.sendFailure(Translations.translatable("amu.player.unknown_id", uuid.toString()));
            return 0;
        }
        try {
            CompoundTag tag = NbtIo.readCompressed(datFile, NbtAccounter.unlimitedHeap());
            int currentVersion =
                    SharedConstants.getCurrentVersion().dataVersion().version();
            tag = DataFixTypes.PLAYER.updateToCurrentVersion(
                    server.getFixerUpper(), tag, tag.getIntOr("DataVersion", currentVersion));
            tag.putInt("DataVersion", currentVersion);
            Vec3 target = coordinates.getPosition(source);
            ListTag pos = new ListTag();
            pos.add(DoubleTag.valueOf(target.x));
            pos.add(DoubleTag.valueOf(target.y));
            pos.add(DoubleTag.valueOf(target.z));
            tag.put("Pos", pos);
            tag.putString("Dimension", level.dimension().identifier().toString());
            Path temp =
                    File.createTempFile(uuid + "-", ".dat", playerDir.toFile()).toPath();
            NbtIo.writeCompressed(tag, temp);
            Util.safeReplaceFile(datFile, temp, playerDir.resolve(uuid + ".dat_old"));
            String formatted = String.format(Locale.ROOT, "[%.2f, %.2f, %.2f]", target.x, target.y, target.z);
            source.sendSuccess(
                    () -> Translations.translatable(
                            "amu.tp_offline.moved",
                            uuid.toString(),
                            formatted,
                            level.dimension().identifier().toString()),
                    true);
            return 1;
        } catch (IOException e) {
            source.sendFailure(Translations.translatable("amu.tp_offline.failed", e.getMessage())
                    .withStyle(ChatFormatting.RED));
            return 0;
        }
    }
}
