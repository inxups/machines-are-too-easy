package com.pixulse.machines.pipe;

import com.pixulse.machines.register.IndustrialMachine;

import com.pixulse.machines.machine.energy.StoragePort;
import com.pixulse.machines.machine.assembler.Warehouse;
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
        if (freightItems(silo, cart, load, 16) > 0) silo.recordActivity(load ? "load_cart" : "unload_cart");
    }

    public static int freightItems(AssemblerTile dock, IInventory cart, boolean load, int limit) {
        return load ? moveItems(dock, 0, cart, 1, limit, PortFilter.OPEN, PortFilter.OPEN)
                    : moveItems(cart, 0, dock, 1, limit, PortFilter.OPEN, PortFilter.OPEN);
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
            int delivered = RustedEnergy.move(output, input, limit);
            if (delivered > 0 && output instanceof com.pixulse.machines.machine.energy.PowerUnit.Port port)
                port.unit().delivered(source.voltage);
            return delivered;
        }
        TileEntity output = tile(world, source);
        TileEntity input = tile(world, target);
        if (output == null || input == null || output == input || output.isInvalid() || input.isInvalid()) {
            return 0;
        }
        int delivered = switch (medium) {
            case ITEM -> output instanceof IInventory from && input instanceof IInventory to
                    ? moveItems(from, source.controller == null ? source.side.ordinal() : 0,
                            to, target.controller == null ? target.side.ordinal() : 1,
                            limit, source.filter, target.filter) : 0;
            case FLUID -> output instanceof PipeFluidProvider from && input instanceof PipeFluidProvider to
                    ? moveFluid(from.getPipeTank(source.side, true), to.getPipeTank(target.side, false), to, limit, source.filter, target.filter) : 0;
            case ENERGY -> throw new AssertionError(medium);
        };
        if (delivered > 0) {
            if (output instanceof AssemblerTile a) {
                if (source.controller != null && medium == PipeBlock.Medium.ITEM) a.recordActivity("frame_out");
                if (a.industrialMachine() == IndustrialMachine.GAS_HOLDER) a.recordActivity("gas_out");
                if (a.industrialMachine() == IndustrialMachine.BULK_TANK) a.recordActivity("liquid_out");
                if (a.industrialMachine() == IndustrialMachine.RACK_WAREHOUSE) a.recordActivity("rack_pipe");
            }
            if (input instanceof AssemblerTile a) {
                if (target.controller != null)
                    a.recordActivity(medium == PipeBlock.Medium.ITEM ? "frame_in" : "frame_fluid");
                if (medium == PipeBlock.Medium.FLUID && source.filter.stock() > 0) a.receivedOverflow();
                if (a.industrialMachine() != null) switch (a.industrialMachine()) {
                    case GAS_HOLDER -> a.recordActivity("gas_in");
                    case BULK_TANK -> a.recordActivity("liquid_in");
                    case TANK_FARM -> a.recordActivity("farm");
                    case GAS_SPHERE -> a.recordActivity("sphere");
                    case CRYO_TANK -> a.recordActivity("cryo");
                    case RACK_WAREHOUSE -> a.recordActivity("rack_pipe");
                    case TOWER_SILO -> a.recordActivity("silo");
                    case AUTO_WAREHOUSE -> a.recordActivity("auto_warehouse");
                    default -> {}
                }
            }
            if (medium == PipeBlock.Medium.FLUID && target.filter.stock() > 0
                    && input instanceof PipeFluidProvider provider) {
                var tank = provider.getPipeTank(target.side, false);
                if (tank != null && tank.getAmount() == target.filter.stock()) {
                    target.refilled = target.filled;
                    target.filled = true;
                }
            }
        }
        return delivered;
    }

    private static TileEntity tile(World world, Port port) {
        var pos = port.controller;
        if (pos == null) return world.getBlockTileEntity(port.pos.x(), port.pos.y(), port.pos.z());
        if (!PipeNetworks.loaded(world, pos)) return null;
        var owner = world.getBlockTileEntity(pos.x(), pos.y(), pos.z());
        return owner instanceof AssemblerTile machine && machine.ownsProcessFrame(port.pos) ? machine : null;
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
        Warehouse src = output instanceof AssemblerTile a ? a.warehouse() : null;
        Warehouse dst = input instanceof AssemblerTile a ? a.warehouse() : null;
        if (src != null || dst != null)
            return warehouse(output, outSide, input, inSide, limit, from, to, src, dst);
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

    // A warehouse has no virtual vanilla slots. Only inspect a bounded number of distinct goods.
    private static int warehouse(IInventory output, int outSide, IInventory input, int inSide,
                                 int limit, PortFilter from, PortFilter to, Warehouse src, Warehouse dst) {
        if (src != null) limit = Math.min(limit, src.allowance());
        if (dst != null) limit = Math.min(limit, dst.allowance());
        if (limit <= 0) return 0;
        int[] outs = sidedSlots(output, outSide), ins = sidedSlots(input, inSide);
        int sources = src != null ? Math.min(src.stock.size(), 12) : outs == null ? output.getSizeInventory() : outs.length;
        int targets = dst != null ? 1 : ins == null ? input.getSizeInventory() : ins.length;
        if (from.stock() > 0) {
            int sum = 0;
            if (src != null) sum = src.stock.count(from.item(), from.subtype());
            else for (int i=0; i<sources; i++) {
                ItemStack s = output.getStackInSlot(outs == null ? i : outs[i]);
                if (s != null && from.accepts(s)) sum += s.stackSize;
            }
            limit = Math.min(limit, sum - from.stock());
        }
        if (dst == null) limit = Math.min(limit, to.room(input,ins));
        else if (to.stock() > 0) limit = Math.min(limit, to.stock() - dst.stock.count(to.item(),to.subtype()));
        if (limit <= 0) return 0;
        var filter = to.item() != 0 ? to : from;
        for (int i=0; i<sources; i++) {
            int pos = src != null || outs == null ? i : outs[i];
            var e = src == null ? null : src.stock.next(filter.item(),filter.subtype());
            if (src != null && e == null) return 0;
            if (e != null && e.available() <= 0) continue;
            var s = e == null ? output.getStackInSlot(pos) : e.preview();
            if (s == null || !from.accepts(s) || !to.accepts(s)
                    || src == null && output instanceof ISidedInventory a && !a.canExtractItem(pos,s,outSide)) continue;
            int n = Math.min(limit, e == null ? s.stackSize : Math.min(e.available(),s.getMaxStackSize()));
            if (n <= 0) continue;
            for (int j=0; j<targets; j++) {
                int slot = dst != null || ins == null ? j : ins[j];
                ItemStack existing = null;
                int space;
                if (dst != null) space = dst.stock.room(s);
                else {
                    if (!input.isItemValidForSlot(slot,s) || input instanceof ISidedInventory a && !a.canInsertItem(slot,s,inSide)) continue;
                    existing = input.getStackInSlot(slot);
                    if (existing != null && !matches(existing,s)) continue;
                    space = Math.min(input.getInventoryStackLimit(),s.getMaxStackSize()) - (existing == null ? 0 : existing.stackSize);
                    if (input instanceof AssemblerTile a) space = Math.min(space,a.pipeItemRoom(slot,s));
                }
                int count = Math.min(n,space);
                if (count < 1) continue;
                ItemStack moved = e == null ? output.decrStackSize(pos,count) : e.copy(count);
                if (moved == null || moved.stackSize < 1) return 0;
                count = moved.stackSize;
                if (src != null) { src.stock.take(e,count); src.charge(count); }
                else output.onInventoryChanged();
                if (dst != null) {
                    dst.deliver(moved, count, output);
                    dst.charge(count);
                } else {
                    if (existing != null) moved.stackSize += existing.stackSize;
                    input.setInventorySlotContents(slot,moved);
                    input.onInventoryChanged();
                }
                return count;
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
