package com.breakinblocks.amu.commands.teleport;

import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.KitManager;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.data.TeleportPos;
import com.breakinblocks.amu.util.BlockUtil;
import com.breakinblocks.amu.util.Translations;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.DimensionArgument;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.server.players.NameAndId;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class AdminTeleportCommands implements AMUCommand {
    public AdminTeleportCommands() {}

    @Override
    public boolean enabled() {
        AMUConfig.Teleportation config = AMUConfig.get().teleportation;
        return config.tpl.enabled || config.tpx.enabled || config.jump.enabled;
    }

    @Override
    public List<LiteralArgumentBuilder<CommandSourceStack>> build() {
        AMUConfig.Teleportation config = AMUConfig.get().teleportation;
        List<LiteralArgumentBuilder<CommandSourceStack>> builders = new ArrayList<>();
        if (config.tpl.enabled) {
            builders.add(Commands.literal("teleport_last")
                    .requires(source -> source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
                    .then(Commands.argument("player", GameProfileArgument.gameProfile())
                            .executes(context -> teleportLast(
                                    context.getSource().getPlayerOrException(),
                                    GameProfileArgument.getGameProfiles(context, "player")
                                            .iterator()
                                            .next()))));
        }
        if (config.tpx.enabled) {
            builders.add(Commands.literal("tpx")
                    .requires(source -> source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
                    .then(Commands.argument("dimension", DimensionArgument.dimension())
                            .executes(context -> tpx(
                                    context.getSource().getPlayerOrException(),
                                    DimensionArgument.getDimension(context, "dimension")))));
        }
        if (config.jump.enabled) {
            builders.add(Commands.literal("jump")
                    .requires(source -> source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
                    .executes(context -> jump(context.getSource().getPlayerOrException())));
        }
        return builders;
    }

    private static void pushHistory(ServerPlayer player) {
        if (AMUConfig.get().teleportation.back.onlyOnDeath) {
            return;
        }
        PlayerDataStore.getOrCreate(player).ifPresent(data -> data.pushHistory(player, TeleportPos.of(player)));
    }

    private static int teleportLast(ServerPlayer player, NameAndId profile) {
        ServerPlayer target = player.level().getServer().getPlayerList().getPlayer(profile.id());
        if (target != null) {
            pushHistory(player);
            return TeleportPos.of(target).teleport(player).report(player);
        }
        return PlayerDataStore.getOrCreate(player.level().getServer(), profile.id())
                .map(data -> {
                    pushHistory(player);
                    return data.lastSeen().teleport(player).report(player);
                })
                .orElseGet(() -> {
                    player.sendSystemMessage(Translations.translatable("amu.player.unknown", profile.name()), false);
                    return 0;
                });
    }

    private static int tpx(ServerPlayer player, ServerLevel level) {
        pushHistory(player);
        player.teleportTo(
                level,
                player.getX(),
                player.getY(),
                player.getZ(),
                Set.of(),
                player.getYRot(),
                player.getXRot(),
                false);
        return 1;
    }

    private static int jump(ServerPlayer player) throws CommandSyntaxException {
        double reach = player.level().getServer().getPlayerList().getViewDistance() * 16.0D;
        BlockHitResult hit = BlockUtil.focusedBlock(player, reach).orElseThrow(KitManager.NOT_LOOKING_AT_BLOCK::create);
        Level level = player.level();
        BlockPos.MutableBlockPos pos = hit.getBlockPos().above().mutable();
        while (!(emptyShape(level, pos.above()) && emptyShape(level, pos.above(2))) && pos.getY() < level.getMaxY()) {
            pos.move(Direction.UP, 2);
        }
        pushHistory(player);
        Vec3 target = Vec3.atBottomCenterOf(pos);
        player.teleportTo(target.x, target.y, target.z);
        return 1;
    }

    private static boolean emptyShape(Level level, BlockPos pos) {
        return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
    }
}
