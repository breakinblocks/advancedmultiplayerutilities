package com.breakinblocks.amu.commands.moderation;

import com.breakinblocks.amu.util.Translations;
import com.breakinblocks.amu.AMU;
import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.social.Announcements;
import com.breakinblocks.amu.util.TextUtil;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.ChatType;
import net.minecraft.Util;
import com.breakinblocks.amu.commands.CommandUtil;

public final class BroadcastCommands implements AMUCommand {
    @Override
    public boolean enabled() {
        return AMUConfig.get().admin.broadcast.enabled || AMUConfig.get().misc.announcements.enabled;
    }

    @Override
    public List<LiteralArgumentBuilder<CommandSourceStack>> build() {
        List<LiteralArgumentBuilder<CommandSourceStack>> builders = new ArrayList<>();
        if (AMUConfig.get().admin.broadcast.enabled) {
            builders.add(broadcast("broadcast"));
            builders.add(broadcast("bc"));
        }
        if (AMUConfig.get().misc.announcements.enabled) {
            builders.add(Commands.literal("announcements")
                    .requires(source -> source.hasPermission(2))
                    .then(Commands.literal("next").executes(ctx -> {
                        Announcements.sendNext(ctx.getSource().getServer());
                        ctx.getSource().sendSuccess(Translations.translatable("amu.announcements.sent"), false);
                        return 1;
                    })));
        }
        return builders;
    }

    private static LiteralArgumentBuilder<CommandSourceStack> broadcast(String literal) {
        return Commands.literal(literal)
                .requires(source -> source.hasPermission(2))
                .then(Commands.argument("message", StringArgumentType.greedyString())
                        .executes(ctx -> send(ctx.getSource(), StringArgumentType.getString(ctx, "message"))));
    }

    private static int send(CommandSourceStack source, String message) {
        AMUConfig.Broadcast config = AMUConfig.get().admin.broadcast;
        MutableComponent line = new TextComponent(config.prefix + " ").withStyle(TextUtil.styleFor(config.color))
                .append(TextUtil.formatted(message, source.getServer(), CommandUtil.player(source)));
        source.getServer().getPlayerList().broadcastMessage(line, ChatType.SYSTEM, Util.NIL_UUID);
        AMU.LOGGER.info("[Broadcast] {}: {}", source.getTextName(), message);
        return 1;
    }
}
