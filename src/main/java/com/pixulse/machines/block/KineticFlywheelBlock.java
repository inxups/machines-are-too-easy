package com.pixulse.machines.block;

import com.pixulse.machines.machine.kineticflywheel.KineticFlywheelTile;
import com.pixulse.machines.register.MATEMaterials;
import moddedmite.rustedironcore.api.multiblock.StructureRotation;
import net.minecraft.BlockConstants;
import net.minecraft.Entity;
import net.minecraft.EntityPlayer;
import net.minecraft.EnumDirection;
import net.minecraft.EnumFace;
import net.minecraft.ItemStack;
import net.minecraft.TileEntity;
import net.minecraft.World;

public final class KineticFlywheelBlock extends MachineBlock {
    public KineticFlywheelBlock(int id) {
        super(id, MATEMaterials.STEEL, new BlockConstants().setNeverHidesAdjacentFaces());
        setLightOpacity(0);
        setHardness(2.0F);
        setResistance(6.0F);
        setStepSound(soundMetalFootstep);
    }

    public static EnumFace front(int metadata) {
        return StructureRotation.values()[metadata & 3].rotate(EnumFace.NORTH);
    }

    @Override
    public TileEntity createNewTileEntity(World world) {
        return new KineticFlywheelTile();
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
        return front(metadata).getNormal();
    }

    @Override
    public boolean isValidMetadata(int metadata) {
        return metadata >= 0 && metadata < 8;
    }

    @Override
    public int getBlockSubtypeUnchecked(int metadata) {
        return 0;
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player,
                                    EnumFace face, float hitX, float hitY, float hitZ) {
        if (player.getHeldItemStack() != null) return false;
        if (!world.isRemote
                && world.getBlockTileEntity(x, y, z) instanceof KineticFlywheelTile wheel) {
            wheel.interact(player);
        }
        return true;
    }
}
