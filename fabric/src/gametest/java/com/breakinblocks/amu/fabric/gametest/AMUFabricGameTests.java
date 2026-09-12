package com.breakinblocks.amu.fabric.gametest;

import com.breakinblocks.amu.gametest.AMUTests;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.TestFunction;

import java.util.Collection;

public final class AMUFabricGameTests {
    public AMUFabricGameTests() {
    }

    @GameTestGenerator
    public Collection<TestFunction> generate() {
        return AMUTests.generate();
    }
}
