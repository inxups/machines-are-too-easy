package com.pixulse.machines.machine.gravitic.collapser;

import com.pixulse.machines.fluid.MATEFluid;
import moddedmite.rustedironcore.api.energy.RustedEnergyContainerSync;
import moddedmite.rustedironcore.api.energy.RustedEnergySyncTracker;
import net.minecraft.Container;
import net.minecraft.EntityPlayer;
import net.minecraft.ICrafting;
import net.minecraft.ItemStack;
import net.minecraft.Slot;

import java.util.Arrays;
import com.pixulse.machines.machine.gravitic.hatch.GraviticItemHatchTile;

public final class GraviticCollapserContainer extends Container implements RustedEnergyContainerSync {
    private static final int SYNC_ENERGY = 0;
    private static final int SYNC_FLUID = 1;
    private static final int SYNC_PROGRESS = 2;
    private static final int SYNC_RATE_RES = 3;

    private static final int PROP_FLUID_TYPE = 0;
    private static final int PROP_TIER = 1;
    private static final int PROP_LINKED = 2;
    private static final int PROP_BLOCKED = 3;
    private static final int PROP_FLAGS = 4;
    private static final int PROP_PYLON_BASE = 5;
    private static final int PROP_COUNT = PROP_PYLON_BASE + GraviticCollapserTile.MAX_PYLONS;

    private static final int HATCH_SLOTS = GraviticItemHatchTile.INVENTORY_SIZE;
    private static final int PLAYER_START = HATCH_SLOTS;
    private static final int PLAYER_END = PLAYER_START + 36;

    private final GraviticCollapserTile tile;
    private final GraviticItemHatchTile primaryHatch;
    private final RustedEnergySyncTracker syncTracker;
    private final int[] props = new int[PROP_COUNT];
    private final int[] lastSent = new int[PROP_COUNT];

    private int energy;
    private int energyCapacity = GraviticCollapserTile.ENERGY_CAPACITY;
    private int fluidAmount;
    private int fluidCapacity;
    private int progressEnergy;
    private int targetEnergy;
    private int incomingRate;
    private int resonancePermille;

    public GraviticCollapserContainer(EntityPlayer player, GraviticCollapserTile tile) {
        super(player);
        this.tile = tile;
        this.primaryHatch = tile.primaryItemHatch();
        Arrays.fill(lastSent, Integer.MIN_VALUE);
        props[PROP_FLUID_TYPE] = -1;

        syncTracker = new RustedEnergySyncTracker()
                .addStorage(SYNC_ENERGY, tile.energyBuffer())
                .addValues(SYNC_FLUID, tile::totalFluidAmount, tile::totalFluidCapacity)
                .addValues(SYNC_PROGRESS, tile::progressEnergy, tile::targetEnergy)
                .addValues(SYNC_RATE_RES, tile::lastIncomingRate, tile::resonancePermille);

        if (primaryHatch != null) {
            for (int row = 0; row < 2; row++) {
                for (int col = 0; col < 2; col++) {
                    int slot = row * 2 + col;
                    addSlotToContainer(new Slot(primaryHatch, slot, 68 + col * 18, 26 + row * 18));
                }
            }
            for (int row = 0; row < 2; row++) {
                int slot = GraviticItemHatchTile.INPUT_SLOTS + row;
                addSlotToContainer(new Slot(primaryHatch, slot, 134, 23 + row * 24) {
                    @Override
                    public boolean isItemValid(ItemStack stack) {
                        return false;
                    }
                });
            }
        }

        int invOffsetX = 18;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlotToContainer(new Slot(player.inventory, col + row * 9 + 9,
                        invOffsetX + col * 18, 111 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlotToContainer(new Slot(player.inventory, col, invOffsetX + col * 18, 168));
        }
    }

    @Override
    public void detectAndSendChanges() {
        super.detectAndSendChanges();
        if (crafters.isEmpty()) {
            return;
        }
        MATEFluid fluid = tile.activeDampingFluid();
        props[PROP_FLUID_TYPE] = fluid == null ? -1 : fluid.ordinal();
        props[PROP_TIER] = tile.activeTier();
        props[PROP_LINKED] = tile.linkedCount();
        props[PROP_BLOCKED] = tile.blockedPylons();
        props[PROP_FLAGS] = (tile.isSymmetric() ? 1 : 0)
                | (tile.isTriRealmConvergence() ? 2 : 0)
                | (tile.isRunning() ? 4 : 0);
        for (int i = 0; i < GraviticCollapserTile.MAX_PYLONS; i++) {
            int t = tile.pylonSyncTier(i) & 7;
            int a = (tile.pylonSyncAngle(i) / 2) & 0xFF;
            props[PROP_PYLON_BASE + i] = t | (a << 3);
        }
        for (int id = 0; id < props.length; id++) {
            if (props[id] != lastSent[id]) {
                for (Object listener : crafters) {
                    ((ICrafting) listener).sendProgressBarUpdate(this, id, props[id]);
                }
                lastSent[id] = props[id];
            }
        }
        syncTracker.detectAndSendChanges(this, crafters);
    }

    @Override
    public void updateProgressBar(int id, int value) {
        if (id >= 0 && id < props.length) {
            props[id] = value;
        }
    }

    @Override
    public void ric$onRustedEnergySync(int slotId, int val, int max) {
        switch (slotId) {
            case SYNC_ENERGY -> {
                energy = val;
                energyCapacity = max;
            }
            case SYNC_FLUID -> {
                fluidAmount = val;
                fluidCapacity = max;
            }
            case SYNC_PROGRESS -> {
                progressEnergy = val;
                targetEnergy = max;
            }
            case SYNC_RATE_RES -> {
                incomingRate = val;
                resonancePermille = max;
            }
            default -> {
            }
        }
    }

    public boolean hasHatchSlots() {
        return primaryHatch != null;
    }

    public MATEFluid fluid() {
        return MATEFluid.byOrdinal(props[PROP_FLUID_TYPE]);
    }

    public int fluidAmount() {
        return fluidAmount;
    }

    public int fluidCapacity() {
        return fluidCapacity;
    }

    public int energy() {
        return energy;
    }

    public int energyCapacity() {
        return energyCapacity;
    }

    public int progressEnergy() {
        return progressEnergy;
    }

    public int targetEnergy() {
        return targetEnergy;
    }

    public int incomingRate() {
        return incomingRate;
    }

    public int resonancePermille() {
        return resonancePermille;
    }

    public int activeTier() {
        return props[PROP_TIER];
    }

    public int linkedCount() {
        return props[PROP_LINKED];
    }

    public int blockedPylons() {
        return props[PROP_BLOCKED];
    }

    public boolean isSymmetric() {
        return (props[PROP_FLAGS] & 1) != 0;
    }

    public boolean isTriRealmConvergence() {
        return (props[PROP_FLAGS] & 2) != 0;
    }

    public boolean isRunning() {
        return (props[PROP_FLAGS] & 4) != 0;
    }

    public int pylonTier(int index) {
        return index >= 0 && index < GraviticCollapserTile.MAX_PYLONS
                ? (props[PROP_PYLON_BASE + index] & 7)
                : 0;
    }

    public int pylonAngleDeg(int index) {
        return index >= 0 && index < GraviticCollapserTile.MAX_PYLONS
                ? ((props[PROP_PYLON_BASE + index] >>> 3) & 0xFF) * 2
                : 0;
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return world.isRemote || (tile.canUseGui(player) && primaryHatch == tile.primaryItemHatch());
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        if (primaryHatch == null) {
            return null;
        }
        Slot slot = getSlot(index);
        if (slot == null || !slot.getHasStack()) {
            return null;
        }
        ItemStack stack = slot.getStack();
        ItemStack original = stack.copy();
        if (index < HATCH_SLOTS) {
            if (!mergeItemStack(stack, PLAYER_START, PLAYER_END, index >= GraviticItemHatchTile.INPUT_SLOTS)) {
                return null;
            }
            if (index >= GraviticItemHatchTile.INPUT_SLOTS) {
                slot.onSlotChange(stack, original);
            }
        } else if (!mergeItemStack(stack, 0, GraviticItemHatchTile.INPUT_SLOTS, false)) {
            return null;
        }

        if (stack.stackSize <= 0) {
            slot.putStack(null);
        } else {
            slot.onSlotChanged();
        }
        if (stack.stackSize == original.stackSize) {
            return null;
        }
        slot.onPickupFromSlot(player, stack);
        return original;
    }
}
