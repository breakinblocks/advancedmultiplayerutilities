package com.breakinblocks.amu.commands.cheat;

import com.breakinblocks.amu.commands.AMUCommand;
import com.breakinblocks.amu.commands.AMUCommandBase;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.util.Translations;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommand;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.IChatComponent;

public final class SpeedCommand implements AMUCommand {
    private static final UUID SPEED_BOOST = UUID.nameUUIDFromBytes("amu:speed_boost".getBytes(StandardCharsets.UTF_8));

    @Override
    public boolean enabled() {
        return AMUConfig.get().admin.speed.enabled;
    }

    @Override
    public List<ICommand> build() {
        return Collections.singletonList(new AMUCommandBase("speed", 0) {
            @Override
            public String getUsage(ICommandSender sender) {
                return "/speed [boost_percent] [player]";
            }

            @Override
            protected void run(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
                if (args.length == 0) {
                    show(sender, requirePlayer(sender));
                    return;
                }
                if (!isAdmin(sender)) {
                    throw new CommandException("commands.generic.permission");
                }
                int percent = parseInt(args[0], -100, 2000);
                EntityPlayerMP target = args.length > 1 ? getPlayer(server, sender, args[1]) : requirePlayer(sender);
                set(sender, target, percent);
            }

            @Override
            protected List<String> complete(MinecraftServer server, ICommandSender sender, String[] args) {
                return args.length == 2 ? players(server, args) : Collections.<String>emptyList();
            }
        });
    }

    private static void show(ICommandSender sender, EntityPlayerMP target) {
        report(sender, target, target.getEntityAttribute(SharedMonsterAttributes.movementSpeed));
    }

    private static void set(ICommandSender sender, EntityPlayerMP target, int percent) {
        IAttributeInstance instance = target.getEntityAttribute(SharedMonsterAttributes.movementSpeed);
        if (instance != null) {
            AttributeModifier existing = instance.getModifier(SPEED_BOOST);
            if (existing != null) {
                instance.removeModifier(existing);
            }
            double multiplier = percent / 100.0D;
            if (multiplier != 0.0D) {
                instance.applyModifier(new AttributeModifier(SPEED_BOOST, "AMU speed boost", multiplier, 1));
            }
            report(sender, target, instance);
        }
    }

    private static void report(ICommandSender sender, EntityPlayerMP target, IAttributeInstance instance) {
        AttributeModifier modifier = instance == null ? null : instance.getModifier(SPEED_BOOST);
        IChatComponent message;
        if (modifier != null) {
            int percent = (int) Math.round(modifier.getAmount() * 100.0D);
            message = Translations.translatable(
                    "amu.speed.boost",
                    target.func_145748_c_(),
                    new ChatComponentTranslation(
                            "attribute.name." + instance.getAttribute().getAttributeUnlocalizedName()),
                    percent);
        } else {
            message = Translations.translatable("amu.speed.none", target.func_145748_c_());
        }
        sender.addChatMessage(message);
        if (sender != target) {
            target.addChatMessage(message.createCopy());
        }
    }
}
