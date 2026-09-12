package com.breakinblocks.amu.neoforge.gametest;

import com.breakinblocks.amu.AMU;
import com.breakinblocks.amu.gametest.AMUTests;
import com.breakinblocks.amu.neoforge.platform.ItemTransferRegressionTests;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = AMU.MOD_ID)
public final class AMUNeoForgeGameTests {
    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, registry -> {
            AMUTests.generate().forEach(test -> registry.register(AMU.id(test.name()), test.body()));
            registry.register(AMU.id("regression_neoforge_handler_rollback"), ItemTransferRegressionTests::run);
        });
    }
}
