package com.breakinblocks.amu.gametest;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestListener;

import java.lang.reflect.Field;

final class TestInfoAccess {
    private static final Field TEST_INFO = locate();

    private TestInfoAccess() {
    }

    private static Field locate() {
        for (Field field : GameTestHelper.class.getDeclaredFields()) {
            if (field.getType() == GameTestInfo.class) {
                field.setAccessible(true);
                return field;
            }
        }
        throw new IllegalStateException("GameTestHelper has no GameTestInfo field");
    }

    static GameTestInfo of(GameTestHelper helper) {
        try {
            return (GameTestInfo) TEST_INFO.get(helper);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    static void listen(GameTestHelper helper, GameTestListener listener) {
        of(helper).addListener(listener);
    }
}
