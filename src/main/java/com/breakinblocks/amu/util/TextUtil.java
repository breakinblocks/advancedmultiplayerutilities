package com.breakinblocks.amu.util;

import java.util.HashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatStyle;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;

public final class TextUtil {
    private static final Map<Character, EnumChatFormatting> CODES = new HashMap<>();

    static {
        for (EnumChatFormatting formatting : EnumChatFormatting.values()) {
            CODES.put(Character.toLowerCase(formatting.getFormattingCode()), formatting);
        }
    }

    private TextUtil() {}

    public static String placeholders(String text, MinecraftServer server, @Nullable EntityPlayerMP player) {
        String result = text;
        if (player != null) {
            result = result.replace("{player}", player.getDisplayName())
                    .replace("{name}", player.getCommandSenderName());
        }
        result = result.replace("{online}", Integer.toString(server.getCurrentPlayerCount()))
                .replace("{max}", Integer.toString(server.getMaxPlayers()))
                .replace("{server}", server.getMOTD());
        return result;
    }

    public static IChatComponent colored(String text) {
        IChatComponent result = new ChatComponentText("");
        ChatStyle style = new ChatStyle();
        StringBuilder buffer = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '&' && i + 1 < text.length()) {
                EnumChatFormatting format = CODES.get(Character.toLowerCase(text.charAt(i + 1)));
                if (format != null) {
                    if (buffer.length() > 0) {
                        result.appendSibling(
                                new ChatComponentText(buffer.toString()).setChatStyle(style.createShallowCopy()));
                        buffer.setLength(0);
                    }
                    style = format == EnumChatFormatting.RESET ? new ChatStyle() : apply(style, format);
                    i++;
                    continue;
                }
            }
            buffer.append(c);
        }
        if (buffer.length() > 0) {
            result.appendSibling(new ChatComponentText(buffer.toString()).setChatStyle(style.createShallowCopy()));
        }
        return result;
    }

    private static ChatStyle apply(ChatStyle style, EnumChatFormatting format) {
        ChatStyle copy = style.createShallowCopy();
        if (format.isColor()) {
            copy.setColor(format);
        } else if (format == EnumChatFormatting.BOLD) {
            copy.setBold(true);
        } else if (format == EnumChatFormatting.ITALIC) {
            copy.setItalic(true);
        } else if (format == EnumChatFormatting.UNDERLINE) {
            copy.setUnderlined(true);
        } else if (format == EnumChatFormatting.STRIKETHROUGH) {
            copy.setStrikethrough(true);
        } else if (format == EnumChatFormatting.OBFUSCATED) {
            copy.setObfuscated(true);
        }
        return copy;
    }

    public static IChatComponent formatted(String text, MinecraftServer server, @Nullable EntityPlayerMP player) {
        return colored(placeholders(text, server, player));
    }

    @Nullable
    public static EnumChatFormatting parseColor(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        EnumChatFormatting formatting = EnumChatFormatting.getValueByName(value.trim());
        return formatting != null && formatting.isColor() ? formatting : null;
    }

    public static EnumChatFormatting colorOr(String value, EnumChatFormatting fallback) {
        EnumChatFormatting color = parseColor(value);
        return color == null ? fallback : color;
    }
}
