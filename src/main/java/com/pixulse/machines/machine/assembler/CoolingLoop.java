package com.pixulse.machines.machine.assembler;

import com.pixulse.machines.fluid.FluidTank;
import com.pixulse.machines.machine.fluidtank.FluidTankTile;
import moddedmite.rustedironcore.api.energy.SimpleRustedEnergyStorage;
import moddedmite.rustedironcore.api.multiblock.MultiblockTracker;
import net.minecraft.NBTTagCompound;

import static com.pixulse.machines.fluid.MATEFluid.*;
import static com.pixulse.machines.register.IndustrialMachine.GAS_TURBINE;

/** The two service tanks are below the controller, independent of process inputs and product tanks. */
final class CoolingLoop {
    static final int STARTER_CAPACITY = 6400;
    private final AssemblerTile tile;
    final SimpleRustedEnergyStorage starter;
    int heat, idle, alarm;
    private boolean spinning, skip;
    // Cooling debt in twentieths of a millibucket survives recipe changes and reloads.
    private int debt;
    int rate;

    void select(String recipe) {
        rate = switch (tile.industrialMachine()) {
            case GAS_TURBINE -> 100;
            case ARC_FURNACE -> "diamond".equals(recipe) ? 400 : 200;
            default -> 50;
        };
    }

    CoolingLoop(AssemblerTile tile, Runnable changed) {
        this.tile = tile;
        select("");
        starter = new SimpleRustedEnergyStorage(STARTER_CAPACITY, 128, 0, 0, changed);
    }

    private FluidTank tank(int depth) {
        var world = tile.getWorldObj();
        int x = tile.xCoord, y = tile.yCoord - depth, z = tile.zCoord;
        if (world == null || y < 0 || !world.blockExists(x, y, z)
                || !(world.getBlockTileEntity(x, y, z) instanceof FluidTankTile port) || port.isInvalid()) return null;
        for (var ignored : MultiblockTracker.findAt(world, x, y, z)) return null;
        return port.tank();
    }

    private boolean exchange(int amount, boolean simulate) {
        var supply = tank(1);
        var drain = tank(2);
        if (supply == null || drain == null || supply.drain(LOOP_WATER, amount, true) != amount
                || drain.fill(HOT_RETURN, amount, true) != amount) return false;
        if (!simulate) {
            supply.drain(amount, false);
            drain.fill(HOT_RETURN, amount, false);
        }
        return true;
    }

    private boolean restarted;

    boolean connected() { return exchange(rate, true); }

    void completed() {
        if (restarted) {
            tile.recordActivity("restart");
            restarted = false;
        }
    }

    boolean ready(boolean requested) {
        alarm = 0;
        if (heat >= 20) {
            int amount = debt / heat;
            if (exchange(amount, false)) {
                heat -= 20;
                debt -= amount * 20;
            }
        }
        if (!requested) return true;
        if (heat >= 160) { alarm = 3; return false; }
        if (heat >= 80) {
            alarm = 2;
            skip = !skip;
            if (skip) return false;
        }
        if (tile.industrialMachine() == GAS_TURBINE && !spinning) {
            if (!exchange(rate, true)) { alarm = 1; return false; }
            if (starter.extractEnergyInternal(STARTER_CAPACITY, true) != STARTER_CAPACITY) { alarm = 4; return false; }
            starter.extractEnergyInternal(STARTER_CAPACITY, false);
            restarted = idle >= 200;
            spinning = true;
        }
        return true;
    }

    void advance(boolean running) {
        if (running) { heat++; debt += rate; idle = 0; }
        else if (spinning && ++idle >= 200) spinning = false;
    }

    void save(NBTTagCompound tag) {
        var n = new NBTTagCompound();
        n.setInteger("Heat", heat);
        n.setInteger("Debt", debt);
        n.setInteger("Idle", idle);
        n.setBoolean("Spinning", spinning);
        n.setBoolean("Restarted", restarted);
        starter.writeToNBT(n);
        tag.setTag("CoolingLoop", n);
    }

    void load(NBTTagCompound tag) {
        if (!tag.hasKey("CoolingLoop")) return;
        var n = tag.getCompoundTag("CoolingLoop");
        heat = Math.max(0, Math.min(160, n.getInteger("Heat")));
        debt = n.hasKey("Debt") ? Math.max(50 * heat, Math.min(400 * heat + 19, n.getInteger("Debt"))) : heat * 50;
        idle = Math.max(0, Math.min(200, n.getInteger("Idle")));
        spinning = n.getBoolean("Spinning") && idle < 200;
        restarted = spinning && n.getBoolean("Restarted");
        starter.readFromNBT(n);
    }
}
