package com.breakinblocks.amu.gametest;

import com.breakinblocks.amu.backup.InventoryBackups;
import com.breakinblocks.amu.commands.CommandNames;
import com.breakinblocks.amu.commands.CommandRegistrar;
import com.breakinblocks.amu.commands.cheat.PlayerInventoryView;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.events.ServerEvents;
import com.breakinblocks.amu.moderation.FreezeManager;
import com.breakinblocks.amu.util.Translations;
import com.mojang.brigadier.CommandDispatcher;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class PolicyRegressionTests {
    static void register(TestRegistrar tests) {
        tests.addIsolated("regression_namespaced_links_and_policies", helper -> {
            String motd = helper.getLevel().getServer().getMotd();
            helper.getLevel().getServer().setMotd("AMU GameTest");
            var config = AMUConfig.get();
            boolean namespace = config.registerToNamespace;
            boolean aliases = config.registerAliasAsWellAsNamespace;
            var pages = config.misc.rules.pages;
            boolean rulesEnabled = config.misc.rules.enabled;
            config.misc.rules.enabled = true;
            config.registerToNamespace = true;
            config.registerAliasAsWellAsNamespace = false;
            config.misc.rules.pages = List.of(List.of("First"), List.of("Second"));
            TestCleanup.attach(helper).onFinish(() -> {
                config.registerToNamespace = namespace;
                config.registerAliasAsWellAsNamespace = aliases;
                config.misc.rules.pages = pages;
                config.misc.rules.enabled = rulesEnabled;
                helper.getLevel().getServer().setMotd(motd);
            });
            var player = TestPlayer.join(helper);
            var spy = TestPlayer.join(helper);
            spy.op();
            spy.data().setCommandSpy(true);
            spy.channel().outboundMessages().clear();
            FreezeManager.freeze(player.player());
            Check.isTrue(
                    helper,
                    ServerEvents.onCommand(player.player(), "/amu pm Bob private_marker"),
                    "Frozen player may use namespaced PM");
            Check.isTrue(
                    helper, ServerEvents.onCommand(player.player(), "amu r private_marker"), "Frozen player may reply");
            Check.isFalse(
                    helper, ServerEvents.onCommand(player.player(), "amu home"), "Frozen teleport remains denied");
            Check.isFalse(
                    helper,
                    spy.channel().outboundMessages().stream()
                            .anyMatch(packet -> packet instanceof ClientboundSystemChatPacket p
                                    && p.content().getString().contains("private_marker")),
                    "Command spy excludes namespaced private messages");
            FreezeManager.unfreeze(player.player());
            var dispatcher = new CommandDispatcher<CommandSourceStack>();
            CommandRegistrar.register(dispatcher);
            Check.isTrue(helper, dispatcher.getRoot().getChild("rules") == null, "Root aliases are disabled");
            try {
                player.channel().outboundMessages().clear();
                dispatcher.execute("amu rules", player.player().createCommandSourceStack());
                var link = player.channel().outboundMessages().stream()
                        .filter(packet -> packet instanceof ClientboundSystemChatPacket p
                                && p.content().getStyle().getClickEvent() != null)
                        .map(packet -> ((net.minecraft.network.chat.ClickEvent.RunCommand)
                                        ((ClientboundSystemChatPacket) packet)
                                                .content()
                                                .getStyle()
                                                .getClickEvent())
                                .command())
                        .findFirst()
                        .orElseThrow();
                Check.equal(helper, "/amu rules 2", link, "Pagination emits executable namespaced link");
                Check.equal(
                        helper,
                        1,
                        dispatcher.execute(link.substring(1), player.player().createCommandSourceStack()),
                        "Generated link executes");
                for (String command : List.of("tpaccept 1", "tpdeny 1", "kit show example", "invbackup view Bob 1")) {
                    Check.isTrue(
                            helper,
                            CommandNames.action(command).startsWith("/amu "),
                            "Action uses configured namespace");
                }
                helper.succeed();
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
        tests.add("regression_vanilla_translation_fallback", helper -> {
            Component component = Translations.translatable("amu.teleport.on_cooldown", Component.literal("5 seconds"));
            var contents = (TranslatableContents) component.getContents();
            Check.notNull(helper, contents.getFallback(), "Custom translation has wire fallback");
            Component vanilla = Component.translatableWithFallback(
                    "unavailable.client.key", contents.getFallback(), contents.getArgs());
            Check.isTrue(
                    helper,
                    vanilla.getString().contains("5 seconds"),
                    "Vanilla fallback interpolates component arguments");
            Check.isFalse(helper, vanilla.getString().contains("amu."), "Vanilla client receives readable text");
            helper.succeed();
        });
        tests.addIsolated("regression_manual_death_label", helper -> {
            var config = AMUConfig.get().admin.inventoryBackup;
            int oldDeaths = config.maxDeathsPerPlayer;
            config.maxDeathsPerPlayer = 1;
            var player = TestPlayer.join(helper);
            player.op();
            TestCleanup.attach(helper).onFinish(() -> {
                config.maxDeathsPerPlayer = oldDeaths;
                InventoryBackups.deleteAll(player.id());
            });
            player.give(0, new ItemStack(Items.DIAMOND, 3));
            var death = InventoryBackups.snapshot(player.player(), "death", "").orElseThrow();
            player.give(0, new ItemStack(Items.GOLD_INGOT, 9));
            var manual = InventoryBackups.snapshot(player.player(), "manual", "death-recovery")
                    .orElseThrow();
            Check.isFalse(helper, InventoryBackups.isDeathFile(manual), "Manual label is not a death reason");
            Check.isTrue(
                    helper,
                    InventoryBackups.list(player.id()).contains(death),
                    "Manual label cannot prune death snapshot");
            player.run("invbackup restoredeath @a[name=" + player.name() + "]");
            Check.equal(helper, 3, player.countOf(Items.DIAMOND), "Restoredeath selects actual death inventory");
            helper.succeed();
        });
        tests.add("regression_stale_inventory_view", helper -> {
            var target = TestPlayer.join(helper);
            var viewer = TestPlayer.join(helper);
            target.give(0, new ItemStack(Items.DIAMOND, 4));
            var view = new PlayerInventoryView(target.player());
            Check.isTrue(helper, view.stillValid(viewer.player()), "Connected target can be inspected");
            target.respawn();
            Check.isFalse(helper, view.stillValid(viewer.player()), "Replaced target invalidates original view");
            view = new PlayerInventoryView(target.player());
            target.player().setHealth(0);
            Check.isFalse(helper, view.stillValid(viewer.player()), "Dead target invalidates view");
            target.player().setHealth(20);
            target.leave();
            Check.isFalse(helper, view.stillValid(viewer.player()), "Disconnected target invalidates view");
            Check.isTrue(helper, view.removeItem(36, 4).isEmpty(), "Stale view cannot grant detached items");
            view.setItem(36, new ItemStack(Items.GOLD_INGOT));
            Check.equal(helper, 4, target.countOf(Items.DIAMOND), "Stale view cannot modify detached inventory");
            helper.succeed();
        });
    }
}
