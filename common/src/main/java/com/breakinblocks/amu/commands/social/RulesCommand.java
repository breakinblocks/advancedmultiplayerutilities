package com.breakinblocks.amu.commands.social;

import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.commands.CommandNames;
import com.breakinblocks.amu.commands.CommandUtil;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.util.TextUtil;
import com.breakinblocks.amu.util.Translations;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerPlayer;

public final class RulesCommand implements AMUCommand {
    public RulesCommand() {}

    @Override
    public boolean enabled() {
        return AMUConfig.get().misc.rules.enabled;
    }

    @Override
    public List<LiteralArgumentBuilder<CommandSourceStack>> build() {
        return List.of(Commands.literal("rules")
                .executes(ctx -> show(ctx.getSource(), 1))
                .then(Commands.argument("page", IntegerArgumentType.integer(1))
                        .executes(ctx -> show(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "page")))));
    }

    private static int show(CommandSourceStack source, int page) {
        List<List<String>> pages = AMUConfig.get().misc.rules.pages;
        if (page < 1 || page > pages.size()) {
            source.sendFailure(Translations.translatable("amu.rules.no_such_page", page));
            return 0;
        }
        ServerPlayer player = CommandUtil.player(source);
        source.sendSuccess(
                Translations.translatable("amu.rules.header", page, pages.size())
                        .withStyle(ChatFormatting.GOLD),
                false);
        for (String line : pages.get(page - 1)) {
            source.sendSuccess(TextUtil.formatted(line, source.getServer(), player), false);
        }
        if (page < pages.size()) {
            int next = page + 1;
            Style style = Style.EMPTY
                    .withColor(ChatFormatting.AQUA)
                    .withUnderlined(true)
                    .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, CommandNames.action("rules " + next)))
                    .withHoverEvent(new HoverEvent(
                            HoverEvent.Action.SHOW_TEXT, Translations.translatable("amu.rules.next_page_hover", next)));
            source.sendSuccess(Translations.translatable("amu.rules.next_page").withStyle(style), false);
        }
        return 1;
    }
}
