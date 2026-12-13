package com.breakinblocks.amu.commands;

import com.breakinblocks.amu.util.Text;
import com.breakinblocks.amu.util.Translations;
import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.GameRules;

public abstract class AMUCommandBase extends CommandBase {
    private final String name;
    private final int level;
    private final List<String> aliases;

    protected AMUCommandBase(String name, int level, String... aliases) {
        this.name = name;
        this.level = level;
        this.aliases = Collections.unmodifiableList(Arrays.asList(aliases));
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public String getUsage(ICommandSender sender) {
        return "/" + name;
    }

    @Override
    public int getRequiredPermissionLevel() {
        return level;
    }

    @Override
    public List<String> getAliases() {
        return aliases;
    }

    @Override
    public boolean checkPermission(MinecraftServer server, ICommandSender sender) {
        return level <= 0 || sender.canUseCommand(level, name);
    }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
        run(server, sender, args);
    }

    protected abstract void run(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException;

    @Override
    public List<String> getTabCompletions(
            MinecraftServer server, ICommandSender sender, String[] args, @Nullable BlockPos targetPos) {
        return complete(server, sender, args);
    }

    protected List<String> complete(MinecraftServer server, ICommandSender sender, String[] args) {
        return Collections.emptyList();
    }

    @Override
    public boolean isUsernameIndex(String[] args, int index) {
        return false;
    }

    protected static List<String> matching(String[] args, Collection<String> options) {
        return getListOfStringsMatchingLastWord(args, options);
    }

    protected static List<String> matching(String[] args, String... options) {
        return getListOfStringsMatchingLastWord(args, options);
    }

    protected static List<String> players(MinecraftServer server, String[] args) {
        return getListOfStringsMatchingLastWord(args, server.getOnlinePlayerNames());
    }

    @Nullable
    public static EntityPlayerMP player(ICommandSender sender) {
        return sender instanceof EntityPlayerMP ? (EntityPlayerMP) sender : null;
    }

    public static EntityPlayerMP requirePlayer(ICommandSender sender) throws CommandException {
        return getCommandSenderAsPlayer(sender);
    }

    public static boolean isAdmin(ICommandSender sender) {
        return sender.canUseCommand(2, "");
    }

    public static void reply(ICommandSender sender, ITextComponent component) {
        sender.sendMessage(component);
    }

    public static void reply(ICommandSender sender, ITextComponent component, TextFormatting color) {
        sender.sendMessage(Text.color(component, color));
    }

    public static void fail(ICommandSender sender, ITextComponent component) {
        sender.sendMessage(Text.color(component, TextFormatting.RED));
    }

    public static void announce(MinecraftServer server, ICommandSender sender, ITextComponent component) {
        sender.sendMessage(component);
        GameRules rules = server.getWorld(0).getGameRules();
        if (!(sender instanceof EntityPlayerMP) || !rules.getBoolean("sendCommandFeedback")) {
            return;
        }
        ITextComponent notice = Text.join(Text.literal("["), sender.getDisplayName(), ": ", component, "]");
        notice.getStyle().setColor(TextFormatting.GRAY).setItalic(true);
        for (EntityPlayerMP player : server.getPlayerList().getPlayers()) {
            if (player != sender && player.canUseCommand(2, "")) {
                player.sendMessage(notice.createCopy());
            }
        }
    }

    public static String joinFrom(String[] args, int index) {
        if (index >= args.length) {
            return "";
        }
        return String.join(" ", Arrays.copyOfRange(args, index, args.length));
    }

    public static int parseIntArg(String value, int min, int max) throws CommandException {
        return parseInt(value, min, max);
    }

    public static GameProfile profile(MinecraftServer server, String name) throws CommandException {
        EntityPlayerMP online = server.getPlayerList().getPlayerByUsername(name);
        if (online != null) {
            return online.getGameProfile();
        }
        GameProfile profile = server.getPlayerProfileCache().getGameProfileForUsername(name);
        if (profile == null) {
            throw new CommandException(Translations.text("amu.player.unknown", name));
        }
        return profile;
    }

    public static UUID parseUuid(String text) throws CommandException {
        try {
            return UUID.fromString(text);
        } catch (IllegalArgumentException e) {
            throw new CommandException(Translations.text("amu.player.unknown_id", text));
        }
    }

    public static List<ICommandSender> senders(ICommandSender... senders) {
        return new ArrayList<>(Arrays.asList(senders));
    }

    public static ITextComponent literal(String text) {
        return new TextComponentString(text);
    }
}
