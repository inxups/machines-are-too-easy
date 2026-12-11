package com.pixulse.machines.fluid;

import net.minecraft.NBTTagCompound;

/**
 * Single-fluid tank with NBT persistence and change notification.
 */
public final class FluidTank implements FluidStorage {
    private static final String KEY_FLUID = "Fluid";
    private static final String KEY_AMOUNT = "FluidAmount";

    private final int capacity;
    private final Runnable onChanged;
    private final MATEFluid acceptedFluid;
    private MATEFluid fluid;
    private int amount;

    public FluidTank(int capacity, Runnable onChanged) {
        this(capacity, onChanged, null);
    }

    public FluidTank(int capacity, Runnable onChanged, MATEFluid acceptedFluid) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("capacity must be positive: " + capacity);
        }
        this.capacity = capacity;
        this.onChanged = onChanged;
        this.acceptedFluid = acceptedFluid;
    }

    public MATEFluid getFluid() {
        return fluid;
    }

    public int getAmount() {
        return amount;
    }

    public int getCapacity() {
        return capacity;
    }

    public int getSpace() {
        return Math.max(0, capacity - amount);
    }

    public void clear() {
        if (fluid == null && amount == 0) {
            return;
        }
        fluid = null;
        amount = 0;
        notifyChanged();
    }

    public int fill(MATEFluid resource, int maxFill, boolean simulate) {
        if (resource == null || maxFill <= 0 || (acceptedFluid != null && resource != acceptedFluid)) {
            return 0;
        }
        if (!isEmpty() && fluid != resource) {
            return 0;
        }
        int accepted = Math.min(maxFill, getSpace());
        if (!simulate && accepted > 0) {
            fluid = resource;
            amount += accepted;
            notifyChanged();
        }
        return accepted;
    }

    public int drain(int maxDrain, boolean simulate) {
        if (isEmpty() || maxDrain <= 0) {
            return 0;
        }
        int drained = Math.min(amount, maxDrain);
        if (!simulate && drained > 0) {
            amount -= drained;
            if (amount <= 0) {
                amount = 0;
                fluid = null;
            }
            notifyChanged();
        }
        return drained;
    }

    public void writeToNBT(NBTTagCompound tag) {
        if (isEmpty()) {
            tag.removeTag(KEY_FLUID);
            tag.removeTag(KEY_AMOUNT);
            return;
        }
        tag.setString(KEY_FLUID, fluid.id());
        tag.setInteger(KEY_AMOUNT, amount);
    }

    public void readFromNBT(NBTTagCompound tag) {
        MATEFluid loaded = tag.hasKey(KEY_FLUID) ? MATEFluid.byId(tag.getString(KEY_FLUID)) : null;
        int loadedAmount = Math.max(0, Math.min(capacity, tag.getInteger(KEY_AMOUNT)));
        if (loaded == null || loadedAmount <= 0 || (acceptedFluid != null && loaded != acceptedFluid)) {
            fluid = null;
            amount = 0;
        } else {
            fluid = loaded;
            amount = loadedAmount;
        }
    }

    private void notifyChanged() {
        if (onChanged != null) {
            onChanged.run();
        }
    }
}
