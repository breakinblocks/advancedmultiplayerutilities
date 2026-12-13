package com.breakinblocks.amu.commands.moderation;

import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.util.Translations;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;

public final class CommandSpyCommand implements AMUCommand {
    @Override
    public boolean enabled() {
        return AMUConfig.get().admin.commandspy.enabled;
    }

    @Override
    public List<LiteralArgumentBuilder<CommandSourceStack>> build() {
        return List.of(Commands.literal("commandspy")
                .requires(source -> source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
                .executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    return PlayerDataStore.getOrCreate(player)
                            .map(data -> {
                                boolean enabled = !data.commandSpy();
                                data.setCommandSpy(enabled);
                                player.sendSystemMessage(
                                        Translations.translatable(
                                                        enabled ? "amu.commandspy.enabled" : "amu.commandspy.disabled")
                                                .withStyle(ChatFormatting.GRAY),
                                        false);
                                return 1;
                            })
                            .orElse(0);
                }));
    }
}
