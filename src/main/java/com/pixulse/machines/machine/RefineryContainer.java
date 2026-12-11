package com.pixulse.machines.machine;

import com.pixulse.machines.fluid.MATEFluid;
import moddedmite.rustedironcore.api.energy.RustedEnergyContainerSync;
import moddedmite.rustedironcore.api.energy.RustedEnergySyncTracker;
import net.minecraft.Container;
import net.minecraft.EntityPlayer;
import net.minecraft.ICrafting;
import net.minecraft.ItemStack;
import net.minecraft.Slot;

import java.util.Arrays;

public final class RefineryContainer extends Container implements RustedEnergyContainerSync {
    private static final int ENERGY_BUFFER = 0;
    private static final int PROGRESS = 0;
    private static final int FLUID_TYPE = 1;
    private static final int FLUID_AMOUNT = 2;
    private static final int FLUID_CAPACITY = 3;
    private static final int PLAYER_START = 1;
    private static final int PLAYER_END = PLAYER_START + 36;

    private final RefineryTile tile;
    private final RustedEnergySyncTracker energySync;
    private final int[] properties = {0, -1, 0, 0};
    private final int[] lastSent = new int[properties.length];
    private int energy;
    private int capacity;

    public RefineryContainer(EntityPlayer player, RefineryTile tile) {
        super(player);
        this.tile = tile;
        Arrays.fill(lastSent, -2);
        energySync = new RustedEnergySyncTracker().addStorage(ENERGY_BUFFER, tile.energyBuffer());
        addSlotToContainer(new Slot(tile, RefineryTile.OUTPUT_SLOT, 106, 40) {
            @Override
            public boolean isItemValid(ItemStack stack) {
                return false;
            }
        });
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
        var tank = tile.inputTank();
        MATEFluid fluid = tank == null ? null : tank.getFluid();
        properties[PROGRESS] = tile.progress();
        properties[FLUID_TYPE] = fluid == null ? -1 : fluid.ordinal();
        properties[FLUID_AMOUNT] = tank == null ? 0 : tank.getAmount();
        properties[FLUID_CAPACITY] = tank == null ? 0 : tank.getCapacity();
        for (int id = 0; id < properties.length; id++) {
            if (properties[id] != lastSent[id]) {
                for (Object listener : crafters) {
                    ((ICrafting) listener).sendProgressBarUpdate(this, id, properties[id]);
                }
                lastSent[id] = properties[id];
            }
        }
        energySync.detectAndSendChanges(this, crafters);
    }

    @Override
    public void updateProgressBar(int id, int value) {
        if (id >= 0 && id < properties.length) {
            properties[id] = value;
        }
    }

    @Override
    public void ric$onRustedEnergySync(int slotId, int energy, int capacity) {
        if (slotId == ENERGY_BUFFER) {
            this.energy = energy;
            this.capacity = capacity;
        }
    }

    public int progress() {
        return properties[PROGRESS];
    }

    public MATEFluid fluid() {
        return MATEFluid.byOrdinal(properties[FLUID_TYPE]);
    }

    public int fluidAmount() {
        return properties[FLUID_AMOUNT];
    }

    public int fluidCapacity() {
        return properties[FLUID_CAPACITY];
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
        if (index != RefineryTile.OUTPUT_SLOT) {
            return null;
        }
        Slot slot = getSlot(index);
        ItemStack stack = slot.getStack();
        if (stack == null) {
            return null;
        }
        ItemStack original = stack.copy();
        if (!mergeItemStack(stack, PLAYER_START, PLAYER_END, true) || stack.stackSize == original.stackSize) {
            return null;
        }
        if (stack.stackSize == 0) {
            slot.putStack(null);
        } else {
            slot.onSlotChanged();
        }
        slot.onPickupFromSlot(player, stack);
        return original;
    }
}
