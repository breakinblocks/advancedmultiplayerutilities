package com.breakinblocks.amu.commands.moderation;

import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.PlayerData;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.moderation.StaffChat;
import com.breakinblocks.amu.util.Translations;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionCheck;

public final class StaffChatCommands implements AMUCommand {
    @Override
    public boolean enabled() {
        return AMUConfig.get().admin.staffchat.enabled;
    }

    @Override
    public List<LiteralArgumentBuilder<CommandSourceStack>> build() {
        PermissionCheck level = new PermissionCheck.Require(StaffChat.requiredPermission());
        return List.of(
                Commands.literal("staffchat")
                        .requires(Commands.hasPermission(level))
                        .then(Commands.argument("message", StringArgument.greedyString())
                                .executes(ctx -> send(ctx.getSource(), StringArgument.getString(ctx, "message")))),
                Commands.literal("sc")
                        .requires(Commands.hasPermission(level))
                        .executes(ctx -> toggle(ctx.getSource().getPlayerOrException()))
                        .then(Commands.argument("message", StringArgument.greedyString())
                                .executes(ctx -> send(ctx.getSource(), StringArgument.getString(ctx, "message")))));
    }

    private static int send(CommandSourceStack source, String message) {
        ServerPlayer player = source.getPlayer();
        if (player != null
                && PlayerDataStore.get(player.getUUID())
                        .map(PlayerData::isMuted)
                        .orElse(false)) {
            player.sendSystemMessage(
                    Translations.translatable("amu.mute.you_are_muted").withStyle(ChatFormatting.RED), false);
            return 0;
        }
        StaffChat.send(source.getServer(), source.getDisplayName(), message);
        return 1;
    }

    private static int toggle(ServerPlayer player) {
        return PlayerDataStore.getOrCreate(player)
                .map(data -> {
                    boolean enabled = !data.staffChatMode();
                    data.setStaffChatMode(enabled);
                    player.sendSystemMessage(
                            Translations.translatable(enabled ? "amu.staffchat.mode_on" : "amu.staffchat.mode_off")
                                    .withStyle(ChatFormatting.AQUA),
                            false);
                    return 1;
                })
                .orElse(0);
    }
}
