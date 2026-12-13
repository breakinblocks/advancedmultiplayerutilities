package com.breakinblocks.amu.commands.cheat;

import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.platform.Services;
import com.breakinblocks.amu.util.Translations;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.function.ToIntFunction;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.entity.player.Abilities;

public final class CheatCommands implements AMUCommand {
    public CheatCommands() {}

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
    public List<LiteralArgumentBuilder<CommandSourceStack>> build() {
        AMUConfig.Admin admin = AMUConfig.get().admin;
        List<LiteralArgumentBuilder<CommandSourceStack>> builders = new ArrayList<>();
        if (admin.heal.enabled) {
            builders.add(simple("heal", CheatCommands::heal));
        }
        if (admin.feed.enabled) {
            builders.add(simple("feed", CheatCommands::feed));
        }
        if (admin.extinguish.enabled) {
            builders.add(simple("extinguish", CheatCommands::extinguish));
        }
        if (admin.fly.enabled) {
            builders.add(simple("fly", CheatCommands::fly));
        }
        if (admin.god.enabled) {
            builders.add(simple("god", CheatCommands::god));
        }
        return builders;
    }

    private static LiteralArgumentBuilder<CommandSourceStack> simple(String name, ToIntFunction<ServerPlayer> action) {
        return Commands.literal(name)
                .requires(source -> source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
                .executes(context -> action.applyAsInt(context.getSource().getPlayerOrException()))
                .then(Commands.argument("target", EntityArgument.player())
                        .executes(context -> action.applyAsInt(EntityArgument.getPlayer(context, "target"))));
    }

    private static int heal(ServerPlayer player) {
        player.setHealth(player.getMaxHealth());
        player.getFoodData().eat(40, 40.0F);
        player.clearFire();
        Services.PLATFORM.curePotionEffects(player);
        return 1;
    }

    private static int feed(ServerPlayer player) {
        player.getFoodData().eat(40, 40.0F);
        return 1;
    }

    private static int extinguish(ServerPlayer player) {
        player.clearFire();
        return 1;
    }

    private static int fly(ServerPlayer player) {
        return PlayerDataStore.getOrCreate(player)
                .map(data -> {
                    Abilities abilities = player.getAbilities();
                    if (data.canFly()) {
                        data.setCanFly(false);
                        if (player.gameMode.isSurvival()) {
                            abilities.mayfly = false;
                            abilities.flying = false;
                        }
                        player.sendSystemMessage(Translations.translatable("amu.flight.disabled"), true);
                    } else {
                        data.setCanFly(true);
                        abilities.mayfly = true;
                        player.sendSystemMessage(Translations.translatable("amu.flight.enabled"), true);
                    }
                    player.onUpdateAbilities();
                    return 1;
                })
                .orElse(0);
    }

    private static int god(ServerPlayer player) {
        return PlayerDataStore.getOrCreate(player)
                .map(data -> {
                    Abilities abilities = player.getAbilities();
                    if (data.isGod()) {
                        data.setGod(false);
                        abilities.invulnerable = false;
                        player.sendSystemMessage(Translations.translatable("amu.god.disabled"), true);
                    } else {
                        data.setGod(true);
                        abilities.invulnerable = true;
                        player.sendSystemMessage(Translations.translatable("amu.god.enabled"), true);
                    }
                    player.onUpdateAbilities();
                    return 1;
                })
                .orElse(0);
    }
}
