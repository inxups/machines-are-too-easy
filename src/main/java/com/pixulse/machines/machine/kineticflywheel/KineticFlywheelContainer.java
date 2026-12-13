package com.pixulse.machines.machine.kineticflywheel;

import moddedmite.rustedironcore.api.energy.RustedEnergyContainerSync;
import moddedmite.rustedironcore.api.energy.RustedEnergySyncTracker;
import net.minecraft.EntityPlayer;
import net.minecraft.ICrafting;
import com.pixulse.machines.machine.windmillrotor.WindmillRotorContainer;

public final class KineticFlywheelContainer extends WindmillRotorContainer implements RustedEnergyContainerSync {
    public static final int EXTRA_HEIGHT = 36;
    private static final int ENERGY = 0;
    private static final int INPUT = 0;
    private static final int OUTPUT = 1;
    private final KineticFlywheelTile wheel;
    private final RustedEnergySyncTracker energySync;
    private int energy;
    private int capacity;
    private int input;
    private int output;

    public KineticFlywheelContainer(EntityPlayer player, KineticFlywheelTile wheel) {
        super(player, wheel, EXTRA_HEIGHT);
        this.wheel = wheel;
        energy = wheel.energy();
        capacity = wheel.capacity();
        // Full charge exceeds the signed short used for vanilla progress updates.
        energySync = new RustedEnergySyncTracker().addValues(ENERGY, wheel::energy, wheel::capacity);
    }

    @Override
    public void detectAndSendChanges() {
        super.detectAndSendChanges();
        if (crafters.isEmpty()) return;
        energySync.detectAndSendChanges(this, crafters);
        int nextInput = wheel.inputRate();
        int nextOutput = wheel.outputRate();
        if (nextInput == input && nextOutput == output) return;
        for (Object listener : crafters) {
            ICrafting crafter = (ICrafting) listener;
            if (nextInput != input) crafter.sendProgressBarUpdate(this, INPUT, nextInput);
            if (nextOutput != output) crafter.sendProgressBarUpdate(this, OUTPUT, nextOutput);
        }
        input = nextInput;
        output = nextOutput;
    }

    @Override
    public void updateProgressBar(int id, int value) {
        if (id == INPUT) input = value;
        if (id == OUTPUT) output = value;
    }

    @Override
    public void ric$onRustedEnergySync(int slotId, int energy, int capacity) {
        if (slotId == ENERGY && capacity > 0) {
            this.energy = energy;
            this.capacity = capacity;
        }
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return (world.isRemote || wheel.formed()) && super.canInteractWith(player);
    }

    public int capacity() { return capacity; }
    public int rate() { return KineticFlywheelTile.RATE; }
    public int energy() { return energy; }
    public int input() { return input; }
    public int output() { return output; }
    public int rpm() { return energy == 0 ? 0 : Math.max(1, (int) Math.round(KineticFlywheelTile.speed(energy, capacity))); }
    public int loss() { return KineticFlywheelTile.lossRate(energy, capacity, input); }
}
