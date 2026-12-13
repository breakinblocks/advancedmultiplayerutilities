package com.breakinblocks.amu.social;

import com.breakinblocks.amu.data.PlayerData;
import com.breakinblocks.amu.data.PlayerDataStore;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.server.level.ServerPlayer;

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

    public static void sendPrivate(ServerPlayer sender, ServerPlayer receiver, String message) {
        sender.displayClientMessage(
                new TextComponent("[me -> ")
                        .append(receiver.getDisplayName())
                        .append("] " + message)
                        .withStyle(ChatFormatting.LIGHT_PURPLE),
                false);
        if (!isIgnoring(receiver.getUUID(), sender.getUUID())) {
            receiver.displayClientMessage(
                    new TextComponent("[")
                            .append(sender.getDisplayName())
                            .append(" -> me] " + message)
                            .withStyle(ChatFormatting.LIGHT_PURPLE),
                    false);
        }
        recordPartner(receiver.getUUID(), sender.getUUID());
    }

    public static boolean toggleIgnore(ServerPlayer player, UUID target) {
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
