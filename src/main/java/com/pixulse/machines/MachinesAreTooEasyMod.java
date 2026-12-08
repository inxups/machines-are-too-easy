package com.pixulse.machines;

import com.pixulse.machines.event.ModEvents;
import net.fabricmc.api.ModInitializer;
import net.xiaoyu233.fml.ModResourceManager;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class MachinesAreTooEasyMod implements ModInitializer {
    public static final String MOD_ID = "machines_are_too_easy";
    public static final Logger LOGGER = LogManager.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        LOGGER.info("Initializing Machines Are Too Easy");

        ModResourceManager.addResourcePackDomain(MOD_ID);
        ModEvents.register();
    }
}
