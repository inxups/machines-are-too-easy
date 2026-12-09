package com.pixulse.machines.register;

import com.pixulse.machines.MachinesAreTooEasy;
import com.pixulse.machines.block.CableBlock;
import com.pixulse.machines.block.StructuralBlock;
import huix.glacier.api.registry.MinecraftRegistry;
import net.minecraft.Block;
import net.minecraft.CreativeTabs;
import net.minecraft.Material;
import net.xiaoyu233.fml.reload.utils.IdUtil;

public final class MATEBlocks {
    public static Block copperWire;
    public static Block insulatedCopperCable;
    public static Block ironFrame;
    public static Block refractoryBricks;

    static void register(MinecraftRegistry registry, CreativeTabs tab) {
        copperWire = registerBlock(registry, tab, "copper_wire", new CableBlock(IdUtil.getNextBlockID(), false));
        insulatedCopperCable = registerBlock(registry, tab, "insulated_copper_cable",
                new CableBlock(IdUtil.getNextBlockID(), true));
        ironFrame = registerBlock(registry, tab, "iron_frame", new StructuralBlock(IdUtil.getNextBlockID(),
                Material.iron, Block.soundMetalFootstep, true));
        refractoryBricks = registerBlock(registry, tab, "refractory_bricks", new StructuralBlock(IdUtil.getNextBlockID(),
                Material.hardened_clay, Block.soundStoneFootstep, false));
    }

    private static Block registerBlock(MinecraftRegistry registry, CreativeTabs tab, String name, Block block) {
        block.setCreativeTab(tab);
        registry.registerBlock(block, MachinesAreTooEasy.MOD_ID + ":" + name, name);
        return block;
    }
}
