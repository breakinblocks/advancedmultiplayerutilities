package com.breakinblocks.amu.commands.social;

import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.commands.AMUCommandBase;
import com.breakinblocks.amu.commands.CommandNames;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.util.Text;
import com.breakinblocks.amu.util.TextUtil;
import com.breakinblocks.amu.util.Translations;
import java.util.Collections;
import java.util.List;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommand;
import net.minecraft.command.ICommandSender;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;

public final class RulesCommand implements AMUCommand {
    @Override
    public boolean enabled() {
        return AMUConfig.get().misc.rules.enabled;
    }

    @Override
    public List<ICommand> build() {
        return Collections.singletonList(new AMUCommandBase("rules", 0) {
            @Override
            public String getUsage(ICommandSender sender) {
                return "/rules [page]";
            }

            @Override
            protected void run(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
                show(server, sender, args.length > 0 ? parseInt(args[0], 1) : 1);
            }
        });
    }

    private static void show(MinecraftServer server, ICommandSender sender, int page) throws CommandException {
        List<List<String>> pages = AMUConfig.get().misc.rules.pages;
        if (page < 1 || page > pages.size()) {
            throw new CommandException(Translations.text("amu.rules.no_such_page", page));
        }
        AMUCommandBase.reply(
                sender, Translations.translatable("amu.rules.header", page, pages.size()), EnumChatFormatting.GOLD);
        for (String line : pages.get(page - 1)) {
            AMUCommandBase.reply(sender, TextUtil.formatted(line, server, AMUCommandBase.player(sender)));
        }
        if (page < pages.size()) {
            int next = page + 1;
            IChatComponent link = Text.color(Translations.translatable("amu.rules.next_page"), EnumChatFormatting.AQUA);
            link.getChatStyle().setUnderlined(true);
            Text.runCommand(link, CommandNames.action("rules " + next));
            Text.hover(link, Translations.translatable("amu.rules.next_page_hover", next));
            AMUCommandBase.reply(sender, link);
        }
    }
}
