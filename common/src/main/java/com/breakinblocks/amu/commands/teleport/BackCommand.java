package com.breakinblocks.amu.commands.teleport;

import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.util.Translations;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;

public final class BackCommand implements AMUCommand {
    public BackCommand() {}

    @Override
    public boolean enabled() {
        return AMUConfig.get().teleportation.back.enabled;
    }

    @Override
    public List<LiteralArgumentBuilder<CommandSourceStack>> build() {
        return List.of(Commands.literal("back")
                .executes(context -> back(context.getSource().getPlayerOrException())));
    }

    private static int back(ServerPlayer player) {
        return PlayerDataStore.getOrCreate(player)
                .map(data -> {
                    if (data.teleportHistory().isEmpty()) {
                        player.displayClientMessage(
                                Translations.translatable("amu.back.history_empty")
                                        .withStyle(ChatFormatting.RED),
                                false);
                        return 0;
                    }
                    return data.backTeleporter
                            .teleport(
                                    player,
                                    p -> Optional.of(
                                            data.teleportHistory().getLast().safeFor(p)))
                            .report(player);
                })
                .orElse(0);
    }
}
