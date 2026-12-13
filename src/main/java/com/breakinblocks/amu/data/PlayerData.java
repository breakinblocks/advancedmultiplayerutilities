package com.breakinblocks.amu.data;

import com.breakinblocks.amu.AMU;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.net.AMUNetwork;
import com.breakinblocks.amu.net.UpdateTabNameMessage;
import com.breakinblocks.amu.teleport.Teleporter;
import com.breakinblocks.amu.util.NbtFiles;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.LinkedList;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.common.util.Constants;

public final class PlayerData {
    private final UUID uuid;
    private final String name;
    private boolean dirty;
    private boolean loadFailed;
    private boolean muted;
    private boolean canFly;
    private boolean god;
    private String nick = "";
    private TeleportPos lastSeen = new TeleportPos(0, BlockPos.ORIGIN);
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
        Long value = kitUseTimes.get(kitName);
        return value == null ? 0L : value;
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

    public void pushHistory(EntityPlayerMP player, TeleportPos pos) {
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

    public NBTTagCompound write() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("name", name);
        tag.setBoolean("muted", muted);
        tag.setBoolean("fly", canFly);
        tag.setBoolean("god", god);
        tag.setString("nick", nick);
        tag.setTag("last_seen", lastSeen.write());
        tag.setString("recording", recording.id());
        NBTTagList history = new NBTTagList();
        for (TeleportPos pos : teleportHistory) {
            history.appendTag(pos.write());
        }
        tag.setTag("teleport_history", history);
        tag.setTag("homes", homes.write());
        NBTTagCompound kits = new NBTTagCompound();
        for (Map.Entry<String, Long> entry : kitUseTimes.entrySet()) {
            kits.setLong(entry.getKey(), entry.getValue());
        }
        tag.setTag("kit_use_times", kits);
        if (lastDeath != null) {
            tag.setTag("last_death", lastDeath.write());
            tag.setLong("last_death_time", lastDeathTime);
        }
        tag.setLong("first_join", firstJoinTime);
        tag.setLong("last_login", lastLoginTime);
        tag.setLong("last_logout", lastLogoutTime);
        tag.setBoolean("tpa_disabled", tpaDisabled);
        tag.setTag("tpa_auto_accept", writeUuids(tpaAutoAccept));
        tag.setTag("ignored", writeUuids(ignored));
        tag.setBoolean("frozen", frozen);
        if (frozenPos != null) {
            tag.setTag("frozen_pos", frozenPos.write());
        }
        tag.setBoolean("vanished", vanished);
        tag.setBoolean("command_spy", commandSpy);
        tag.setLong("client_time", clientTime);
        tag.setString("client_weather", clientWeather.name().toLowerCase(Locale.ROOT));
        return tag;
    }

    public void read(NBTTagCompound tag) {
        muted = tag.getBoolean("muted");
        canFly = tag.getBoolean("fly");
        god = tag.getBoolean("god");
        nick = tag.getString("nick");
        recording = RecordingStatus.byId(tag.getString("recording"));
        lastSeen = tag.hasKey("last_seen", Constants.NBT.TAG_COMPOUND)
                ? TeleportPos.read(tag.getCompoundTag("last_seen"), uuid)
                : new TeleportPos(0, BlockPos.ORIGIN);
        teleportHistory.clear();
        NBTTagList history = tag.getTagList("teleport_history", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < history.tagCount(); i++) {
            teleportHistory.add(TeleportPos.read(history.getCompoundTagAt(i), uuid));
        }
        homes.read(tag.getCompoundTag("homes"));
        kitUseTimes.clear();
        NBTTagCompound kits = tag.getCompoundTag("kit_use_times");
        for (String key : kits.getKeySet()) {
            kitUseTimes.put(key, kits.getLong(key));
        }
        lastDeath = tag.hasKey("last_death", Constants.NBT.TAG_COMPOUND)
                ? TeleportPos.read(tag.getCompoundTag("last_death"), uuid)
                : null;
        lastDeathTime = tag.getLong("last_death_time");
        firstJoinTime = tag.getLong("first_join");
        lastLoginTime = tag.getLong("last_login");
        lastLogoutTime = tag.getLong("last_logout");
        tpaDisabled = tag.getBoolean("tpa_disabled");
        readUuids(tag.getTagList("tpa_auto_accept", Constants.NBT.TAG_COMPOUND), tpaAutoAccept);
        readUuids(tag.getTagList("ignored", Constants.NBT.TAG_COMPOUND), ignored);
        frozen = tag.getBoolean("frozen");
        frozenPos = tag.hasKey("frozen_pos", Constants.NBT.TAG_COMPOUND)
                ? TeleportPos.read(tag.getCompoundTag("frozen_pos"), uuid)
                : null;
        vanished = tag.getBoolean("vanished");
        commandSpy = tag.getBoolean("command_spy");
        clientTime = tag.hasKey("client_time", Constants.NBT.TAG_LONG) ? tag.getLong("client_time") : -1L;
        clientWeather = WeatherOverride.byName(tag.getString("client_weather"));
    }

    private static NBTTagList writeUuids(Set<UUID> uuids) {
        NBTTagList list = new NBTTagList();
        for (UUID id : uuids) {
            list.appendTag(NBTUtil.createUUIDTag(id));
        }
        return list;
    }

    private static void readUuids(NBTTagList list, Set<UUID> into) {
        into.clear();
        for (int i = 0; i < list.tagCount(); i++) {
            NBTBase element = list.get(i);
            if (element instanceof NBTTagCompound) {
                into.add(NBTUtil.getUUIDFromTag((NBTTagCompound) element));
            }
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

    public UpdateTabNameMessage tabNameMessage() {
        return new UpdateTabNameMessage(uuid, name, nick, recording, afk);
    }

    public void sendTabName(MinecraftServer server) {
        AMUNetwork.sendToAll(server, tabNameMessage());
    }

    public void sendTabName(EntityPlayerMP to) {
        AMUNetwork.sendToPlayer(to, tabNameMessage());
    }

    public enum RecordingStatus {
        NONE("none", null),
        RECORDING("recording", TextFormatting.RED),
        STREAMING("streaming", TextFormatting.LIGHT_PURPLE);

        private final String id;

        @Nullable
        private final TextFormatting color;

        RecordingStatus(String id, @Nullable TextFormatting color) {
            this.id = id;
            this.color = color;
        }

        public String id() {
            return id;
        }

        @Nullable
        public TextFormatting color() {
            return color;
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
