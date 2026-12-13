package com.breakinblocks.amu.commands.teleport;

import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.commands.AMUCommandBase;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.WorldData;
import com.breakinblocks.amu.util.NbtFiles;
import com.breakinblocks.amu.util.Translations;
import com.mojang.authlib.GameProfile;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommand;
import net.minecraft.command.ICommandSender;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagDouble;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.text.TextFormatting;

public final class OfflineTeleportCommand implements AMUCommand {
    @Override
    public boolean enabled() {
        return AMUConfig.get().admin.tpOffline.enabled;
    }

    @Override
    public List<ICommand> build() {
        return Collections.singletonList(new AMUCommandBase("tp_offline", 2, "tpo") {
            @Override
            public String getUsage(ICommandSender sender) {
                return "/tp_offline <name|id> <player> <x> <y> <z>";
            }

            @Override
            protected void run(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
                if (args.length < 5) {
                    throw new CommandException(getUsage(sender));
                }
                UUID uuid;
                if (args[0].equalsIgnoreCase("name")) {
                    GameProfile profile = profile(server, args[1]);
                    uuid = profile.getId();
                } else if (args[0].equalsIgnoreCase("id")) {
                    uuid = parseUuid(args[1]);
                } else {
                    throw new CommandException(getUsage(sender));
                }
                double x = parseCoordinate(sender.getPositionVector().x, args[2], false)
                        .getResult();
                double y = parseCoordinate(sender.getPositionVector().y, args[3], false)
                        .getResult();
                double z = parseCoordinate(sender.getPositionVector().z, args[4], false)
                        .getResult();
                move(server, sender, uuid, sender.getEntityWorld().provider.getDimension(), x, y, z);
            }

            @Override
            protected List<String> complete(MinecraftServer server, ICommandSender sender, String[] args) {
                if (args.length == 1) {
                    return matching(args, "name", "id");
                }
                if (args.length == 2 && args[0].equalsIgnoreCase("name")) {
                    return players(server, args);
                }
                return Collections.emptyList();
            }
        });
    }

    private static void move(
            MinecraftServer server, ICommandSender sender, UUID uuid, int dimension, double x, double y, double z) {
        if (server.getPlayerList().getPlayerByUUID(uuid) != null) {
            AMUCommandBase.fail(sender, Translations.translatable("amu.tp_offline.player_online"));
            return;
        }
        Path playerDir = WorldData.worldDirectory(server).resolve("playerdata");
        Path datFile = playerDir.resolve(uuid + ".dat");
        if (Files.notExists(datFile)) {
            AMUCommandBase.fail(sender, Translations.translatable("amu.player.unknown_id", uuid.toString()));
            return;
        }
        try {
            NBTTagCompound tag = NbtFiles.read(datFile);
            NBTTagList pos = new NBTTagList();
            pos.appendTag(new NBTTagDouble(x));
            pos.appendTag(new NBTTagDouble(y));
            pos.appendTag(new NBTTagDouble(z));
            tag.setTag("Pos", pos);
            tag.setInteger("Dimension", dimension);
            Path temp = Files.createTempFile(playerDir, uuid + "-", ".dat");
            NbtFiles.write(tag, temp);
            Files.copy(datFile, playerDir.resolve(uuid + ".dat_old"), StandardCopyOption.REPLACE_EXISTING);
            Files.move(temp, datFile, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            String formatted = String.format(Locale.ROOT, "[%.2f, %.2f, %.2f]", x, y, z);
            AMUCommandBase.announce(
                    server,
                    sender,
                    Translations.translatable(
                            "amu.tp_offline.moved", uuid.toString(), formatted, Integer.toString(dimension)));
        } catch (IOException e) {
            AMUCommandBase.reply(
                    sender, Translations.translatable("amu.tp_offline.failed", e.getMessage()), TextFormatting.RED);
        }
    }
}
