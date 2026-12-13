package com.breakinblocks.amu.teleport;

import com.breakinblocks.amu.api.AMUEvents;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.TeleportPos;
import com.breakinblocks.amu.util.BlockUtil;
import com.breakinblocks.amu.util.Coord;
import com.breakinblocks.amu.util.Text;
import com.breakinblocks.amu.util.Translations;
import java.util.Locale;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.block.Block;
import net.minecraft.block.BlockLeaves;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.MathHelper;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.BiomeGenBase;

public final class RtpSearch {
    private RtpSearch() {}

    public static boolean ignoredBlock(Block block) {
        if (block instanceof BlockLeaves) {
            return true;
        }
        String id = Block.blockRegistry.getNameForObject(block);
        return id != null && AMUConfig.get().teleportation.rtp.ignoredBlocks.contains(id);
    }

    public static boolean ignoredBiome(@Nullable BiomeGenBase biome) {
        if (biome == null || biome.biomeName == null) {
            return false;
        }
        String name = biome.biomeName.toLowerCase(Locale.ROOT).replace(' ', '_');
        for (String entry : AMUConfig.get().teleportation.rtp.ignoredBiomes) {
            String wanted = entry.trim().toLowerCase(Locale.ROOT);
            if (wanted.contains(":")) {
                wanted = wanted.substring(wanted.indexOf(':') + 1);
            }
            if (wanted.equals(name) || wanted.equals(Integer.toString(biome.biomeID))) {
                return true;
            }
        }
        return false;
    }

    public static Optional<TeleportPos> find(
            WorldServer world, EntityPlayerMP player, int minDistance, int maxDistance) {
        int maxTries = AMUConfig.get().teleportation.rtp.maxTries;
        for (int attempt = 0; attempt < maxTries; attempt++) {
            double distance = minDistance + world.rand.nextDouble() * (maxDistance - minDistance);
            double angle = world.rand.nextDouble() * Math.PI * 2.0D;
            Coord candidate = new Coord(
                    MathHelper.floor_double(Math.cos(angle) * distance),
                    255,
                    MathHelper.floor_double(Math.sin(angle) * distance));
            if (ignoredBiome(world.getBiomeGenForCoords(candidate.x(), candidate.z()))) {
                continue;
            }
            if (!AMUEvents.allowRtpCandidate(world, player, candidate, attempt)) {
                continue;
            }
            world.getChunkFromBlockCoords(candidate.x(), candidate.z());
            int top = world.getTopSolidOrLiquidBlock(candidate.x(), candidate.z()) - 1;
            if (top <= 0) {
                continue;
            }
            Coord surface = candidate.withY(top);
            Coord found = top < world.getActualHeight() - 1 ? surface : roofedSearch(world, surface);
            if (found != null) {
                String coords = "[x " + found.x() + ", y " + found.y() + ", z " + found.z() + "]";
                player.addChatMessage(Translations.translatable("amu.rtp.found", attempt + 1, coords));
                return Optional.of(new TeleportPos(world.provider.dimensionId, found.up()));
            }
        }
        player.addChatMessage(Text.color(Translations.translatable("amu.rtp.failed"), EnumChatFormatting.RED));
        return Optional.empty();
    }

    @Nullable
    private static Coord roofedSearch(WorldServer world, Coord surface) {
        Coord start = surface.withY(64);
        for (Coord pos : BlockUtil.spiral(start, 16, true)) {
            Block block = world.getBlock(pos.x(), pos.y(), pos.z());
            if (block.getMaterial().blocksMovement()
                    && !ignoredBlock(block)
                    && world.isAirBlock(pos.x(), pos.y() + 1, pos.z())
                    && world.isAirBlock(pos.x(), pos.y() + 2, pos.z())
                    && world.isAirBlock(pos.x(), pos.y() + 3, pos.z())) {
                return pos;
            }
        }
        return null;
    }
}
