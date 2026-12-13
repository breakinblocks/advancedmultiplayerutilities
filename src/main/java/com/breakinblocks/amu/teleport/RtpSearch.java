package com.breakinblocks.amu.teleport;

import com.breakinblocks.amu.api.AMUEvents;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.TeleportPos;
import com.breakinblocks.amu.util.BlockUtil;
import com.breakinblocks.amu.util.Text;
import com.breakinblocks.amu.util.Translations;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.block.Block;
import net.minecraft.block.BlockLeaves;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.Biome;

public final class RtpSearch {
    private RtpSearch() {}

    public static boolean ignoredBlock(IBlockState state) {
        Block block = state.getBlock();
        if (block instanceof BlockLeaves) {
            return true;
        }
        ResourceLocation id = block.getRegistryName();
        return id != null && AMUConfig.get().teleportation.rtp.ignoredBlocks.contains(id.toString());
    }

    public static boolean ignoredBiome(Biome biome) {
        ResourceLocation id = biome.getRegistryName();
        return id != null && AMUConfig.get().teleportation.rtp.ignoredBiomes.contains(id.toString());
    }

    public static Optional<TeleportPos> find(
            WorldServer world, EntityPlayerMP player, int minDistance, int maxDistance) {
        int maxTries = AMUConfig.get().teleportation.rtp.maxTries;
        for (int attempt = 0; attempt < maxTries; attempt++) {
            double distance = minDistance + world.rand.nextDouble() * (maxDistance - minDistance);
            double angle = world.rand.nextDouble() * Math.PI * 2.0D;
            BlockPos candidate = new BlockPos(
                    MathHelper.floor(Math.cos(angle) * distance), 255, MathHelper.floor(Math.sin(angle) * distance));
            if (!world.getWorldBorder().contains(candidate) || ignoredBiome(world.getBiome(candidate))) {
                continue;
            }
            if (!AMUEvents.allowRtpCandidate(world, player, candidate, attempt)) {
                continue;
            }
            world.getChunk(candidate);
            BlockPos surface = world.getHeight(candidate).down();
            if (surface.getY() <= 0) {
                continue;
            }
            BlockPos found = surface.getY() < world.getActualHeight() - 1 ? surface : roofedSearch(world, surface);
            if (found != null) {
                String coords = "[x " + found.getX() + ", y " + found.getY() + ", z " + found.getZ() + "]";
                player.sendMessage(Translations.translatable("amu.rtp.found", attempt + 1, coords));
                return Optional.of(new TeleportPos(world.provider.getDimension(), found.up()));
            }
        }
        player.sendMessage(Text.color(Translations.translatable("amu.rtp.failed"), TextFormatting.RED));
        return Optional.empty();
    }

    @Nullable
    private static BlockPos roofedSearch(WorldServer world, BlockPos surface) {
        BlockPos start = new BlockPos(surface.getX(), world.getSeaLevel(), surface.getZ());
        for (BlockPos pos : BlockUtil.spiral(start, 16, EnumFacing.EAST, EnumFacing.SOUTH)) {
            IBlockState state = world.getBlockState(pos);
            if (state.getMaterial().blocksMovement()
                    && !ignoredBlock(state)
                    && world.isAirBlock(pos.up(1))
                    && world.isAirBlock(pos.up(2))
                    && world.isAirBlock(pos.up(3))) {
                return pos.toImmutable();
            }
        }
        return null;
    }
}
