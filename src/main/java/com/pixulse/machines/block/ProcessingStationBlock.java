package com.pixulse.machines.block;

import com.pixulse.machines.machine.processingstation.ProcessingStationTile;
import com.pixulse.machines.network.MATENetwork;
import moddedmite.rustedironcore.api.multiblock.StructureRotation;
import net.minecraft.BlockConstants;
import net.minecraft.Entity;
import net.minecraft.EntityPlayer;
import net.minecraft.EnumDirection;
import net.minecraft.EnumFace;
import net.minecraft.ItemStack;
import net.minecraft.Material;
import net.minecraft.ServerPlayer;
import net.minecraft.TileEntity;
import net.minecraft.World;

import java.util.List;

public final class ProcessingStationBlock extends MachineBlock {
    private static final List<StructureRotation> ROTATIONS = List.of(StructureRotation.values());

    public ProcessingStationBlock(int id) {
        super(id, Material.iron, new BlockConstants().setNeverHidesAdjacentFaces());
        setHardness(3.5F);
        setResistance(10.0F);
        setLightOpacity(0);
        setStepSound(soundWoodFootstep);
    }

    @Override
    public TileEntity createNewTileEntity(World world) {
        return new ProcessingStationTile();
    }

    @Override
    public int getMetadataForPlacement(World world, int x, int y, int z, ItemStack stack, Entity placer,
                                       EnumFace face, float hitX, float hitY, float hitZ) {
        EnumFace facing = placer == null ? EnumFace.NORTH
                : EnumFace.valueOf(placer.getDirectionFromYaw().name()).getOpposite();
        return StructureRotation.fromHorizontalFace(facing).ordinal();
    }

    public static EnumFace front(int metadata) {
        return ROTATIONS.get(metadata & 3).rotate(EnumFace.NORTH);
    }

    @Override
    public EnumDirection getDirectionFacing(int metadata) {
        return front(metadata).getNormal();
    }

    @Override
    public boolean isValidMetadata(int metadata) {
        return metadata >= 0 && metadata < 4;
    }

    @Override
    public int getBlockSubtypeUnchecked(int metadata) {
        return 0;
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player,
                                    EnumFace face, float hitX, float hitY, float hitZ) {
        if (!world.isRemote && player instanceof ServerPlayer serverPlayer
                && player.canPlayerEdit(x, y, z, player.getHeldItemStack())
                && world.getBlockTileEntity(x, y, z) instanceof ProcessingStationTile tile) {
            MATENetwork.openProcessingStation(serverPlayer, tile);
        }
        return true;
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, int oldId, int oldMetadata) {
        if (world.getBlockId(x, y, z) == oldId) {
            return;
        }
        if (!world.isRemote && world.getBlockTileEntity(x, y, z) instanceof ProcessingStationTile tile) {
            tile.dropInventory();
        }
        super.breakBlock(world, x, y, z, oldId, oldMetadata);
    }
}
