package com.pixulse.machines.block;

import com.pixulse.machines.fluid.FluidBuckets;
import com.pixulse.machines.fluid.FluidTank;
import com.pixulse.machines.fluid.MATEFluid;
import com.pixulse.machines.machine.FluidTankTile;
import com.pixulse.machines.register.MATEMaterials;
import net.minecraft.BlockConstants;
import net.minecraft.ChatMessageComponent;
import net.minecraft.EntityPlayer;
import net.minecraft.EnumFace;
import net.minecraft.ItemStack;
import net.minecraft.ServerPlayer;
import net.minecraft.TileEntity;
import net.minecraft.World;

public final class FluidTankBlock extends MachineBlock {
    public FluidTankBlock(int id) {
        super(id, MATEMaterials.KINETIC_MITHRIL, new BlockConstants().setNeverHidesAdjacentFaces());
        setHardness(3.5F);
        setResistance(10.0F);
        setLightOpacity(0);
        setStepSound(soundMetalFootstep);
    }

    @Override
    public TileEntity createNewTileEntity(World world) {
        return new FluidTankTile();
    }

    @Override
    public boolean isStandardFormCube(boolean[] cache, int metadata) {
        return false;
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player,
                                    EnumFace face, float hitX, float hitY, float hitZ) {
        ItemStack held = player.getHeldItemStack();
        if (held != null && !FluidBuckets.isSupportedBucket(held)) {
            return false;
        }
        if (!world.isRemote && player instanceof ServerPlayer serverPlayer
                && world.getBlockTileEntity(x, y, z) instanceof FluidTankTile tile) {
            FluidTank tank = tile.tank();
            if (held != null && player.canPlayerEdit(x, y, z, held)) {
                exchangeBucket(player, held, tank);
            }
            MATEFluid fluid = tank.getFluid();
            serverPlayer.sendChatToPlayer(fluid == null
                    ? ChatMessageComponent.createFromTranslationWithSubstitutions(
                            "mate.gui.fluid_empty", tank.getCapacity())
                    : ChatMessageComponent.createFromTranslationWithSubstitutions("mate.gui.fluid",
                            ChatMessageComponent.createFromTranslationKey(fluid.translationKey()),
                            tank.getAmount(), tank.getCapacity()));
        }
        return true;
    }

    private static void exchangeBucket(EntityPlayer player, ItemStack held, FluidTank tank) {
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
