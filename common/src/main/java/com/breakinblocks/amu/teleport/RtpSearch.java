package com.breakinblocks.amu.teleport;

import com.breakinblocks.amu.AMU;
import com.breakinblocks.amu.api.AMUEvents;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.TeleportPos;
import com.breakinblocks.amu.util.Translations;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

public final class RtpSearch {
    public static final TagKey<Block> IGNORE_RTP_BLOCKS = TagKey.create(Registries.BLOCK, AMU.id("ignore_rtp"));
    public static final TagKey<Biome> IGNORE_RTP_BIOMES = TagKey.create(Registries.BIOME, AMU.id("ignore_rtp"));

    private RtpSearch() {}

    public static Optional<TeleportPos> find(ServerLevel level, ServerPlayer player, int minDistance, int maxDistance) {
        int maxTries = AMUConfig.get().teleportation.rtp.maxTries;
        for (int attempt = 0; attempt < maxTries; attempt++) {
            double distance = minDistance + level.getRandom().nextDouble() * (maxDistance - minDistance);
            double angle = level.getRandom().nextDouble() * Math.PI * 2.0D;
            BlockPos candidate =
                    new BlockPos(Mth.floor(Math.cos(angle) * distance), 256, Mth.floor(Math.sin(angle) * distance));
            if (!level.getWorldBorder().isWithinBounds(candidate)
                    || level.getBiome(candidate).is(IGNORE_RTP_BIOMES)) {
                continue;
            }
            if (!AMUEvents.allowRtpCandidate(level, player, candidate, attempt)) {
                continue;
            }
            level.getChunkAt(candidate);
            BlockPos surface = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, candidate);
            if (surface.getY() <= level.getMinY()) {
                continue;
            }
            BlockPos found = surface.getY() < level.getLogicalHeight() ? surface : roofedSearch(level, surface);
            if (found != null) {
                String coords = "[x " + found.getX() + ", y " + found.getY() + ", z " + found.getZ() + "]";
                player.sendSystemMessage(Translations.translatable("amu.rtp.found", attempt + 1, coords), false);
                return Optional.of(new TeleportPos(level.dimension(), found.above()));
            }
        }
        player.sendSystemMessage(Translations.translatable("amu.rtp.failed").withStyle(ChatFormatting.RED), false);
        return Optional.empty();
    }

    private static BlockPos roofedSearch(ServerLevel level, BlockPos surface) {
        BlockPos start = new BlockPos(surface.getX(), level.getSeaLevel(), surface.getZ());
        for (BlockPos pos : BlockPos.spiralAround(start, 16, Direction.EAST, Direction.SOUTH)) {
            BlockState state = level.getBlockState(pos);
            if (state.is(BlockTags.BLOCKS_MOTION_IN_HEIGHTMAP)
                    && !state.is(IGNORE_RTP_BLOCKS)
                    && level.isEmptyBlock(pos.above(1))
                    && level.isEmptyBlock(pos.above(2))
                    && level.isEmptyBlock(pos.above(3))) {
                return pos.immutable();
            }
        }
        return null;
    }
}
