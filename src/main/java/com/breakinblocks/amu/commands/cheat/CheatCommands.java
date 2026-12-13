package com.breakinblocks.amu.commands.cheat;

import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.commands.AMUCommandBase;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.util.Translations;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommand;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.PlayerCapabilities;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.WorldSettings;

public final class CheatCommands implements AMUCommand {
    @Override
    public boolean enabled() {
        AMUConfig.Admin admin = AMUConfig.get().admin;
        return admin.heal.enabled
                || admin.feed.enabled
                || admin.extinguish.enabled
                || admin.fly.enabled
                || admin.god.enabled;
    }

    @Override
    public List<ICommand> build() {
        AMUConfig.Admin admin = AMUConfig.get().admin;
        List<ICommand> commands = new ArrayList<>();
        if (admin.heal.enabled) {
            commands.add(simple("heal", CheatCommands::heal));
        }
        if (admin.feed.enabled) {
            commands.add(simple("feed", CheatCommands::feed));
        }
        if (admin.extinguish.enabled) {
            commands.add(simple("extinguish", CheatCommands::extinguish));
        }
        if (admin.fly.enabled) {
            commands.add(simple("fly", CheatCommands::fly));
        }
        if (admin.god.enabled) {
            commands.add(simple("god", CheatCommands::god));
        }
        return commands;
    }

    private static ICommand simple(String name, Consumer<EntityPlayerMP> action) {
        return new AMUCommandBase(name, 2) {
            @Override
            protected void run(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
                action.accept(args.length == 0 ? requirePlayer(sender) : getPlayer(server, sender, args[0]));
            }

            @Override
            protected List<String> complete(MinecraftServer server, ICommandSender sender, String[] args) {
                return args.length == 1 ? players(server, args) : Collections.<String>emptyList();
            }
        };
    }

    private static void heal(EntityPlayerMP player) {
        player.setHealth(player.getMaxHealth());
        player.getFoodStats().addStats(40, 40.0F);
        player.extinguish();
        player.curePotionEffects(new ItemStack(Items.milk_bucket));
    }

    private static void feed(EntityPlayerMP player) {
        player.getFoodStats().addStats(40, 40.0F);
    }

    private static void extinguish(EntityPlayerMP player) {
        player.extinguish();
    }

    private static void fly(EntityPlayerMP player) {
        PlayerDataStore.getOrCreate(player).ifPresent(data -> {
            PlayerCapabilities abilities = player.capabilities;
            if (data.canFly()) {
                data.setCanFly(false);
                if (player.theItemInWorldManager.getGameType() == WorldSettings.GameType.SURVIVAL
                        || player.theItemInWorldManager.getGameType() == WorldSettings.GameType.ADVENTURE) {
                    abilities.allowFlying = false;
                    abilities.isFlying = false;
                }
                player.addChatMessage(Translations.translatable("amu.flight.disabled"));
            } else {
                data.setCanFly(true);
                abilities.allowFlying = true;
                player.addChatMessage(Translations.translatable("amu.flight.enabled"));
            }
            player.sendPlayerAbilities();
        });
    }

    private static void god(EntityPlayerMP player) {
        PlayerDataStore.getOrCreate(player).ifPresent(data -> {
            PlayerCapabilities abilities = player.capabilities;
            if (data.isGod()) {
                data.setGod(false);
                abilities.disableDamage = false;
                player.addChatMessage(Translations.translatable("amu.god.disabled"));
            } else {
                data.setGod(true);
                abilities.disableDamage = true;
                player.addChatMessage(Translations.translatable("amu.god.enabled"));
            }
            player.sendPlayerAbilities();
        });
    }
}
