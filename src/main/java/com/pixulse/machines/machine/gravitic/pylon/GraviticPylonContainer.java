package com.pixulse.machines.machine.gravitic.pylon;

import com.pixulse.machines.register.MATEItems;
import moddedmite.rustedironcore.api.energy.RustedEnergyContainerSync;
import moddedmite.rustedironcore.api.energy.RustedEnergySyncTracker;
import net.minecraft.Container;
import net.minecraft.EntityPlayer;
import net.minecraft.ICrafting;
import net.minecraft.ItemStack;
import net.minecraft.Slot;

import java.util.Arrays;

public final class GraviticPylonContainer extends Container implements RustedEnergyContainerSync {
    private static final int SYNC_ENERGY = 0;
    private static final int SYNC_TX_XZ = 1;
    private static final int SYNC_TX_Y_DIM = 2;

    private static final int PROP_TIER = 0;
    private static final int PROP_STATUS = 1;
    private static final int PROP_STARVED = 2;
    private static final int PROP_BOUND_COUNT = 3;
    private static final int PROP_HAS_TARGET = 4;
    private static final int PROP_COUNT = 5;

    private final GraviticPylonTile tile;
    private final RustedEnergySyncTracker syncTracker;
    private final int[] props = new int[PROP_COUNT];
    private final int[] lastSent = new int[PROP_COUNT];

    private int energy;
    private int energyCapacity = GraviticPylonTile.ENERGY_CAPACITY;
    private int txX;
    private int txZ;
    private int txY;
    private int txDim;

    public GraviticPylonContainer(EntityPlayer player, GraviticPylonTile tile) {
        super(player);
        this.tile = tile;
        Arrays.fill(lastSent, Integer.MIN_VALUE);
        syncTracker = new RustedEnergySyncTracker()
                .addStorage(SYNC_ENERGY, tile.energyBuffer())
                .addValues(SYNC_TX_XZ, tile::txX, tile::txZ)
                .addValues(SYNC_TX_Y_DIM, tile::txY, tile::txDim);

        addSlotToContainer(new Slot(tile, 0, 80, 26) {
            @Override
            public boolean isItemValid(ItemStack stack) {
                return stack != null && stack.getItem() == MATEItems.graviticLinkCard;
            }

            @Override
            public int getSlotStackLimit() {
                return 1;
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
        props[PROP_TIER] = tile.effectiveTier();
        props[PROP_STATUS] = tile.linkStatus();
        props[PROP_STARVED] = tile.isUpkeepStarved() ? 1 : 0;
        props[PROP_BOUND_COUNT] = tile.txBoundCount();
        props[PROP_HAS_TARGET] = tile.hasTarget() ? 1 : 0;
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
            case SYNC_TX_XZ -> {
                txX = val;
                txZ = max;
            }
            case SYNC_TX_Y_DIM -> {
                txY = val;
                txDim = max;
            }
            default -> {
            }
        }
    }

    public int energy() { return energy; }
    public int energyCapacity() { return energyCapacity; }
    public int effectiveTier() { return props[PROP_TIER]; }
    public int linkStatus() { return props[PROP_STATUS]; }
    public boolean isStarved() { return props[PROP_STARVED] != 0; }
    public int txBoundCount() { return props[PROP_BOUND_COUNT]; }
    public boolean hasTarget() { return props[PROP_HAS_TARGET] != 0; }
    public int txX() { return txX; }
    public int txY() { return txY; }
    public int txZ() { return txZ; }
    public int txDim() { return txDim; }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return world.isRemote || tile.canUseGui(player);
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        Slot slot = getSlot(index);
        if (slot == null || !slot.getHasStack()) {
            return null;
        }
        ItemStack stack = slot.getStack();
        ItemStack original = stack.copy();
        if (index == 0) {
            if (!mergeItemStack(stack, 1, 37, true)) {
                return null;
            }
        } else if (stack.getItem() == MATEItems.graviticLinkCard) {
            if (!mergeItemStack(stack, 0, 1, false)) {
                return null;
            }
        } else {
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
