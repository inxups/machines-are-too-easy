package com.pixulse.machines;

import com.pixulse.machines.client.MATEModels;
import com.pixulse.machines.client.WelcomeNotice;
import com.pixulse.machines.event.MATEEvents;
import com.pixulse.machines.pipe.PipeNetworks;
import net.fabricmc.api.ModInitializer;
import net.xiaoyu233.fml.FishModLoader;
import net.xiaoyu233.fml.ModResourceManager;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class MachinesAreTooEasy implements ModInitializer {
    // Resource paths and persisted registry names keep their original namespace.
    public static final String NAMESPACE = "machines_are_too_easy";
    public static final String DISPLAY_NAME = "MachinesATE";
    public static final Logger LOGGER = LogManager.getLogger(DISPLAY_NAME);

    @Override
    public void onInitialize() {
        ModResourceManager.addResourcePackDomain(NAMESPACE);
        MATEEvents.register();
        PipeNetworks.register();
        com.pixulse.machines.machine.assembler.StockContainer.registerServer();
        if (!FishModLoader.isServer()) {
            MATEModels.register();
            WelcomeNotice.register();
        }
    }
}
