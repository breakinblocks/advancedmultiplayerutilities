package com.breakinblocks.amu.neoforge;

import com.breakinblocks.amu.AMU;
import com.breakinblocks.amu.neoforge.client.AMUNeoForgeClient;
import com.breakinblocks.amu.net.UpdateTabNamePayload;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

@Mod(AMU.MOD_ID)
public final class AMUNeoForge {
    public AMUNeoForge(IEventBus modBus, Dist dist) {
        AMU.init();
        modBus.addListener(this::registerPayloads);
        if (dist.isClient()) {
            AMUNeoForgeClient.init();
        }
    }

    private void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(AMU.MOD_ID).versioned("1").optional();
        registrar.playToClient(
                UpdateTabNamePayload.TYPE,
                UpdateTabNamePayload.STREAM_CODEC,
                (payload, context) -> AMUNeoForgeClient.handleTabName(payload, context));
    }
}
