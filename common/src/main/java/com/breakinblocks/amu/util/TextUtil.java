package com.breakinblocks.amu.util;

import java.util.Locale;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

public final class TextUtil {
    private TextUtil() {}

    public static String placeholders(String text, MinecraftServer server, @Nullable ServerPlayer player) {
        String result = text;
        if (player != null) {
            result = result.replace("{player}", player.getDisplayName().getString())
                    .replace("{name}", player.getGameProfile().name());
        }
        result = result.replace("{online}", Integer.toString(server.getPlayerCount()))
                .replace("{max}", Integer.toString(server.getMaxPlayers()))
                .replace("{server}", server.getMotd());
        return result;
    }

    public static MutableComponent colored(String text) {
        MutableComponent result = Component.empty();
        Style style = Style.EMPTY;
        StringBuilder buffer = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '&' && i + 1 < text.length()) {
                ChatFormatting format = ChatFormatting.getByCode(text.charAt(i + 1));
                if (format != null) {
                    if (!buffer.isEmpty()) {
                        result.append(Component.literal(buffer.toString()).withStyle(style));
                        buffer.setLength(0);
                    }
                    style = format == ChatFormatting.RESET ? Style.EMPTY : style.applyFormat(format);
                    i++;
                    continue;
                }
            }
            buffer.append(c);
        }
        if (!buffer.isEmpty()) {
            result.append(Component.literal(buffer.toString()).withStyle(style));
        }
        return result;
    }

    public static MutableComponent formatted(String text, MinecraftServer server, @Nullable ServerPlayer player) {
        return colored(placeholders(text, server, player));
    }

    public static Optional<TextColor> parseColor(String value) {
        if (value == null || value.isBlank()) {
            return Optional.empty();
        }
        String legacyName = value.toLowerCase(Locale.ROOT).replaceAll("[^a-z]", "");
        for (ChatFormatting formatting : ChatFormatting.values()) {
            if (formatting.name().toLowerCase(Locale.ROOT).replace("_", "").equals(legacyName)) {
                TextColor color = TextColor.fromLegacyFormat(formatting);
                if (color != null) {
                    return Optional.of(color);
                }
                break;
            }
        }
        return TextColor.parseColor(value).result();
    }

    public static Style styleFor(String colorName) {
        return parseColor(colorName).map(Style.EMPTY::withColor).orElse(Style.EMPTY.withColor(ChatFormatting.GOLD));
    }
}
