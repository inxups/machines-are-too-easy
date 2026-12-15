package com.pixulse.machines.pipe;

import com.pixulse.machines.machine.energy.StoragePort;
import com.pixulse.machines.machine.energy.VoltageInput;

import com.pixulse.machines.block.PipeBlock;
import com.pixulse.machines.machine.assembler.AssemblerTile;
import com.pixulse.machines.fluid.FluidStorage;
import com.pixulse.machines.pipe.PipeNetworks.Port;
import moddedmite.rustedironcore.api.energy.RustedEnergy;
import net.minecraft.IInventory;
import net.minecraft.ISidedInventory;
import net.minecraft.ItemStack;
import net.minecraft.TileEntity;
import net.minecraft.World;

public final class PipeTransfer {
    public static void freight(AssemblerTile silo, IInventory cart, boolean load) {
        if (load) moveItems(silo, 0, cart, 1, 16, PortFilter.OPEN, PortFilter.OPEN);
        else moveItems(cart, 0, silo, 1, 16, PortFilter.OPEN, PortFilter.OPEN);
    }

    private PipeTransfer() {
    }

    static int move(World world, PipeBlock pipe, Port source, Port target, int limit) {
        var medium = pipe.medium();
        if (!PipeNetworks.loaded(world, source.pos) || !PipeNetworks.loaded(world, target.pos)) {
            return 0;
        }
        if (medium == PipeBlock.Medium.ENERGY) {
            var output = RustedEnergy.find(world, source.pos.x(), source.pos.y(), source.pos.z(), source.side);
            if (output == null || !output.canExtract()) {
                return 0;
            }
            var input = RustedEnergy.find(world, target.pos.x(), target.pos.y(), target.pos.z(), target.side);
            input = VoltageInput.resolve(output, input, pipe.insulation());
            if (!com.pixulse.machines.machine.energy.PowerUnit.prepare(output, input, limit, world.getTotalWorldTime())
                    || output.isEmpty()) return 0;
            source.voltage = VoltageInput.delivered(output, pipe.insulation());
            source.bank = StoragePort.bankOf(output) != null;
            target.bank = StoragePort.bankOf(input) != null;
            return RustedEnergy.move(output, input, limit);
        }
        TileEntity output = tile(world, source);
        TileEntity input = tile(world, target);
        if (output == null || input == null || output == input || output.isInvalid() || input.isInvalid()) {
            return 0;
        }
        return switch (medium) {
            case ITEM -> output instanceof IInventory from && input instanceof IInventory to
                    ? moveItems(from, source.side.ordinal(), to, target.side.ordinal(), limit, source.filter, target.filter) : 0;
            case FLUID -> output instanceof PipeFluidProvider from && input instanceof PipeFluidProvider to
                    ? moveFluid(from.getPipeTank(source.side, true), to.getPipeTank(target.side, false), to, limit, source.filter, target.filter) : 0;
            case ENERGY -> throw new AssertionError(medium);
        };
    }

    private static TileEntity tile(World world, Port port) {
        return world.getBlockTileEntity(port.pos.x(), port.pos.y(), port.pos.z());
    }

    private static int moveFluid(FluidStorage output, FluidStorage input, PipeFluidProvider target, int limit,
                                 PortFilter from, PortFilter to) {
        if (output == null || input == null || output == input || output.isEmpty()) {
            return 0;
        }
        var fluid = output.getFluid();
        if (!from.accepts(fluid) || !to.accepts(fluid)) return 0;
        limit = Math.min(limit, output.getAmount() - from.stock());
        limit = Math.min(limit, target.pipeFluidRoom(fluid));
        if (to.stock() > 0) limit = Math.min(limit, to.stock() - input.getAmount());
        if (limit <= 0) return 0;
        int amount = input.fill(fluid, output.drain(fluid, limit, true), true);
        if (amount == 0) {
            return 0;
        }
        return input.fill(fluid, output.drain(fluid, amount, false), false);
    }

    private static int moveItems(IInventory output, int outSide, IInventory input, int inSide, int limit,
                                 PortFilter from, PortFilter to) {
        int[] outputSlots = sidedSlots(output, outSide);
        int[] inputSlots = sidedSlots(input, inSide);
        limit = Math.min(limit, to.room(input, inputSlots));
        if (limit <= 0) return 0;
        int sourceCount = outputSlots == null ? output.getSizeInventory() : outputSlots.length;
        if (from.stock() > 0) {
            int excess = -from.stock();
            for (int k = 0; k < sourceCount; k++) {
                ItemStack stack = output.getStackInSlot(outputSlots == null ? k : outputSlots[k]);
                if (stack != null && from.accepts(stack)) excess += stack.stackSize;
            }
            limit = Math.min(limit, excess);
            if (limit <= 0) return 0;
        }
        int targetCount = inputSlots == null ? input.getSizeInventory() : inputSlots.length;
        for (int i = 0; i < sourceCount; i++) {
            int source = outputSlots == null ? i : outputSlots[i];
            ItemStack stack = output.getStackInSlot(source);
            if (stack == null || stack.stackSize <= 0 || !from.accepts(stack) || !to.accepts(stack)
                    || (output instanceof ISidedInventory sided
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
                if (input instanceof AssemblerTile tile) space = Math.min(space, tile.pipeItemRoom(target, stack));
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
