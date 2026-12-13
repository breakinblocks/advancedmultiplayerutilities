package com.breakinblocks.amu;

import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.events.ServerEvents;
import com.breakinblocks.amu.net.AMUNetwork;
import com.breakinblocks.amu.util.Leaderboard;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartedEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import net.minecraftforge.fml.common.event.FMLServerStoppedEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod(
        modid = AMU.MOD_ID,
        name = AMU.MOD_NAME,
        version = AMU.VERSION,
        acceptableRemoteVersions = "*",
        acceptedMinecraftVersions = "[1.12.2]")
public final class AMU {
    public static final String MOD_ID = "amu";
    public static final String MOD_NAME = "Advanced Multiplayer Utilities";
    public static final String VERSION = "1.0.0";
    public static final Logger LOGGER = LogManager.getLogger(MOD_ID);

    public static ResourceLocation id(String path) {
        return new ResourceLocation(MOD_ID, path);
    }

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        LOGGER.info("Advanced Multiplayer Utilities initialising on Forge");
        AMUConfig.load();
        AMUNetwork.register();
        LOGGER.debug("{} leaderboards registered", Leaderboard.all().size());
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        ServerEvents.onServerStarting(event.getServer());
        ServerEvents.registerCommands(event);
    }

    @Mod.EventHandler
    public void serverStarted(FMLServerStartedEvent event) {
        if (Boolean.getBoolean("amu.selftest")) {
            try {
                Class.forName("com.breakinblocks.amu.selftest.SelfTest")
                        .getMethod("start")
                        .invoke(null);
            } catch (ReflectiveOperationException e) {
                LOGGER.error("Self test harness requested but not available", e);
            }
        }
    }

    @Mod.EventHandler
    public void serverStopped(FMLServerStoppedEvent event) {
        ServerEvents.onServerStopped(null);
    }
}
