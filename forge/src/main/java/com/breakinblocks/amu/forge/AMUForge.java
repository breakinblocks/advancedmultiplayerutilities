package com.breakinblocks.amu.forge;

import com.breakinblocks.amu.AMU;
import com.breakinblocks.amu.forge.net.AMUForgeNetwork;
import net.minecraftforge.fml.common.Mod;

@Mod(AMU.MOD_ID)
public final class AMUForge {
    public AMUForge() {
        AMU.init();
        AMUForgeNetwork.register();
    }
}
