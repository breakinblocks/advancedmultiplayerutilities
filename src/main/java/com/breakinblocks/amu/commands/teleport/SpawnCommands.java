package com.breakinblocks.amu.commands.teleport;

import com.breakinblocks.amu.AMU;
import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.commands.AMUCommandBase;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.PlayerData;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.data.TeleportPos;
import com.breakinblocks.amu.data.WorldData;
import com.breakinblocks.amu.util.Coord;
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
import net.minecraft.util.ChunkCoordinates;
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
        WorldServer world = player.mcServer.worldServerForDimension(0);
        TeleportPos target = new TeleportPos(0, Coord.of(world.getSpawnPoint()), 0.0F, 0.0F);
        data.spawnTeleporter.teleport(player, p -> Optional.of(target)).report(player);
    }

    private static void playerSpawn(EntityPlayerMP player) {
        PlayerData data = PlayerDataStore.getOrCreate(player).orElse(null);
        if (data == null) {
            return;
        }
        int spawnDim = player.dimension;
        WorldServer world = Dimensions.world(player.mcServer, spawnDim);
        TeleportPos target = null;
        ChunkCoordinates bed = player.getBedLocation(spawnDim);
        if (world != null && bed != null) {
            ChunkCoordinates spawn = EntityPlayer.verifyRespawnCoordinates(world, bed, player.isSpawnForced(spawnDim));
            if (spawn != null) {
                target = new TeleportPos(spawnDim, Coord.of(spawn), player.rotationYaw, 0.0F);
            }
        }
        if (target == null) {
            WorldServer overworld = player.mcServer.worldServerForDimension(0);
            target = new TeleportPos(0, Coord.of(overworld.getSpawnPoint()), 0.0F, 0.0F);
        }
        TeleportPos destination = target;
        data.playerSpawnTeleporter
                .teleport(player, p -> Optional.of(destination))
                .report(player);
    }
}
