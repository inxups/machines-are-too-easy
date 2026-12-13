package com.pixulse.machines.machine.extractor;

import com.pixulse.machines.fluid.MATEFluid;
import moddedmite.rustedironcore.api.energy.RustedEnergyContainerSync;
import moddedmite.rustedironcore.api.energy.RustedEnergySyncTracker;
import net.minecraft.Container;
import net.minecraft.EntityPlayer;
import net.minecraft.ICrafting;

public final class ExtractorContainer extends Container implements RustedEnergyContainerSync {
    private static final int ENERGY_BUFFER = 0;
    private static final int PROGRESS = 0;
    private static final int FLUID_TYPE = 1;
    private static final int FLUID_AMOUNT = 2;
    private static final int FLUID_CAPACITY = 3;
    private static final int STATUS = 4;
    private static final int PROPERTY_COUNT = 5;
    private static final ExtractorTile.Status[] STATUSES = ExtractorTile.Status.values();

    private final ExtractorTile tile;
    private final RustedEnergySyncTracker energySync;
    private final int[] properties = new int[PROPERTY_COUNT];
    private final int[] current = new int[PROPERTY_COUNT];
    private int energy;
    private int energyCapacity = ExtractorTile.ENERGY_CAPACITY;

    public ExtractorContainer(EntityPlayer player, ExtractorTile tile) {
        super(player);
        this.tile = tile;
        this.energySync = new RustedEnergySyncTracker().addStorage(ENERGY_BUFFER, tile.energyBuffer());
        properties[FLUID_TYPE] = -1;
    }

    @Override
    public void addCraftingToCrafters(ICrafting crafter) {
        super.addCraftingToCrafters(crafter);
        for (int property = 0; property < PROPERTY_COUNT; property++) {
            crafter.sendProgressBarUpdate(this, property, properties[property]);
        }
    }

    @Override
    public void detectAndSendChanges() {
        super.detectAndSendChanges();
        if (crafters.isEmpty()) {
            return;
        }
        var tank = tile.joinedTank();
        MATEFluid fluid = tank == null ? null : tank.getFluid();
        current[PROGRESS] = tile.progress();
        current[FLUID_TYPE] = fluid == null ? -1 : fluid.ordinal();
        // The joined tank holds 32,000 mB, within the signed short used by container properties.
        current[FLUID_AMOUNT] = tank == null ? 0 : tank.getAmount();
        current[FLUID_CAPACITY] = tank == null ? 0 : tank.getCapacity();
        current[STATUS] = tile.status().ordinal();
        for (int property = 0; property < PROPERTY_COUNT; property++) {
            if (properties[property] == current[property]) {
                continue;
            }
            for (Object listener : crafters) {
                if (listener instanceof ICrafting crafter) {
                    crafter.sendProgressBarUpdate(this, property, current[property]);
                }
            }
            properties[property] = current[property];
        }
        energySync.detectAndSendChanges(this, crafters);
    }

    @Override
    public void updateProgressBar(int id, int value) {
        if (id >= 0 && id < PROPERTY_COUNT) {
            properties[id] = value;
        }
    }

    @Override
    public void ric$onRustedEnergySync(int slotId, int energy, int capacity) {
        if (slotId == ENERGY_BUFFER) {
            this.energy = energy;
            this.energyCapacity = capacity;
        }
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return world.isRemote || tile.canUseGui(player);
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

    public ExtractorTile.Status status() {
        int status = properties[STATUS];
        return status >= 0 && status < STATUSES.length ? STATUSES[status] : ExtractorTile.Status.UNFORMED;
    }

    public int energy() {
        return energy;
    }

    public int energyCapacity() {
        return energyCapacity;
    }
}
