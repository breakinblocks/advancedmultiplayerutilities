package com.breakinblocks.amu.gametest;

import java.util.Collection;
import net.minecraft.gametest.framework.TestFunction;

public final class AMUTests {
    private AMUTests() {}

    public static Collection<TestFunction> generate() {
        TestRegistrar tests = new TestRegistrar();
        TeleportTests.register(tests);
        HomeWarpTests.register(tests);
        TpaTests.register(tests);
        KitTests.register(tests);
        ModerationTests.register(tests);
        BackupTests.register(tests);
        SocialTests.register(tests);
        ReviewRegressionTests.register(tests);
        PersistenceRegressionTests.register(tests);
        PolicyRegressionTests.register(tests);
        com.breakinblocks.amu.integration.PermissionRegressionTests.register(tests);
        return tests.functions();
    }
}
