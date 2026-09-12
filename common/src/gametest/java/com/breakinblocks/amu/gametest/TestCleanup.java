package com.breakinblocks.amu.gametest;

import com.breakinblocks.amu.AMU;
import com.breakinblocks.amu.teleport.DimensionFilter;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestListener;
import net.minecraft.gametest.framework.GameTestRunner;

import java.util.ArrayList;
import java.util.List;

public final class TestCleanup implements GameTestListener {
    private final List<Runnable> actions = new ArrayList<>();
    private boolean done;

    private TestCleanup() {
    }

    public static TestCleanup attach(GameTestHelper helper) {
        TestCleanup cleanup = new TestCleanup();
        helper.testInfo.addListener(cleanup);
        return cleanup;
    }

    public void onFinish(Runnable action) {
        actions.add(action);
    }

    public void dimensionFilters() {
        DimensionFilter.clearCaches();
        actions.add(DimensionFilter::clearCaches);
    }

    private void restore() {
        if (done) {
            return;
        }
        done = true;
        for (int i = actions.size() - 1; i >= 0; i--) {
            try {
                actions.get(i).run();
            } catch (Exception e) {
                AMU.LOGGER.error("Game test cleanup action failed", e);
            }
        }
    }

    @Override
    public void testStructureLoaded(GameTestInfo testInfo) {
    }

    @Override
    public void testPassed(GameTestInfo testInfo, GameTestRunner runner) {
        restore();
    }

    @Override
    public void testFailed(GameTestInfo testInfo, GameTestRunner runner) {
        restore();
    }

    @Override
    public void testAddedForRerun(GameTestInfo original, GameTestInfo copy, GameTestRunner runner) {
    }
}
