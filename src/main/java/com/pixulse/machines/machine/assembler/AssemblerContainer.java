package com.pixulse.machines.machine.assembler;

import com.pixulse.machines.fluid.MATEFluid;
import com.pixulse.machines.recipe.AssemblerRecipe;
import java.util.List;
import com.pixulse.machines.register.IndustrialMachine;
import com.pixulse.machines.register.MATEAdvancements;
import moddedmite.rustedironcore.api.energy.RustedEnergyContainerSync;
import moddedmite.rustedironcore.api.energy.RustedEnergySyncTracker;
import net.minecraft.Container;
import net.minecraft.EntityPlayer;
import net.minecraft.ICrafting;
import net.minecraft.ItemStack;
import net.minecraft.ServerPlayer;
import net.minecraft.Slot;

public final class AssemblerContainer extends Container implements RustedEnergyContainerSync {
    private final int playerStart;
    private final int playerEnd;
    private static final int ENERGY_BUFFER = 0;

    private static final int PROGRESS = 0;
    private static final int PROGRESS_TOTAL = 1;
    private static final int FLUID_ORDINAL = 2;
    private static final int FLUID_AMOUNT = 3;
    private static final int STATE_FLAGS = 4;
    private static final int ACTIVE_ENERGY_PER_TICK = 5;

    private static final int FURNACE_HEAT = 6;
    private static final int TELEMETRY = 7;
    private static final int FEED = 20;
    public static final int STOCK = 120;
    public static final int TURBINE = 115;
    public boolean turbine() { return tile.industrialMachine() == IndustrialMachine.STEAM_TURBINE; }
    public int turbineMode() { return readings[5] & 3; }
    public boolean hasBrake() { return readings[5] >= 4; }
    private int feed, lastFeed = -1;
    private long lastCompleted = -1;

    public List<AssemblerRecipe> programs() { return tile.programs(); }
    public int program() { return feed & 255; }
    public int batches() { return Math.max(1, feed >>> 8); }
    private int feedState() { return tile.program() | tile.batches() << 8; }

    @Override
    public boolean enchantItem(EntityPlayer player, int button) {
        if (world.isRemote || player.openContainer != this || !tile.canUseGui(player)) return false;
        int previous = feedState();
        if (!tile.configureFeed(button)) return false;
        if (player instanceof ServerPlayer server && previous != feedState() && tile.program() != 0) {
            MATEAdvancements.logistics(server, "lock");
            if (tile.batches() > 1) MATEAdvancements.logistics(server, "stock");
        }
        return true;
    }
    // Each progress update travels as a signed short, so negative readings encode sub-kPa pressures in Pa.
    private final int[] readings = new int[13];
    private final int[] previous = new int[readings.length];

    public boolean hasPanel() {
        return tile.control != null && !induction();
    }

    private void sample() {
        var c = tile.control;
        readings[0] = c.temperature();
        readings[1] = c.pressureReading();
        readings[2] = c.target.kelvin();
        readings[3] = c.target.pascal() == 0 ? -1 : c.target.pascal() / 1000;
        readings[4] = c.target.volts();
        readings[5] = turbine() ? tile.turbineSetting() : c.setting();
        readings[6] = c.blockedPort;
        readings[7] = tile.inputRate;
        readings[8] = c.startupSeconds();
        readings[9] = tile.cooling == null ? 0 : tile.cooling.alarm;
        readings[10] = tile.cooling == null ? 0 : tile.cooling.heat;
        readings[11] = tile.cooling == null ? 0 : tile.cooling.starter.getEnergyStored();
        readings[12] = tile.cooling == null ? 0 : tile.cooling.rate;
    }

    private void sendReadings(ICrafting viewer, boolean initial) {
        for (int i = 0; i < readings.length; i++) {
            if (initial || previous[i] != readings[i]) viewer.sendProgressBarUpdate(this, TELEMETRY + i, readings[i]);
        }
    }

    public String modeKey() {
        if (tile.control == null || !tile.control.adjustable()) return null;
        return program() == 0 || tile.control.ventControl() ? tile.control.label(readings[5]) : null;
    }
    public int alarm() { return readings[9]; }
    public int heatLoad() { return readings[10]; }
    public int starter() { return readings[11]; }
    public IndustrialMachine type() { return tile.industrialMachine(); }
    public int coolingRate() { return readings[12]; }
    public int blockedPort() { return readings[6]; }
    public int inputRate() { return readings[7]; }
    public int startupSeconds() { return readings[8]; }

    public String conditions() {
        StringBuilder text = new StringBuilder();
        if (readings[2] != 0 || readings[0] != 300) text.append(readings[0]).append(" K  ");
        if (readings[3] >= 0 || readings[1] != 100) {
            if (readings[1] < 0) text.append(-readings[1]).append(" Pa  ");
            else text.append(readings[1]).append(" kPa  ");
        }
        if (type() == IndustrialMachine.GAS_TURBINE) return "RE " + starter() + "/" + CoolingLoop.STARTER_CAPACITY;
        int volts = type().supplyVoltage() > 32 ? type().supplyVoltage() : readings[4];
        if (volts > 0) text.append(volts).append(" V");
        return text.toString().trim();
    }

    public String targets() {
        return (readings[2] == 0 ? "" : readings[2] + " K  ")
                + (readings[3] < 0 ? "" : readings[3] == 0 ? "100 Pa" : readings[3] + " kPa");
    }

    private int heatState;
    private int lastHeat = -1;

    public boolean induction() { return tile.induction(); }

    // Old smelters may still contain items in slots 6..8. Keep their network indices until emptied.
    public boolean recoverySlot(int index) {
        return !induction() && index >= tile.inputCount() && index <= AssemblerTile.SLOT_INPUT_LAST;
    }
    public int heat() { return heatState & 255; }
    public int minimumHeat() { return heatState >> 8; }

    private int heatState() {
        return induction() ? tile.furnace().percent() | (tile.furnace().minimum() << 8) : 0;
    }

    private static final int FLAG_BLOCKED = 4;
    private static final int FLAG_RUNNING = 1;
    private static final int FLAG_INSUFFICIENT_ENERGY = 2;

    private final AssemblerTile tile;
    private final RustedEnergySyncTracker energySync;

    private int lastProgress = -1;
    private int lastProgressTotal = -1;
    private int lastFluidOrdinal = Integer.MIN_VALUE;
    private int lastFluidAmount = -1;
    private int lastStateFlags = -1;
    private int lastActiveEnergy = -1;

    private int progress;
    private int progressTotal = 200;
    private MATEFluid fluid;
    private int fluidAmount;
    private boolean blocked;
    public boolean blocked() { return blocked; }
    private boolean running;
    private boolean insufficientEnergy;
    private int activeEnergyPerTick;
    private int energy;
    private int energyCapacity = AssemblerTile.ENERGY_CAPACITY;

    public AssemblerContainer(EntityPlayer player, AssemblerTile tile) {
        super(player);
        this.tile = tile;
        playerStart = induction() ? 4 : tile.getSizeInventory();
        playerEnd = playerStart + 36;
        this.energySync = new RustedEnergySyncTracker().addStorage(ENERGY_BUFFER, tile.energyBuffer());

        if (induction()) {
            for (int i = 0; i < 3; i++) {
                addSlotToContainer(new Slot(tile, i, 48 + i * 18, 38) {
                    @Override
                    public boolean isItemValid(ItemStack stack) { return tile.isKnownIngredient(stack); }
                });
            }
            addSlotToContainer(new Slot(tile, AssemblerTile.SLOT_OUTPUT, 132, 38) {
                @Override
                public boolean isItemValid(ItemStack stack) { return false; }
            });
        } else {
            addProcessSlots();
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

    private void addProcessSlots() {
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                int index = AssemblerTile.SLOT_INPUT_0 + row * 3 + col;
                addSlotToContainer(new Slot(tile, index, 48 + col * 18, 20 + row * 18) {
                    @Override
                    public boolean isItemValid(ItemStack stack) { return !recoverySlot(index); }
                });
            }
        }
        addSlotToContainer(new Slot(tile, AssemblerTile.SLOT_FLUID_IN, 8, 20) {
            @Override
            public boolean isItemValid(ItemStack stack) {
                return tile.isItemValidForSlot(AssemblerTile.SLOT_FLUID_IN, stack);
            }
        });
        addSlotToContainer(new Slot(tile, AssemblerTile.SLOT_FLUID_OUT, 8, 56) {
            @Override
            public boolean isItemValid(ItemStack stack) {
                return false;
            }
        });
        addSlotToContainer(new Slot(tile, AssemblerTile.SLOT_OUTPUT, 132, 38) {
            @Override
            public boolean isItemValid(ItemStack stack) {
                return false;
            }
        });

        if (tile.industrial()) {
            for (int i = 1; i <= 2; i++) {
                addSlotToContainer(new Slot(tile, AssemblerTile.SLOT_OUTPUT + i, 132, i == 1 ? 20 : 56) {
                    @Override
                    public boolean isItemValid(ItemStack stack) { return false; }
                });
            }
        }
    }

    @Override
    public void addCraftingToCrafters(ICrafting crafter) {
        super.addCraftingToCrafters(crafter);
        crafter.sendProgressBarUpdate(this, FEED, feedState());
        if (hasPanel()) {
            sample();
            sendReadings(crafter, true);
        }
        if (induction()) crafter.sendProgressBarUpdate(this, FURNACE_HEAT, heatState());
        int fluidOrd = tile.fluidTank().getFluid() == null ? -1 : tile.fluidTank().getFluid().ordinal();
        int flags = stateFlags(tile);
        crafter.sendProgressBarUpdate(this, PROGRESS, tile.progress());
        crafter.sendProgressBarUpdate(this, PROGRESS_TOTAL, tile.progressTotal());
        crafter.sendProgressBarUpdate(this, FLUID_ORDINAL, fluidOrd);
        crafter.sendProgressBarUpdate(this, FLUID_AMOUNT, tile.fluidTank().getAmount());
        crafter.sendProgressBarUpdate(this, STATE_FLAGS, flags);
        crafter.sendProgressBarUpdate(this, ACTIVE_ENERGY_PER_TICK, tile.activeEnergyPerTick());
    }

    @Override
    public void detectAndSendChanges() {
        super.detectAndSendChanges();
        if (crafters.isEmpty()) {
            return;
        }
        if (hasPanel()) sample();
        int curFeed = feedState();
        int curHeat = heatState();
        int curProgress = tile.progress();
        int curTotal = tile.progressTotal();
        int curFluidOrd = tile.fluidTank().getFluid() == null ? -1 : tile.fluidTank().getFluid().ordinal();
        int curFluidAmount = tile.fluidTank().getAmount();
        int curFlags = stateFlags(tile);
        int curEnergyPerTick = tile.activeEnergyPerTick();

        for (Object obj : crafters) {
            if (!(obj instanceof ICrafting crafter)) {
                continue;
            }
            // A viewer can inspect unattended work on opening, or watch a fresh batch finish.
            if (lastCompleted != tile.completed() && crafter instanceof ServerPlayer viewer) {
                tile.inspectProduction(viewer);
            }
            if (lastFeed != curFeed) crafter.sendProgressBarUpdate(this, FEED, curFeed);
            if (hasPanel()) sendReadings(crafter, false);
            if (induction() && lastHeat != curHeat) crafter.sendProgressBarUpdate(this, FURNACE_HEAT, curHeat);
            if (lastProgress != curProgress) {
                crafter.sendProgressBarUpdate(this, PROGRESS, curProgress);
            }
            if (lastProgressTotal != curTotal) {
                crafter.sendProgressBarUpdate(this, PROGRESS_TOTAL, curTotal);
            }
            if (lastFluidOrdinal != curFluidOrd) {
                crafter.sendProgressBarUpdate(this, FLUID_ORDINAL, curFluidOrd);
            }
            if (lastFluidAmount != curFluidAmount) {
                crafter.sendProgressBarUpdate(this, FLUID_AMOUNT, curFluidAmount);
            }
            if (lastStateFlags != curFlags) {
                crafter.sendProgressBarUpdate(this, STATE_FLAGS, curFlags);
            }
            if (lastActiveEnergy != curEnergyPerTick) {
                crafter.sendProgressBarUpdate(this, ACTIVE_ENERGY_PER_TICK, curEnergyPerTick);
            }
        }

        if (hasPanel()) System.arraycopy(readings, 0, previous, 0, readings.length);
        lastCompleted = tile.completed();
        lastFeed = curFeed;
        lastHeat = curHeat;
        lastProgress = curProgress;
        lastProgressTotal = curTotal;
        lastFluidOrdinal = curFluidOrd;
        lastFluidAmount = curFluidAmount;
        lastStateFlags = curFlags;
        lastActiveEnergy = curEnergyPerTick;

        energySync.detectAndSendChanges(this, crafters);
    }

    private static int stateFlags(AssemblerTile tile) {
        return (tile.blocked() ? FLAG_BLOCKED : 0) | (tile.isRunning() ? FLAG_RUNNING : 0)
                | (tile.isInsufficientEnergy() ? FLAG_INSUFFICIENT_ENERGY : 0);
    }

    @Override
    public void updateProgressBar(int id, int value) {
        if (id >= TELEMETRY && id < TELEMETRY + readings.length) {
            readings[id - TELEMETRY] = value;
            return;
        }
        switch (id) {
            case FEED -> feed = value;
            case FURNACE_HEAT -> heatState = value;
            case PROGRESS -> progress = Math.max(0, value);
            case PROGRESS_TOTAL -> progressTotal = Math.max(1, value);
            case FLUID_ORDINAL -> fluid = MATEFluid.byOrdinal(value);
            case FLUID_AMOUNT -> fluidAmount = Math.max(0, value);
            case STATE_FLAGS -> {
                blocked = (value & FLAG_BLOCKED) != 0;
                running = (value & FLAG_RUNNING) != 0;
                insufficientEnergy = (value & FLAG_INSUFFICIENT_ENERGY) != 0;
            }
            case ACTIVE_ENERGY_PER_TICK -> activeEnergyPerTick = Math.max(0, value);
            default -> {
            }
        }
    }

    @Override
    public void ric$onRustedEnergySync(int slotId, int energy, int capacity) {
        if (slotId == ENERGY_BUFFER) {
            this.energy = energy;
            this.energyCapacity = capacity;
        }
    }

    public int machineSlots() { return playerStart; }

    public String titleKey() {
        return tile.getUnlocalizedInvName();
    }

    public int progress() {
        return progress;
    }

    public int progressTotal() {
        return progressTotal;
    }

    public MATEFluid fluid() {
        return fluid;
    }

    public int fluidAmount() {
        return fluidAmount;
    }

    public int fluidCapacity() {
        return AssemblerTile.FLUID_CAPACITY;
    }

    public boolean isRunning() {
        return running;
    }

    public boolean isInsufficientEnergy() {
        return insufficientEnergy;
    }

    public int activeEnergyPerTick() {
        return activeEnergyPerTick;
    }

    public int energy() {
        return energy;
    }

    public int energyCapacity() {
        return energyCapacity;
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return world.isRemote || tile.canUseGui(player);
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        ItemStack original = null;
        Slot slot = getSlot(index);
        if (slot != null && slot.getHasStack()) {
            ItemStack stack = slot.getStack();
            original = stack.copy();

            if (index >= (induction() ? 3 : AssemblerTile.SLOT_FLUID_OUT) && index < playerStart) {
                if (!mergeItemStack(stack, playerStart, playerEnd, true)) {
                    return null;
                }
                slot.onSlotChange(stack, original);
            } else if (index >= 0 && index < playerStart) {
                if (!mergeItemStack(stack, playerStart, playerEnd, false)) {
                    return null;
                }
            } else {
                if (tile.isItemValidForSlot(AssemblerTile.SLOT_FLUID_IN, stack)) {
                    if (!mergeItemStack(stack, AssemblerTile.SLOT_FLUID_IN, AssemblerTile.SLOT_FLUID_IN + 1, false)) {
                        return null;
                    }
                } else if (tile.isKnownIngredient(stack)) {
                    if (!mergeItemStack(stack, AssemblerTile.SLOT_INPUT_0, tile.inputCount(), false)) {
                        return null;
                    }
                } else if (index < playerStart + 27) {
                    if (!mergeItemStack(stack, playerStart + 27, playerEnd, false)) {
                        return null;
                    }
                } else if (!mergeItemStack(stack, playerStart, playerStart + 27, false)) {
                    return null;
                }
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
        }
        return original;
    }
}
