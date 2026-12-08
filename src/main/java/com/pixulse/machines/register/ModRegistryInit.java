package com.pixulse.machines.register;

import com.pixulse.machines.MachinesAreTooEasyMod;
import huix.glacier.api.entrypoint.IGameRegistry;
import huix.glacier.api.registry.MinecraftRegistry;

public class ModRegistryInit implements IGameRegistry {
    public static final MinecraftRegistry registry = new MinecraftRegistry(MachinesAreTooEasyMod.MOD_ID).initAutoItemRegister();

    @Override
    public void onGameRegistry() {
    }
}
