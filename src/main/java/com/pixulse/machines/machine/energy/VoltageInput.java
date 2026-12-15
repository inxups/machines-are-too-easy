package com.pixulse.machines.machine.energy;

import moddedmite.rustedironcore.api.energy.RustedEnergyStorage;

/**
 * RIC carries RE, not line voltage. Expose a read-only facade for rated loads.
 * Only the pipe transfer that knows both the producer and the cable can open it.
 */
public record VoltageInput(RustedEnergyStorage sink, int required) implements RustedEnergyStorage {
    public static int delivered(RustedEnergyStorage source, int insulation) {
        return Math.min(source instanceof PowerUnit.Port port ? port.voltage() : 128, insulation);
    }

    public static RustedEnergyStorage resolve(RustedEnergyStorage source, RustedEnergyStorage target, int insulation) {
        if (!(target instanceof VoltageInput gate)) return target;
        return delivered(source, insulation) >= gate.required ? gate.sink : null;
    }

    @Override public int getEnergyStored() { return sink.getEnergyStored(); }
    @Override public int getMaxEnergyStored() { return sink.getMaxEnergyStored(); }
    @Override public boolean canReceive() { return sink.canReceive(); }
    @Override public boolean canExtract() { return false; }
    @Override public int receiveEnergy(int amount, boolean simulate) { return 0; }
    @Override public int extractEnergy(int amount, boolean simulate) { return 0; }
}
