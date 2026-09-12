package com.breakinblocks.amu.neoforge.client;

import com.breakinblocks.amu.client.TabNameHandler;
import com.breakinblocks.amu.net.UpdateTabNamePayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public final class AMUNeoForgeClient {
    private AMUNeoForgeClient() {
    }

    public static void init() {
    }

    public static void handleTabName(UpdateTabNamePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> TabNameHandler.handle(payload));
    }
}
