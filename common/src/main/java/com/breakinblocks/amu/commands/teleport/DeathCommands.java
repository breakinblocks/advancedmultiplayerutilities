package com.breakinblocks.amu.commands.teleport;

import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.data.TeleportPos;
import com.breakinblocks.amu.util.TimeFormat;
import com.breakinblocks.amu.util.Translations;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;

public final class DeathCommands implements AMUCommand {
    public DeathCommands() {}

    @Override
    public boolean enabled() {
        return AMUConfig.get().teleportation.backtodeath.enabled;
    }

    @Override
    public List<LiteralArgumentBuilder<CommandSourceStack>> build() {
        return List.of(
                Commands.literal("deathpoint")
                        .executes(context -> deathPoint(context.getSource().getPlayerOrException())),
                Commands.literal("backtodeath")
                        .executes(context -> backToDeath(context.getSource().getPlayerOrException())));
    }

    private static int deathPoint(ServerPlayer player) {
        return PlayerDataStore.getOrCreate(player)
                .map(data -> {
                    TeleportPos death = data.lastDeath();
                    if (death == null) {
                        player.displayClientMessage(
                                Translations.translatable("amu.death.none").withStyle(ChatFormatting.RED), false);
                        return 0;
                    }
                    String where = death.dimension().equals(player.getLevel().dimension())
                            ? death.posAsString()
                            : death.dimensionLabel() + " " + death.posAsString();
                    player.displayClientMessage(
                            Translations.translatable("amu.death.point", where, TimeFormat.ago(data.lastDeathTime()))
                                    .withStyle(ChatFormatting.GOLD),
                            false);
                    return 1;
                })
                .orElse(0);
    }

    private static int backToDeath(ServerPlayer player) {
        return PlayerDataStore.getOrCreate(player)
                .map(data -> {
                    TeleportPos death = data.lastDeath();
                    if (death == null) {
                        player.displayClientMessage(
                                Translations.translatable("amu.death.none").withStyle(ChatFormatting.RED), false);
                        return 0;
                    }
                    return data.backToDeathTeleporter
                            .teleport(player, p -> Optional.of(death.safeFor(p)))
                            .report(player);
                })
                .orElse(0);
    }
}
