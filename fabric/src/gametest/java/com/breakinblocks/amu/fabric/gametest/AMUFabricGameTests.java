package com.breakinblocks.amu.fabric.gametest;

import com.breakinblocks.amu.AMU;
import com.breakinblocks.amu.gametest.AMUTests;
import net.fabricmc.api.ModInitializer;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;

public final class AMUFabricGameTests implements ModInitializer {
    @Override
    public void onInitialize() {
        AMUTests.generate()
                .forEach(test -> Registry.register(BuiltInRegistries.TEST_FUNCTION, AMU.id(test.name()), test.body()));
    }
}
