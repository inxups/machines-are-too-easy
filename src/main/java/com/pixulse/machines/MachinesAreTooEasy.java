package com.pixulse.machines;

import com.pixulse.machines.client.MATEModels;
import com.pixulse.machines.event.MATEEvents;
import net.fabricmc.api.ModInitializer;
import net.xiaoyu233.fml.FishModLoader;
import net.xiaoyu233.fml.ModResourceManager;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class MachinesAreTooEasy implements ModInitializer {
    public static final String MOD_ID = "machines_are_too_easy";
    public static final Logger LOGGER = LogManager.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        ModResourceManager.addResourcePackDomain(MOD_ID);
        MATEEvents.register();
        if (!FishModLoader.isServer()) {
            MATEModels.register();
        }
    }
}
