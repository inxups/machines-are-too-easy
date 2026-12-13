package com.pixulse.machines.machine.windmillrotor;

import net.minecraft.Container;
import net.minecraft.EntityPlayer;
import net.minecraft.ItemStack;
import net.minecraft.Slot;
import net.minecraft.TileEntity;

public class WindmillRotorContainer extends Container {
    private final TileEntity tile;

    public WindmillRotorContainer(EntityPlayer player, TileEntity tile) {
        this(player, tile, 0);
    }

    protected WindmillRotorContainer(EntityPlayer player, TileEntity tile, int inventoryOffset) {
        super(player);
        this.tile = tile;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlotToContainer(new Slot(player.inventory, col + row * 9 + 9, 8 + col * 18, 95 + inventoryOffset + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlotToContainer(new Slot(player.inventory, col, 8 + col * 18, 152 + inventoryOffset));
        }
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return world.isRemote || (!tile.isInvalid() && player.worldObj == tile.getWorldObj()
                && world.getBlockTileEntity(tile.xCoord, tile.yCoord, tile.zCoord) == tile
                && player.getDistanceSq(tile.xCoord + 0.5D, tile.yCoord + 0.5D, tile.zCoord + 0.5D) <= 64.0D
                && player.canPlayerEdit(tile.xCoord, tile.yCoord, tile.zCoord, player.getHeldItemStack()));
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        Slot source = getSlot(index);
        if (!source.getHasStack()) {
            return null;
        }
        ItemStack stack = source.getStack();
        ItemStack original = stack.copy();
        if (!mergeItemStack(stack, index < 27 ? 27 : 0, index < 27 ? 36 : 27, false)) {
            return null;
        }
        if (stack.stackSize == 0) {
            source.putStack(null);
        } else {
            source.onSlotChanged();
        }
        source.onPickupFromSlot(player, stack);
        return original;
    }
}
