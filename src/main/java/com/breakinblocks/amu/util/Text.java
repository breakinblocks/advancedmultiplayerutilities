package com.breakinblocks.amu.util;

import net.minecraft.event.ClickEvent;
import net.minecraft.event.HoverEvent;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;

public final class Text {
    private Text() {}

    public static IChatComponent literal(String text) {
        return new ChatComponentText(text);
    }

    public static IChatComponent colored(String text, EnumChatFormatting color) {
        return color(new ChatComponentText(text), color);
    }

    public static IChatComponent color(IChatComponent component, EnumChatFormatting color) {
        component.getChatStyle().setColor(color);
        return component;
    }

    public static IChatComponent bold(IChatComponent component) {
        component.getChatStyle().setBold(true);
        return component;
    }

    public static IChatComponent runCommand(IChatComponent component, String command) {
        component.getChatStyle().setChatClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command));
        return component;
    }

    public static IChatComponent hover(IChatComponent component, IChatComponent hover) {
        component.getChatStyle().setChatHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, hover));
        return component;
    }

    public static IChatComponent join(IChatComponent first, Object... rest) {
        IChatComponent result = first.createCopy();
        for (Object part : rest) {
            result.appendSibling(
                    part instanceof IChatComponent
                            ? ((IChatComponent) part).createCopy()
                            : new ChatComponentText(String.valueOf(part)));
        }
        return result;
    }
}
