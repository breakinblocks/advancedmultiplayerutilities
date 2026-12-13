package com.breakinblocks.amu.neoforge.gametest;

import com.breakinblocks.amu.AMU;
import com.breakinblocks.amu.gametest.AMUTests;
import java.util.Collection;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.TestFunction;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

@EventBusSubscriber(modid = AMU.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class AMUNeoForgeGameTests {
    public AMUNeoForgeGameTests() {}

    @SubscribeEvent
    public static void register(RegisterGameTestsEvent event) {
        event.register(AMUNeoForgeGameTests.class);
        AMU.LOGGER.info("Registered AMU game tests");
    }

    @GameTestGenerator
    public static Collection<TestFunction> generate() {
        var tests = new java.util.ArrayList<>(AMUTests.generate());
        tests.add(new TestFunction(
                "amu.shared",
                "amu.regression_neoforge_handler_rollback",
                "amu:empty",
                200,
                0L,
                true,
                com.breakinblocks.amu.neoforge.platform.ItemTransferRegressionTests::run));
        return tests;
    }
}
