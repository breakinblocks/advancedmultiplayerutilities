package com.breakinblocks.amu.util;

import java.util.HashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.Style;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;

public final class TextUtil {
    private static final Map<Character, TextFormatting> CODES = new HashMap<>();

    static {
        for (TextFormatting formatting : TextFormatting.values()) {
            CODES.put(Character.toLowerCase(formatting.toString().charAt(1)), formatting);
        }
    }

    private TextUtil() {}

    public static String placeholders(String text, MinecraftServer server, @Nullable EntityPlayerMP player) {
        String result = text;
        if (player != null) {
            result = result.replace("{player}", player.getDisplayNameString()).replace("{name}", player.getName());
        }
        result = result.replace("{online}", Integer.toString(server.getCurrentPlayerCount()))
                .replace("{max}", Integer.toString(server.getMaxPlayers()))
                .replace("{server}", server.getMOTD());
        return result;
    }

    public static ITextComponent colored(String text) {
        ITextComponent result = new TextComponentString("");
        Style style = new Style();
        StringBuilder buffer = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '&' && i + 1 < text.length()) {
                TextFormatting format = CODES.get(Character.toLowerCase(text.charAt(i + 1)));
                if (format != null) {
                    if (buffer.length() > 0) {
                        result.appendSibling(
                                new TextComponentString(buffer.toString()).setStyle(style.createShallowCopy()));
                        buffer.setLength(0);
                    }
                    style = format == TextFormatting.RESET ? new Style() : apply(style, format);
                    i++;
                    continue;
                }
            }
            buffer.append(c);
        }
        if (buffer.length() > 0) {
            result.appendSibling(new TextComponentString(buffer.toString()).setStyle(style.createShallowCopy()));
        }
        return result;
    }

    private static Style apply(Style style, TextFormatting format) {
        Style copy = style.createShallowCopy();
        if (format.isColor()) {
            copy.setColor(format);
        } else if (format == TextFormatting.BOLD) {
            copy.setBold(true);
        } else if (format == TextFormatting.ITALIC) {
            copy.setItalic(true);
        } else if (format == TextFormatting.UNDERLINE) {
            copy.setUnderlined(true);
        } else if (format == TextFormatting.STRIKETHROUGH) {
            copy.setStrikethrough(true);
        } else if (format == TextFormatting.OBFUSCATED) {
            copy.setObfuscated(true);
        }
        return copy;
    }

    public static ITextComponent formatted(String text, MinecraftServer server, @Nullable EntityPlayerMP player) {
        return colored(placeholders(text, server, player));
    }

    @Nullable
    public static TextFormatting parseColor(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        TextFormatting formatting = TextFormatting.getValueByName(value.trim());
        return formatting != null && formatting.isColor() ? formatting : null;
    }

    public static TextFormatting colorOr(String value, TextFormatting fallback) {
        TextFormatting color = parseColor(value);
        return color == null ? fallback : color;
    }
}
