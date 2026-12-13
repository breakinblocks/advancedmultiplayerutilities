package com.breakinblocks.amu.forge.gametest;

import com.breakinblocks.amu.AMU;
import com.breakinblocks.amu.forge.platform.ItemTransferRegressionTests;
import com.breakinblocks.amu.gametest.AMUTests;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraftforge.event.RegisterGameTestsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = AMU.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class AMUForgeGameTests {
    public AMUForgeGameTests() {}

    @SubscribeEvent
    public static void register(RegisterGameTestsEvent event) {
        event.register(AMUForgeGameTests.class);
        AMU.LOGGER.info("Registered AMU game tests");
    }

    @GameTestGenerator
    public static Collection<TestFunction> generate() {
        List<TestFunction> tests = new ArrayList<>(AMUTests.generate());
        tests.add(new TestFunction(
                "amu.shared",
                "amu.regression_forge_handler_rollback",
                "amu:empty",
                200,
                0L,
                true,
                ItemTransferRegressionTests::run));
        return tests;
    }
}
