package com.pixulse.machines.machine.gravitic.transmitter;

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

public final class GraviticTransmitterBlock extends BlockContainer {
    public GraviticTransmitterBlock(int id) {
        super(id, Material.iron, new BlockConstants());
        setHardness(4.5F);
        setResistance(18.0F);
        setStepSound(soundMetalFootstep);
    }

    @Override
    public TileEntity createNewTileEntity(World world) {
        return new GraviticTransmitterTile();
    }

    @Override
    public boolean hidesAdjacentSide(IBlockAccess access, int x, int y, int z, Block adjacent, int side) {
        return (access.getBlockMetadata(x, y, z) & GraviticTransmitterStructure.FORMED) == 0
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
        return GraviticTransmitterStructure.front(metadata).getNormal();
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
        if (!world.isRemote && world.getBlockTileEntity(x, y, z) instanceof GraviticTransmitterTile transmitter) {
            transmitter.interact(player);
        }
        return true;
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, int oldId, int oldMetadata) {
        if (world.getBlockId(x, y, z) == oldId) {
            return;
        }
        if (!world.isRemote && world.getBlockTileEntity(x, y, z) instanceof GraviticTransmitterTile transmitter) {
            transmitter.dropInventory();
        }
        super.breakBlock(world, x, y, z, oldId, oldMetadata);
    }
}
