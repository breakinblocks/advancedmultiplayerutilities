package com.breakinblocks.amu.data;

import com.breakinblocks.amu.AMU;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.net.UpdateTabNamePayload;
import com.breakinblocks.amu.platform.Services;
import com.breakinblocks.amu.teleport.Teleporter;
import com.breakinblocks.amu.util.NbtFiles;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.LinkedList;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public final class PlayerData {
    private final UUID uuid;
    private final String name;
    private boolean dirty;
    private boolean loadFailed;
    private boolean muted;
    private boolean canFly;
    private boolean god;
    private String nick = "";
    private TeleportPos lastSeen = new TeleportPos(Level.OVERWORLD, BlockPos.ZERO);
    private RecordingStatus recording = RecordingStatus.NONE;
    private final Map<String, Long> kitUseTimes = new HashMap<>();
    private final SavedTeleportManager.HomeManager homes = new SavedTeleportManager.HomeManager(this);
    private final LinkedList<TeleportPos> teleportHistory = new LinkedList<>();

    @Nullable
    private TeleportPos lastDeath;

    private long lastDeathTime;
    private long firstJoinTime;
    private long lastLoginTime;
    private long lastLogoutTime;
    private boolean tpaDisabled;
    private final Set<UUID> tpaAutoAccept = new LinkedHashSet<>();
    private final Set<UUID> ignored = new LinkedHashSet<>();
    private boolean frozen;

    @Nullable
    private TeleportPos frozenPos;

    private boolean vanished;
    private boolean commandSpy;
    private long clientTime = -1L;
    private WeatherOverride clientWeather = WeatherOverride.NONE;

    @Nullable
    private UUID lastMessagePartner;

    private boolean staffChatMode;
    private boolean afk;
    private long lastActivity = System.currentTimeMillis();

    public final Teleporter backTeleporter;
    public final Teleporter spawnTeleporter;
    public final Teleporter playerSpawnTeleporter;
    public final Teleporter warpTeleporter;
    public final Teleporter homeTeleporter;
    public final Teleporter tpaTeleporter;
    public final Teleporter rtpTeleporter;
    public final Teleporter backToDeathTeleporter;

    public PlayerData(UUID uuid, String name) {
        this.uuid = uuid;
        this.name = name;
        backTeleporter = new Teleporter(this, () -> AMUConfig.get().teleportation.back, true);
        spawnTeleporter = new Teleporter(this, () -> AMUConfig.get().teleportation.spawn, false);
        playerSpawnTeleporter = new Teleporter(this, () -> AMUConfig.get().teleportation.playerspawn, false);
        warpTeleporter = new Teleporter(this, () -> AMUConfig.get().teleportation.warp, false);
        homeTeleporter = new Teleporter(this, () -> AMUConfig.get().teleportation.home, false);
        tpaTeleporter = new Teleporter(this, () -> AMUConfig.get().teleportation.tpa, false);
        rtpTeleporter = new Teleporter(this, () -> AMUConfig.get().teleportation.rtp, false);
        backToDeathTeleporter = new Teleporter(this, () -> AMUConfig.get().teleportation.backtodeath, false);
    }

    public UUID uuid() {
        return uuid;
    }

    public String name() {
        return name;
    }

    public void markDirty() {
        dirty = true;
    }

    public boolean isMuted() {
        return muted;
    }

    public void setMuted(boolean value) {
        if (muted != value) {
            muted = value;
            markDirty();
        }
    }

    public boolean canFly() {
        return canFly;
    }

    public void setCanFly(boolean value) {
        if (canFly != value) {
            canFly = value;
            markDirty();
        }
    }

    public boolean isGod() {
        return god;
    }

    public void setGod(boolean value) {
        if (god != value) {
            god = value;
            markDirty();
        }
    }

    public String nick() {
        return nick;
    }

    public void setNick(String value) {
        if (!nick.equals(value)) {
            nick = value;
            markDirty();
        }
    }

    public TeleportPos lastSeen() {
        return lastSeen;
    }

    public void setLastSeen(TeleportPos value) {
        lastSeen = value;
        markDirty();
    }

    public RecordingStatus recording() {
        return recording;
    }

    public void setRecording(RecordingStatus value) {
        if (recording != value) {
            recording = value;
            markDirty();
        }
    }

    public SavedTeleportManager.HomeManager homes() {
        return homes;
    }

    public long kitUseTime(String kitName) {
        return kitUseTimes.getOrDefault(kitName, 0L);
    }

    public void setKitUseTime(String kitName, long when) {
        if (when == 0L) {
            if (kitUseTimes.remove(kitName) != null) {
                markDirty();
            }
        } else {
            kitUseTimes.put(kitName, when);
            markDirty();
        }
    }

    public LinkedList<TeleportPos> teleportHistory() {
        return teleportHistory;
    }

    public void pushHistory(ServerPlayer player, TeleportPos pos) {
        teleportHistory.add(pos);
        int max = AMUConfig.get().teleportation.back.max(player);
        while (teleportHistory.size() > max) {
            teleportHistory.removeFirst();
        }
        markDirty();
    }

    public void popHistory() {
        if (teleportHistory.isEmpty()) {
            AMU.LOGGER.warn("Attempted to pop empty teleport history for {}", uuid);
            return;
        }
        teleportHistory.removeLast();
        markDirty();
    }

    @Nullable
    public TeleportPos lastDeath() {
        return lastDeath;
    }

    public long lastDeathTime() {
        return lastDeathTime;
    }

    public void setLastDeath(TeleportPos pos, long when) {
        lastDeath = pos;
        lastDeathTime = when;
        markDirty();
    }

    public long firstJoinTime() {
        return firstJoinTime;
    }

    public void setFirstJoinTime(long value) {
        firstJoinTime = value;
        markDirty();
    }

    public long lastLoginTime() {
        return lastLoginTime;
    }

    public void setLastLoginTime(long value) {
        lastLoginTime = value;
        markDirty();
    }

    public long lastLogoutTime() {
        return lastLogoutTime;
    }

    public void setLastLogoutTime(long value) {
        lastLogoutTime = value;
        markDirty();
    }

    public boolean tpaDisabled() {
        return tpaDisabled;
    }

    public void setTpaDisabled(boolean value) {
        tpaDisabled = value;
        markDirty();
    }

    public Set<UUID> tpaAutoAccept() {
        return tpaAutoAccept;
    }

    public Set<UUID> ignored() {
        return ignored;
    }

    public boolean isFrozen() {
        return frozen;
    }

    @Nullable
    public TeleportPos frozenPos() {
        return frozenPos;
    }

    public void setFrozen(boolean value, @Nullable TeleportPos pos) {
        frozen = value;
        frozenPos = value ? pos : null;
        markDirty();
    }

    public boolean isVanished() {
        return vanished;
    }

    public void setVanished(boolean value) {
        vanished = value;
        markDirty();
    }

    public boolean commandSpy() {
        return commandSpy;
    }

    public void setCommandSpy(boolean value) {
        commandSpy = value;
        markDirty();
    }

    public long clientTime() {
        return clientTime;
    }

    public void setClientTime(long value) {
        clientTime = value;
        markDirty();
    }

    public WeatherOverride clientWeather() {
        return clientWeather;
    }

    public void setClientWeather(WeatherOverride value) {
        clientWeather = value;
        markDirty();
    }

    @Nullable
    public UUID lastMessagePartner() {
        return lastMessagePartner;
    }

    public void setLastMessagePartner(@Nullable UUID value) {
        lastMessagePartner = value;
    }

    public boolean staffChatMode() {
        return staffChatMode;
    }

    public void setStaffChatMode(boolean value) {
        staffChatMode = value;
    }

    public boolean isAfk() {
        return afk;
    }

    public void setAfk(boolean value) {
        afk = value;
    }

    public long lastActivity() {
        return lastActivity;
    }

    public void touchActivity() {
        lastActivity = System.currentTimeMillis();
    }

    public void setLastActivity(long value) {
        lastActivity = value;
    }

    public CompoundTag write() {
        CompoundTag tag = new CompoundTag();
        tag.putString("name", name);
        tag.putBoolean("muted", muted);
        tag.putBoolean("fly", canFly);
        tag.putBoolean("god", god);
        tag.putString("nick", nick);
        tag.put("last_seen", lastSeen.write());
        tag.putString("recording", recording.id());
        ListTag history = new ListTag();
        teleportHistory.forEach(pos -> history.add(pos.write()));
        tag.put("teleport_history", history);
        tag.put("homes", homes.write());
        CompoundTag kits = new CompoundTag();
        kitUseTimes.forEach(kits::putLong);
        tag.put("kit_use_times", kits);
        if (lastDeath != null) {
            tag.put("last_death", lastDeath.write());
            tag.putLong("last_death_time", lastDeathTime);
        }
        tag.putLong("first_join", firstJoinTime);
        tag.putLong("last_login", lastLoginTime);
        tag.putLong("last_logout", lastLogoutTime);
        tag.putBoolean("tpa_disabled", tpaDisabled);
        tag.put("tpa_auto_accept", writeUuids(tpaAutoAccept));
        tag.put("ignored", writeUuids(ignored));
        tag.putBoolean("frozen", frozen);
        if (frozenPos != null) {
            tag.put("frozen_pos", frozenPos.write());
        }
        tag.putBoolean("vanished", vanished);
        tag.putBoolean("command_spy", commandSpy);
        tag.putLong("client_time", clientTime);
        tag.putString("client_weather", clientWeather.name().toLowerCase());
        return tag;
    }

    public void read(CompoundTag tag) {
        muted = tag.getBooleanOr("muted", false);
        canFly = tag.getBooleanOr("fly", false);
        god = tag.getBooleanOr("god", false);
        nick = tag.getStringOr("nick", "");
        recording = RecordingStatus.byId(tag.getStringOr("recording", ""));
        lastSeen = tag.getCompound("last_seen").isPresent()
                ? TeleportPos.read(tag.getCompoundOrEmpty("last_seen"), uuid)
                : new TeleportPos(Level.OVERWORLD, BlockPos.ZERO);
        teleportHistory.clear();
        ListTag history = tag.getListOrEmpty("teleport_history");
        for (int i = 0; i < history.size(); i++) {
            teleportHistory.add(TeleportPos.read(history.getCompoundOrEmpty(i), uuid));
        }
        homes.read(tag.getCompoundOrEmpty("homes"));
        kitUseTimes.clear();
        CompoundTag kits = tag.getCompoundOrEmpty("kit_use_times");
        for (String key : kits.keySet()) {
            kitUseTimes.put(key, kits.getLongOr(key, 0L));
        }
        lastDeath = tag.getCompound("last_death").isPresent()
                ? TeleportPos.read(tag.getCompoundOrEmpty("last_death"), uuid)
                : null;
        lastDeathTime = tag.getLongOr("last_death_time", 0L);
        firstJoinTime = tag.getLongOr("first_join", 0L);
        lastLoginTime = tag.getLongOr("last_login", 0L);
        lastLogoutTime = tag.getLongOr("last_logout", 0L);
        tpaDisabled = tag.getBooleanOr("tpa_disabled", false);
        readUuids(tag.getListOrEmpty("tpa_auto_accept"), tpaAutoAccept);
        readUuids(tag.getListOrEmpty("ignored"), ignored);
        frozen = tag.getBooleanOr("frozen", false);
        frozenPos = tag.getCompound("frozen_pos").isPresent()
                ? TeleportPos.read(tag.getCompoundOrEmpty("frozen_pos"), uuid)
                : null;
        vanished = tag.getBooleanOr("vanished", false);
        commandSpy = tag.getBooleanOr("command_spy", false);
        clientTime = tag.getLong("client_time").isPresent() ? tag.getLongOr("client_time", 0L) : -1L;
        clientWeather = WeatherOverride.byName(tag.getStringOr("client_weather", ""));
    }

    private static ListTag writeUuids(Set<UUID> uuids) {
        ListTag list = new ListTag();
        uuids.forEach(
                id -> list.add(UUIDUtil.CODEC.encodeStart(NbtOps.INSTANCE, id).getOrThrow()));
        return list;
    }

    private static void readUuids(ListTag list, Set<UUID> into) {
        into.clear();
        for (Tag element : list) {
            into.add(UUIDUtil.CODEC.parse(NbtOps.INSTANCE, element).getOrThrow());
        }
    }

    public void load() {
        Path file = PlayerDataStore.playerFile(uuid);
        try {
            loadFailed = true;
            NbtFiles.load(file, this::read);
            loadFailed = false;
        } catch (IOException e) {
            throw new IllegalStateException("Refusing to replace unreadable player data " + file, e);
        }
    }

    public void saveIfChanged() {
        if (loadFailed) {
            throw new IllegalStateException("Refusing to save unreadable player data " + uuid);
        }
        if (!dirty) {
            return;
        }
        Path file = PlayerDataStore.playerFile(uuid);
        try {
            Files.createDirectories(file.getParent());
            NbtFiles.save(file, write());
            dirty = false;
        } catch (IOException e) {
            AMU.LOGGER.error("Failed to write player data {}: {}", file, e.toString());
        }
    }

    public UpdateTabNamePayload tabNamePayload() {
        return new UpdateTabNamePayload(uuid, name, nick, recording, afk);
    }

    public void sendTabName(MinecraftServer server) {
        Services.NETWORK.sendToAll(server, tabNamePayload());
    }

    public void sendTabName(ServerPlayer to) {
        Services.NETWORK.sendToPlayer(to, tabNamePayload());
    }

    public enum RecordingStatus {
        NONE("none", Style.EMPTY),
        RECORDING("recording", Style.EMPTY.withColor(ChatFormatting.RED)),
        STREAMING("streaming", Style.EMPTY.withColor(TextColor.fromRgb(0x9146FF)));

        private final String id;
        private final Style style;

        RecordingStatus(String id, Style style) {
            this.id = id;
            this.style = style;
        }

        public String id() {
            return id;
        }

        public Style style() {
            return style;
        }

        public static RecordingStatus byId(String id) {
            for (RecordingStatus status : values()) {
                if (status.id.equals(id)) {
                    return status;
                }
            }
            return NONE;
        }

        public static RecordingStatus byOrdinal(int ordinal) {
            RecordingStatus[] values = values();
            return ordinal >= 0 && ordinal < values.length ? values[ordinal] : NONE;
        }
    }

    public enum WeatherOverride {
        NONE,
        CLEAR,
        RAIN,
        THUNDER;

        public static WeatherOverride byName(String name) {
            for (WeatherOverride value : values()) {
                if (value.name().equalsIgnoreCase(name)) {
                    return value;
                }
            }
            return NONE;
        }
    }
}
