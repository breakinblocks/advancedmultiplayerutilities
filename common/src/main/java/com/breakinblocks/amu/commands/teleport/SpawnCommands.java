package com.breakinblocks.amu.commands.teleport;

import com.breakinblocks.amu.AMU;
import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.PlayerData;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.data.TeleportPos;
import com.breakinblocks.amu.data.WorldData;
import com.breakinblocks.amu.integration.TeamBasesIntegration;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.DimensionTransition;

public final class SpawnCommands implements AMUCommand {
    private static final Set<String> WARNED_WARPS = new HashSet<>();

    public SpawnCommands() {}

    @Override
    public boolean enabled() {
        return AMUConfig.get().teleportation.spawn.enabled || AMUConfig.get().teleportation.playerspawn.enabled;
    }

    @Override
    public List<LiteralArgumentBuilder<CommandSourceStack>> build() {
        List<LiteralArgumentBuilder<CommandSourceStack>> builders = new ArrayList<>();
        if (AMUConfig.get().teleportation.spawn.enabled) {
            builders.add(Commands.literal("spawn")
                    .executes(context -> spawn(context.getSource().getPlayerOrException())));
        }
        if (AMUConfig.get().teleportation.playerspawn.enabled) {
            builders.add(Commands.literal("playerspawn")
                    .executes(context -> playerSpawn(context.getSource().getPlayerOrException())));
        }
        return builders;
    }

    private static int spawn(ServerPlayer player) {
        PlayerData data = PlayerDataStore.getOrCreate(player).orElse(null);
        if (data == null) {
            return 0;
        }
        String override = AMUConfig.get()
                .teleportation
                .spawn
                .dimensionOverrides
                .get(player.level().dimension().location().toString());
        if (override != null) {
            Optional<TeleportPos> warp = WorldData.warps().get(override);
            if (warp.isPresent()) {
                return data.spawnTeleporter.teleport(player, p -> warp).report(player);
            }
            if (WARNED_WARPS.add(override)) {
                AMU.LOGGER.warn("Spawn override warp '{}' does not exist", override);
            }
        }
        if (TeamBasesIntegration.overridesSpawn()) {
            TeamBasesIntegration.sendToLobby(player);
            return 1;
        }
        ServerLevel level = player.getServer().getLevel(Level.OVERWORLD);
        if (level == null) {
            return 0;
        }
        TeleportPos target =
                new TeleportPos(level.dimension(), level.getSharedSpawnPos(), level.getSharedSpawnAngle(), 0.0F);
        return data.spawnTeleporter.teleport(player, p -> Optional.of(target)).report(player);
    }

    private static int playerSpawn(ServerPlayer player) {
        PlayerData data = PlayerDataStore.getOrCreate(player).orElse(null);
        if (data == null) {
            return 0;
        }
        ServerLevel level = player.getServer().getLevel(player.getRespawnDimension());
        if (level == null) {
            return 0;
        }
        TeleportPos target = null;
        if (player.getRespawnPosition() != null) {
            DimensionTransition transition =
                    player.findRespawnPositionAndUseSpawnBlock(true, DimensionTransition.DO_NOTHING);
            if (!transition.missingRespawnBlock()) {
                target = new TeleportPos(
                        transition.newLevel().dimension(),
                        BlockPos.containing(transition.pos()),
                        transition.yRot(),
                        0.0F);
            }
        }
        if (target == null) {
            ServerLevel overworld = player.getServer().getLevel(Level.OVERWORLD);
            ServerLevel spawnLevel = overworld == null ? level : overworld;
            target = new TeleportPos(
                    spawnLevel.dimension(), spawnLevel.getSharedSpawnPos(), spawnLevel.getSharedSpawnAngle(), 0.0F);
        }
        TeleportPos destination = target;
        return data.playerSpawnTeleporter
                .teleport(player, p -> Optional.of(destination))
                .report(player);
    }
}
