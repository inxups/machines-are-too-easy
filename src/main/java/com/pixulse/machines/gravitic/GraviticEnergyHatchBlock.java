package com.pixulse.machines.gravitic;

import net.minecraft.BlockConstants;
import net.minecraft.BlockContainer;
import net.minecraft.EntityPlayer;
import net.minecraft.EnumFace;
import net.minecraft.Material;
import net.minecraft.TileEntity;
import net.minecraft.World;

public final class GraviticEnergyHatchBlock extends BlockContainer {
    public GraviticEnergyHatchBlock(int id) {
        super(id, Material.iron, new BlockConstants());
        setHardness(4.0F);
        setResistance(15.0F);
        setStepSound(soundMetalFootstep);
    }

    @Override
    public TileEntity createNewTileEntity(World world) {
        return new GraviticEnergyHatchTile();
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player,
                                    EnumFace face, float hitX, float hitY, float hitZ) {
        if (!player.canPlayerEdit(x, y, z, player.getHeldItemStack())) {
            return false;
        }
        if (world.isRemote) {
            return GraviticCollapserStructure.isFormedPart(world, x, y, z, this);
        }
        return GraviticCollapserStructure.activateFormedPart(world, x, y, z, this, player);
    }
}
