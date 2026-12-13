package com.breakinblocks.amu.commands.teleport;

import com.breakinblocks.amu.AMU;
import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.commands.AMUCommandBase;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.PlayerData;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.data.TeleportPos;
import com.breakinblocks.amu.data.WorldData;
import com.breakinblocks.amu.util.Dimensions;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommand;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;

public final class SpawnCommands implements AMUCommand {
    private static final Set<String> WARNED_WARPS = new HashSet<>();

    @Override
    public boolean enabled() {
        return AMUConfig.get().teleportation.spawn.enabled || AMUConfig.get().teleportation.playerspawn.enabled;
    }

    @Override
    public List<ICommand> build() {
        List<ICommand> commands = new ArrayList<>();
        if (AMUConfig.get().teleportation.spawn.enabled) {
            commands.add(new AMUCommandBase("spawn", 0) {
                @Override
                protected void run(MinecraftServer server, ICommandSender sender, String[] args)
                        throws CommandException {
                    spawn(requirePlayer(sender));
                }
            });
        }
        if (AMUConfig.get().teleportation.playerspawn.enabled) {
            commands.add(new AMUCommandBase("playerspawn", 0) {
                @Override
                protected void run(MinecraftServer server, ICommandSender sender, String[] args)
                        throws CommandException {
                    playerSpawn(requirePlayer(sender));
                }
            });
        }
        return commands;
    }

    private static void spawn(EntityPlayerMP player) {
        PlayerData data = PlayerDataStore.getOrCreate(player).orElse(null);
        if (data == null) {
            return;
        }
        String override = null;
        for (Map.Entry<String, String> entry :
                AMUConfig.get().teleportation.spawn.dimensionOverrides.entrySet()) {
            Integer dim = Dimensions.parse(entry.getKey());
            if (dim != null && dim == player.dimension) {
                override = entry.getValue();
                break;
            }
        }
        if (override != null) {
            Optional<TeleportPos> warp = WorldData.warps().get(override);
            if (warp.isPresent()) {
                data.spawnTeleporter.teleport(player, p -> warp).report(player);
                return;
            }
            if (WARNED_WARPS.add(override)) {
                AMU.LOGGER.warn("Spawn override warp '{}' does not exist", override);
            }
        }
        WorldServer world = player.getServer().getWorld(0);
        TeleportPos target = new TeleportPos(0, world.getSpawnPoint(), 0.0F, 0.0F);
        data.spawnTeleporter.teleport(player, p -> Optional.of(target)).report(player);
    }

    private static void playerSpawn(EntityPlayerMP player) {
        PlayerData data = PlayerDataStore.getOrCreate(player).orElse(null);
        if (data == null) {
            return;
        }
        int spawnDim = player.getSpawnDimension();
        WorldServer world = Dimensions.world(player.getServer(), spawnDim);
        TeleportPos target = null;
        BlockPos bed = player.getBedLocation(spawnDim);
        if (world != null && bed != null) {
            BlockPos spawn = EntityPlayer.getBedSpawnLocation(world, bed, player.isSpawnForced(spawnDim));
            if (spawn != null) {
                target = new TeleportPos(spawnDim, spawn, player.rotationYaw, 0.0F);
            }
        }
        if (target == null) {
            WorldServer overworld = player.getServer().getWorld(0);
            target = new TeleportPos(0, overworld.getSpawnPoint(), 0.0F, 0.0F);
        }
        TeleportPos destination = target;
        data.playerSpawnTeleporter
                .teleport(player, p -> Optional.of(destination))
                .report(player);
    }
}
