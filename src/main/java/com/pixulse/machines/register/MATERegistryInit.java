package com.pixulse.machines.register;

import com.pixulse.machines.MachinesAreTooEasy;
import huix.glacier.api.entrypoint.IGameRegistry;
import huix.glacier.api.registry.MinecraftRegistry;
import net.minecraft.CreativeTabs;

public class MATERegistryInit implements IGameRegistry {
    private static final MinecraftRegistry REGISTRY =
            new MinecraftRegistry(MachinesAreTooEasy.NAMESPACE).initAutoItemRegister();

    @Override
    public void onGameRegistry() {
        CreativeTabs tab = MATECreativeTabs.TECHNOLOGY;
        MATEItems.register(REGISTRY, tab);
        MATEBlocks.register(REGISTRY, tab);
        MATERecipes.register();
    }
}
