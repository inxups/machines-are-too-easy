package com.pixulse.machines.machine.refinery;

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
    private static final int PROGRESS_TOTAL = 1;
    private static final int ACTIVE_ENERGY_PER_TICK = 2;
    private static final int INPUT_FLUID_TYPE = 3;
    private static final int INPUT_FLUID_AMOUNT = 4;
    private static final int INPUT_FLUID_CAPACITY = 5;
    private static final int OUTPUT_FLUID_TYPE = 6;
    private static final int OUTPUT_FLUID_AMOUNT = 7;
    private static final int OUTPUT_FLUID_CAPACITY = 8;
    private static final int PLAYER_START = 1;
    private static final int PLAYER_END = PLAYER_START + 36;

    private final RefineryTile tile;
    private final RustedEnergySyncTracker energySync;
    private final int[] properties = {0, 200, 0, -1, 0, 0, -1, 0, 0};
    private final int[] lastSent = new int[properties.length];
    private int energy;
    private int capacity;

    public RefineryContainer(EntityPlayer player, RefineryTile tile) {
        super(player);
        this.tile = tile;
        Arrays.fill(lastSent, -2);
        energySync = new RustedEnergySyncTracker().addStorage(ENERGY_BUFFER, tile.energyBuffer());
        addSlotToContainer(new Slot(tile, RefineryTile.OUTPUT_SLOT, 86, 38) {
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
        var inputTank = tile.inputTank();
        var outputTank = tile.outputTank();
        MATEFluid inFluid = inputTank == null ? null : inputTank.getFluid();
        MATEFluid outFluid = outputTank == null ? null : outputTank.getFluid();
        properties[PROGRESS] = tile.progress();
        properties[PROGRESS_TOTAL] = Math.max(1, tile.progressTotal());
        properties[ACTIVE_ENERGY_PER_TICK] = Math.max(0, tile.activeEnergyPerTick());
        properties[INPUT_FLUID_TYPE] = inFluid == null ? -1 : inFluid.ordinal();
        properties[INPUT_FLUID_AMOUNT] = inputTank == null ? 0 : inputTank.getAmount();
        properties[INPUT_FLUID_CAPACITY] = inputTank == null ? 0 : inputTank.getCapacity();
        properties[OUTPUT_FLUID_TYPE] = outFluid == null ? -1 : outFluid.ordinal();
        properties[OUTPUT_FLUID_AMOUNT] = outputTank == null ? 0 : outputTank.getAmount();
        properties[OUTPUT_FLUID_CAPACITY] = outputTank == null ? 0 : outputTank.getCapacity();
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

    public int progressTotal() {
        return Math.max(1, properties[PROGRESS_TOTAL]);
    }

    public int activeEnergyPerTick() {
        return properties[ACTIVE_ENERGY_PER_TICK];
    }

    public MATEFluid inputFluid() {
        return MATEFluid.byOrdinal(properties[INPUT_FLUID_TYPE]);
    }

    public int inputFluidAmount() {
        return properties[INPUT_FLUID_AMOUNT];
    }

    public int inputFluidCapacity() {
        return properties[INPUT_FLUID_CAPACITY];
    }

    public MATEFluid outputFluid() {
        return MATEFluid.byOrdinal(properties[OUTPUT_FLUID_TYPE]);
    }

    public int outputFluidAmount() {
        return properties[OUTPUT_FLUID_AMOUNT];
    }

    public int outputFluidCapacity() {
        return properties[OUTPUT_FLUID_CAPACITY];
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
