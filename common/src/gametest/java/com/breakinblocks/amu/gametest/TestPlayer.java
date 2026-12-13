package com.breakinblocks.amu.gametest;

import com.breakinblocks.amu.AMU;
import com.breakinblocks.amu.data.PlayerData;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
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
        GameProfile profile = new GameProfile(UUID.randomUUID(), "amu_test_" + COUNTER.incrementAndGet());
        ServerPlayer player = new ServerPlayer(server, level, profile);
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        EmbeddedChannel channel = new EmbeddedChannel(connection);
        server.getPlayerList().placeNewPlayer(connection, player);
        TestPlayer test = new TestPlayer(server, channel, player);
        TestInfoAccess.listen(helper, test);
        test.moveTo(helper, new BlockPos(0, 1, 0));
        player.setGameMode(GameType.SURVIVAL);
        player.setNoGravity(true);
        player.getInventory().clearContent();
        return test;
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
        server.getCommands().performPrefixedCommand(player.createCommandSourceStack(), command);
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
