package com.breakinblocks.amu.util;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import java.util.Map;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;

public record DurationInfo(Component description, long until) {
    public static final DurationInfo INDEFINITE =
            new DurationInfo(Translations.translatable("amu.duration.indefinite"), -1L);
    private static final SimpleCommandExceptionType INVALID_FORMAT =
            new SimpleCommandExceptionType(Translations.translatable("amu.duration.invalid"));
    private static final Map<Character, Long> UNITS =
            Map.of('s', 1000L, 'm', 60000L, 'h', 3600000L, 'd', 86400000L, 'w', 604800000L);

    public boolean isIndefinite() {
        return until < 0L;
    }

    public static DurationInfo parse(String text) throws CommandSyntaxException {
        String trimmed = text == null ? "" : text.trim();
        if (trimmed.isEmpty() || trimmed.startsWith("*")) {
            return INDEFINITE;
        }
        if (trimmed.length() < 2) {
            throw INVALID_FORMAT.create();
        }
        char unit = Character.toLowerCase(trimmed.charAt(trimmed.length() - 1));
        String count = trimmed.substring(0, trimmed.length() - 1);
        Long multiplier = UNITS.get(unit);
        double number;
        try {
            number = Double.parseDouble(count);
        } catch (NumberFormatException e) {
            throw INVALID_FORMAT.create();
        }
        if (multiplier == null || Double.isNaN(number)) {
            throw INVALID_FORMAT.create();
        }
        long millis = Math.max(0L, (long) (number * multiplier));
        return new DurationInfo(
                new TextComponent(TimeFormat.pretty(millis / 1000L)), System.currentTimeMillis() + millis);
    }

    public static long parseSeconds(String text) throws CommandSyntaxException {
        DurationInfo info = parse(text == null || text.isBlank() ? "0s" : text);
        return info.isIndefinite() ? -1L : Math.max(0L, (info.until() - System.currentTimeMillis()) / 1000L);
    }
}
