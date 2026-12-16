package com.pixulse.machines.register;

import com.pixulse.machines.machine.refinedoilgenerator.RefinedOilGeneratorTile;
import com.pixulse.machines.MachinesAreTooEasy;
import com.pixulse.machines.machine.gravitic.collapser.GraviticCollapserControllerBlock;
import com.pixulse.machines.machine.gravitic.collapser.GraviticCollapserStructure;
import com.pixulse.machines.machine.gravitic.collapser.GraviticCollapserTile;
import com.pixulse.machines.machine.gravitic.hatch.GraviticEnergyHatchBlock;
import com.pixulse.machines.machine.gravitic.hatch.GraviticEnergyHatchTile;
import com.pixulse.machines.machine.gravitic.hatch.GraviticFluidHatchBlock;
import com.pixulse.machines.machine.gravitic.hatch.GraviticFluidHatchTile;
import com.pixulse.machines.machine.gravitic.hatch.GraviticItemHatchBlock;
import com.pixulse.machines.machine.gravitic.hatch.GraviticItemHatchTile;
import com.pixulse.machines.machine.gravitic.pylon.GraviticPylonControllerBlock;
import com.pixulse.machines.machine.gravitic.pylon.GraviticPylonStructure;
import com.pixulse.machines.machine.gravitic.pylon.GraviticPylonTile;
import com.pixulse.machines.machine.gravitic.transmitter.GraviticTransmitterBlock;
import com.pixulse.machines.machine.gravitic.transmitter.GraviticTransmitterStructure;
import com.pixulse.machines.machine.gravitic.transmitter.GraviticTransmitterTile;
import com.pixulse.machines.block.AssemblerControllerBlock;
import com.pixulse.machines.block.BasicAlloyFurnaceBlock;
import com.pixulse.machines.block.CrusherBlock;
import com.pixulse.machines.block.ExtractorControllerBlock;
import com.pixulse.machines.block.FluidTankBlock;
import com.pixulse.machines.block.GeneratorControllerBlock;
import com.pixulse.machines.block.IndustrialLampBlock;
import com.pixulse.machines.block.PipeBlock;
import com.pixulse.machines.block.ProcessingStationBlock;
import com.pixulse.machines.block.RefineryControllerBlock;
import com.pixulse.machines.block.StructuralBlock;
import com.pixulse.machines.block.WindmillRotorBlock;
import com.pixulse.machines.block.WaterWheelBlock;
import com.pixulse.machines.block.KineticFlywheelBlock;
import com.pixulse.machines.machine.assembler.AssemblerStructure;
import com.pixulse.machines.machine.assembler.AssemblerTile;
import com.pixulse.machines.machine.basicalloyfurnace.BasicAlloyFurnaceTile;
import com.pixulse.machines.machine.crusher.CrusherStructure;
import com.pixulse.machines.machine.crusher.CrusherTile;
import com.pixulse.machines.machine.extractor.ExtractorStructure;
import com.pixulse.machines.machine.extractor.ExtractorTile;
import com.pixulse.machines.machine.fluidtank.FluidTankTile;
import com.pixulse.machines.machine.foundry.FoundryStructure;
import com.pixulse.machines.machine.foundry.FoundryTile;
import com.pixulse.machines.machine.refinery.RefineryStructure;
import com.pixulse.machines.machine.refinery.RefineryTile;
import com.pixulse.machines.machine.solidfuelgenerator.SolidFuelGeneratorStructure;
import com.pixulse.machines.machine.solidfuelgenerator.SolidFuelGeneratorTile;
import com.pixulse.machines.machine.industriallamp.IndustrialLampTile;
import com.pixulse.machines.machine.processingstation.ProcessingStationTile;
import com.pixulse.machines.machine.windmillrotor.WindmillRotorTile;
import com.pixulse.machines.machine.waterwheel.WaterWheelStructure;
import com.pixulse.machines.machine.waterwheel.WaterWheelTile;
import com.pixulse.machines.machine.kineticflywheel.KineticFlywheelStructure;
import com.pixulse.machines.machine.kineticflywheel.KineticFlywheelTile;
import huix.glacier.api.registry.MinecraftRegistry;
import moddedmite.rustedironcore.api.RicRegistry;
import moddedmite.rustedironcore.api.energy.RustedEnergy;
import moddedmite.rustedironcore.api.fluid.Fluids;
import moddedmite.rustedironcore.api.fluid.RegisteredFluid;
import net.minecraft.Block;
import net.minecraft.BlockOre;
import net.minecraft.CreativeTabs;
import net.minecraft.Item;
import net.minecraft.Material;
import net.minecraft.ResourceLocation;
import net.minecraft.StepSound;
import net.xiaoyu233.fml.reload.utils.IdUtil;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class MATEBlocks {
    public static Block basicMachineStructure;
    public static Block refractoryBricks;
    public static Block generatorController;
    public static Block oilGeneratorController;
    public static Block powerOutlet;
    public static Block industrialLamp;
    public static Block industrialLampLit;
    public static Block tinOre;
    public static Block basicAlloyFurnace;
    public static Block processingStation;
    public static Block advancedMachineFrame;
    public static Block industrialTank;
    public static Block assemblerController;
    public static PipeBlock industrialBus, highVoltageBus, conveyor;

    static void registerConveyor(MinecraftRegistry registry, CreativeTabs tab) {
        conveyor = new PipeBlock(IdUtil.getNextBlockID(), PipeBlock.Medium.ITEM, PipeBlock.Core.CONVEYOR);
        registerBlock(registry, tab, conveyor.registryName(), conveyor);
        PIPES.add(conveyor);
    }

    static void registerHighVoltage(MinecraftRegistry registry, CreativeTabs tab) {
        highVoltageBus = new PipeBlock(IdUtil.getNextBlockID(), PipeBlock.Medium.ENERGY, PipeBlock.Core.HIGH);
        registerBlock(registry, tab, highVoltageBus.registryName(), highVoltageBus);
        PIPES.add(highVoltageBus);
    }
    public static PipeBlock brassEnergyPipe;
    public static PipeBlock brassFluidPipe;
    public static Block kineticMithrilFluidTank;
    public static Block workBlock;
    public static Block extractorController;
    public static Block crusher;
    public static Block refineryController;
    public static Block foundryController;
    public static Block windmillRotor;
    public static Block waterWheel;
    public static Block kineticFlywheel;
    public static Block steelFlyweight;
    public static Block flywheelShaft;
    public static Block heavyBearing;
    public static Block steelBeam;
    public static Block electromagneticCoil;
    public static Block powerInlet;
    public static Block wheelSpoke;
    public static Block wheelPaddle;
    public static RegisteredFluid oil;
    public static RegisteredFluid refinedOil;
    public static Block graviticCasing;
    public static Block graviticCoil;
    public static Block graviticFocalPole;
    public static Block graviticEnergyHatch;
    public static Block graviticItemHatch;
    public static Block graviticFluidHatch;
    public static Block graviticCollapserController;
    public static Block graviticPylonController;
    public static Block graviticTransmitter;

    static void register(MinecraftRegistry registry, CreativeTabs tab) {
        // Leave the two retired cable IDs unused so saved block and ItemBlock IDs stay stable.
        IdUtil.getNextBlockID();
        IdUtil.getNextBlockID();
        basicMachineStructure = new StructuralBlock(IdUtil.getNextBlockID(), MATEMaterials.STEEL,
                Block.soundMetalFootstep, true);
        basicMachineStructure.setCreativeTab(tab);
        // Keep the existing registration name for saved items and blocks.
        registry.registerBlock(basicMachineStructure, MachinesAreTooEasy.NAMESPACE + ":basic_machine_structure",
                "iron_frame");
        MATEAdvancements.index("iron_frame", Item.getItem(basicMachineStructure));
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
        assemblerController = registerBlock(registry, tab, "assembler_controller",
                new AssemblerControllerBlock(IdUtil.getNextBlockID()));

        for (boolean mithril : new boolean[]{false, true}) {
            for (PipeBlock.Medium medium : PipeBlock.Medium.values()) {
                PipeBlock pipe = new PipeBlock(IdUtil.getNextBlockID(), medium, mithril ? PipeBlock.Core.MITHRIL : PipeBlock.Core.BRASS);
                registerBlock(registry, tab, pipe.registryName(), pipe);
                PIPES.add(pipe);
                if (!mithril && medium == PipeBlock.Medium.ENERGY) {
                    brassEnergyPipe = pipe;
                } else if (!mithril && medium == PipeBlock.Medium.FLUID) {
                    brassFluidPipe = pipe;
                }
            }
        }

        kineticMithrilFluidTank = registerBlock(registry, tab, "kinetic_mithril_fluid_tank",
                new FluidTankBlock(IdUtil.getNextBlockID()));
        workBlock = registerBlock(registry, tab, "work_block",
                new StructuralBlock(IdUtil.getNextBlockID(), MATEMaterials.STEEL, Block.soundMetalFootstep, false));
        extractorController = registerBlock(registry, tab, "extractor_controller",
                new ExtractorControllerBlock(IdUtil.getNextBlockID()));

        oil = Fluids.register(new ResourceLocation(MachinesAreTooEasy.NAMESPACE, "oil"), MATEMaterials.OIL,
                new ResourceLocation(MachinesAreTooEasy.NAMESPACE, "fluids/oil"),
                new ResourceLocation(MachinesAreTooEasy.NAMESPACE, "fluids/oil_flow"), 20);

        RicRegistry.getInstance().registerTileEntity(SolidFuelGeneratorTile.class, SolidFuelGeneratorStructure.ID);
        RicRegistry.getInstance().registerTileEntity(IndustrialLampTile.class,
                new ResourceLocation(MachinesAreTooEasy.NAMESPACE, "industrial_lamp"));
        RicRegistry.getInstance().registerTileEntity(BasicAlloyFurnaceTile.class,
                new ResourceLocation(MachinesAreTooEasy.NAMESPACE, "basic_alloy_furnace"));
        RicRegistry.getInstance().registerTileEntity(ProcessingStationTile.class,
                new ResourceLocation(MachinesAreTooEasy.NAMESPACE, "processing_station"));
        RicRegistry.getInstance().registerTileEntity(AssemblerTile.class, AssemblerStructure.ID);
        RicRegistry.getInstance().registerTileEntity(ExtractorTile.class, ExtractorStructure.ID);
        RicRegistry.getInstance().registerTileEntity(FluidTankTile.class,
                new ResourceLocation(MachinesAreTooEasy.NAMESPACE, "kinetic_mithril_fluid_tank"));
        RicRegistry.getInstance().registerTileEntityData(FluidTankTile.class);
        RicRegistry.getInstance().registerTileEntityData(AssemblerTile.class);
        SolidFuelGeneratorStructure.register();
        AssemblerStructure.register();
        ExtractorStructure.register();
        RustedEnergy.SIDED.registerForBlocks((world, x, y, z, block, meta, tile, side) -> {
            var generator = SolidFuelGeneratorTile.findOutletStorage(world, x, y, z, block, meta, tile, side);
            return generator != null ? generator : KineticFlywheelTile.findPort(world, x, y, z, block, meta, tile, side);
        }, powerOutlet);
        RustedEnergy.SIDED.registerForBlocks(AssemblerTile::findFrameEnergyStorage,
                basicMachineStructure, advancedMachineFrame);
    }

    static void registerBus(MinecraftRegistry registry, CreativeTabs tab) {
        industrialBus = new PipeBlock(IdUtil.getNextBlockID(), PipeBlock.Medium.ENERGY, PipeBlock.Core.BUS);
        registerBlock(registry, tab, industrialBus.registryName(), industrialBus);
        PIPES.add(industrialBus);
    }

    static void registerIndustrialTank(MinecraftRegistry registry, CreativeTabs tab) {
        industrialTank = registerBlock(registry, tab, "industrial_tank",
                new FluidTankBlock(IdUtil.getNextBlockID(), MATEMaterials.STEEL));
    }

    static void registerCrusher(MinecraftRegistry registry, CreativeTabs tab) {
        crusher = registerBlock(registry, tab, "crusher", new CrusherBlock(IdUtil.getNextBlockID()));
        RicRegistry.getInstance().registerTileEntity(CrusherTile.class, CrusherStructure.ID);
        CrusherStructure.register();
    }

    static void registerRefinery(MinecraftRegistry registry, CreativeTabs tab) {
        refineryController = registerBlock(registry, tab, "refinery_controller",
                new RefineryControllerBlock(IdUtil.getNextBlockID()));
        RicRegistry.getInstance().registerTileEntity(RefineryTile.class, RefineryStructure.ID);
        RefineryStructure.register();
    }

    static void registerFoundry(MinecraftRegistry registry, CreativeTabs tab) {
        foundryController = registerBlock(registry, tab, "foundry_controller",
                new AssemblerControllerBlock(IdUtil.getNextBlockID(), FoundryTile::new));
        RicRegistry.getInstance().registerTileEntity(FoundryTile.class, FoundryStructure.ID);
        RicRegistry.getInstance().registerTileEntityData(FoundryTile.class);
        FoundryStructure.register();
    }

    static void registerWindmillRotor(MinecraftRegistry registry, CreativeTabs tab) {
        windmillRotor = registerBlock(registry, tab, "windmill_rotor", new WindmillRotorBlock(IdUtil.getNextBlockID()));
        RicRegistry.getInstance().registerTileEntity(WindmillRotorTile.class,
                new ResourceLocation(MachinesAreTooEasy.NAMESPACE, "windmill_rotor"));
        RicRegistry.getInstance().registerTileEntityData(WindmillRotorTile.class);
    }

    static void registerRefinedOil() {
        refinedOil = Fluids.register(new ResourceLocation(MachinesAreTooEasy.NAMESPACE, "refined_oil"),
                MATEMaterials.REFINED_OIL,
                new ResourceLocation(MachinesAreTooEasy.NAMESPACE, "fluids/refined_oil"),
                new ResourceLocation(MachinesAreTooEasy.NAMESPACE, "fluids/refined_oil_flow"), 20);
    }

    static void registerOilGenerator(MinecraftRegistry registry, CreativeTabs tab) {
        oilGeneratorController = registerBlock(registry, tab, "oil_generator_controller",
                new GeneratorControllerBlock(IdUtil.getNextBlockID(), true));
        RicRegistry.getInstance().registerTileEntity(RefinedOilGeneratorTile.class, SolidFuelGeneratorStructure.OIL_ID);
        SolidFuelGeneratorStructure.registerOil();
    }

    static void registerKineticFlywheel(MinecraftRegistry registry, CreativeTabs tab) {
        kineticFlywheel = registerBlock(registry, tab, "kinetic_flywheel",
                new KineticFlywheelBlock(IdUtil.getNextBlockID()));
        steelFlyweight = registerBlock(registry, tab, "steel_flyweight",
                new StructuralBlock(IdUtil.getNextBlockID(), MATEMaterials.STEEL, Block.soundMetalFootstep, true));
        // Preserve the IDs of shafts and later blocks in existing worlds.
        IdUtil.getNextBlockID();
        IdUtil.getNextBlockID();
        flywheelShaft = registerBlock(registry, tab, "flywheel_shaft",
                new StructuralBlock(IdUtil.getNextBlockID(), MATEMaterials.STEEL, Block.soundMetalFootstep, true));
        heavyBearing = registerBlock(registry, tab, "heavy_bearing",
                new StructuralBlock(IdUtil.getNextBlockID(), MATEMaterials.STEEL, Block.soundMetalFootstep, true));
        steelBeam = registerBlock(registry, tab, "steel_beam",
                new StructuralBlock(IdUtil.getNextBlockID(), MATEMaterials.STEEL, Block.soundMetalFootstep, true));
        electromagneticCoil = registerBlock(registry, tab, "electromagnetic_coil",
                new StructuralBlock(IdUtil.getNextBlockID(), MATEMaterials.STEEL, Block.soundMetalFootstep, true));
        powerInlet = registerBlock(registry, tab, "power_inlet",
                new StructuralBlock(IdUtil.getNextBlockID(), MATEMaterials.STEEL, Block.soundMetalFootstep, true));
        RustedEnergy.SIDED.registerForBlocks(KineticFlywheelTile::findPort, powerInlet);
        KineticFlywheelStructure.register();
        RicRegistry.getInstance().registerTileEntity(KineticFlywheelTile.class, KineticFlywheelStructure.ID);
        RicRegistry.getInstance().registerTileEntityData(KineticFlywheelTile.class);
    }

    static void registerWaterWheel(MinecraftRegistry registry, CreativeTabs tab) {
        wheelSpoke = registerBlock(registry, tab, "wheel_spoke",
                new StructuralBlock(IdUtil.getNextBlockID(), MATEMaterials.STEEL, Block.soundMetalFootstep, true));
        wheelPaddle = registerBlock(registry, tab, "wheel_paddle",
                new StructuralBlock(IdUtil.getNextBlockID(), Material.wood, Block.soundWoodFootstep, true));
        waterWheel = registerBlock(registry, tab, "water_wheel", new WaterWheelBlock(IdUtil.getNextBlockID()));
        WaterWheelStructure.register();
        RicRegistry.getInstance().registerTileEntity(WaterWheelTile.class,
                new ResourceLocation(MachinesAreTooEasy.NAMESPACE, "water_wheel"));
        RicRegistry.getInstance().registerTileEntityData(WaterWheelTile.class);
    }

    static void registerGraviticBlocks(MinecraftRegistry registry, CreativeTabs tab) {
        graviticCasing = registerBlock(registry, tab, "gravitic_casing",
                new StructuralBlock(IdUtil.getNextBlockID(), MATEMaterials.KINETIC_MITHRIL,
                        Block.soundMetalFootstep, true, 5.0F, 30.0F));
        graviticCoil = registerBlock(registry, tab, "gravitic_coil",
                new StructuralBlock(IdUtil.getNextBlockID(), MATEMaterials.KINETIC_MITHRIL,
                        Block.soundMetalFootstep, true, 5.0F, 30.0F));
        graviticFocalPole = registerBlock(registry, tab, "gravitic_focal_pole",
                new StructuralBlock(IdUtil.getNextBlockID(), MATEMaterials.KINETIC_MITHRIL,
                        Block.soundMetalFootstep, true, 5.0F, 30.0F));
        graviticEnergyHatch = registerBlock(registry, tab, "gravitic_energy_hatch",
                new GraviticEnergyHatchBlock(IdUtil.getNextBlockID()));
        graviticItemHatch = registerBlock(registry, tab, "gravitic_item_hatch",
                new GraviticItemHatchBlock(IdUtil.getNextBlockID()));
        graviticFluidHatch = registerBlock(registry, tab, "gravitic_fluid_hatch",
                new GraviticFluidHatchBlock(IdUtil.getNextBlockID()));
        graviticCollapserController = registerBlock(registry, tab, "gravitic_collapser_controller",
                new GraviticCollapserControllerBlock(IdUtil.getNextBlockID()));
        graviticPylonController = registerBlock(registry, tab, "gravitic_pylon_controller",
                new GraviticPylonControllerBlock(IdUtil.getNextBlockID()));
        graviticTransmitter = registerBlock(registry, tab, "gravitic_transmitter",
                new GraviticTransmitterBlock(IdUtil.getNextBlockID()));

        RicRegistry ric = RicRegistry.getInstance();
        ric.registerTileEntity(GraviticCollapserTile.class, GraviticCollapserStructure.ID);
        ric.registerTileEntity(GraviticPylonTile.class, GraviticPylonStructure.ID);
        ric.registerTileEntity(GraviticTransmitterTile.class, GraviticTransmitterStructure.ID);
        ric.registerTileEntity(GraviticEnergyHatchTile.class,
                new ResourceLocation(MachinesAreTooEasy.NAMESPACE, "gravitic_energy_hatch"));
        ric.registerTileEntity(GraviticItemHatchTile.class,
                new ResourceLocation(MachinesAreTooEasy.NAMESPACE, "gravitic_item_hatch"));
        ric.registerTileEntity(GraviticFluidHatchTile.class,
                new ResourceLocation(MachinesAreTooEasy.NAMESPACE, "gravitic_fluid_hatch"));

        ric.registerTileEntityData(GraviticCollapserTile.class);
        ric.registerTileEntityData(GraviticPylonTile.class);
        ric.registerTileEntityData(GraviticTransmitterTile.class);
        ric.registerTileEntityData(GraviticFluidHatchTile.class);

        GraviticCollapserStructure.register();
        GraviticPylonStructure.register();
        GraviticTransmitterStructure.register();
    }

    private static final List<PipeBlock> PIPES = new ArrayList<>(6);

    public static List<PipeBlock> pipes() {
        return Collections.unmodifiableList(PIPES);
    }

    static Block registerBlock(MinecraftRegistry registry, CreativeTabs tab, String name, Block block) {
        block.setCreativeTab(tab);
        String texture = switch (name) {
            case "oil_generator_controller" -> "generator_controller";
            case "water_wheel" -> "windmill_rotor";
            case "wheel_spoke" -> "iron_frame";
            case "wheel_paddle" -> "generator_casing";
            default -> name;
        };
        registry.registerBlock(block, MachinesAreTooEasy.NAMESPACE + ":" + texture, name);
        MATEAdvancements.index(name, Item.getItem(block));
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
