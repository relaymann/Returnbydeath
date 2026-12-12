package com.returnbydeath;

import com.returnbydeath.events.ReturnByDeathEvents;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;

@Mod(ReturnByDeath.MOD_ID)
public final class ReturnByDeath {
    public static final String MOD_ID = "returnbydeath";

    public ReturnByDeath() {
        NeoForge.EVENT_BUS.addListener(ReturnByDeathEvents::onPlayerLoggedIn);
        NeoForge.EVENT_BUS.addListener(ReturnByDeathEvents::onLivingDeath);
        NeoForge.EVENT_BUS.addListener(ReturnByDeathEvents::onPlayerRespawn);
    }
}
