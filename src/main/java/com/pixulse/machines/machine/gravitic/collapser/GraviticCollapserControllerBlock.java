package com.pixulse.machines.machine.gravitic.collapser;

import moddedmite.rustedironcore.api.multiblock.StructureRotation;
import net.minecraft.Block;
import net.minecraft.BlockConstants;
import net.minecraft.BlockContainer;
import net.minecraft.Entity;
import net.minecraft.EntityPlayer;
import net.minecraft.EnumDirection;
import net.minecraft.EnumFace;
import net.minecraft.IBlockAccess;
import net.minecraft.ItemStack;
import net.minecraft.Material;
import net.minecraft.TileEntity;
import net.minecraft.World;

public final class GraviticCollapserControllerBlock extends BlockContainer {
    public GraviticCollapserControllerBlock(int id) {
        super(id, Material.iron, new BlockConstants());
        setHardness(5.0F);
        setResistance(25.0F);
        setStepSound(soundMetalFootstep);
    }

    @Override
    public TileEntity createNewTileEntity(World world) {
        return new GraviticCollapserTile();
    }

    @Override
    public boolean hidesAdjacentSide(IBlockAccess access, int x, int y, int z, Block adjacent, int side) {
        return (access.getBlockMetadata(x, y, z) & GraviticCollapserStructure.FORMED) == 0
                && super.hidesAdjacentSide(access, x, y, z, adjacent, side);
    }

    @Override
    public int getMetadataForPlacement(World world, int x, int y, int z, ItemStack stack, Entity placer,
                                       EnumFace face, float hitX, float hitY, float hitZ) {
        EnumFace facing = placer == null ? EnumFace.NORTH
                : EnumFace.valueOf(placer.getDirectionFromYaw().name()).getOpposite();
        return StructureRotation.fromHorizontalFace(facing).ordinal();
    }

    @Override
    public EnumDirection getDirectionFacing(int metadata) {
        return GraviticCollapserStructure.front(metadata).getNormal();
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
        if (!world.isRemote && world.getBlockTileEntity(x, y, z) instanceof GraviticCollapserTile collapser) {
            collapser.interact(player);
        }
        return true;
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, int oldId, int oldMetadata) {
        if (world.getBlockId(x, y, z) == oldId) {
            return;
        }
        if (!world.isRemote && world.getBlockTileEntity(x, y, z) instanceof GraviticCollapserTile collapser) {
            collapser.disassemble();
        }
        super.breakBlock(world, x, y, z, oldId, oldMetadata);
    }
}
