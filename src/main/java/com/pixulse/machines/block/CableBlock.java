package com.pixulse.machines.block;

import com.pixulse.machines.machine.SolidFuelGeneratorStructure;
import com.pixulse.machines.register.MATEBlocks;
import com.pixulse.machines.register.MATEItems;
import net.minecraft.AxisAlignedBB;
import net.minecraft.Block;
import net.minecraft.BlockConstants;
import net.minecraft.Entity;
import net.minecraft.EntityPlayer;
import net.minecraft.EnumFace;
import net.minecraft.IBlockAccess;
import net.minecraft.ItemStack;
import net.minecraft.Material;
import net.minecraft.World;

public final class CableBlock extends Block {
    private static final EnumFace[] FACES = EnumFace.values();

    private final boolean insulated;

    public CableBlock(int id, boolean insulated) {
        super(id, Material.copper, new BlockConstants().setNeverHidesAdjacentFaces());
        this.insulated = insulated;
        setHardness(0.7F);
        setResistance(2.0F);
        setStepSound(insulated ? soundStoneFootstep : soundMetalFootstep);
    }

    @Override
    public boolean isStandardFormCube(boolean[] isStandardFormCube, int metadata) {
        return false;
    }

    public static boolean connectsTo(IBlockAccess world, int x, int y, int z, EnumFace face) {
        int nx = face.getNeighborX(x), ny = face.getNeighborY(y), nz = face.getNeighborZ(z);
        Block other = world.getBlock(nx, ny, nz);
        if (other instanceof CableBlock || other == MATEBlocks.industrialLamp || other == MATEBlocks.industrialLampLit) {
            return true;
        }
        if (other == MATEBlocks.powerOutlet) {
            int metadata = SolidFuelGeneratorStructure.outletFacing(world, nx, ny, nz);
            return metadata >= 0 && SolidFuelGeneratorStructure.front(metadata) == face;
        }
        return false;
    }

    @Override
    public Object getCollisionBounds(World world, int x, int y, int z, Entity entity) {
        double min = insulated ? 6.0 / 16.0 : 7.0 / 16.0;
        double max = 1.0 - min;
        AxisAlignedBB[] bounds = new AxisAlignedBB[FACES.length + 1];
        bounds[0] = AxisAlignedBB.getBoundingBoxFromPool(x, y, z, min, min, min, max, max, max);
        for (EnumFace face : FACES) {
            if (connectsTo(world, x, y, z, face)) {
                bounds[face.ordinal() + 1] = AxisAlignedBB.getBoundingBoxFromPool(x, y, z,
                        face.isWest() ? 0 : min, face.isBottom() ? 0 : min, face.isNorth() ? 0 : min,
                        face.isEast() ? 1 : max, face.isTop() ? 1 : max, face.isSouth() ? 1 : max);
            }
        }
        return bounds;
    }

    @Override
    public Object getRenderBounds(World world, int x, int y, int z, Entity entity) {
        return getCollisionBounds(world, x, y, z, entity);
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player,
                                    EnumFace face, float hitX, float hitY, float hitZ) {
        ItemStack held = player.getHeldItemStack();
        if (insulated || held == null || held.stackSize <= 0 || held.getItem() != MATEItems.ceramicInsulator
                || !player.canPlayerEdit(x, y, z, held)) {
            return false;
        }
        if (!world.isRemote && world.setBlock(x, y, z, MATEBlocks.insulatedCopperCable.blockID, 0, 3)
                && !player.inCreativeMode()) {
            player.inventory.decrStackSize(player.inventory.currentItem, 1);
        }
        return true;
    }
}
