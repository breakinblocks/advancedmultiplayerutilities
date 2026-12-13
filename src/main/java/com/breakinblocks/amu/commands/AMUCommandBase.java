package com.breakinblocks.amu.commands;

import com.breakinblocks.amu.util.Players;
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
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;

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
    public String getCommandName() {
        return name;
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return getUsage(sender);
    }

    public String getUsage(ICommandSender sender) {
        return "/" + name;
    }

    @Override
    public int getRequiredPermissionLevel() {
        return level;
    }

    @Override
    public List<String> getCommandAliases() {
        return aliases;
    }

    @Override
    public boolean canCommandSenderUseCommand(ICommandSender sender) {
        return checkPermission(MinecraftServer.getServer(), sender);
    }

    public boolean checkPermission(MinecraftServer server, ICommandSender sender) {
        return level <= 0 || sender.canCommandSenderUseCommand(level, name);
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        run(MinecraftServer.getServer(), sender, args);
    }

    protected abstract void run(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException;

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] args) {
        return complete(MinecraftServer.getServer(), sender, args);
    }

    protected List<String> complete(MinecraftServer server, ICommandSender sender, String[] args) {
        return Collections.emptyList();
    }

    @Override
    public boolean isUsernameIndex(String[] args, int index) {
        return false;
    }

    @SuppressWarnings("unchecked")
    protected static List<String> matching(String[] args, Collection<String> options) {
        return getListOfStringsFromIterableMatchingLastWord(args, options);
    }

    @SuppressWarnings("unchecked")
    protected static List<String> matching(String[] args, String... options) {
        return getListOfStringsMatchingLastWord(args, options);
    }

    @SuppressWarnings("unchecked")
    protected static List<String> players(MinecraftServer server, String[] args) {
        return getListOfStringsMatchingLastWord(
                args, server.getConfigurationManager().getAllUsernames());
    }

    protected static EntityPlayerMP getPlayer(MinecraftServer server, ICommandSender sender, String name)
            throws CommandException {
        return getPlayer(sender, name);
    }

    protected static int parseInt(String value, int min, int max) throws CommandException {
        return parseIntBounded(null, value, min, max);
    }

    protected static int parseInt(String value, int min) throws CommandException {
        return parseIntWithMin(null, value, min);
    }

    protected static boolean parseBoolean(String value) throws CommandException {
        return parseBoolean(null, value);
    }

    protected static double coordinate(ICommandSender sender, double base, String value) throws CommandException {
        return func_110666_a(sender, base, value);
    }

    @Nullable
    public static EntityPlayerMP player(ICommandSender sender) {
        return sender instanceof EntityPlayerMP ? (EntityPlayerMP) sender : null;
    }

    public static EntityPlayerMP requirePlayer(ICommandSender sender) throws CommandException {
        return getCommandSenderAsPlayer(sender);
    }

    public static boolean isAdmin(ICommandSender sender) {
        return sender.canCommandSenderUseCommand(2, "");
    }

    public static void reply(ICommandSender sender, IChatComponent component) {
        sender.addChatMessage(component);
    }

    public static void reply(ICommandSender sender, IChatComponent component, EnumChatFormatting color) {
        sender.addChatMessage(Text.color(component, color));
    }

    public static void fail(ICommandSender sender, IChatComponent component) {
        sender.addChatMessage(Text.color(component, EnumChatFormatting.RED));
    }

    public static void announce(MinecraftServer server, ICommandSender sender, IChatComponent component) {
        sender.addChatMessage(component);
        if (!(sender instanceof EntityPlayerMP)) {
            return;
        }
        IChatComponent notice = Text.join(Text.literal("["), sender.func_145748_c_(), ": ", component, "]");
        notice.getChatStyle().setColor(EnumChatFormatting.GRAY).setItalic(true);
        for (EntityPlayerMP player : Players.all(server)) {
            if (player != sender && player.canCommandSenderUseCommand(2, "")) {
                player.addChatMessage(notice.createCopy());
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
        return parseIntBounded(null, value, min, max);
    }

    public static GameProfile profile(MinecraftServer server, String name) throws CommandException {
        EntityPlayerMP online = Players.byName(server, name);
        if (online != null) {
            return online.getGameProfile();
        }
        GameProfile profile = Players.cachedProfile(server, name);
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

    public static IChatComponent literal(String text) {
        return new ChatComponentText(text);
    }
}
