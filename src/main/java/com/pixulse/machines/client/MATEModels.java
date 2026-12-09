package com.pixulse.machines.client;

import com.pixulse.machines.MachinesAreTooEasy;
import com.pixulse.machines.block.CableBlock;
import com.pixulse.machines.register.MATEBlocks;
import moddedmite.rustedironcore.api.event.Handlers;
import moddedmite.rustedironcore.api.event.listener.IJsonModelListener;
import moddedmite.rustedironcore.api.model.JsonModelRegistry;
import net.minecraft.Block;
import net.minecraft.EnumFace;

import java.util.Locale;

public final class MATEModels implements IJsonModelListener {
    public static void register() {
        Handlers.JsonModel.register(new MATEModels());
    }

    @Override
    public void onJsonModelRegister(JsonModelRegistry registry) {
        registerCable(registry, MATEBlocks.copperWire, "copper_wire");
        registerCable(registry, MATEBlocks.insulatedCopperCable, "insulated_copper_cable");
        registry.registerBlockModel(MATEBlocks.ironFrame, id("block/iron_frame"));
        registry.registerItemModel(MATEBlocks.ironFrame, id("block/iron_frame"));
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

    private String id(String path) {
        return MachinesAreTooEasy.MOD_ID + ":" + path;
    }
}
