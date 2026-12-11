package com.pixulse.machines.fluid;

/**
 * One fluid column backed by two independently saved tanks.
 */
public record JoinedFluidTanks(FluidTank lower, FluidTank upper) implements FluidStorage {
    public boolean canJoin() {
        return lower.isEmpty() || upper.isEmpty() || lower.getFluid() == upper.getFluid();
    }

    public void settle() {
        MATEFluid fluid = upper.getFluid();
        int moved = upper.drain(lower.getSpace(), false);
        lower.fill(fluid, moved, false);
    }

    @Override
    public MATEFluid getFluid() {
        return lower.isEmpty() ? upper.getFluid() : lower.getFluid();
    }

    @Override
    public int getAmount() {
        return lower.getAmount() + upper.getAmount();
    }

    @Override
    public int getCapacity() {
        return lower.getCapacity() + upper.getCapacity();
    }

    @Override
    public int fill(MATEFluid fluid, int amount, boolean simulate) {
        if (!isEmpty() && getFluid() != fluid) {
            return 0;
        }
        int filled = lower.fill(fluid, amount, simulate);
        return filled + upper.fill(fluid, amount - filled, simulate);
    }

    @Override
    public int drain(int amount, boolean simulate) {
        int drained = upper.drain(amount, simulate);
        return drained + lower.drain(amount - drained, simulate);
    }
}
