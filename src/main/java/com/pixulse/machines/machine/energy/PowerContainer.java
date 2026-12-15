package com.pixulse.machines.machine.energy;

import com.pixulse.machines.machine.assembler.AssemblerTile;
import net.minecraft.Container;
import net.minecraft.EntityPlayer;
import net.minecraft.ICrafting;

import java.util.Arrays;

public final class PowerContainer extends Container {
    public final PowerUnit unit;
    private final AssemblerTile tile;
    private final int[] values = new int[28], previous = new int[28];

    public PowerContainer(EntityPlayer player, AssemblerTile tile) {
        super(player);
        this.tile = tile;
        unit = tile.powerUnit();
        Arrays.fill(previous, -1);
    }

    @Override public boolean canInteractWith(EntityPlayer player) {
        return world.isRemote || tile.powerUnit() == unit && tile.canUseGui(player);
    }

    @Override public boolean enchantItem(EntityPlayer player, int action) {
        return !world.isRemote && player.openContainer == this && canInteractWith(player) && unit.action(action);
    }

    @Override public void detectAndSendChanges() {
        super.detectAndSendChanges();
        if (crafters.isEmpty() || world.isRemote) return;
        unit.snapshot(values);
        for (int i = 0; i < values.length; i++) {
            int value = values[i] & 65535;
            if (previous[i] == value) continue;
            for (Object viewer : crafters) if (viewer instanceof ICrafting c) c.sendProgressBarUpdate(this, i, value);
            previous[i] = value;
        }
    }

    @Override public void updateProgressBar(int id, int value) {
        if (id >= 0 && id < values.length) values[id] = value & 65535;
    }

    public int get(int index) { return values[index]; }
    public int energy() { return values[0] | values[1] << 16; }
    public long total() {
        long n = 0;
        for (int i = 9; i >= 6; i--) n = n << 16 | values[i];
        return n;
    }
}
