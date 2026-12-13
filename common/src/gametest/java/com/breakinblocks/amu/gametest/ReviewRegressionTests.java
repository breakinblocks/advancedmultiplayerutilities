package com.breakinblocks.amu.gametest;

import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.TeleportPos;
import com.breakinblocks.amu.platform.Services;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RespawnAnchorBlock;

public final class ReviewRegressionTests {
    private static io.netty.channel.embedded.EmbeddedChannel channel(TestPlayer player) {
        return player.channel();
    }

    static void register(TestRegistrar tests) {
        tests.add("personal_time_overrides_clock_packets", helper -> {
            var player = TestPlayer.join(helper);
            com.breakinblocks.amu.social.ClientView.setTime(player.player(), 6000L);
            player.player().connection.send(helper.getLevel().clockManager().createFullSyncPacket());
            var packets = channel(player).outboundMessages().stream()
                    .filter(packet -> packet instanceof net.minecraft.network.protocol.game.ClientboundSetTimePacket)
                    .toList();
            var latest = (net.minecraft.network.protocol.game.ClientboundSetTimePacket) packets.getLast();
            var clock = helper.getLevel().registryAccess().getOrThrow(net.minecraft.world.clock.WorldClocks.OVERWORLD);
            Check.equal(
                    helper,
                    6000L,
                    latest.clockUpdates().get(clock).totalTicks(),
                    "Vanilla clock sync preserves personal time");
            Check.isTrue(helper, latest.clockUpdates().get(clock).rate() == 0.0F, "Personal time stays fixed");
            com.breakinblocks.amu.social.ClientView.setTime(player.player(), -1L);
            var vanilla = helper.getLevel().clockManager().createFullSyncPacket();
            Check.isTrue(
                    helper,
                    com.breakinblocks.amu.social.ClientView.overridePacket(player.player(), vanilla) == vanilla,
                    "Reset restores server clock updates");
            helper.succeed();
        });
        tests.addIsolated("regression_vanished_join_broadcast", helper -> {
            var viewer = TestPlayer.join(helper);
            var profile = new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "regression_vanished");
            var cookie = net.minecraft.server.network.CommonListenerCookie.createInitial(profile, false);
            var joining = new net.minecraft.server.level.ServerPlayer(
                    viewer.server(), helper.getLevel(), profile, cookie.clientInformation());
            var connection =
                    new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
            var embedded = new io.netty.channel.embedded.EmbeddedChannel(connection);
            joining.connection = new net.minecraft.server.network.ServerGamePacketListenerImpl(
                    viewer.server(), connection, joining, cookie);
            var persisted = new com.breakinblocks.amu.data.PlayerData(profile.id(), profile.name());
            persisted.setVanished(true);
            persisted.saveIfChanged();
            channel(viewer).outboundMessages().clear();
            viewer.server().getPlayerList().placeNewPlayer(connection, joining, cookie);
            TestCleanup.attach(helper).onFinish(() -> {
                viewer.server().getPlayerList().remove(joining);
                embedded.outboundMessages().clear();
            });
            boolean leaked = channel(viewer).outboundMessages().stream()
                    .anyMatch(packet ->
                            packet instanceof net.minecraft.network.protocol.game.ClientboundSystemChatPacket p
                                    && p.content().getString().contains("regression_vanished")
                                    && p.content().getContents()
                                            instanceof net.minecraft.network.chat.contents.TranslatableContents t
                                    && t.getKey().equals("multiplayer.player.joined"));
            Check.isFalse(helper, leaked, "Vanished login is hidden from ordinary viewers");
            helper.succeed();
        });
        tests.addIsolated("regression_afk_cannot_toggle_off", helper -> {
            var player = TestPlayer.join(helper);
            player.run("afk");
            Check.isTrue(helper, player.data().isAfk(), "AFK enabled");
            player.run("afk");
            Check.isFalse(helper, player.data().isAfk(), "Second /afk clears AFK");
            helper.succeed();
        });
        tests.addIsolated("regression_muted_vanilla_message", helper -> {
            var sender = TestPlayer.join(helper);
            var receiver = TestPlayer.join(helper);
            sender.data().setMuted(true);
            channel(receiver).outboundMessages().clear();
            for (String alias : List.of("msg", "tell", "w")) {
                sender.run(alias + " " + receiver.name() + " regression_mute_bypass");
            }
            helper.runAfterDelay(5, () -> {
                boolean delivered = channel(receiver).outboundMessages().stream()
                        .anyMatch(packet ->
                                packet instanceof net.minecraft.network.protocol.game.ClientboundDisguisedChatPacket p
                                        && p.message().getString().contains("regression_mute_bypass"));
                Check.isFalse(helper, delivered, "Muted vanilla message must not be delivered");
                helper.succeed();
            });
        });
        tests.addIsolated("regression_weather_override_overwritten", helper -> {
            var player = TestPlayer.join(helper);
            var level = helper.getLevel();
            boolean rain = level.isRaining(), thunder = level.isThundering();
            float rainLevel = level.getRainLevel(1), thunderLevel = level.getThunderLevel(1);
            TestCleanup.attach(helper).onFinish(() -> {
                level.getServer().setWeatherParameters(6000, 6000, rain, thunder);
                level.setRainLevel(rainLevel);
                level.setThunderLevel(thunderLevel);
            });
            level.getServer().setWeatherParameters(0, 6000, true, false);
            level.setRainLevel(0.5F);
            com.breakinblocks.amu.social.ClientView.setWeather(
                    player.player(), com.breakinblocks.amu.data.PlayerData.WeatherOverride.CLEAR);
            helper.runAfterDelay(10, () -> {
                var packets = channel(player).outboundMessages().stream()
                        .filter(p -> p instanceof net.minecraft.network.protocol.game.ClientboundGameEventPacket e
                                && e.getEvent()
                                        == net.minecraft.network.protocol.game.ClientboundGameEventPacket
                                                .RAIN_LEVEL_CHANGE)
                        .toList();
                var last = (net.minecraft.network.protocol.game.ClientboundGameEventPacket) packets.getLast();
                Check.isTrue(helper, last.getParam() == 0, "Weather transition preserves CLEAR override");
                helper.succeed();
            });
        });
        tests.addIsolated("regression_weather_dimension_and_respawn", helper -> {
            var player = TestPlayer.join(helper);
            com.breakinblocks.amu.social.ClientView.setWeather(
                    player.player(), com.breakinblocks.amu.data.PlayerData.WeatherOverride.THUNDER);
            var nether = player.server().getLevel(Level.NETHER);
            player.player().teleportTo(nether, 0.5D, 100.0D, 0.5D, java.util.Set.of(), 0.0F, 0.0F, false);
            player.respawn();
            channel(player).outboundMessages().clear();
            helper.runAfterDelay(25, () -> {
                for (var type : List.of(
                        net.minecraft.network.protocol.game.ClientboundGameEventPacket.RAIN_LEVEL_CHANGE,
                        net.minecraft.network.protocol.game.ClientboundGameEventPacket.THUNDER_LEVEL_CHANGE)) {
                    var packets = channel(player).outboundMessages().stream()
                            .filter(packet -> packet
                                            instanceof
                                            net.minecraft.network.protocol.game.ClientboundGameEventPacket event
                                    && event.getEvent() == type)
                            .toList();
                    Check.isFalse(helper, packets.isEmpty(), "Personal weather resynchronizes after respawn");
                    var last = (net.minecraft.network.protocol.game.ClientboundGameEventPacket) packets.getLast();
                    Check.isTrue(
                            helper, last.getParam() == 1.0F, "Thunder override survives dimension change and respawn");
                }
                com.breakinblocks.amu.social.ClientView.setWeather(
                        player.player(), com.breakinblocks.amu.data.PlayerData.WeatherOverride.NONE);
                var vanilla = new net.minecraft.network.protocol.game.ClientboundGameEventPacket(
                        net.minecraft.network.protocol.game.ClientboundGameEventPacket.RAIN_LEVEL_CHANGE, 0.35F);
                Check.isTrue(
                        helper,
                        com.breakinblocks.amu.social.ClientView.overridePacket(player.player(), vanilla) == vanilla,
                        "Reset permits vanilla weather packets");
                helper.succeed();
            });
        });
        tests.addIsolated("regression_cost_can_be_evaded", helper -> {
            var cleanup = TestCleanup.attach(helper);
            var config = AMUConfig.get().teleportation.warp;
            int warmup = config.warmup, xp = config.costXpLevels;
            String item = config.costItem;
            config.warmup = 1;
            config.costXpLevels = 3;
            config.costItem = "minecraft:diamond";
            cleanup.onFinish(() -> {
                config.warmup = warmup;
                config.costXpLevels = xp;
                config.costItem = item;
            });
            var player = TestPlayer.join(helper);
            player.player().setExperienceLevels(3);
            player.give(0, new ItemStack(Items.DIAMOND));
            var target = new TeleportPos(helper.getLevel().dimension(), helper.absolutePos(new BlockPos(4, 1, 4)));
            Check.isTrue(
                    helper,
                    player.data()
                            .warpTeleporter
                            .teleport(player.player(), p -> Optional.of(target))
                            .isSuccess(),
                    "queued");
            player.player().getInventory().clearContent();
            player.player().setExperienceLevels(0);
            helper.runAfterDelay(45, () -> {
                Check.isFalse(
                        helper, player.isAt(target.pos()), "Teleport fails after required XP and item are removed");
                helper.succeed();
            });
        });
        tests.addIsolated("regression_anchor_charge_spent_on_cooldown", helper -> {
            var player = TestPlayer.join(helper);
            var nether = player.server().getLevel(Level.NETHER);
            var anchor = new BlockPos(0, 100, 0);
            var old = nether.getBlockState(anchor);
            var cleanup = TestCleanup.attach(helper);
            cleanup.onFinish(() -> nether.setBlock(anchor, old, 3));
            for (int x = -2; x <= 2; x++)
                for (int z = -2; z <= 2; z++) {
                    var floor = anchor.offset(x, -1, z);
                    var before = nether.getBlockState(floor);
                    cleanup.onFinish(() -> nether.setBlock(floor, before, 3));
                    nether.setBlock(floor, Blocks.STONE.defaultBlockState(), 3);
                    for (int y = 0; y <= 2; y++) {
                        var air = anchor.offset(x, y, z);
                        var prior = nether.getBlockState(air);
                        cleanup.onFinish(() -> nether.setBlock(air, prior, 3));
                        nether.setBlock(air, Blocks.AIR.defaultBlockState(), 3);
                    }
                }
            nether.setBlock(
                    anchor, Blocks.RESPAWN_ANCHOR.defaultBlockState().setValue(RespawnAnchorBlock.CHARGE, 4), 3);
            player.player()
                    .setRespawnPosition(
                            new net.minecraft.server.level.ServerPlayer.RespawnConfig(
                                    net.minecraft.world.level.storage.LevelData.RespawnData.of(
                                            Level.NETHER, anchor, 0.0F, 0.0F),
                                    false),
                            false);
            player.run("playerspawn");
            Check.equal(
                    helper,
                    4,
                    nether.getBlockState(anchor)
                            .getValue(RespawnAnchorBlock.CHARGE)
                            .intValue(),
                    "Living teleport preserves anchor charges");
            player.run("playerspawn");
            Check.equal(
                    helper,
                    4,
                    nether.getBlockState(anchor)
                            .getValue(RespawnAnchorBlock.CHARGE)
                            .intValue(),
                    "Rejected teleport preserves anchor charges");
            helper.succeed();
        });
        tests.addIsolated("regression_kit_insertion_capacity", helper -> {
            var pos = helper.absolutePos(new BlockPos(2, 1, 2));
            helper.getLevel().setBlock(pos, Blocks.CHEST.defaultBlockState(), 3);
            var chest = (Container) helper.getLevel().getBlockEntity(pos);
            for (int i = 0; i < chest.getContainerSize() - 1; i++) chest.setItem(i, new ItemStack(Items.STONE, 64));
            var kit = List.of(new ItemStack(Items.DIAMOND, 64), new ItemStack(Items.GOLD_INGOT, 64));
            boolean fits = Services.ITEMS.canInsertAll(kit, helper.getLevel(), pos, Direction.UP);
            Check.isFalse(helper, fits, "Two stacks cannot fit into one free slot");
            Check.isFalse(
                    helper,
                    Services.ITEMS.insertAll(kit, helper.getLevel(), pos, Direction.UP),
                    "Insertion rejects insufficient space");
            Check.isTrue(
                    helper,
                    chest.getItem(chest.getContainerSize() - 1).isEmpty(),
                    "Failed insertion leaves inventory unchanged");
            helper.succeed();
        });
    }
}
