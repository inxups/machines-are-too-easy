package com.pixulse.machines.block;

import com.pixulse.machines.machine.refinedoilgenerator.RefinedOilGeneratorTile;
import com.pixulse.machines.machine.solidfuelgenerator.SolidFuelGeneratorStructure;
import com.pixulse.machines.machine.solidfuelgenerator.SolidFuelGeneratorTile;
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

public final class GeneratorControllerBlock extends BlockContainer {
    private final boolean refinedOil;

    public GeneratorControllerBlock(int id) {
        this(id, false);
    }

    public GeneratorControllerBlock(int id, boolean refinedOil) {
        super(id, Material.iron, new BlockConstants());
        this.refinedOil = refinedOil;
        setHardness(2.0F);
        setResistance(6.0F);
        setStepSound(soundMetalFootstep);
    }

    @Override
    public TileEntity createNewTileEntity(World world) {
        return refinedOil ? new RefinedOilGeneratorTile() : new SolidFuelGeneratorTile();
    }

    @Override
    public boolean hidesAdjacentSide(IBlockAccess access, int x, int y, int z, Block adjacent, int side) {
        return (access.getBlockMetadata(x, y, z) & SolidFuelGeneratorStructure.FORMED) == 0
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
        return SolidFuelGeneratorStructure.front(metadata).getNormal();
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
        int metadata = world.getBlockMetadata(x, y, z);
        ItemStack held = player.getHeldItemStack();
        boolean canForm = held == null && face == SolidFuelGeneratorStructure.front(metadata);
        if (!canForm && (metadata & SolidFuelGeneratorStructure.FORMED) == 0) {
            return false;
        }
        if (!world.isRemote && player.canPlayerEdit(x, y, z, held)
                && world.getBlockTileEntity(x, y, z) instanceof SolidFuelGeneratorTile generator) {
            if (canForm) {
                generator.interact(player);
            } else {
                return generator.openGui(player);
            }
        }
        return true;
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, int oldId, int oldMetadata) {
        if (world.getBlockId(x, y, z) == oldId) {
            return;
        }
        if (!world.isRemote && world.getBlockTileEntity(x, y, z) instanceof SolidFuelGeneratorTile generator) {
            generator.dropFuel();
        }
        super.breakBlock(world, x, y, z, oldId, oldMetadata);
    }
}
