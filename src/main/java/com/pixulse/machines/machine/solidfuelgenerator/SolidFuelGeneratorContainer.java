package com.pixulse.machines.machine.solidfuelgenerator;

import com.pixulse.machines.fluid.MATEFluid;
import moddedmite.rustedironcore.api.energy.RustedEnergyContainerSync;
import moddedmite.rustedironcore.api.energy.RustedEnergySyncTracker;
import net.minecraft.Container;
import net.minecraft.EntityPlayer;
import net.minecraft.ICrafting;
import net.minecraft.ItemStack;
import net.minecraft.Slot;
import com.pixulse.machines.machine.refinedoilgenerator.RefinedOilGeneratorTile;

public final class SolidFuelGeneratorContainer extends Container implements RustedEnergyContainerSync {
    private static final int FUEL_SLOT = 0;
    private static final int PLAYER_START = 1;
    private static final int PLAYER_END = 37;
    private static final int FUEL_STATE = 0;
    private static final int GENERATING = 1;
    private static final int HAS_FUEL = 2;
    private static final int STATE_BITS = 2;
    private static final int ENERGY_BUFFER = 0;

    private final SolidFuelGeneratorTile tile;
    private final RustedEnergySyncTracker energySync;
    private MATEFluid oilType;
    public MATEFluid oilType() { return oilType == null ? MATEFluid.REFINED_OIL : oilType; }
    private int lastFuelState = -1;
    private int inputLimit = SolidFuelGeneratorTile.FUEL_CAPACITY;
    private boolean hasFuel;
    private boolean generating;
    private int energy;
    private int capacity;
    private int oilAmount;
    private boolean wrongFluid;

    public boolean usesOil() { return tile instanceof RefinedOilGeneratorTile; }
    public int oilAmount() { return oilAmount; }
    public boolean wrongFluid() { return wrongFluid; }

    public SolidFuelGeneratorContainer(EntityPlayer player, SolidFuelGeneratorTile tile) {
        super(player);
        this.tile = tile;
        energySync = new RustedEnergySyncTracker().addStorage(ENERGY_BUFFER, tile.energyBuffer());
        if (!usesOil()) {
            addSlotToContainer(new Slot(tile.fuelInput(), FUEL_SLOT, 12, 38) {
                @Override
                public int getSlotStackLimit() {
                    return world.isRemote ? inputLimit : tile.fuelInputLimit();
                }

                @Override
                public boolean isItemValid(ItemStack stack) {
                    // MITE's number-key swap bypasses the slot limit. Cursor clicks and drags apply it.
                    return getSlotStackLimit() > 0 && SolidFuelGeneratorTile.isSolidFuel(stack)
                            && (stack == player.inventory.getItemStack() || stack.stackSize <= getSlotStackLimit());
                }
            });
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlotToContainer(new Slot(player.inventory, col + row * 9 + 9, 8 + col * 18, 95 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlotToContainer(new Slot(player.inventory, col, 8 + col * 18, 152));
        }
    }

    @Override
    public void detectAndSendChanges() {
        super.detectAndSendChanges();
        if (crafters.isEmpty()) {
            return;
        }
        int fuelState;
        if (tile instanceof RefinedOilGeneratorTile oil) {
            var tank = oil.fuelTank();
            int amount = tank == null ? 0 : tank.getAmount();
            MATEFluid type = amount > 0 ? tank.getFluid() : null;
            boolean wrong = type != null && !RefinedOilGeneratorTile.accepts(type);
            if (oilType != type) {
                oilType = type;
                for (Object viewer : crafters) {
                    ((ICrafting) viewer).sendProgressBarUpdate(this, 1, type == null ? -1 : type.ordinal());
                }
            }
            // Keep the 16,000 mB reading and run flag inside a signed short.
            fuelState = wrong ? -2 : (amount << 1) | (tile.isGenerating() ? GENERATING : 0);
        } else {
            fuelState = (tile.fuelInputLimit() << STATE_BITS) | (tile.isGenerating() ? GENERATING : 0)
                    | (tile.hasFuel() ? HAS_FUEL : 0);
        }
        if (lastFuelState != fuelState) {
            for (Object viewer : crafters) {
                ((ICrafting) viewer).sendProgressBarUpdate(this, FUEL_STATE, fuelState);
            }
            lastFuelState = fuelState;
        }
        energySync.detectAndSendChanges(this, crafters);
    }

    @Override
    public void updateProgressBar(int id, int value) {
        if (id == 1) oilType = MATEFluid.byOrdinal(value);
        if (id == FUEL_STATE) {
            if (usesOil()) {
                wrongFluid = (short) value == -2;
                oilAmount = wrongFluid ? 0 : (value & 0xFFFF) >>> 1;
                generating = (value & GENERATING) != 0;
                hasFuel = oilAmount > 0;
                return;
            }
            inputLimit = value >>> STATE_BITS;
            generating = (value & GENERATING) != 0;
            hasFuel = (value & HAS_FUEL) != 0;
        }
    }

    @Override
    public void ric$onRustedEnergySync(int slotId, int energy, int capacity) {
        if (slotId == ENERGY_BUFFER) {
            this.energy = energy;
            this.capacity = capacity;
        }
    }

    public boolean hasFuel() {
        return hasFuel;
    }

    public boolean isGenerating() {
        return generating;
    }

    public int energy() {
        return energy;
    }

    public int capacity() {
        return capacity;
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return world.isRemote || tile.canUseGui(player);
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        Slot source = getSlot(index);
        if (!source.getHasStack()) {
            return null;
        }
        ItemStack stack = source.getStack();
        ItemStack original = stack.copy();
        if (usesOil()) {
            if (!mergeItemStack(stack, index < 27 ? 27 : 0, index < 27 ? 36 : 27, false)) return null;
        } else if (index == FUEL_SLOT) {
            if (!mergeItemStack(stack, PLAYER_START, PLAYER_END, true)) {
                return null;
            }
        } else {
            Slot fuel = getSlot(FUEL_SLOT);
            if (!SolidFuelGeneratorTile.isSolidFuel(stack)) {
                return null;
            }
            ItemStack stored = fuel.getStack();
            if (stored != null && (!stack.isStackable() || !ItemStack.areItemStacksEqual(stack, stored, true))) {
                return null;
            }
            int limit = Math.min(fuel.getSlotStackLimit(), stack.getMaxStackSize());
            int moved = Math.min(stack.stackSize, limit - (stored == null ? 0 : stored.stackSize));
            if (moved <= 0) {
                return null;
            }
            ItemStack added = stack.splitStack(moved);
            if (stored != null) {
                added.stackSize += stored.stackSize;
            }
            fuel.putStack(added);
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
