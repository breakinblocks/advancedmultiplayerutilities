package com.breakinblocks.amu.gametest;

import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;

import java.util.Objects;

public final class Check {
    private Check() {
    }

    public static void isTrue(GameTestHelper helper, boolean condition, String message) {
        if (!condition) {
            helper.fail(message);
        }
    }

    public static void isFalse(GameTestHelper helper, boolean condition, String message) {
        isTrue(helper, !condition, message);
    }

    public static void equal(GameTestHelper helper, int expected, int actual, String what) {
        if (expected != actual) {
            helper.fail(what + ": expected " + expected + " but was " + actual);
        }
    }

    public static void equal(GameTestHelper helper, long expected, long actual, String what) {
        if (expected != actual) {
            helper.fail(what + ": expected " + expected + " but was " + actual);
        }
    }

    public static void equal(GameTestHelper helper, Object expected, Object actual, String what) {
        if (!Objects.equals(expected, actual)) {
            helper.fail(what + ": expected " + expected + " but was " + actual);
        }
    }

    public static void assertTrue(GameTestHelper helper, boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    public static void assertFalse(GameTestHelper helper, boolean condition, String message) {
        assertTrue(helper, !condition, message);
    }

    public static void notNull(GameTestHelper helper, Object value, String what) {
        if (value == null) {
            helper.fail(what + " was null");
        }
    }
}
