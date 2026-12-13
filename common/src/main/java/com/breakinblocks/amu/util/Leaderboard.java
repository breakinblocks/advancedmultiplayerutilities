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
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.ServerStatsCounter;
import net.minecraft.stats.Stats;
import net.minecraft.world.level.storage.LevelResource;

public final class Leaderboard<N extends Number> {
    private static final Map<String, Leaderboard<?>> ALL = new LinkedHashMap<>();

    private final String name;
    private final N defaultValue;
    private Function<ServerStatsCounter, N> valueGetter;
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
        return Stream.of(name.split("_"))
                .map(s -> Character.toTitleCase(s.charAt(0)) + s.substring(1).toLowerCase())
                .collect(Collectors.joining(" "));
    }

    public Leaderboard<N> value(Function<ServerStatsCounter, N> getter) {
        this.valueGetter = getter;
        return this;
    }

    public Leaderboard<N> filter(Predicate<N> predicate) {
        this.filter = predicate;
        return this;
    }

    public Leaderboard<N> format(Function<N, String> function) {
        this.formatter = function;
        return this;
    }

    public N valueOf(ServerStatsCounter stats) {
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

    public static ServerStatsCounter statsFor(MinecraftServer server, UUID uuid) {
        ServerPlayer online = server.getPlayerList().getPlayer(uuid);
        if (online != null) {
            return online.getStats();
        }
        File dir = server.getWorldPath(LevelResource.PLAYER_STATS_DIR).toFile();
        return new ServerStatsCounter(server, new File(dir, uuid + ".json").toPath());
    }

    static {
        add("deaths", 0).value(stats -> stats.getValue(Stats.CUSTOM.get(Stats.DEATHS)));
        add("time_played", 0)
                .value(stats -> stats.getValue(Stats.CUSTOM.get(Stats.PLAY_TIME)))
                .formatTime();
        add("deaths_per_hour", 0.0D)
                .value(stats -> {
                    int deaths = stats.getValue(Stats.CUSTOM.get(Stats.DEATHS));
                    int time = stats.getValue(Stats.CUSTOM.get(Stats.PLAY_TIME));
                    return deaths > 0 && time >= 72000 ? deaths * 72000.0D / time : 0.0D;
                })
                .format(TimeFormat::twoDecimals);
        add("player_kills", 0).value(stats -> stats.getValue(Stats.CUSTOM.get(Stats.PLAYER_KILLS)));
        add("mob_kills", 0).value(stats -> stats.getValue(Stats.CUSTOM.get(Stats.MOB_KILLS)));
        add("damage_dealt", 0)
                .value(stats -> stats.getValue(Stats.CUSTOM.get(Stats.DAMAGE_DEALT)))
                .formatTenths();
        add("jumps", 0).value(stats -> stats.getValue(Stats.CUSTOM.get(Stats.JUMP)));
        add("distance_walked", 0)
                .value(stats -> stats.getValue(Stats.CUSTOM.get(Stats.WALK_ONE_CM)))
                .formatDistance();
        add("time_since_death", 0)
                .value(stats -> stats.getValue(Stats.CUSTOM.get(Stats.TIME_SINCE_DEATH)))
                .formatTime();
    }
}
