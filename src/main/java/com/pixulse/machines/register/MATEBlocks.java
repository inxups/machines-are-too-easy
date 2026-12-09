package com.pixulse.machines.register;

import com.pixulse.machines.MachinesAreTooEasy;
import com.pixulse.machines.block.CableBlock;
import com.pixulse.machines.block.GeneratorControllerBlock;
import com.pixulse.machines.block.IndustrialLampBlock;
import com.pixulse.machines.block.StructuralBlock;
import com.pixulse.machines.machine.CoalGeneratorStructure;
import com.pixulse.machines.machine.CoalGeneratorTile;
import com.pixulse.machines.machine.IndustrialLampTile;
import huix.glacier.api.registry.MinecraftRegistry;
import moddedmite.rustedironcore.api.RicRegistry;
import moddedmite.rustedironcore.api.energy.RustedEnergy;
import net.minecraft.Block;
import net.minecraft.CreativeTabs;
import net.minecraft.Material;
import net.minecraft.ResourceLocation;
import net.xiaoyu233.fml.reload.utils.IdUtil;

public final class MATEBlocks {
    public static Block copperWire;
    public static Block insulatedCopperCable;
    public static Block ironFrame;
    public static Block refractoryBricks;
    public static Block generatorController;
    public static Block powerOutlet;
    public static Block industrialLamp;
    public static Block industrialLampLit;

    static void register(MinecraftRegistry registry, CreativeTabs tab) {
        copperWire = registerBlock(registry, tab, "copper_wire", new CableBlock(IdUtil.getNextBlockID(), false));
        insulatedCopperCable = registerBlock(registry, tab, "insulated_copper_cable",
                new CableBlock(IdUtil.getNextBlockID(), true));
        ironFrame = registerBlock(registry, tab, "iron_frame", new StructuralBlock(IdUtil.getNextBlockID(),
                Material.iron, Block.soundMetalFootstep, true));
        refractoryBricks = registerBlock(registry, tab, "refractory_bricks", new StructuralBlock(IdUtil.getNextBlockID(),
                Material.hardened_clay, Block.soundStoneFootstep, true));
        generatorController = registerBlock(registry, tab, "generator_controller",
                new GeneratorControllerBlock(IdUtil.getNextBlockID()));
        powerOutlet = registerBlock(registry, tab, "power_outlet", new StructuralBlock(IdUtil.getNextBlockID(),
                Material.iron, Block.soundMetalFootstep, true));
        industrialLamp = registerBlock(registry, tab, "industrial_lamp",
                new IndustrialLampBlock(IdUtil.getNextBlockID(), false));
        industrialLampLit = new IndustrialLampBlock(IdUtil.getNextBlockID(), true);
        registry.registerBlock(industrialLampLit, MachinesAreTooEasy.MOD_ID + ":industrial_lamp_lit",
                "industrial_lamp_lit");

        RicRegistry.getInstance().registerTileEntity(CoalGeneratorTile.class, CoalGeneratorStructure.ID);
        RicRegistry.getInstance().registerTileEntity(IndustrialLampTile.class,
                new ResourceLocation(MachinesAreTooEasy.MOD_ID, "industrial_lamp"));
        CoalGeneratorStructure.register();
        RustedEnergy.SIDED.registerForBlocks(CoalGeneratorTile::findOutletStorage, powerOutlet);
    }

    private static Block registerBlock(MinecraftRegistry registry, CreativeTabs tab, String name, Block block) {
        block.setCreativeTab(tab);
        registry.registerBlock(block, MachinesAreTooEasy.MOD_ID + ":" + name, name);
        return block;
    }
}
