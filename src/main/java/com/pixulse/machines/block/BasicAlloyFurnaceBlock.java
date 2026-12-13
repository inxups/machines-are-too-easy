package com.pixulse.machines.block;

import com.pixulse.machines.machine.basicalloyfurnace.BasicAlloyFurnaceTile;
import com.pixulse.machines.network.MATENetwork;
import com.pixulse.machines.register.MATEBlocks;
import moddedmite.rustedironcore.api.multiblock.StructureRotation;
import net.minecraft.BlockConstants;
import net.minecraft.Entity;
import net.minecraft.EntityPlayer;
import net.minecraft.EnumDirection;
import net.minecraft.EnumFace;
import net.minecraft.EnumParticle;
import net.minecraft.ItemStack;
import net.minecraft.Material;
import net.minecraft.ServerPlayer;
import net.minecraft.TileEntity;
import net.minecraft.World;

import java.util.List;
import java.util.Random;

public final class BasicAlloyFurnaceBlock extends MachineBlock {
    public static final int LIT = 4;
    private static final List<StructureRotation> ROTATIONS = List.of(StructureRotation.values());

    public BasicAlloyFurnaceBlock(int id) {
        super(id, Material.stone, new BlockConstants().setNeverHidesAdjacentFaces());
        setHardness(3.5F);
        setResistance(10.0F);
        setLightOpacity(0);
        setStepSound(soundMetalFootstep);
    }

    @Override
    public TileEntity createNewTileEntity(World world) {
        return new BasicAlloyFurnaceTile();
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

    public static boolean isLit(int metadata) {
        return (metadata & LIT) != 0;
    }

    public static void setLit(World world, int x, int y, int z, boolean lit) {
        if (world.getBlockId(x, y, z) != MATEBlocks.basicAlloyFurnace.blockID) {
            return;
        }
        int old = world.getBlockMetadata(x, y, z);
        int next = (old & 3) | (lit ? LIT : 0);
        if (old != next) {
            world.setBlockMetadataWithNotify(x, y, z, next, 2);
        }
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
        if (!world.isRemote && player instanceof ServerPlayer serverPlayer
                && player.canPlayerEdit(x, y, z, player.getHeldItemStack())
                && world.getBlockTileEntity(x, y, z) instanceof BasicAlloyFurnaceTile tile) {
            MATENetwork.openBasicAlloyFurnace(serverPlayer, tile);
        }
        return true;
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, int oldId, int oldMetadata) {
        if (world.getBlockId(x, y, z) == oldId) {
            return;
        }
        if (!world.isRemote && world.getBlockTileEntity(x, y, z) instanceof BasicAlloyFurnaceTile tile) {
            tile.dropInventory();
        }
        super.breakBlock(world, x, y, z, oldId, oldMetadata);
    }

    @Override
    public void randomDisplayTick(World world, int x, int y, int z, Random rand) {
        int metadata = world.getBlockMetadata(x, y, z);
        if (!isLit(metadata)) {
            return;
        }
        EnumFace facing = front(metadata);
        double fx = x + 0.5D;
        double fy = y + 0.20D + rand.nextDouble() * 0.14D;
        double fz = z + 0.5D;
        double offset = 0.48D;
        double jitter = (rand.nextDouble() - 0.5D) * 0.36D;
        int dx = facing.getNeighborX(0);
        int dz = facing.getNeighborZ(0);
        double px = dx == 0 ? fx + jitter : fx + dx * offset;
        double pz = dz == 0 ? fz + jitter : fz + dz * offset;
        world.spawnParticle(EnumParticle.smoke, px, fy, pz, 0.0D, 0.0D, 0.0D);
        world.spawnParticle(EnumParticle.flame, px, fy, pz, 0.0D, 0.0D, 0.0D);
        if (rand.nextInt(3) == 0) {
            double sx = fx + (rand.nextDouble() - 0.5D) * 0.28D;
            double sz = fz + (rand.nextDouble() - 0.5D) * 0.28D;
            world.spawnParticle(EnumParticle.smoke, sx, y + 1.02D, sz, 0.0D, 0.02D, 0.0D);
        }
    }
}
