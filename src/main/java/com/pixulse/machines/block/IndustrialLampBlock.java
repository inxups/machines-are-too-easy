package com.pixulse.machines.block;

import com.pixulse.machines.register.MATEAdvancements;

import com.pixulse.machines.machine.industriallamp.IndustrialLampTile;
import com.pixulse.machines.register.MATEBlocks;
import moddedmite.rustedironcore.api.block.PickBlock;
import net.minecraft.BlockConstants;
import net.minecraft.BlockContainer;
import net.minecraft.BlockBreakInfo;
import net.minecraft.EntityPlayer;
import net.minecraft.ItemStack;
import net.minecraft.Material;
import net.minecraft.TileEntity;
import net.minecraft.World;

public final class IndustrialLampBlock extends BlockContainer implements PickBlock {
    public IndustrialLampBlock(int id, boolean lit) {
        super(id, Material.iron, new BlockConstants().setNeverHidesAdjacentFaces());
        setHardness(1.5F);
        if (lit) {
            setLightValue(1.0F);
        }
        setStepSound(soundMetalFootstep);
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player,
                                    net.minecraft.EnumFace face, float hitX, float hitY, float hitZ) {
        if (this != MATEBlocks.industrialLampLit || player.getHeldItemStack() != null) return false;
        if (player instanceof net.minecraft.ServerPlayer server && player.canPlayerEdit(x, y, z, null))
            MATEAdvancements.activity(server, "lamp");
        return true;
    }

    @Override
    public TileEntity createNewTileEntity(World world) {
        return new IndustrialLampTile();
    }

    @Override
    public int dropBlockAsItself(BlockBreakInfo info) {
        return dropBlockAsEntityItem(info, MATEBlocks.industrialLamp);
    }

    @Override
    public int dropBlockAsEntityItem(BlockBreakInfo info) {
        return info.wasCrushed() ? 0 : dropBlockAsEntityItem(info, MATEBlocks.industrialLamp);
    }

    @Override
    public ItemStack getPickBlock(World world, int x, int y, int z, EntityPlayer player) {
        return new ItemStack(MATEBlocks.industrialLamp);
    }
}
