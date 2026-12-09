package com.pixulse.machines.client;

import com.google.common.eventbus.Subscribe;
import com.pixulse.machines.MachinesAreTooEasy;
import com.pixulse.machines.block.BasicAlloyFurnaceBlock;
import com.pixulse.machines.block.CableBlock;
import com.pixulse.machines.block.ProcessingStationBlock;
import com.pixulse.machines.client.gui.BasicAlloyFurnaceGui;
import com.pixulse.machines.client.gui.ProcessingStationGui;
import com.pixulse.machines.machine.BasicAlloyFurnaceTile;
import com.pixulse.machines.machine.CoalGeneratorStructure;
import com.pixulse.machines.machine.CoalGeneratorTile;
import com.pixulse.machines.machine.ProcessingStationTile;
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
        registerCable(registry, MATEBlocks.copperWire, "copper_wire");
        registerCable(registry, MATEBlocks.insulatedCopperCable, "insulated_copper_cable");
        registerGeneratorPart(registry, MATEBlocks.ironFrame, "iron_frame", 'F');
        registerGeneratorPart(registry, MATEBlocks.refractoryBricks, "refractory_bricks", 'B');
        registerGeneratorPart(registry, MATEBlocks.powerOutlet, "power_outlet", 'O');
        registerGeneratorPart(registry, MATEBlocks.generatorController, "generator_controller", 'C');
        registry.registerBlockModel(MATEBlocks.industrialLamp, id("block/industrial_lamp"));
        registry.registerBlockModel(MATEBlocks.industrialLampLit, id("block/industrial_lamp_lit"));
        registry.registerItemModel(MATEBlocks.industrialLamp, id("block/industrial_lamp"));
        registerAlloyFurnace(registry, MATEBlocks.basicAlloyFurnace, "basic_alloy_furnace");
        registerProcessingStation(registry, MATEBlocks.processingStation, "processing_station");
    }

    @Subscribe
    public void onTileEntityRenderers(TileEntityRendererRegisterEvent event) {
        event.register(CoalGeneratorTile.class, new CoalGeneratorRenderer());
    }

    private void registerProcessingStation(JsonModelRegistry registry, Block block, String name) {
        registry.registerBlockState(block, id(name));
        registry.registerItemModel(block, id("block/" + name));
        registry.registerBlockStateProperties(block, (owner, world, x, y, z, metadata, properties) -> {
            properties.put("facing", ProcessingStationBlock.front(metadata).name().toLowerCase(Locale.ROOT));
        });
    }

    private void registerAlloyFurnace(JsonModelRegistry registry, Block block, String name) {
        registry.registerBlockState(block, id(name));
        registry.registerItemModel(block, id("block/" + name));
        registry.registerBlockStateProperties(block, (owner, world, x, y, z, metadata, properties) -> {
            properties.put("facing", BasicAlloyFurnaceBlock.front(metadata).name().toLowerCase(Locale.ROOT));
            properties.put("lit", Boolean.toString(BasicAlloyFurnaceBlock.isLit(metadata)));
        });
    }

    private void registerGeneratorPart(JsonModelRegistry registry, Block block, String name, char symbol) {
        registry.registerBlockState(block, id(name));
        registry.registerItemModel(block, id("block/" + name));
        registry.registerBlockStateProperties(block, (owner, world, x, y, z, metadata, properties) -> {
            boolean formed = world != null && (symbol == 'C'
                    ? (metadata & CoalGeneratorStructure.FORMED) != 0
                    : CoalGeneratorStructure.isPartOfFormedGenerator(world, x, y, z, symbol));
            properties.put("formed", Boolean.toString(formed));
            if (symbol == 'C') {
                properties.put("facing", CoalGeneratorStructure.front(metadata).name().toLowerCase(Locale.ROOT));
            }
        });
    }

    private void registerCable(JsonModelRegistry registry, Block block, String name) {
        registry.registerBlockState(block, id(name));
        registry.registerItemModel(block, id("block/" + name + "_item"));
        registry.registerBlockStateProperties(block, (owner, world, x, y, z, metadata, properties) -> {
            for (EnumFace face : EnumFace.values()) {
                properties.put(face.name().toLowerCase(Locale.ROOT),
                        Boolean.toString(world != null && CableBlock.connectsTo(world, x, y, z, face)));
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
            default -> {
            }
        }
    }

    private String id(String path) {
        return MachinesAreTooEasy.MOD_ID + ":" + path;
    }
}
