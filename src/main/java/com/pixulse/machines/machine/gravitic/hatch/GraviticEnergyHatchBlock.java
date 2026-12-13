package com.pixulse.machines.machine.gravitic.hatch;

import net.minecraft.BlockConstants;
import net.minecraft.BlockContainer;
import net.minecraft.EntityPlayer;
import net.minecraft.EnumFace;
import net.minecraft.Material;
import net.minecraft.TileEntity;
import net.minecraft.World;
import com.pixulse.machines.machine.gravitic.collapser.GraviticCollapserStructure;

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
