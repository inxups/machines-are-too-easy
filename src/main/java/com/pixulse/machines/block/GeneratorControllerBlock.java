package com.pixulse.machines.block;

import com.pixulse.machines.machine.CoalGeneratorStructure;
import com.pixulse.machines.machine.CoalGeneratorTile;
import moddedmite.rustedironcore.api.multiblock.StructureRotation;
import net.minecraft.BlockConstants;
import net.minecraft.BlockContainer;
import net.minecraft.Entity;
import net.minecraft.EntityPlayer;
import net.minecraft.EnumDirection;
import net.minecraft.EnumFace;
import net.minecraft.Item;
import net.minecraft.ItemStack;
import net.minecraft.Material;
import net.minecraft.TileEntity;
import net.minecraft.World;

public final class GeneratorControllerBlock extends BlockContainer {
    public GeneratorControllerBlock(int id) {
        super(id, Material.iron, new BlockConstants().setNeverHidesAdjacentFaces());
        setHardness(2.0F);
        setResistance(6.0F);
        setLightOpacity(0);
        setStepSound(soundMetalFootstep);
    }

    @Override
    public TileEntity createNewTileEntity(World world) {
        return new CoalGeneratorTile();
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
        return CoalGeneratorStructure.front(metadata).getNormal();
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
        if (face != CoalGeneratorStructure.front(world.getBlockMetadata(x, y, z))) {
            return false;
        }
        ItemStack held = player.getHeldItemStack();
        if (held != null && (held.getItem() != Item.coal || held.getItemSubtype() != 0)) {
            return false;
        }
        if (!world.isRemote && player.canPlayerEdit(x, y, z, held)
                && world.getBlockTileEntity(x, y, z) instanceof CoalGeneratorTile generator) {
            generator.interact(player, held);
        }
        return true;
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, int oldId, int oldMetadata) {
        if (world.getBlockId(x, y, z) == oldId) {
            return;
        }
        if (!world.isRemote && world.getBlockTileEntity(x, y, z) instanceof CoalGeneratorTile generator) {
            generator.dropFuel();
        }
        super.breakBlock(world, x, y, z, oldId, oldMetadata);
    }
}
