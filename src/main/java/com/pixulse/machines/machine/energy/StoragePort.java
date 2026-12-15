package com.pixulse.machines.machine.energy;

import moddedmite.rustedironcore.api.energy.RustedEnergyStorage;

/** Links the different terminals of one energy store for metering and load shedding. */
public interface StoragePort extends RustedEnergyStorage {
    Object bank();

    static Object bankOf(RustedEnergyStorage endpoint) {
        if (endpoint instanceof VoltageInput gate) endpoint = gate.sink();
        return endpoint instanceof StoragePort port ? port.bank() : null;
    }
}
