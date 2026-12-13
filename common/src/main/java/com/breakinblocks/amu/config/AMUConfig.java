package com.breakinblocks.amu.config;

import com.breakinblocks.amu.AMU;
import com.breakinblocks.amu.integration.Permissions;
import com.breakinblocks.amu.platform.Services;
import com.google.gson.FieldNamingPolicy;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;

public final class AMUConfig {
    private static final Gson GSON = new GsonBuilder()
            .setPrettyPrinting()
            .disableHtmlEscaping()
            .setFieldNamingPolicy(FieldNamingPolicy.LOWER_CASE_WITH_UNDERSCORES)
            .create();
    private static final String FILE_NAME = "amu.json";
    private static AMUConfig instance = new AMUConfig();

    public boolean registerToNamespace = false;
    public boolean registerAliasAsWellAsNamespace = false;
    public Integration integration = new Integration();
    public Teleportation teleportation = new Teleportation();
    public Admin admin = new Admin();
    public Misc misc = new Misc();

    public static AMUConfig get() {
        return instance;
    }

    public static Path configPath() {
        return Services.PLATFORM.configDir().resolve(FILE_NAME);
    }

    public static void load() {
        Path path = configPath();
        try {
            if (Files.notExists(path)) {
                Path defaults = Services.PLATFORM
                        .configDir()
                        .resolve("..")
                        .resolve("defaultconfigs")
                        .resolve(FILE_NAME)
                        .normalize();
                Files.createDirectories(path.getParent());
                if (Files.exists(defaults)) {
                    Files.copy(defaults, path);
                    AMU.LOGGER.info("Copied default config from {}", defaults);
                }
            }
            JsonObject merged = GSON.toJsonTree(new AMUConfig()).getAsJsonObject();
            if (Files.exists(path)) {
                JsonElement parsed = JsonParser.parseString(Files.readString(path));
                if (parsed.isJsonObject()) {
                    merge(merged, parsed.getAsJsonObject());
                }
            }
            AMUConfig loaded = GSON.fromJson(merged, AMUConfig.class);
            loaded.link();
            loaded.validate();
            instance = loaded;
            Files.writeString(path, GSON.toJson(loaded));
        } catch (IOException | RuntimeException e) {
            AMU.LOGGER.error("Failed to load {}: {}", path, e.toString());
            AMUConfig fallback = new AMUConfig();
            fallback.link();
            instance = fallback;
        }
    }

    private static void merge(JsonObject target, JsonObject source) {
        for (Map.Entry<String, JsonElement> entry : source.entrySet()) {
            JsonElement existing = target.get(entry.getKey());
            if (existing != null && existing.isJsonObject() && entry.getValue().isJsonObject()) {
                merge(existing.getAsJsonObject(), entry.getValue().getAsJsonObject());
            } else {
                target.add(entry.getKey(), entry.getValue());
            }
        }
    }

    private void link() {
        teleportation.back.name = "back";
        teleportation.spawn.name = "spawn";
        teleportation.playerspawn.name = "playerspawn";
        teleportation.warp.name = "warp";
        teleportation.home.name = "home";
        teleportation.tpa.name = "tpa";
        teleportation.rtp.name = "rtp";
        teleportation.backtodeath.name = "backtodeath";
    }

    private void validate() {
        for (Timed timed : teleportation.timed()) {
            timed.cooldown = clamp(timed.name + ".cooldown", timed.cooldown, 0, 604800);
            timed.warmup = clamp(timed.name + ".warmup", timed.warmup, 0, 604800);
            timed.costXpLevels = clamp(timed.name + ".cost_xp_levels", timed.costXpLevels, 0, 100);
            timed.costItemCount = clamp(timed.name + ".cost_item_count", timed.costItemCount, 1, 64);
        }
        teleportation.back.max = clamp("back.max", teleportation.back.max, 0, Integer.MAX_VALUE);
        teleportation.home.max = clamp("home.max", teleportation.home.max, 0, Integer.MAX_VALUE);
        teleportation.tpa.requestTimeout = clamp("tpa.request_timeout", teleportation.tpa.requestTimeout, 5, 600);
        Rtp rtp = teleportation.rtp;
        rtp.maxTries = clamp("rtp.max_tries", rtp.maxTries, 1, 1000);
        rtp.minDistance = clamp("rtp.min_distance", rtp.minDistance, 0, 30000000);
        rtp.maxDistance = clamp("rtp.max_distance", rtp.maxDistance, 0, 30000000);
        admin.staffchat.minLevel = clamp("staffchat.min_level", admin.staffchat.minLevel, 1, 4);
        InventoryBackup backup = admin.inventoryBackup;
        backup.intervalMinutes = clamp("inventory_backup.interval_minutes", backup.intervalMinutes, 0, 1440);
        backup.maxPerPlayer = clamp("inventory_backup.max_per_player", backup.maxPerPlayer, 1, 500);
        backup.maxDeathsPerPlayer = clamp("inventory_backup.max_deaths_per_player", backup.maxDeathsPerPlayer, 1, 500);
        misc.announcements.intervalSeconds =
                clamp("announcements.interval_seconds", misc.announcements.intervalSeconds, 30, 86400);
        misc.afk.timeoutSeconds = clamp("afk.timeout_seconds", misc.afk.timeoutSeconds, 30, 86400);
        misc.afk.kickAfterSeconds = clamp("afk.kick_after_seconds", misc.afk.kickAfterSeconds, 0, 86400);
    }

    private static int clamp(String key, int value, int min, int max) {
        if (value < min || value > max) {
            int clamped = Math.max(min, Math.min(max, value));
            AMU.LOGGER.warn("Config value {} = {} is out of range [{}, {}], using {}", key, value, min, max, clamped);
            return clamped;
        }
        return value;
    }

    public static class Toggle {
        public boolean enabled = true;

        public Toggle() {}

        public Toggle(boolean enabled) {
            this.enabled = enabled;
        }
    }

    public static class Timed extends Toggle {
        public int cooldown;
        public int warmup;
        public int costXpLevels = 0;
        public String costItem = "";
        public int costItemCount = 1;
        transient String name = "";

        public Timed() {}

        public Timed(int cooldown, int warmup) {
            this.cooldown = cooldown;
            this.warmup = warmup;
        }

        public String name() {
            return name;
        }

        public int cooldown(ServerPlayer player) {
            return Permissions.getInt(player, cooldown, "amu." + name + ".cooldown");
        }

        public int warmup(ServerPlayer player) {
            return Permissions.getInt(player, warmup, "amu." + name + ".warmup");
        }

        public int costXp(ServerPlayer player) {
            return Permissions.getInt(player, costXpLevels, "amu." + name + ".cost_xp");
        }

        public Optional<Item> costItem() {
            if (costItem == null || costItem.isBlank()) {
                return Optional.empty();
            }
            ResourceLocation id = ResourceLocation.tryParse(costItem);
            return id == null ? Optional.empty() : BuiltInRegistries.ITEM.getOptional(id);
        }
    }

    public static class Back extends Timed {
        public int max = 10;
        public boolean onlyOnDeath = false;

        public Back() {}

        public Back(int cooldown, int warmup) {
            super(cooldown, warmup);
        }

        public int max(ServerPlayer player) {
            return Permissions.getInt(player, max, "amu.back.max");
        }
    }

    public static class Spawn extends Timed {
        public Map<String, String> dimensionOverrides = new LinkedHashMap<>();

        public Spawn() {}

        public Spawn(int cooldown, int warmup) {
            super(cooldown, warmup);
        }
    }

    public static class Home extends Timed {
        public int max = 1;
        public int homeMinY = Integer.MIN_VALUE;

        public Home() {}

        public Home(int cooldown, int warmup) {
            super(cooldown, warmup);
        }

        public int max(ServerPlayer player) {
            return Permissions.getInt(player, max, "amu.home.max");
        }
    }

    public static class Tpa extends Timed {
        public int requestTimeout = 60;

        public Tpa() {}

        public Tpa(int cooldown, int warmup) {
            super(cooldown, warmup);
        }
    }

    public static class Rtp extends Timed {
        public int maxTries = 100;
        public int minDistance = 500;
        public int maxDistance = 25000;
        public List<String> dimensionWhitelist = new ArrayList<>();
        public List<String> dimensionBlacklist = new ArrayList<>(List.of("minecraft:the_end"));
        public boolean allowCustomMaxDistance = false;
        public boolean allowCustomMinMaxDistance = false;
        public boolean allowOtherDimension = false;

        public Rtp() {}

        public Rtp(int cooldown, int warmup) {
            super(cooldown, warmup);
        }

        public boolean customMax(ServerPlayer player) {
            return Permissions.getBool(player, allowCustomMaxDistance, "amu.rtp.custom_max");
        }

        public boolean customMinMax(ServerPlayer player) {
            return Permissions.getBool(player, allowCustomMinMaxDistance, "amu.rtp.custom_min_max");
        }

        public boolean otherDimension(ServerPlayer player) {
            return Permissions.getBool(player, allowOtherDimension, "amu.rtp.other_dimension");
        }
    }

    public static class Blacklists {
        public List<String> from = new ArrayList<>();
        public List<String> to = new ArrayList<>();
    }

    public static class Integration {
        public boolean teamBasesSpawnOverride = true;
    }

    public static class Teleportation {
        public boolean adminsExemptDimensionBlacklists = true;
        public Back back = new Back(30, 0);
        public Spawn spawn = new Spawn(10, 0);
        public Timed playerspawn = new Timed(10, 0);
        public Timed warp = new Timed(10, 0);
        public Home home = new Home(10, 0);
        public Tpa tpa = new Tpa(10, 0);
        public Rtp rtp = new Rtp(600, 0);
        public Timed backtodeath = new Timed(60, 0);
        public Toggle tpl = new Toggle();
        public Toggle tpx = new Toggle();
        public Toggle jump = new Toggle();
        public Blacklists blacklists = new Blacklists();

        public List<Timed> timed() {
            return List.of(back, spawn, playerspawn, warp, home, tpa, rtp, backtodeath);
        }
    }

    public static class Broadcast extends Toggle {
        public String prefix = "[Server]";
        public String color = "gold";
    }

    public static class CommandSpy extends Toggle {
        public List<String> ignoredCommands =
                new ArrayList<>(List.of("msg", "tell", "w", "r", "pm", "m", "sc", "staffchat", "ignore"));
    }

    public static class StaffChat extends Toggle {
        public int minLevel = 2;
        public String prefix = "[Staff]";
    }

    public static class InventoryBackup extends Toggle {
        public boolean onDeath = true;
        public boolean onLogout = true;
        public int intervalMinutes = 30;
        public int maxPerPlayer = 20;
        public int maxDeathsPerPlayer = 10;
    }

    public static class Admin {
        public Toggle heal = new Toggle();
        public Toggle feed = new Toggle();
        public Toggle extinguish = new Toggle();
        public Toggle fly = new Toggle();
        public Toggle speed = new Toggle();
        public Toggle god = new Toggle();
        public Toggle invsee = new Toggle();
        public Toggle mute = new Toggle();
        public Toggle kit = new Toggle();
        public Toggle tpOffline = new Toggle();
        public Toggle tempban = new Toggle();
        public Toggle freeze = new Toggle();
        public Toggle vanish = new Toggle();
        public Toggle whois = new Toggle();
        public Broadcast broadcast = new Broadcast();
        public Toggle clear = new Toggle();
        public Toggle wipePlayer = new Toggle();
        public CommandSpy commandspy = new CommandSpy();
        public StaffChat staffchat = new StaffChat();
        public InventoryBackup inventoryBackup = new InventoryBackup();
    }

    public static class Announcements extends Toggle {
        public int intervalSeconds = 600;
        public List<String> messages = new ArrayList<>();

        public Announcements() {
            super(false);
        }
    }

    public static class Afk extends Toggle {
        public int timeoutSeconds = 300;
        public int kickAfterSeconds = 0;
        public boolean broadcast = true;

        public int timeout(ServerPlayer player) {
            return Permissions.getInt(player, timeoutSeconds, "amu.afk.timeout");
        }

        public boolean exemptKick(ServerPlayer player) {
            return Permissions.getBool(player, false, "amu.afk.exempt_kick");
        }
    }

    public static class Motd extends Toggle {
        public List<String> lines = new ArrayList<>();

        public Motd() {
            super(false);
        }
    }

    public static class Rules extends Toggle {
        public List<List<String>> pages = new ArrayList<>();

        public Rules() {
            super(false);
        }
    }

    public static class FirstJoin extends Toggle {
        public List<String> kits = new ArrayList<>();
        public boolean broadcast = true;
        public List<String> commands = new ArrayList<>();
    }

    public static class Misc {
        public Toggle kickme = new Toggle();
        public Toggle trashcan = new Toggle();
        public Toggle rec = new Toggle();
        public Toggle hat = new Toggle();
        public Toggle nick = new Toggle();
        public Toggle enderchest = new Toggle();
        public Toggle crafting = new Toggle();
        public Toggle stonecutter = new Toggle();
        public Toggle anvil = new Toggle();
        public Toggle smithing = new Toggle();
        public Toggle enchanting = new Toggle();
        public Toggle grindstone = new Toggle();
        public Toggle loom = new Toggle();
        public Toggle cartography = new Toggle();
        public Toggle leaderboard = new Toggle();
        public Toggle near = new Toggle();
        public Toggle seen = new Toggle();
        public Announcements announcements = new Announcements();
        public Afk afk = new Afk();
        public Toggle messaging = new Toggle();
        public Toggle ptime = new Toggle();
        public Toggle pweather = new Toggle();
        public Motd motd = new Motd();
        public Rules rules = new Rules();
        public Toggle playtime = new Toggle();
        public FirstJoin firstJoin = new FirstJoin();
    }
}
