package com.pixulse.machines.block;

import com.pixulse.machines.machine.extractor.ExtractorStructure;
import com.pixulse.machines.machine.extractor.ExtractorTile;
import moddedmite.rustedironcore.api.multiblock.StructureRotation;
import net.minecraft.Block;
import net.minecraft.BlockConstants;
import net.minecraft.Entity;
import net.minecraft.EntityPlayer;
import net.minecraft.EnumDirection;
import net.minecraft.EnumFace;
import net.minecraft.IBlockAccess;
import net.minecraft.ItemStack;
import net.minecraft.Material;
import net.minecraft.TileEntity;
import net.minecraft.World;

public final class ExtractorControllerBlock extends MachineBlock {
    public ExtractorControllerBlock(int id) {
        super(id, Material.iron, new BlockConstants());
        setHardness(2.5F);
        setResistance(8.0F);
        setStepSound(soundMetalFootstep);
    }

    @Override
    public TileEntity createNewTileEntity(World world) {
        return new ExtractorTile();
    }

    @Override
    public int getMetadataForPlacement(World world, int x, int y, int z, ItemStack stack, Entity placer,
                                       EnumFace face, float hitX, float hitY, float hitZ) {
        EnumFace front = placer == null ? EnumFace.NORTH
                : EnumFace.valueOf(placer.getDirectionFromYaw().name()).getOpposite();
        return StructureRotation.fromHorizontalFace(front).ordinal();
    }

    @Override
    public EnumDirection getDirectionFacing(int metadata) {
        return ExtractorStructure.front(metadata).getNormal();
    }

    @Override
    public boolean hidesAdjacentSide(IBlockAccess access, int x, int y, int z, Block adjacent, int side) {
        return (access.getBlockMetadata(x, y, z) & ExtractorStructure.FORMED) == 0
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
        if (!world.isRemote && player.canPlayerEdit(x, y, z, player.getHeldItemStack())
                && world.getBlockTileEntity(x, y, z) instanceof ExtractorTile extractor) {
            extractor.interact(player);
        }
        return true;
    }
}
