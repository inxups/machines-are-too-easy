package com.pixulse.machines.machine.gravitic.hatch;

import com.pixulse.machines.fluid.FluidBuckets;
import com.pixulse.machines.fluid.FluidStorage;
import com.pixulse.machines.fluid.MATEFluid;
import net.minecraft.BlockConstants;
import net.minecraft.BlockContainer;
import net.minecraft.EntityPlayer;
import net.minecraft.EnumFace;
import net.minecraft.ItemStack;
import net.minecraft.Material;
import net.minecraft.TileEntity;
import net.minecraft.World;
import com.pixulse.machines.machine.gravitic.collapser.GraviticCollapserStructure;

public final class GraviticFluidHatchBlock extends BlockContainer {
    public GraviticFluidHatchBlock(int id) {
        super(id, Material.iron, new BlockConstants().setNeverHidesAdjacentFaces());
        setHardness(4.0F);
        setResistance(15.0F);
        setLightOpacity(0);
        setStepSound(soundMetalFootstep);
    }

    @Override
    public boolean isStandardFormCube(boolean[] cache, int metadata) {
        return false;
    }

    @Override
    public TileEntity createNewTileEntity(World world) {
        return new GraviticFluidHatchTile();
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player,
                                    EnumFace face, float hitX, float hitY, float hitZ) {
        ItemStack held = player.getHeldItemStack();
        if (!player.canPlayerEdit(x, y, z, held)) {
            return false;
        }
        if (FluidBuckets.isSupportedBucket(held)) {
            if (!world.isRemote && world.getBlockTileEntity(x, y, z) instanceof GraviticFluidHatchTile hatch) {
                MATEFluid incoming = FluidBuckets.getFluid(held);
                if (incoming != null && !hatch.acceptsPipeFluid(incoming)) {
                    return false;
                }
                exchangeBucket(player, held, hatch.tank());
            }
            return true;
        }
        if (world.isRemote) {
            return GraviticCollapserStructure.isFormedPart(world, x, y, z, this);
        }
        return GraviticCollapserStructure.activateFormedPart(world, x, y, z, this, player);
    }

    private static void exchangeBucket(EntityPlayer player, ItemStack held, FluidStorage tank) {
        int volume = FluidBuckets.BUCKET_VOLUME;
        MATEFluid incoming = FluidBuckets.getFluid(held);
        ItemStack result;
        if (incoming != null) {
            result = FluidBuckets.drainBucket(held);
            if (result == null || tank.fill(incoming, volume, true) != volume) {
                return;
            }
            tank.fill(incoming, volume, false);
        } else {
            result = FluidBuckets.fillBucket(held, tank.getFluid());
            if (result == null || tank.drain(volume, true) != volume) {
                return;
            }
            tank.drain(volume, false);
        }

        int slot = player.inventory.currentItem;
        if (held.stackSize == 1) {
            player.inventory.setInventorySlotContents(slot, result);
        } else {
            ItemStack remaining = held.copy();
            remaining.stackSize--;
            player.inventory.setInventorySlotContents(slot, remaining);
            player.inventory.addItemStackToInventoryOrDropIt(result);
        }
    }
}
