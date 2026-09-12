package com.breakinblocks.amu.fabric;

import com.breakinblocks.amu.client.TabNameHandler;
import com.breakinblocks.amu.net.UpdateTabNamePayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public final class AMUFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(UpdateTabNamePayload.ID, (client, handler, buf, sender) -> {
            UpdateTabNamePayload payload = UpdateTabNamePayload.read(buf);
            client.execute(() -> TabNameHandler.handle(payload));
        });
    }
}
