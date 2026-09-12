package com.breakinblocks.amu;

import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.platform.Services;
import com.breakinblocks.amu.util.Leaderboard;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;

public final class AMU {
    public static final String MOD_ID = "amu";
    public static final Logger LOGGER = LogUtils.getLogger();

    private AMU() {
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    public static void init() {
        LOGGER.info("All The Multiplayer Utilities initialising on {}", Services.PLATFORM.name());
        AMUConfig.load();
        LOGGER.debug("{} leaderboards registered", Leaderboard.all().size());
    }
}
