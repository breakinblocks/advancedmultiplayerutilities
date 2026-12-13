package com.breakinblocks.amu.commands.cheat;

import com.breakinblocks.amu.AMU;
import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.util.Translations;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

public final class SpeedCommand implements AMUCommand {
    private static final Identifier SPEED_BOOST = AMU.id("speed_boost");

    public SpeedCommand() {}

    @Override
    public boolean enabled() {
        return AMUConfig.get().admin.speed.enabled;
    }

    @Override
    public List<LiteralArgumentBuilder<CommandSourceStack>> build() {
        return List.of(Commands.literal("speed")
                .executes(
                        context -> show(context.getSource(), context.getSource().getPlayerOrException()))
                .then(Commands.argument("boost_percent", IntegerArgumentType.integer(-100, 2000))
                        .requires(source -> source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
                        .executes(context -> set(
                                context.getSource(),
                                context.getSource().getPlayerOrException(),
                                IntegerArgumentType.getInteger(context, "boost_percent")))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(context -> set(
                                        context.getSource(),
                                        EntityArgument.getPlayer(context, "player"),
                                        IntegerArgumentType.getInteger(context, "boost_percent"))))));
    }

    private static int show(CommandSourceStack source, ServerPlayer target) {
        report(source, target, target.getAttribute(Attributes.MOVEMENT_SPEED));
        return 1;
    }

    private static int set(CommandSourceStack source, ServerPlayer target, int percent) {
        AttributeInstance instance = target.getAttribute(Attributes.MOVEMENT_SPEED);
        if (instance != null) {
            instance.removeModifier(SPEED_BOOST);
            double multiplier = percent / 100.0D;
            if (multiplier != 0.0D) {
                instance.addPermanentModifier(new AttributeModifier(
                        SPEED_BOOST, multiplier, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
            }
            report(source, target, instance);
        }
        return 1;
    }

    private static void report(CommandSourceStack source, ServerPlayer target, AttributeInstance instance) {
        AttributeModifier modifier = instance == null ? null : instance.getModifier(SPEED_BOOST);
        Component message;
        if (modifier != null) {
            int percent = (int) Math.round(modifier.amount() * 100.0D);
            message = Translations.translatable(
                    "amu.speed.boost",
                    target.getDisplayName(),
                    Translations.translatable(instance.getAttribute().value().getDescriptionId()),
                    percent);
        } else {
            message = Translations.translatable("amu.speed.none", target.getDisplayName());
        }
        source.sendSuccess(() -> message, false);
        if (!source.isPlayer() || source.getPlayer() != target) {
            target.sendSystemMessage(message, false);
        }
    }
}
