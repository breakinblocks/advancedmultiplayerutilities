package com.breakinblocks.amu.commands;

import com.breakinblocks.amu.commands.backup.InvBackupCommands;
import com.breakinblocks.amu.commands.chat.MuteCommands;
import com.breakinblocks.amu.commands.chat.NicknameCommands;
import com.breakinblocks.amu.commands.chat.RecordingCommands;
import com.breakinblocks.amu.commands.cheat.CheatCommands;
import com.breakinblocks.amu.commands.cheat.InventoryCommands;
import com.breakinblocks.amu.commands.cheat.SpeedCommand;
import com.breakinblocks.amu.commands.cheat.VirtualStationCommands;
import com.breakinblocks.amu.commands.kit.KitCommands;
import com.breakinblocks.amu.commands.misc.HatCommand;
import com.breakinblocks.amu.commands.misc.KickMeCommand;
import com.breakinblocks.amu.commands.misc.LeaderboardCommand;
import com.breakinblocks.amu.commands.misc.NearCommand;
import com.breakinblocks.amu.commands.misc.PlaytimeCommand;
import com.breakinblocks.amu.commands.misc.TrashCanCommand;
import com.breakinblocks.amu.commands.moderation.BroadcastCommands;
import com.breakinblocks.amu.commands.moderation.ClearCommands;
import com.breakinblocks.amu.commands.moderation.CommandSpyCommand;
import com.breakinblocks.amu.commands.moderation.FreezeCommands;
import com.breakinblocks.amu.commands.moderation.SeenCommand;
import com.breakinblocks.amu.commands.moderation.StaffChatCommands;
import com.breakinblocks.amu.commands.moderation.TempBanCommand;
import com.breakinblocks.amu.commands.moderation.VanishCommand;
import com.breakinblocks.amu.commands.moderation.WhoisCommand;
import com.breakinblocks.amu.commands.moderation.WipePlayerCommand;
import com.breakinblocks.amu.commands.social.AfkCommand;
import com.breakinblocks.amu.commands.social.ClientViewCommands;
import com.breakinblocks.amu.commands.social.MessagingCommands;
import com.breakinblocks.amu.commands.social.MotdCommand;
import com.breakinblocks.amu.commands.social.RulesCommand;
import com.breakinblocks.amu.commands.teleport.AdminTeleportCommands;
import com.breakinblocks.amu.commands.teleport.BackCommand;
import com.breakinblocks.amu.commands.teleport.DeathCommands;
import com.breakinblocks.amu.commands.teleport.HomeCommands;
import com.breakinblocks.amu.commands.teleport.OfflineTeleportCommand;
import com.breakinblocks.amu.commands.teleport.RtpCommand;
import com.breakinblocks.amu.commands.teleport.SpawnCommands;
import com.breakinblocks.amu.commands.teleport.TpaCommands;
import com.breakinblocks.amu.commands.teleport.WarpCommands;

import java.util.List;

public final class AMUCommands {
    private AMUCommands() {
    }

    public static List<AMUCommand> all() {
        return List.of(
                new KitCommands(),
                new CheatCommands(),
                new SpeedCommand(),
                new InventoryCommands(),
                new VirtualStationCommands(),
                new MuteCommands(),
                new NicknameCommands(),
                new RecordingCommands(),
                new BackCommand(),
                new SpawnCommands(),
                new RtpCommand(),
                new AdminTeleportCommands(),
                new DeathCommands(),
                new HomeCommands(),
                new WarpCommands(),
                new TpaCommands(),
                new OfflineTeleportCommand(),
                new TempBanCommand(),
                new FreezeCommands(),
                new VanishCommand(),
                new SeenCommand(),
                new WhoisCommand(),
                new BroadcastCommands(),
                new ClearCommands(),
                new WipePlayerCommand(),
                new CommandSpyCommand(),
                new StaffChatCommands(),
                new InvBackupCommands(),
                new KickMeCommand(),
                new HatCommand(),
                new TrashCanCommand(),
                new NearCommand(),
                new LeaderboardCommand(),
                new PlaytimeCommand(),
                new AfkCommand(),
                new MessagingCommands(),
                new ClientViewCommands(),
                new MotdCommand(),
                new RulesCommand()
        );
    }
}
