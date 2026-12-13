package com.breakinblocks.amu;

import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.events.ForgeEvents;
import com.breakinblocks.amu.events.ServerEvents;
import com.breakinblocks.amu.util.Leaderboard;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStartedEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;
import cpw.mods.fml.common.event.FMLServerStoppedEvent;
import net.minecraftforge.common.MinecraftForge;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod(
        modid = AMU.MOD_ID,
        name = AMU.MOD_NAME,
        version = AMU.VERSION,
        acceptableRemoteVersions = "*",
        acceptedMinecraftVersions = "[1.7.10]")
public final class AMU {
    public static final String MOD_ID = "amu";
    public static final String MOD_NAME = "Advanced Multiplayer Utilities";
    public static final String VERSION = "1.0.0";
    public static final Logger LOGGER = LogManager.getLogger(MOD_ID);

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        LOGGER.info("Advanced Multiplayer Utilities initialising on Forge");
        AMUConfig.load();
        ForgeEvents listeners = new ForgeEvents();
        MinecraftForge.EVENT_BUS.register(listeners);
        FMLCommonHandler.instance().bus().register(listeners);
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
