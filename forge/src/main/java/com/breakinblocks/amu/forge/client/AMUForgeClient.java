package com.breakinblocks.amu.forge.client;

import com.breakinblocks.amu.client.TabNameHandler;
import com.breakinblocks.amu.net.UpdateTabNamePayload;

public final class AMUForgeClient {
    private AMUForgeClient() {
    }

    public static void handleTabName(UpdateTabNamePayload payload) {
        TabNameHandler.handle(payload);
    }
}
