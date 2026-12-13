package com.breakinblocks.amu.util;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public final class TimeFormat {
    private static final DecimalFormat TWO_DECIMALS =
            new DecimalFormat("########0.00", DecimalFormatSymbols.getInstance(Locale.ROOT));
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private TimeFormat() {}

    public static String pretty(long seconds) {
        if (seconds <= 0L) {
            return "0s";
        }
        long weeks = seconds / 604800L;
        long days = (seconds % 604800L) / 86400L;
        long hours = (seconds % 86400L) / 3600L;
        long minutes = (seconds % 3600L) / 60L;
        long secs = seconds % 60L;
        StringBuilder sb = new StringBuilder();
        if (weeks > 0) {
            sb.append(weeks).append("w ");
        }
        if (days > 0) {
            sb.append(days).append("d ");
        }
        if (hours > 0) {
            sb.append(hours).append("h ");
        }
        if (minutes > 0) {
            sb.append(minutes).append("m ");
        }
        if (secs > 0 || sb.isEmpty()) {
            sb.append(secs).append("s");
        }
        return sb.toString().trim();
    }

    public static String ago(long epochMillis) {
        if (epochMillis <= 0L) {
            return "never";
        }
        return pretty((System.currentTimeMillis() - epochMillis) / 1000L) + " ago";
    }

    public static String dateTime(long epochMillis) {
        if (epochMillis <= 0L) {
            return "never";
        }
        return DATE_TIME.format(Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()));
    }

    public static String ticksToPlaytime(long ticks) {
        double seconds = ticks / 20.0;
        double minutes = seconds / 60.0;
        double hours = minutes / 60.0;
        double days = hours / 24.0;
        double years = days / 365.0;
        if (years > 0.5) {
            return TWO_DECIMALS.format(years) + " y";
        }
        if (days > 0.5) {
            return TWO_DECIMALS.format(days) + " d";
        }
        if (hours > 0.5) {
            return TWO_DECIMALS.format(hours) + " h";
        }
        if (minutes > 0.5) {
            return TWO_DECIMALS.format(minutes) + " m";
        }
        return TWO_DECIMALS.format(seconds) + " s";
    }

    public static String twoDecimals(double value) {
        return TWO_DECIMALS.format(value);
    }
}
