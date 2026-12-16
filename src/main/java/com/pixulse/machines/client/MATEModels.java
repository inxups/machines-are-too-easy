package com.pixulse.machines.client;

import com.pixulse.machines.machine.refinedoilgenerator.RefinedOilGeneratorTile;

import com.google.common.eventbus.Subscribe;
import com.pixulse.machines.MachinesAreTooEasy;
import com.pixulse.machines.client.blueprint.MultiblockBlueprintManager;
import com.pixulse.machines.block.PipeBlock;
import com.pixulse.machines.client.gui.GraviticCollapserGui;
import com.pixulse.machines.client.gui.GraviticPylonGui;
import com.pixulse.machines.client.gui.GraviticTransmitterGui;
import com.pixulse.machines.machine.gravitic.collapser.GraviticCollapserStructure;
import com.pixulse.machines.machine.gravitic.collapser.GraviticCollapserTile;
import com.pixulse.machines.machine.gravitic.hatch.GraviticFluidHatchTile;
import com.pixulse.machines.machine.gravitic.pylon.GraviticPylonStructure;
import com.pixulse.machines.machine.gravitic.pylon.GraviticPylonTile;
import com.pixulse.machines.machine.gravitic.transmitter.GraviticTransmitterStructure;
import com.pixulse.machines.machine.gravitic.transmitter.GraviticTransmitterTile;
import com.pixulse.machines.block.WindmillRotorBlock;
import com.pixulse.machines.block.WaterWheelBlock;
import com.pixulse.machines.client.gui.AssemblerGui;
import com.pixulse.machines.client.gui.BasicAlloyFurnaceGui;
import com.pixulse.machines.client.gui.CrusherGui;
import com.pixulse.machines.client.gui.ExtractorGui;
import com.pixulse.machines.client.gui.RefineryGui;
import com.pixulse.machines.client.gui.ProcessingStationGui;
import com.pixulse.machines.client.gui.SolidFuelGeneratorGui;
import com.pixulse.machines.client.gui.WindmillRotorGui;
import com.pixulse.machines.client.gui.WaterWheelGui;
import com.pixulse.machines.client.gui.KineticFlywheelGui;
import com.pixulse.machines.machine.assembler.AssemblerStructure;
import com.pixulse.machines.machine.assembler.AssemblerTile;
import com.pixulse.machines.machine.basicalloyfurnace.BasicAlloyFurnaceTile;
import com.pixulse.machines.machine.crusher.CrusherStructure;
import com.pixulse.machines.machine.crusher.CrusherTile;
import com.pixulse.machines.machine.extractor.ExtractorStructure;
import com.pixulse.machines.machine.extractor.ExtractorTile;
import com.pixulse.machines.machine.foundry.FoundryStructure;
import com.pixulse.machines.machine.foundry.FoundryTile;
import com.pixulse.machines.machine.refinery.RefineryStructure;
import com.pixulse.machines.machine.refinery.RefineryTile;
import com.pixulse.machines.machine.fluidtank.FluidTankTile;
import com.pixulse.machines.machine.processingstation.ProcessingStationTile;
import com.pixulse.machines.machine.solidfuelgenerator.SolidFuelGeneratorStructure;
import com.pixulse.machines.machine.solidfuelgenerator.SolidFuelGeneratorTile;
import com.pixulse.machines.machine.windmillrotor.WindmillRotorTile;
import com.pixulse.machines.machine.waterwheel.WaterWheelTile;
import com.pixulse.machines.machine.kineticflywheel.KineticFlywheelStructure;
import com.pixulse.machines.machine.kineticflywheel.KineticFlywheelTile;
import com.pixulse.machines.network.MATENetwork;
import com.pixulse.machines.network.S2COpenMachineGui;
import com.pixulse.machines.register.MATEBlocks;
import com.pixulse.machines.register.IndustrialMachine;
import com.pixulse.machines.register.IndustrialPart;
import moddedmite.rustedironcore.api.event.Handlers;
import moddedmite.rustedironcore.api.event.listener.IJsonModelListener;
import moddedmite.rustedironcore.api.model.JsonModelRegistry;
import net.minecraft.Block;
import net.minecraft.EntityPlayer;
import net.minecraft.EnumFace;
import net.minecraft.Minecraft;
import net.xiaoyu233.fml.reload.event.MITEEvents;
import net.xiaoyu233.fml.reload.event.TileEntityRendererRegisterEvent;

import java.util.List;
import java.util.Locale;
import com.pixulse.machines.client.renderer.BasicAlloyFurnaceRenderer;
import com.pixulse.machines.client.renderer.FluidTankRenderer;
import com.pixulse.machines.client.renderer.GraviticCollapserRenderer;
import com.pixulse.machines.client.renderer.GraviticFluidHatchRenderer;
import com.pixulse.machines.client.renderer.GraviticPylonRenderer;
import com.pixulse.machines.client.renderer.GraviticTransmitterRenderer;
import com.pixulse.machines.client.renderer.KineticFlywheelRenderer;
import com.pixulse.machines.client.renderer.MachineItemRenderer;
import com.pixulse.machines.client.renderer.MultiblockMachineRenderer;
import com.pixulse.machines.client.renderer.ProcessingStationRenderer;
import com.pixulse.machines.client.renderer.WaterWheelRenderer;
import com.pixulse.machines.client.renderer.WindmillRotorRenderer;

public final class MATEModels implements IJsonModelListener {
    public static void register() {
        com.pixulse.machines.client.gui.ItemGuide.register();
        var models = new MATEModels();
        Handlers.JsonModel.register(models);
        MITEEvents.MITE_EVENT_BUS.register(models);
        MATENetwork.registerClient(MATEModels::openMachineGui);
        MultiblockBlueprintManager.register();
    }

    @Override
    public void onJsonModelRegister(JsonModelRegistry registry) {
        for (PipeBlock pipe : MATEBlocks.pipes()) {
            registerPipe(registry, pipe);
        }
        registerMachineStructure(registry);
        registerGeneratorModels(registry);
        registry.registerBlockState(MATEBlocks.windmillRotor, id("windmill_rotor"));
        registry.registerItemModel(MATEBlocks.windmillRotor, id("block/windmill_rotor"));
        registry.registerBlockStateProperties(MATEBlocks.windmillRotor, (owner, world, x, y, z, metadata, properties) ->
                properties.put("facing", WindmillRotorBlock.front(metadata).name().toLowerCase(Locale.ROOT)));
        registry.registerBlockState(MATEBlocks.waterWheel, id("water_wheel"));
        registry.registerItemModel(MATEBlocks.waterWheel, id("block/water_wheel"));
        registry.registerBlockStateProperties(MATEBlocks.waterWheel, (owner, world, x, y, z, metadata, properties) ->
                properties.put("facing", WaterWheelBlock.front(metadata).name().toLowerCase(Locale.ROOT)));
        registry.registerBlockModel(MATEBlocks.wheelSpoke, id("block/wheel_spoke"));
        registry.registerItemModel(MATEBlocks.wheelSpoke, id("block/wheel_spoke"));
        registry.registerBlockModel(MATEBlocks.wheelPaddle, id("block/wheel_paddle"));
        registry.registerItemModel(MATEBlocks.wheelPaddle, id("block/wheel_paddle"));
        registry.registerBlockModel(MATEBlocks.industrialLamp, id("block/industrial_lamp"));
        registry.registerBlockModel(MATEBlocks.industrialLampLit, id("block/industrial_lamp_lit"));
        registry.registerItemModel(MATEBlocks.industrialLamp, id("block/industrial_lamp"));
        registerAnimatedMachine(registry, MATEBlocks.basicAlloyFurnace, "basic_alloy_furnace", BasicAlloyFurnaceRenderer.ITEM_RENDERER);
        registerAnimatedMachine(registry, MATEBlocks.processingStation, "processing_station", ProcessingStationRenderer.ITEM_RENDERER);
        registerFlywheel(registry);
        registerAssemblerModels(registry);
        registry.registerBlockState(MATEBlocks.foundryController, id("foundry_controller"));
        registry.registerItemModel(MATEBlocks.foundryController, id("block/foundry_controller"));
        registry.registerBlockStateProperties(MATEBlocks.foundryController, (owner, world, x, y, z, metadata, properties) -> {
            properties.put("facing", AssemblerStructure.front(metadata).name().toLowerCase(Locale.ROOT));
            properties.put("formed", Boolean.toString((metadata & AssemblerStructure.FORMED) != 0));
        });
        registerExtractorModels(registry);
        registry.registerBlockState(MATEBlocks.refineryController, id("refinery_controller"));
        registry.registerItemModel(MATEBlocks.refineryController, id("block/refinery_controller"));
        registry.registerBlockStateProperties(MATEBlocks.refineryController, (owner, world, x, y, z, metadata, properties) -> {
            properties.put("facing", RefineryStructure.front(metadata).name().toLowerCase(Locale.ROOT));
            properties.put("formed", Boolean.toString((metadata & RefineryStructure.FORMED) != 0));
        });
        registry.registerBlockState(MATEBlocks.crusher, id("crusher"));
        registry.registerItemModel(MATEBlocks.crusher, id("block/crusher"));
        registry.registerBlockStateProperties(MATEBlocks.crusher, (owner, world, x, y, z, metadata, properties) -> {
            properties.put("facing", CrusherStructure.front(metadata).name().toLowerCase(Locale.ROOT));
            properties.put("formed", Boolean.toString((metadata & CrusherStructure.FORMED) != 0));
        });
        registry.registerBlockState(MATEBlocks.industrialTank, id("industrial_tank"));
        registry.registerBlockStateProperties(MATEBlocks.industrialTank, (owner, world, x, y, z, meta, props) ->
                props.put("formed", Boolean.toString(AssemblerStructure.industrialPart(world, x, y, z, MATEBlocks.industrialTank))));
        registry.registerItemModel(MATEBlocks.industrialTank, id("block/industrial_tank"));
        for (var part : IndustrialPart.values()) {
            if (part.block == null) continue;
            if (IndustrialPart.isFrame(part.block) || IndustrialPart.gridPart(part.block)) {
                registry.registerBlockState(part.block, id(part.key));
                registry.registerBlockStateProperties(part.block, (owner, world, x, y, z, meta, props) ->
                        props.put("formed", Boolean.toString(AssemblerStructure.industrialPart(world, x, y, z, part.block))));
            } else {
                registry.registerBlockModel(part.block, id("block/" + part.key));
            }
            registry.registerItemModel(part.block, id("block/" + part.key));
        }
        for (var machine : IndustrialMachine.values()) {
            registry.registerBlockState(machine.controller, id(machine.key));
            registry.registerItemModel(machine.controller, id("block/" + machine.key));
            registry.registerBlockStateProperties(machine.controller, (owner, world, x, y, z, meta, props) -> {
                props.put("facing", AssemblerStructure.front(meta).name().toLowerCase(Locale.ROOT));
                props.put("formed", Boolean.toString((meta & AssemblerStructure.FORMED) != 0));
            });
        }
        registerGraviticModels(registry);
    }

    @Subscribe
    public void onTileEntityRenderers(TileEntityRendererRegisterEvent event) {
        event.register(WindmillRotorTile.class, new WindmillRotorRenderer());
        event.register(KineticFlywheelTile.class, new KineticFlywheelRenderer());
        event.register(WaterWheelTile.class, new WaterWheelRenderer());
        event.register(FluidTankTile.class, new FluidTankRenderer());
        event.register(BasicAlloyFurnaceTile.class, new BasicAlloyFurnaceRenderer());
        event.register(ProcessingStationTile.class, new ProcessingStationRenderer());
        event.register(RefinedOilGeneratorTile.class, new MultiblockMachineRenderer(SolidFuelGeneratorStructure.OIL_ID,
                SolidFuelGeneratorStructure.FORMED, SolidFuelGeneratorStructure.RUNNING, SolidFuelGeneratorStructure::rotation));
        event.register(SolidFuelGeneratorTile.class, new MultiblockMachineRenderer(SolidFuelGeneratorStructure.ID,
                SolidFuelGeneratorStructure.FORMED, SolidFuelGeneratorStructure.RUNNING, SolidFuelGeneratorStructure::rotation));
        event.register(AssemblerTile.class, new MultiblockMachineRenderer(AssemblerStructure.ID,
                AssemblerStructure.FORMED, AssemblerStructure.RUNNING, AssemblerStructure::rotation));
        event.register(FoundryTile.class, new MultiblockMachineRenderer(FoundryStructure.ID,
                AssemblerStructure.FORMED, AssemblerStructure.RUNNING, AssemblerStructure::rotation));
        event.register(ExtractorTile.class, new MultiblockMachineRenderer(ExtractorStructure.ID,
                ExtractorStructure.FORMED, ExtractorStructure.RUNNING, ExtractorStructure::rotation));
        event.register(RefineryTile.class, new MultiblockMachineRenderer(RefineryStructure.ID,
                RefineryStructure.FORMED, RefineryStructure.RUNNING, RefineryStructure::rotation));
        event.register(CrusherTile.class, new MultiblockMachineRenderer(CrusherStructure.ID,
                CrusherStructure.FORMED, CrusherStructure.RUNNING, CrusherStructure::rotation));
        event.register(GraviticCollapserTile.class, new GraviticCollapserRenderer());
        event.register(GraviticPylonTile.class, new GraviticPylonRenderer());
        event.register(GraviticTransmitterTile.class, new GraviticTransmitterRenderer());
        event.register(GraviticFluidHatchTile.class, new GraviticFluidHatchRenderer());
    }

    private void registerAnimatedMachine(JsonModelRegistry registry, Block block, String name, MachineItemRenderer renderer) {
        registry.registerBlockModel(block, id("block/" + name));
        registry.registerItemModel(block, id("item/" + name));
        registry.registerBuiltInRenderer(block, renderer);
    }

    private void registerFlywheel(JsonModelRegistry registry) {
        registry.registerBlockState(MATEBlocks.kineticFlywheel, id("kinetic_flywheel"));
        registry.registerItemModel(MATEBlocks.kineticFlywheel, id("block/kinetic_flywheel"));
        registry.registerBlockStateProperties(MATEBlocks.kineticFlywheel, (owner, world, x, y, z, meta, props) -> {
            props.put("facing", KineticFlywheelStructure.front(meta).name().toLowerCase(Locale.ROOT));
            props.put("formed", Boolean.toString((meta & KineticFlywheelStructure.FORMED) != 0));
        });
        registerFlywheelPart(registry, MATEBlocks.steelFlyweight, "steel_flyweight");
        registerFlywheelPart(registry, MATEBlocks.flywheelShaft, "flywheel_shaft");
        registerFlywheelPart(registry, MATEBlocks.heavyBearing, "heavy_bearing");
        registerFlywheelPart(registry, MATEBlocks.steelBeam, "steel_beam");
        registerFlywheelPart(registry, MATEBlocks.electromagneticCoil, "electromagnetic_coil");
        registerFlywheelPart(registry, MATEBlocks.powerInlet, "power_inlet");
    }

    private void registerFlywheelPart(JsonModelRegistry registry, Block block, String name) {
        registry.registerBlockState(block, id(name));
        registry.registerItemModel(block, id("block/" + name));
        registry.registerBlockStateProperties(block, (owner, world, x, y, z, meta, props) ->
                props.put("formed", Boolean.toString(KineticFlywheelStructure.controllerMetadata(world, x, y, z, block) >= 0
                        || block == MATEBlocks.electromagneticCoil && AssemblerStructure.industrialPart(world, x, y, z, block))));
    }

    private void registerMachineStructure(JsonModelRegistry registry) {
        registerMachineFrame(registry, MATEBlocks.basicMachineStructure, "basic_machine_structure");
        registerMachineFrame(registry, MATEBlocks.advancedMachineFrame, "advanced_machine_frame");
    }

    private void registerMachineFrame(JsonModelRegistry registry, Block block, String name) {
        registry.registerBlockState(block, id(name));
        registry.registerItemModel(block, id("block/" + name));
        registry.registerBlockStateProperties(block, (owner, world, x, y, z, metadata, properties) ->
                properties.put("formed", Boolean.toString(world != null
                        && (KineticFlywheelStructure.controllerMetadata(world, x, y, z, block) >= 0
                        || SolidFuelGeneratorStructure.isPartOfFormedGenerator(world, x, y, z, 'F')
                        || AssemblerStructure.isPartOfFormedAssembler(world, x, y, z)
                        || FoundryStructure.isFormedPart(world, x, y, z, block)
                        || ExtractorStructure.isFormedPart(world, x, y, z, block)
                        || RefineryStructure.isFormedPart(world, x, y, z, block)
                        || CrusherStructure.isFormedPart(world, x, y, z, block)))));
    }

    private void registerGeneratorModels(JsonModelRegistry registry) {
        registry.registerBlockState(MATEBlocks.refractoryBricks, id("refractory_bricks"));
        registry.registerItemModel(MATEBlocks.refractoryBricks, id("block/refractory_bricks"));
        registry.registerBlockStateProperties(MATEBlocks.refractoryBricks, (owner, world, x, y, z, metadata, properties) ->
                properties.put("formed", Boolean.toString(world != null
                        && (SolidFuelGeneratorStructure.isPartOfFormedGenerator(world, x, y, z, 'B')
                        || AssemblerStructure.industrialPart(world, x, y, z, MATEBlocks.refractoryBricks)
                        || FoundryStructure.isFormedPart(world, x, y, z, MATEBlocks.refractoryBricks)))));
        for (Block controller : List.of(MATEBlocks.generatorController, MATEBlocks.oilGeneratorController)) {
            registry.registerBlockState(controller, id("generator_controller"));
            registry.registerItemModel(controller, id("block/generator_controller"));
            registry.registerBlockStateProperties(controller, (owner, world, x, y, z, metadata, properties) -> {
                properties.put("facing", SolidFuelGeneratorStructure.front(metadata).name().toLowerCase(Locale.ROOT));
                properties.put("formed", Boolean.toString((metadata & SolidFuelGeneratorStructure.FORMED) != 0));
                properties.put("running", Boolean.toString((metadata & SolidFuelGeneratorStructure.RUNNING) != 0));
            });
        }
        registry.registerBlockState(MATEBlocks.powerOutlet, id("power_outlet"));
        registry.registerItemModel(MATEBlocks.powerOutlet, id("block/power_outlet"));
        registry.registerBlockStateProperties(MATEBlocks.powerOutlet, (owner, world, x, y, z, metadata, properties) -> {
            int controller = world == null ? -1 : SolidFuelGeneratorStructure.outletFacing(world, x, y, z);
            properties.put("formed", Boolean.toString(controller >= 0
                    || KineticFlywheelStructure.controllerMetadata(world, x, y, z, MATEBlocks.powerOutlet) >= 0));
        });
    }

    private void registerAssemblerModels(JsonModelRegistry registry) {
        registry.registerBlockState(MATEBlocks.assemblerController, id("assembler_controller"));
        registry.registerItemModel(MATEBlocks.assemblerController, id("block/assembler_controller"));
        registry.registerBlockStateProperties(MATEBlocks.assemblerController, (owner, world, x, y, z, metadata, properties) -> {
            properties.put("facing", AssemblerStructure.front(metadata).name().toLowerCase(Locale.ROOT));
            properties.put("formed", Boolean.toString((metadata & AssemblerStructure.FORMED) != 0));
        });
    }

    private void registerExtractorModels(JsonModelRegistry registry) {
        registry.registerBlockState(MATEBlocks.extractorController, id("extractor_controller"));
        registry.registerItemModel(MATEBlocks.extractorController, id("block/extractor_controller"));
        registry.registerBlockStateProperties(MATEBlocks.extractorController, (owner, world, x, y, z, metadata, properties) -> {
            properties.put("facing", ExtractorStructure.front(metadata).name().toLowerCase(Locale.ROOT));
            properties.put("formed", Boolean.toString((metadata & ExtractorStructure.FORMED) != 0));
        });
        registerMachinePart(registry, MATEBlocks.workBlock, "work_block");
        registerMachinePart(registry, MATEBlocks.kineticMithrilFluidTank, "kinetic_mithril_fluid_tank");
    }

    private void registerMachinePart(JsonModelRegistry registry, Block block, String name) {
        registry.registerBlockState(block, id(name));
        registry.registerItemModel(block, id("block/" + name));
        registry.registerBlockStateProperties(block, (owner, world, x, y, z, metadata, properties) ->
                properties.put("formed", Boolean.toString(world != null
                        && (ExtractorStructure.isFormedPart(world, x, y, z, block)
                        || RefineryStructure.isFormedPart(world, x, y, z, block)
                        || (block == MATEBlocks.kineticMithrilFluidTank
                            && SolidFuelGeneratorStructure.isOilTank(world, x, y, z))
                        || CrusherStructure.isFormedPart(world, x, y, z, block)))));
    }

    private void registerGraviticModels(JsonModelRegistry registry) {
        registerGraviticPart(registry, MATEBlocks.graviticCasing, "gravitic_casing");
        registerGraviticPart(registry, MATEBlocks.graviticCoil, "gravitic_coil");
        registerGraviticPart(registry, MATEBlocks.graviticFocalPole, "gravitic_focal_pole");

        for (var entry : List.of(
                MapEntry.of(MATEBlocks.graviticEnergyHatch, "gravitic_energy_hatch"),
                MapEntry.of(MATEBlocks.graviticItemHatch, "gravitic_item_hatch"),
                MapEntry.of(MATEBlocks.graviticFluidHatch, "gravitic_fluid_hatch"))) {
            registry.registerBlockState(entry.block(), id(entry.name()));
            registry.registerItemModel(entry.block(), id("block/" + entry.name()));
        }

        registry.registerBlockState(MATEBlocks.graviticCollapserController, id("gravitic_collapser_controller"));
        registry.registerItemModel(MATEBlocks.graviticCollapserController, id("block/gravitic_collapser_controller"));
        registry.registerBlockStateProperties(MATEBlocks.graviticCollapserController, (owner, world, x, y, z, metadata, properties) -> {
            properties.put("facing", GraviticCollapserStructure.front(metadata).name().toLowerCase(Locale.ROOT));
            properties.put("formed", Boolean.toString((metadata & GraviticCollapserStructure.FORMED) != 0));
        });

        registry.registerBlockState(MATEBlocks.graviticPylonController, id("gravitic_pylon_controller"));
        registry.registerItemModel(MATEBlocks.graviticPylonController, id("block/gravitic_pylon_controller"));
        registry.registerBlockStateProperties(MATEBlocks.graviticPylonController, (owner, world, x, y, z, metadata, properties) ->
                properties.put("formed", Boolean.toString((metadata & GraviticPylonStructure.FORMED) != 0)));

        registry.registerBlockState(MATEBlocks.graviticTransmitter, id("gravitic_transmitter"));
        registry.registerItemModel(MATEBlocks.graviticTransmitter, id("block/gravitic_transmitter"));
        registry.registerBlockStateProperties(MATEBlocks.graviticTransmitter, (owner, world, x, y, z, metadata, properties) -> {
            properties.put("facing", GraviticTransmitterStructure.front(metadata).name().toLowerCase(Locale.ROOT));
            properties.put("formed", Boolean.toString((metadata & GraviticTransmitterStructure.FORMED) != 0));
        });
    }

    private void registerGraviticPart(JsonModelRegistry registry, Block block, String name) {
        registry.registerBlockState(block, id(name));
        registry.registerItemModel(block, id("block/" + name));
        registry.registerBlockStateProperties(block, (owner, world, x, y, z, metadata, properties) ->
                properties.put("formed", Boolean.toString(world != null
                        && (GraviticCollapserStructure.shouldHideWhenFormed(world, x, y, z, block)
                        || GraviticPylonStructure.isFormedPart(world, x, y, z, block)
                        || GraviticTransmitterStructure.isFormedPart(world, x, y, z, block)))));
    }

    private record MapEntry(Block block, String name) {
        static MapEntry of(Block block, String name) {
            return new MapEntry(block, name);
        }
    }

    private void registerPipe(JsonModelRegistry registry, PipeBlock pipe) {
        String name = pipe.registryName();
        registry.registerBlockState(pipe, id(name));
        registry.registerItemModel(pipe, id("block/" + name + "_item"));
        registry.registerBlockStateProperties(pipe, (owner, world, x, y, z, metadata, properties) -> {
            for (EnumFace face : EnumFace.values()) {
                properties.put(face.name().toLowerCase(Locale.ROOT),
                        (world == null ? PipeBlock.Connection.NONE : pipe.connection(world, x, y, z, face))
                                .modelProperty());
            }
        });
    }

    private static void openMachineGui(EntityPlayer player, int guiId, int windowId, int x, int y, int z) {
        if (player.worldObj == null) {
            return;
        }
        int side = guiId - S2COpenMachineGui.GUI_FILTER;
        if (side >= 0 && side < EnumFace.values().length
                && player.worldObj.getBlock(x, y, z) instanceof PipeBlock pipe) {
            var menu = new com.pixulse.machines.pipe.FilterContainer(player,
                    new moddedmite.rustedironcore.api.multiblock.BlockPos(x, y, z), EnumFace.values()[side], pipe);
            Minecraft.getMinecraft().displayGuiScreen(new com.pixulse.machines.client.gui.FilterGui(menu));
            player.openContainer.windowId = windowId;
            return;
        }
        switch (guiId) {
            case S2COpenMachineGui.GUI_BASIC_ALLOY_FURNACE -> {
                if (player.worldObj.getBlockTileEntity(x, y, z) instanceof BasicAlloyFurnaceTile tile) {
                    Minecraft.getMinecraft().displayGuiScreen(new BasicAlloyFurnaceGui(player, tile));
                    if (player.openContainer != null) {
                        player.openContainer.windowId = windowId;
                    }
                }
            }
            case S2COpenMachineGui.GUI_PROCESSING_STATION -> {
                if (player.worldObj.getBlockTileEntity(x, y, z) instanceof ProcessingStationTile tile) {
                    Minecraft.getMinecraft().displayGuiScreen(new ProcessingStationGui(player, tile));
                    if (player.openContainer != null) {
                        player.openContainer.windowId = windowId;
                    }
                }
            }
            case S2COpenMachineGui.GUI_SOLID_FUEL_GENERATOR -> {
                if (player.worldObj.getBlockTileEntity(x, y, z) instanceof SolidFuelGeneratorTile tile) {
                    Minecraft.getMinecraft().displayGuiScreen(new SolidFuelGeneratorGui(player, tile));
                    if (player.openContainer != null) {
                        player.openContainer.windowId = windowId;
                    }
                }
            }
            case S2COpenMachineGui.GUI_POWER -> {
                if (player.worldObj.getBlockTileEntity(x, y, z) instanceof AssemblerTile tile && tile.powerUnit() != null) {
                    Minecraft.getMinecraft().displayGuiScreen(tile.warehouse()!=null ?
                            new com.pixulse.machines.client.gui.StockGui(player,tile) :
                            new com.pixulse.machines.client.gui.PowerGui(player, tile));
                    player.openContainer.windowId = windowId;
                }
            }
            case S2COpenMachineGui.GUI_ASSEMBLER -> {
                if (player.worldObj.getBlockTileEntity(x, y, z) instanceof AssemblerTile tile) {
                    Minecraft.getMinecraft().displayGuiScreen(new AssemblerGui(player, tile));
                    if (player.openContainer != null) {
                        player.openContainer.windowId = windowId;
                    }
                }
            }
            case S2COpenMachineGui.GUI_EXTRACTOR -> {
                if (player.worldObj.getBlockTileEntity(x, y, z) instanceof ExtractorTile tile) {
                    Minecraft.getMinecraft().displayGuiScreen(new ExtractorGui(player, tile));
                    if (player.openContainer != null) {
                        player.openContainer.windowId = windowId;
                    }
                }
            }
            case S2COpenMachineGui.GUI_CRUSHER -> {
                if (player.worldObj.getBlockTileEntity(x, y, z) instanceof CrusherTile tile) {
                    Minecraft.getMinecraft().displayGuiScreen(new CrusherGui(player, tile));
                    if (player.openContainer != null) {
                        player.openContainer.windowId = windowId;
                    }
                }
            }
            case S2COpenMachineGui.GUI_REFINERY -> {
                if (player.worldObj.getBlockTileEntity(x, y, z) instanceof RefineryTile tile) {
                    Minecraft.getMinecraft().displayGuiScreen(new RefineryGui(player, tile));
                    if (player.openContainer != null) {
                        player.openContainer.windowId = windowId;
                    }
                }
            }
            case S2COpenMachineGui.GUI_WINDMILL -> {
                if (player.worldObj.getBlockTileEntity(x, y, z) instanceof WindmillRotorTile tile) {
                    Minecraft.getMinecraft().displayGuiScreen(new WindmillRotorGui(player, tile));
                    if (player.openContainer != null) {
                        player.openContainer.windowId = windowId;
                    }
                }
            }
            case S2COpenMachineGui.GUI_KINETIC_FLYWHEEL -> {
                if (player.worldObj.getBlockTileEntity(x, y, z) instanceof KineticFlywheelTile tile) {
                    Minecraft.getMinecraft().displayGuiScreen(new KineticFlywheelGui(player, tile));
                    if (player.openContainer != null) {
                        player.openContainer.windowId = windowId;
                    }
                }
            }
            case S2COpenMachineGui.GUI_WATER_WHEEL -> {
                if (player.worldObj.getBlockTileEntity(x, y, z) instanceof WaterWheelTile tile) {
                    Minecraft.getMinecraft().displayGuiScreen(new WaterWheelGui(player, tile));
                    if (player.openContainer != null) {
                        player.openContainer.windowId = windowId;
                    }
                }
            }
            case S2COpenMachineGui.GUI_GRAVITIC_COLLAPSER -> {
                if (player.worldObj.getBlockTileEntity(x, y, z) instanceof GraviticCollapserTile tile) {
                    Minecraft.getMinecraft().displayGuiScreen(new GraviticCollapserGui(player, tile));
                    if (player.openContainer != null) {
                        player.openContainer.windowId = windowId;
                    }
                }
            }
            case S2COpenMachineGui.GUI_GRAVITIC_PYLON -> {
                if (player.worldObj.getBlockTileEntity(x, y, z) instanceof GraviticPylonTile tile) {
                    Minecraft.getMinecraft().displayGuiScreen(new GraviticPylonGui(player, tile));
                    if (player.openContainer != null) {
                        player.openContainer.windowId = windowId;
                    }
                }
            }
            case S2COpenMachineGui.GUI_GRAVITIC_TRANSMITTER -> {
                if (player.worldObj.getBlockTileEntity(x, y, z) instanceof GraviticTransmitterTile tile) {
                    Minecraft.getMinecraft().displayGuiScreen(new GraviticTransmitterGui(player, tile));
                    if (player.openContainer != null) {
                        player.openContainer.windowId = windowId;
                    }
                }
            }
            default -> {
            }
        }
    }

    private String id(String path) {
        return MachinesAreTooEasy.NAMESPACE + ":" + path;
    }
}
