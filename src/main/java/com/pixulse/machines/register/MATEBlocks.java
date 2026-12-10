package com.pixulse.machines.register;

import com.pixulse.machines.MachinesAreTooEasy;
import com.pixulse.machines.block.BasicAlloyFurnaceBlock;
import com.pixulse.machines.block.CableBlock;
import com.pixulse.machines.block.GeneratorControllerBlock;
import com.pixulse.machines.block.IndustrialLampBlock;
import com.pixulse.machines.block.ProcessingStationBlock;
import com.pixulse.machines.block.StructuralBlock;
import com.pixulse.machines.machine.BasicAlloyFurnaceTile;
import com.pixulse.machines.machine.SolidFuelGeneratorStructure;
import com.pixulse.machines.machine.SolidFuelGeneratorTile;
import com.pixulse.machines.machine.IndustrialLampTile;
import com.pixulse.machines.machine.ProcessingStationTile;
import huix.glacier.api.registry.MinecraftRegistry;
import moddedmite.rustedironcore.api.RicRegistry;
import moddedmite.rustedironcore.api.energy.RustedEnergy;
import net.minecraft.Block;
import net.minecraft.BlockOre;
import net.minecraft.CreativeTabs;
import net.minecraft.Item;
import net.minecraft.Material;
import net.minecraft.ResourceLocation;
import net.minecraft.StepSound;
import net.xiaoyu233.fml.reload.utils.IdUtil;

public final class MATEBlocks {
    public static Block copperWire;
    public static Block insulatedCopperCable;
    public static Block basicMachineStructure;
    public static Block refractoryBricks;
    public static Block generatorController;
    public static Block powerOutlet;
    public static Block industrialLamp;
    public static Block industrialLampLit;
    public static Block tinOre;
    public static Block basicAlloyFurnace;
    public static Block processingStation;
    public static Block advancedMachineFrame;

    static void register(MinecraftRegistry registry, CreativeTabs tab) {
        copperWire = registerBlock(registry, tab, "copper_wire", new CableBlock(IdUtil.getNextBlockID(), false));
        Item.getItem(copperWire).setCraftingDifficultyAsComponent(
                Item.ingotCopper.getCraftingDifficultyAsComponent(null) / 4.0F);
        insulatedCopperCable = registerBlock(registry, tab, "insulated_copper_cable",
                new CableBlock(IdUtil.getNextBlockID(), true));
        basicMachineStructure = new StructuralBlock(IdUtil.getNextBlockID(), MATEMaterials.STEEL,
                Block.soundMetalFootstep, true);
        basicMachineStructure.setCreativeTab(tab);
        // Keep the existing registration name for saved items and blocks.
        registry.registerBlock(basicMachineStructure, MachinesAreTooEasy.NAMESPACE + ":basic_machine_structure",
                "iron_frame");
        refractoryBricks = registerBlock(registry, tab, "refractory_bricks", new StructuralBlock(IdUtil.getNextBlockID(),
                Material.hardened_clay, Block.soundStoneFootstep, true));
        generatorController = registerBlock(registry, tab, "generator_controller",
                new GeneratorControllerBlock(IdUtil.getNextBlockID()));
        powerOutlet = registerBlock(registry, tab, "power_outlet", new StructuralBlock(IdUtil.getNextBlockID(),
                Material.iron, Block.soundMetalFootstep, false));
        industrialLamp = registerBlock(registry, tab, "industrial_lamp",
                new IndustrialLampBlock(IdUtil.getNextBlockID(), false));
        industrialLampLit = new IndustrialLampBlock(IdUtil.getNextBlockID(), true);
        registry.registerBlock(industrialLampLit, MachinesAreTooEasy.NAMESPACE + ":industrial_lamp_lit",
                "industrial_lamp_lit");
        tinOre = registerBlock(registry, tab, "tin_ore",
                new SimpleOreBlock(IdUtil.getNextBlockID(), MATEMaterials.TIN, 2, 2.5F, Block.soundStoneFootstep));
        basicAlloyFurnace = registerBlock(registry, tab, "basic_alloy_furnace",
                new BasicAlloyFurnaceBlock(IdUtil.getNextBlockID()));
        processingStation = registerBlock(registry, tab, "processing_station",
                new ProcessingStationBlock(IdUtil.getNextBlockID()));
        advancedMachineFrame = registerBlock(registry, tab, "advanced_machine_frame",
                new StructuralBlock(IdUtil.getNextBlockID(), MATEMaterials.KINETIC_MITHRIL,
                        Block.soundMetalFootstep, true));

        RicRegistry.getInstance().registerTileEntity(SolidFuelGeneratorTile.class, SolidFuelGeneratorStructure.ID);
        RicRegistry.getInstance().registerTileEntity(IndustrialLampTile.class,
                new ResourceLocation(MachinesAreTooEasy.NAMESPACE, "industrial_lamp"));
        RicRegistry.getInstance().registerTileEntity(BasicAlloyFurnaceTile.class,
                new ResourceLocation(MachinesAreTooEasy.NAMESPACE, "basic_alloy_furnace"));
        RicRegistry.getInstance().registerTileEntity(ProcessingStationTile.class,
                new ResourceLocation(MachinesAreTooEasy.NAMESPACE, "processing_station"));
        SolidFuelGeneratorStructure.register();
        RustedEnergy.SIDED.registerForBlocks(SolidFuelGeneratorTile::findOutletStorage, powerOutlet);
    }

    private static Block registerBlock(MinecraftRegistry registry, CreativeTabs tab, String name, Block block) {
        block.setCreativeTab(tab);
        registry.registerBlock(block, MachinesAreTooEasy.NAMESPACE + ":" + name, name);
        return block;
    }

    private static final class SimpleOreBlock extends BlockOre {
        private SimpleOreBlock(int id, Material veinMaterial, int minHarvestLevel, float hardness, StepSound stepSound) {
            super(id, veinMaterial, minHarvestLevel);
            setHardness(hardness);
            setStepSound(stepSound);
        }
    }
}
