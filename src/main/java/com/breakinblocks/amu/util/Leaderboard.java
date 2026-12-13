package com.breakinblocks.amu.util;

import java.io.File;
import java.text.NumberFormat;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.stats.StatList;
import net.minecraft.stats.StatisticsFile;

public final class Leaderboard<N extends Number> {
    private static final Map<String, Leaderboard<?>> ALL = new LinkedHashMap<>();

    private final String name;
    private final N defaultValue;
    private Function<StatisticsFile, N> valueGetter;
    private Predicate<N> filter;
    private Function<N, String> formatter;

    private Leaderboard(String name, N defaultValue) {
        this.name = name;
        this.defaultValue = defaultValue;
        this.valueGetter = stats -> defaultValue;
        this.filter = value -> !value.equals(defaultValue);
        this.formatter = value -> NumberFormat.getIntegerInstance(Locale.US).format(value.longValue());
    }

    public static <T extends Number> Leaderboard<T> add(String name, T defaultValue) {
        Leaderboard<T> leaderboard = new Leaderboard<>(name, defaultValue);
        ALL.put(name, leaderboard);
        return leaderboard;
    }

    public static Collection<Leaderboard<?>> all() {
        return ALL.values();
    }

    public String name() {
        return name;
    }

    public String title() {
        StringBuilder sb = new StringBuilder();
        for (String part : name.split("_")) {
            if (sb.length() > 0) {
                sb.append(' ');
            }
            sb.append(Character.toTitleCase(part.charAt(0)))
                    .append(part.substring(1).toLowerCase(Locale.ROOT));
        }
        return sb.toString();
    }

    public Leaderboard<N> value(Function<StatisticsFile, N> getter) {
        this.valueGetter = getter;
        return this;
    }

    public Leaderboard<N> format(Function<N, String> function) {
        this.formatter = function;
        return this;
    }

    public N valueOf(StatisticsFile stats) {
        return valueGetter.apply(stats);
    }

    public boolean include(N value) {
        return filter.test(value);
    }

    public String format(N value) {
        return formatter.apply(value);
    }

    public Leaderboard<N> formatTenths() {
        return format(value -> TimeFormat.twoDecimals(value.doubleValue() * 0.1D));
    }

    public Leaderboard<N> formatDistance() {
        return format(value -> {
            double metres = value.doubleValue() / 100.0D;
            double km = metres / 1000.0D;
            if (km > 0.5D) {
                return TimeFormat.twoDecimals(km) + " km";
            }
            return metres > 0.5D ? TimeFormat.twoDecimals(metres) + " m" : value + " cm";
        });
    }

    public Leaderboard<N> formatTime() {
        return format(value -> TimeFormat.ticksToPlaytime(value.longValue()));
    }

    public static File statsDirectory(MinecraftServer server) {
        return new File(server.worldServerForDimension(0).getSaveHandler().getWorldDirectory(), "stats");
    }

    public static StatisticsFile statsFor(MinecraftServer server, UUID uuid) {
        EntityPlayerMP online = Players.byUuid(server, uuid);
        if (online != null) {
            return online.func_147099_x();
        }
        StatisticsFile stats = new StatisticsFile(server, new File(statsDirectory(server), uuid + ".json"));
        stats.func_150882_a();
        return stats;
    }

    static {
        add("deaths", 0).value(stats -> stats.writeStat(StatList.deathsStat));
        add("time_played", 0)
                .value(stats -> stats.writeStat(StatList.minutesPlayedStat))
                .formatTime();
        add("deaths_per_hour", 0.0D)
                .value(stats -> {
                    int deaths = stats.writeStat(StatList.deathsStat);
                    int time = stats.writeStat(StatList.minutesPlayedStat);
                    return deaths > 0 && time >= 72000 ? deaths * 72000.0D / time : 0.0D;
                })
                .format(TimeFormat::twoDecimals);
        add("player_kills", 0).value(stats -> stats.writeStat(StatList.playerKillsStat));
        add("mob_kills", 0).value(stats -> stats.writeStat(StatList.mobKillsStat));
        add("damage_dealt", 0)
                .value(stats -> stats.writeStat(StatList.damageDealtStat))
                .formatTenths();
        add("jumps", 0).value(stats -> stats.writeStat(StatList.jumpStat));
        add("distance_walked", 0)
                .value(stats -> stats.writeStat(StatList.distanceWalkedStat))
                .formatDistance();
    }
}
