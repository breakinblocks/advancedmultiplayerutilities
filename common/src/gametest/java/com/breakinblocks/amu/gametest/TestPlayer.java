package com.breakinblocks.amu.gametest;

import com.breakinblocks.amu.AMU;
import com.breakinblocks.amu.data.PlayerData;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.GameProfileRepository;
import io.netty.channel.Channel;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.AttributeKey;
import java.io.File;
import java.lang.reflect.Field;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestListener;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.GameProfileCache;
import net.minecraft.server.players.ServerOpListEntry;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

public final class TestPlayer implements GameTestListener {
    private static final AtomicInteger COUNTER = new AtomicInteger();

    private final MinecraftServer server;
    private final EmbeddedChannel channel;
    private ServerPlayer player;
    private boolean removed;

    private TestPlayer(MinecraftServer server, EmbeddedChannel channel, ServerPlayer player) {
        this.server = server;
        this.channel = channel;
        this.player = player;
    }

    public static TestPlayer join(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        ensureProfileCache(server);
        GameProfile profile = new GameProfile(UUID.randomUUID(), "amu_test_" + COUNTER.incrementAndGet());
        ServerPlayer player = new ServerPlayer(server, level, profile);
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        EmbeddedChannel channel = vanillaChannel(connection);
        server.getPlayerList().placeNewPlayer(connection, player);
        TestPlayer test = new TestPlayer(server, channel, player);
        TestInfoAccess.listen(helper, test);
        test.moveTo(helper, new BlockPos(0, 1, 0));
        player.setGameMode(GameType.SURVIVAL);
        player.setNoGravity(true);
        player.getInventory().clearContent();
        return test;
    }

    public static EmbeddedChannel vanillaChannel(Connection connection) {
        EmbeddedChannel channel = new EmbeddedChannel(new ChannelInitializer<Channel>() {
            @Override
            protected void initChannel(Channel ch) {
                ch.pipeline().addLast("packet_handler", connection);
            }
        });
        channel.attr(AttributeKey.<String>valueOf("fml:netversion")).set("NONE");
        return channel;
    }

    private static void ensureProfileCache(MinecraftServer server) {
        if (server.getProfileCache() != null) {
            return;
        }
        GameProfileRepository repository = (names, agent, callback) -> {};
        GameProfileCache cache =
                new GameProfileCache(repository, new File(server.getServerDirectory(), "usercache.json"));
        for (Field field : MinecraftServer.class.getDeclaredFields()) {
            if (field.getType() == GameProfileCache.class) {
                try {
                    field.setAccessible(true);
                    field.set(server, cache);
                    return;
                } catch (IllegalAccessException e) {
                    throw new IllegalStateException(e);
                }
            }
        }
        throw new IllegalStateException("MinecraftServer has no GameProfileCache field");
    }

    public void respawn() {
        player = server.getPlayerList().respawn(player, true);
        player.connection.player = player;
        player.setNoGravity(true);
    }

    public EmbeddedChannel channel() {
        return channel;
    }

    public ServerPlayer player() {
        return player;
    }

    public UUID id() {
        return player.getUUID();
    }

    public String name() {
        return player.getGameProfile().getName();
    }

    public GameProfile profile() {
        return player.getGameProfile();
    }

    public MinecraftServer server() {
        return server;
    }

    public PlayerData data() {
        return PlayerDataStore.getOrCreate(player).orElseThrow();
    }

    public void moveTo(GameTestHelper helper, BlockPos relative) {
        BlockPos target = helper.absolutePos(relative);
        player.teleportTo(target.getX() + 0.5D, target.getY(), target.getZ() + 0.5D);
    }

    public boolean isAt(BlockPos absolute) {
        return player.blockPosition().equals(absolute);
    }

    public void op() {
        server.getPlayerList().getOps().add(new ServerOpListEntry(player.getGameProfile(), 4, false));
    }

    public void run(String command) {
        server.getCommands().performCommand(player.createCommandSourceStack(), command);
    }

    public void give(int slot, ItemStack stack) {
        player.getInventory().setItem(slot, stack);
    }

    public void fillInventory(ItemStack filler) {
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
            inventory.setItem(slot, filler.copy());
        }
    }

    public int countOf(Item item) {
        Inventory inventory = player.getInventory();
        int count = 0;
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.is(item)) {
                count += stack.getCount();
            }
        }
        return count;
    }

    public void leave() {
        if (removed) {
            return;
        }
        removed = true;
        try {
            server.getPlayerList().remove(player);
        } catch (Exception e) {
            AMU.LOGGER.error(
                    "Failed to remove game test player {}",
                    player.getGameProfile().getName(),
                    e);
        }
        channel.outboundMessages().clear();
    }

    @Override
    public void testStructureLoaded(GameTestInfo testInfo) {}

    @Override
    public void testPassed(GameTestInfo testInfo) {
        leave();
    }

    @Override
    public void testFailed(GameTestInfo testInfo) {
        leave();
    }
}
