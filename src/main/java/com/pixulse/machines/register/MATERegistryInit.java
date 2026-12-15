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
        MATEItems.registerRotor(REGISTRY, tab);
        MATEBlocks.registerWindmillRotor(REGISTRY, tab);
        MATEItems.registerWoolSail(REGISTRY, tab);
        MATEBlocks.registerWaterWheel(REGISTRY, tab);
        MATEBlocks.registerOilGenerator(REGISTRY, tab);
        MATEBlocks.registerRefinedOil();
        MATEItems.registerRefinedOilBuckets(tab);
        MATEItems.registerGraviticItems(REGISTRY, tab);
        MATEBlocks.registerGraviticBlocks(REGISTRY, tab);
        MATEBlocks.registerKineticFlywheel(REGISTRY, tab);
        MATEItems.registerAlloys(REGISTRY, tab);
        IndustrialPart.register(REGISTRY, tab, false);
        MATEBlocks.registerIndustrialTank(REGISTRY, tab);
        IndustrialMachine.register(REGISTRY, tab);
        MATEBlocks.registerConveyor(REGISTRY, tab);
        MATEOreGeneration.register(MATEBlocks.tinOre);
        OilDepositGenerator.register(MATEBlocks.oil.still());
        MATERecipes.register();
    }
}
