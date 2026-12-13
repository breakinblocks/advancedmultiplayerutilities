package com.breakinblocks.amu.commands.teleport;

import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.commands.AMUCommandBase;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.data.TeleportPos;
import com.breakinblocks.amu.util.BlockUtil;
import com.breakinblocks.amu.util.Dimensions;
import com.breakinblocks.amu.util.Translations;
import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommand;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;

public final class AdminTeleportCommands implements AMUCommand {
    @Override
    public boolean enabled() {
        AMUConfig.Teleportation config = AMUConfig.get().teleportation;
        return config.tpl.enabled || config.tpx.enabled || config.jump.enabled;
    }

    @Override
    public List<ICommand> build() {
        AMUConfig.Teleportation config = AMUConfig.get().teleportation;
        List<ICommand> commands = new ArrayList<>();
        if (config.tpl.enabled) {
            commands.add(new AMUCommandBase("teleport_last", 2) {
                @Override
                protected void run(MinecraftServer server, ICommandSender sender, String[] args)
                        throws CommandException {
                    if (args.length == 0) {
                        throw new CommandException(getUsage(sender) + " <player>");
                    }
                    teleportLast(requirePlayer(sender), profile(server, args[0]));
                }

                @Override
                protected List<String> complete(MinecraftServer server, ICommandSender sender, String[] args) {
                    return args.length == 1 ? players(server, args) : Collections.<String>emptyList();
                }
            });
        }
        if (config.tpx.enabled) {
            commands.add(new AMUCommandBase("tpx", 2) {
                @Override
                protected void run(MinecraftServer server, ICommandSender sender, String[] args)
                        throws CommandException {
                    if (args.length == 0) {
                        throw new CommandException(getUsage(sender) + " <dimension> [x y z]");
                    }
                    EntityPlayerMP player = requirePlayer(sender);
                    Integer dim = Dimensions.parse(args[0]);
                    if (dim == null || Dimensions.world(server, dim) == null) {
                        throw new CommandException(Translations.text("amu.teleport.dimension_not_found"));
                    }
                    double x = player.posX;
                    double y = player.posY;
                    double z = player.posZ;
                    if (args.length >= 4) {
                        x = parseDouble(args[1]) + 0.5D;
                        y = parseDouble(args[2]);
                        z = parseDouble(args[3]) + 0.5D;
                    }
                    pushHistory(player);
                    Dimensions.teleport(player, dim, x, y, z, player.rotationYaw, player.rotationPitch);
                }
            });
        }
        if (config.jump.enabled) {
            commands.add(new AMUCommandBase("jump", 2) {
                @Override
                protected void run(MinecraftServer server, ICommandSender sender, String[] args)
                        throws CommandException {
                    jump(requirePlayer(sender));
                }
            });
        }
        return commands;
    }

    private static void pushHistory(EntityPlayerMP player) {
        if (AMUConfig.get().teleportation.back.onlyOnDeath) {
            return;
        }
        PlayerDataStore.getOrCreate(player).ifPresent(data -> data.pushHistory(player, TeleportPos.of(player)));
    }

    private static void teleportLast(EntityPlayerMP player, GameProfile profile) {
        EntityPlayerMP target = player.getServer().getPlayerList().getPlayerByUUID(profile.getId());
        if (target != null) {
            pushHistory(player);
            TeleportPos.of(target).teleport(player).report(player);
            return;
        }
        PlayerDataStore.getOrCreate(player.getServer(), profile.getId()).ifPresent(data -> {
            pushHistory(player);
            data.lastSeen().teleport(player).report(player);
        });
        if (!PlayerDataStore.isLoaded(profile.getId())) {
            player.sendMessage(Translations.translatable("amu.player.unknown", profile.getName()));
        }
    }

    private static void jump(EntityPlayerMP player) throws CommandException {
        double reach = player.getServer().getPlayerList().getViewDistance() * 16.0D;
        RayTraceResult hit = BlockUtil.focusedBlock(player, reach);
        if (hit == null) {
            throw new CommandException(Translations.text("amu.kit.not_looking_at_block"));
        }
        World world = player.world;
        BlockPos.MutableBlockPos pos =
                new BlockPos.MutableBlockPos(hit.getBlockPos().up());
        while (!(emptyShape(world, pos.up()) && emptyShape(world, pos.up(2))) && pos.getY() < world.getHeight()) {
            pos.move(EnumFacing.UP, 2);
        }
        pushHistory(player);
        player.connection.setPlayerLocation(
                pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, player.rotationYaw, player.rotationPitch);
    }

    private static boolean emptyShape(World world, BlockPos pos) {
        return world.getBlockState(pos).getCollisionBoundingBox(world, pos) == Block.NULL_AABB;
    }
}
