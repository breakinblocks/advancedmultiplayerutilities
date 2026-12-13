package com.breakinblocks.amu.util;

import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.event.ClickEvent;
import net.minecraft.util.text.event.HoverEvent;

public final class Text {
    private Text() {}

    public static ITextComponent literal(String text) {
        return new TextComponentString(text);
    }

    public static ITextComponent colored(String text, TextFormatting color) {
        return color(new TextComponentString(text), color);
    }

    public static ITextComponent color(ITextComponent component, TextFormatting color) {
        component.getStyle().setColor(color);
        return component;
    }

    public static ITextComponent bold(ITextComponent component) {
        component.getStyle().setBold(true);
        return component;
    }

    public static ITextComponent runCommand(ITextComponent component, String command) {
        component.getStyle().setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command));
        return component;
    }

    public static ITextComponent hover(ITextComponent component, ITextComponent hover) {
        component.getStyle().setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, hover));
        return component;
    }

    public static ITextComponent join(ITextComponent first, Object... rest) {
        ITextComponent result = first.createCopy();
        for (Object part : rest) {
            result.appendSibling(
                    part instanceof ITextComponent
                            ? ((ITextComponent) part).createCopy()
                            : new TextComponentString(String.valueOf(part)));
        }
        return result;
    }
}
