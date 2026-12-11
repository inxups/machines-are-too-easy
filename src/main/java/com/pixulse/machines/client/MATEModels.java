package com.pixulse.machines.client;

import com.google.common.eventbus.Subscribe;
import com.pixulse.machines.MachinesAreTooEasy;
import com.pixulse.machines.block.PipeBlock;
import com.pixulse.machines.client.gui.AssemblerGui;
import com.pixulse.machines.client.gui.BasicAlloyFurnaceGui;
import com.pixulse.machines.client.gui.CrusherGui;
import com.pixulse.machines.client.gui.ExtractorGui;
import com.pixulse.machines.client.gui.RefineryGui;
import com.pixulse.machines.client.gui.ProcessingStationGui;
import com.pixulse.machines.client.gui.SolidFuelGeneratorGui;
import com.pixulse.machines.machine.AssemblerStructure;
import com.pixulse.machines.machine.AssemblerTile;
import com.pixulse.machines.machine.BasicAlloyFurnaceTile;
import com.pixulse.machines.machine.CrusherStructure;
import com.pixulse.machines.machine.CrusherTile;
import com.pixulse.machines.machine.ExtractorStructure;
import com.pixulse.machines.machine.ExtractorTile;
import com.pixulse.machines.machine.FoundryStructure;
import com.pixulse.machines.machine.FoundryTile;
import com.pixulse.machines.machine.RefineryStructure;
import com.pixulse.machines.machine.RefineryTile;
import com.pixulse.machines.machine.FluidTankTile;
import com.pixulse.machines.machine.ProcessingStationTile;
import com.pixulse.machines.machine.SolidFuelGeneratorStructure;
import com.pixulse.machines.machine.SolidFuelGeneratorTile;
import com.pixulse.machines.network.MATENetwork;
import com.pixulse.machines.network.S2COpenMachineGui;
import com.pixulse.machines.register.MATEBlocks;
import moddedmite.rustedironcore.api.event.Handlers;
import moddedmite.rustedironcore.api.event.listener.IJsonModelListener;
import moddedmite.rustedironcore.api.model.JsonModelRegistry;
import net.minecraft.Block;
import net.minecraft.EntityPlayer;
import net.minecraft.EnumFace;
import net.minecraft.Minecraft;
import net.xiaoyu233.fml.reload.event.MITEEvents;
import net.xiaoyu233.fml.reload.event.TileEntityRendererRegisterEvent;

import java.util.Locale;

public final class MATEModels implements IJsonModelListener {
    public static void register() {
        var models = new MATEModels();
        Handlers.JsonModel.register(models);
        MITEEvents.MITE_EVENT_BUS.register(models);
        MATENetwork.registerClient(MATEModels::openMachineGui);
    }

    @Override
    public void onJsonModelRegister(JsonModelRegistry registry) {
        for (PipeBlock pipe : MATEBlocks.pipes()) {
            registerPipe(registry, pipe);
        }
        registerMachineStructure(registry);
        registerGeneratorModels(registry);
        registry.registerBlockModel(MATEBlocks.industrialLamp, id("block/industrial_lamp"));
        registry.registerBlockModel(MATEBlocks.industrialLampLit, id("block/industrial_lamp_lit"));
        registry.registerItemModel(MATEBlocks.industrialLamp, id("block/industrial_lamp"));
        registerAlloyFurnace(registry, MATEBlocks.basicAlloyFurnace, "basic_alloy_furnace");
        registerProcessingStation(registry, MATEBlocks.processingStation, "processing_station");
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
    }

    @Subscribe
    public void onTileEntityRenderers(TileEntityRendererRegisterEvent event) {
        event.register(FluidTankTile.class, new FluidTankRenderer());
        event.register(BasicAlloyFurnaceTile.class, new BasicAlloyFurnaceRenderer());
        event.register(ProcessingStationTile.class, new ProcessingStationRenderer());
        event.register(SolidFuelGeneratorTile.class, new MultiblockMachineRenderer("solid_fuel_generator",
                SolidFuelGeneratorStructure.FORMED, SolidFuelGeneratorStructure.RUNNING, SolidFuelGeneratorStructure::rotation));
        event.register(AssemblerTile.class, new MultiblockMachineRenderer("assembler",
                AssemblerStructure.FORMED, AssemblerStructure.RUNNING, AssemblerStructure::rotation));
        event.register(FoundryTile.class, new MultiblockMachineRenderer("foundry",
                AssemblerStructure.FORMED, AssemblerStructure.RUNNING, AssemblerStructure::rotation));
        event.register(ExtractorTile.class, new MultiblockMachineRenderer("extractor",
                ExtractorStructure.FORMED, ExtractorStructure.RUNNING, ExtractorStructure::rotation));
        event.register(RefineryTile.class, new MultiblockMachineRenderer("refinery",
                RefineryStructure.FORMED, RefineryStructure.RUNNING, RefineryStructure::rotation));
        event.register(CrusherTile.class, new MultiblockMachineRenderer("crusher",
                CrusherStructure.FORMED, CrusherStructure.RUNNING, CrusherStructure::rotation));
    }

    private void registerProcessingStation(JsonModelRegistry registry, Block block, String name) {
        registry.registerBlockModel(block, id("block/" + name));
        registry.registerItemModel(block, id("item/" + name));
        registry.registerBuiltInRenderer(block, ProcessingStationRenderer.ITEM_RENDERER);
    }

    private void registerAlloyFurnace(JsonModelRegistry registry, Block block, String name) {
        registry.registerBlockModel(block, id("block/" + name));
        registry.registerItemModel(block, id("item/" + name));
        registry.registerBuiltInRenderer(block, BasicAlloyFurnaceRenderer.ITEM_RENDERER);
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
                        && (SolidFuelGeneratorStructure.isPartOfFormedGenerator(world, x, y, z, 'F')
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
                        || FoundryStructure.isFormedPart(world, x, y, z, MATEBlocks.refractoryBricks)))));
        registry.registerBlockState(MATEBlocks.generatorController, id("generator_controller"));
        registry.registerItemModel(MATEBlocks.generatorController, id("block/generator_controller"));
        registry.registerBlockStateProperties(MATEBlocks.generatorController, (owner, world, x, y, z, metadata, properties) -> {
            properties.put("facing", SolidFuelGeneratorStructure.front(metadata).name().toLowerCase(Locale.ROOT));
            properties.put("formed", Boolean.toString((metadata & SolidFuelGeneratorStructure.FORMED) != 0));
            properties.put("running", Boolean.toString((metadata & SolidFuelGeneratorStructure.RUNNING) != 0));
        });
        registry.registerBlockState(MATEBlocks.powerOutlet, id("power_outlet"));
        registry.registerItemModel(MATEBlocks.powerOutlet, id("block/power_outlet"));
        registry.registerBlockStateProperties(MATEBlocks.powerOutlet, (owner, world, x, y, z, metadata, properties) -> {
            int controller = world == null ? -1 : SolidFuelGeneratorStructure.outletFacing(world, x, y, z);
            properties.put("formed", Boolean.toString(controller >= 0));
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
                        || CrusherStructure.isFormedPart(world, x, y, z, block)))));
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
            default -> {
            }
        }
    }

    private String id(String path) {
        return MachinesAreTooEasy.NAMESPACE + ":" + path;
    }
}
