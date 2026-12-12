package com.pixulse.machines.pipe;

import com.pixulse.machines.block.PipeBlock;
import com.pixulse.machines.fluid.FluidStorage;
import com.pixulse.machines.pipe.PipeNetworks.Port;
import moddedmite.rustedironcore.api.energy.RustedEnergy;
import net.minecraft.IInventory;
import net.minecraft.ISidedInventory;
import net.minecraft.ItemStack;
import net.minecraft.TileEntity;
import net.minecraft.World;

final class PipeTransfer {
    private PipeTransfer() {
    }

    static int move(World world, PipeBlock.Medium medium, Port source, Port target, int limit) {
        if (!PipeNetworks.loaded(world, source.pos) || !PipeNetworks.loaded(world, target.pos)) {
            return 0;
        }
        if (medium == PipeBlock.Medium.ENERGY) {
            var output = RustedEnergy.find(world, source.pos.x(), source.pos.y(), source.pos.z(), source.side);
            if (output == null || !output.canExtract() || output.isEmpty()) {
                return 0;
            }
            var input = RustedEnergy.find(world, target.pos.x(), target.pos.y(), target.pos.z(), target.side);
            return RustedEnergy.move(output, input, limit);
        }
        TileEntity output = tile(world, source);
        TileEntity input = tile(world, target);
        if (output == null || input == null || output == input || output.isInvalid() || input.isInvalid()) {
            return 0;
        }
        return switch (medium) {
            case ITEM -> output instanceof IInventory from && input instanceof IInventory to
                    ? moveItems(from, source.side.ordinal(), to, target.side.ordinal(), limit) : 0;
            case FLUID -> output instanceof PipeFluidProvider from && input instanceof PipeFluidProvider to
                    ? moveFluid(from.getPipeTank(source.side, true), to.getPipeTank(target.side, false), to, limit) : 0;
            case ENERGY -> throw new AssertionError(medium);
        };
    }

    private static TileEntity tile(World world, Port port) {
        return world.getBlockTileEntity(port.pos.x(), port.pos.y(), port.pos.z());
    }

    private static int moveFluid(FluidStorage output, FluidStorage input, PipeFluidProvider target, int limit) {
        if (output == null || input == null || output == input || output.isEmpty()) {
            return 0;
        }
        var fluid = output.getFluid();
        if (!target.acceptsPipeFluid(fluid)) return 0;
        int amount = input.fill(fluid, output.drain(fluid, limit, true), true);
        if (amount == 0) {
            return 0;
        }
        return input.fill(fluid, output.drain(fluid, amount, false), false);
    }

    private static int moveItems(IInventory output, int outSide, IInventory input, int inSide, int limit) {
        int[] outputSlots = sidedSlots(output, outSide);
        int[] inputSlots = sidedSlots(input, inSide);
        int sourceCount = outputSlots == null ? output.getSizeInventory() : outputSlots.length;
        int targetCount = inputSlots == null ? input.getSizeInventory() : inputSlots.length;
        for (int i = 0; i < sourceCount; i++) {
            int source = outputSlots == null ? i : outputSlots[i];
            ItemStack stack = output.getStackInSlot(source);
            if (stack == null || stack.stackSize <= 0 || (output instanceof ISidedInventory sided
                    && !sided.canExtractItem(source, stack, outSide))) {
                continue;
            }
            for (int j = 0; j < targetCount; j++) {
                int target = inputSlots == null ? j : inputSlots[j];
                if (!input.isItemValidForSlot(target, stack) || (input instanceof ISidedInventory sided
                        && !sided.canInsertItem(target, stack, inSide))) {
                    continue;
                }
                ItemStack existing = input.getStackInSlot(target);
                if (existing != null && !matches(existing, stack)) {
                    continue;
                }
                int space = Math.min(input.getInventoryStackLimit(), stack.getMaxStackSize())
                        - (existing == null ? 0 : existing.stackSize);
                int count = Math.min(limit, Math.min(space, stack.stackSize));
                if (count <= 0) {
                    continue;
                }
                ItemStack removed = output.decrStackSize(source, count);
                if (removed == null || removed.stackSize <= 0) {
                    return 0;
                }
                int moved = removed.stackSize;
                if (existing != null) {
                    removed.stackSize += existing.stackSize;
                }
                input.setInventorySlotContents(target, removed);
                output.onInventoryChanged();
                input.onInventoryChanged();
                return moved;
            }
        }
        return 0;
    }

    private static int[] sidedSlots(IInventory inventory, int side) {
        return inventory instanceof ISidedInventory sided ? sided.getAccessibleSlotsFromSide(side) : null;
    }

    private static boolean matches(ItemStack existing, ItemStack stack) {
        return existing.isStackable() && stack.isStackable()
                && ItemStack.areItemStacksEqual(existing, stack, true);
    }
}
