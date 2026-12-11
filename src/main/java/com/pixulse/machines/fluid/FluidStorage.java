package com.pixulse.machines.fluid;

public interface FluidStorage {
    MATEFluid getFluid();

    int getAmount();

    int getCapacity();

    int fill(MATEFluid fluid, int amount, boolean simulate);

    int drain(int amount, boolean simulate);

    default boolean isEmpty() {
        return getAmount() == 0;
    }

    default int drain(MATEFluid expected, int amount, boolean simulate) {
        return expected != null && expected == getFluid() ? drain(amount, simulate) : 0;
    }
}
