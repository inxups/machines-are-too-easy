package com.pixulse.machines.register;

import com.pixulse.machines.MachinesAreTooEasy;
import com.pixulse.machines.world.MATEOreGeneration;
import com.pixulse.machines.world.OilDepositGenerator;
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
        MATEItems.registerOilBuckets(tab);
        MATEItems.registerSteelDust(REGISTRY, tab);
        MATEBlocks.registerCrusher(REGISTRY, tab);
        MATEBlocks.registerRefinery(REGISTRY, tab);
        MATEBlocks.registerFoundry(REGISTRY, tab);
        MATEItems.registerOilResidue(REGISTRY, tab);
        MATEOreGeneration.register(MATEBlocks.tinOre);
        OilDepositGenerator.register(MATEBlocks.oil.still());
        MATERecipes.register();
    }
}
