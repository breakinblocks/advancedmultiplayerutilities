package com.breakinblocks.amu.util;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;

public final class DurationInfo {
    public static final DurationInfo INDEFINITE =
            new DurationInfo(Translations.translatable("amu.duration.indefinite"), -1L);
    private static final Map<Character, Long> UNITS = new HashMap<>();

    static {
        UNITS.put('s', 1000L);
        UNITS.put('m', 60000L);
        UNITS.put('h', 3600000L);
        UNITS.put('d', 86400000L);
        UNITS.put('w', 604800000L);
    }

    private final ITextComponent description;
    private final long until;

    public DurationInfo(ITextComponent description, long until) {
        this.description = description;
        this.until = until;
    }

    public ITextComponent description() {
        return description;
    }

    public long until() {
        return until;
    }

    public boolean isIndefinite() {
        return until < 0L;
    }

    public static DurationInfo parse(String text) throws InvalidDurationException {
        String trimmed = text == null ? "" : text.trim();
        if (trimmed.isEmpty() || trimmed.startsWith("*")) {
            return INDEFINITE;
        }
        if (trimmed.length() < 2) {
            throw new InvalidDurationException();
        }
        char unit = Character.toLowerCase(trimmed.charAt(trimmed.length() - 1));
        String count = trimmed.substring(0, trimmed.length() - 1);
        Long multiplier = UNITS.get(unit);
        double number;
        try {
            number = Double.parseDouble(count);
        } catch (NumberFormatException e) {
            throw new InvalidDurationException();
        }
        if (multiplier == null || Double.isNaN(number)) {
            throw new InvalidDurationException();
        }
        long millis = Math.max(0L, (long) (number * multiplier));
        return new DurationInfo(
                new TextComponentString(TimeFormat.pretty(millis / 1000L)), System.currentTimeMillis() + millis);
    }

    public static long parseSeconds(String text) throws InvalidDurationException {
        DurationInfo info = parse(text == null || text.trim().isEmpty() ? "0s" : text);
        return info.isIndefinite() ? -1L : Math.max(0L, (info.until() - System.currentTimeMillis()) / 1000L);
    }

    public static final class InvalidDurationException extends Exception {
        public InvalidDurationException() {
            super(Translations.text("amu.duration.invalid"));
        }
    }
}
