package com.breakinblocks.amu.social;

import com.breakinblocks.amu.data.PlayerData;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.util.Text;
import java.util.UUID;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.EnumChatFormatting;

public final class Messaging {
    private Messaging() {}

    public static boolean isIgnoring(UUID receiver, UUID sender) {
        return PlayerDataStore.get(receiver)
                .map(data -> data.ignored().contains(sender))
                .orElse(false);
    }

    public static void recordPartner(UUID receiver, UUID sender) {
        PlayerDataStore.get(receiver).ifPresent(data -> data.setLastMessagePartner(sender));
        PlayerDataStore.get(sender).ifPresent(data -> data.setLastMessagePartner(receiver));
    }

    public static void sendPrivate(EntityPlayerMP sender, EntityPlayerMP receiver, String message) {
        sender.addChatMessage(Text.color(
                Text.join(Text.literal("[me -> "), receiver.func_145748_c_(), "] " + message),
                EnumChatFormatting.LIGHT_PURPLE));
        if (!isIgnoring(receiver.getUniqueID(), sender.getUniqueID())) {
            receiver.addChatMessage(Text.color(
                    Text.join(Text.literal("["), sender.func_145748_c_(), " -> me] " + message),
                    EnumChatFormatting.LIGHT_PURPLE));
        }
        recordPartner(receiver.getUniqueID(), sender.getUniqueID());
    }

    public static boolean toggleIgnore(EntityPlayerMP player, UUID target) {
        PlayerData data = PlayerDataStore.getOrCreate(player).orElse(null);
        if (data == null) {
            return false;
        }
        boolean added;
        if (data.ignored().contains(target)) {
            data.ignored().remove(target);
            added = false;
        } else {
            data.ignored().add(target);
            added = true;
        }
        data.markDirty();
        return added;
    }
}
