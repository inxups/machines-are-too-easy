package com.pixulse.machines.machine.gravitic.pylon;

import net.minecraft.Block;
import net.minecraft.BlockConstants;
import net.minecraft.BlockContainer;
import net.minecraft.EntityPlayer;
import net.minecraft.EnumFace;
import net.minecraft.IBlockAccess;
import net.minecraft.Material;
import net.minecraft.TileEntity;
import net.minecraft.World;

public final class GraviticPylonControllerBlock extends BlockContainer {
    public GraviticPylonControllerBlock(int id) {
        super(id, Material.iron, new BlockConstants());
        setHardness(4.5F);
        setResistance(18.0F);
        setStepSound(soundMetalFootstep);
    }

    @Override
    public TileEntity createNewTileEntity(World world) {
        return new GraviticPylonTile();
    }

    @Override
    public boolean hidesAdjacentSide(IBlockAccess access, int x, int y, int z, Block adjacent, int side) {
        return (access.getBlockMetadata(x, y, z) & GraviticPylonStructure.FORMED) == 0
                && super.hidesAdjacentSide(access, x, y, z, adjacent, side);
    }

    @Override
    public boolean isValidMetadata(int metadata) {
        return metadata >= 0 && metadata < 16;
    }

    @Override
    public int getBlockSubtypeUnchecked(int metadata) {
        return 0;
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player,
                                    EnumFace face, float hitX, float hitY, float hitZ) {
        if (!world.isRemote && world.getBlockTileEntity(x, y, z) instanceof GraviticPylonTile pylon) {
            pylon.interact(player);
        }
        return true;
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, int oldId, int oldMetadata) {
        if (world.getBlockId(x, y, z) == oldId) {
            return;
        }
        if (!world.isRemote && world.getBlockTileEntity(x, y, z) instanceof GraviticPylonTile pylon) {
            pylon.dropInventory();
        }
        super.breakBlock(world, x, y, z, oldId, oldMetadata);
    }
}
