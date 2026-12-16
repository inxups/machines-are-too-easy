package com.pixulse.machines.machine.energy;

import com.pixulse.machines.machine.assembler.AssemblerStructure;
import com.pixulse.machines.machine.assembler.AssemblerTile;
import com.pixulse.machines.register.IndustrialMachine;
import moddedmite.rustedironcore.api.energy.RustedEnergyStorage;
import moddedmite.rustedironcore.api.multiblock.BlockPos;
import net.minecraft.EnumFace;
import net.minecraft.NBTTagCompound;

import java.util.Arrays;
import java.util.IdentityHashMap;

import static com.pixulse.machines.register.IndustrialMachine.*;

/** A single energy ledger for every face, including all physical ports of a formed station. */
public final class PowerUnit {
    public static final int OFF = 0, IN = 1, OUT = 2;
    public static final int[] LIMITS = {16, 32, 64, 128, 256, 512, 1024, 2048};
    public static final int[] DEFAULT_THRESHOLDS = {10, 25, 50, 80};
    public final IndustrialMachine type;
    public final int capacity, rating;
    public final boolean distribution, storage;
    private final AssemblerTile tile;
    private final Port[] ports = new Port[8];
    private final int[] mode = new int[8], limit = new int[8], priority = new int[8], signal = new int[8], label = new int[8];
    private final int[] moved = new int[8], demand = new int[8], thresholds = DEFAULT_THRESHOLDS.clone();
    private final long[] lastDemand = new long[8];
    private final int[] history = new int[60];
    private int historyNext, seconds, ticks, sumIn, sumOut, peak, average, inRate, outRate;
    private int energy, received, sent, ceiling = 100, floor, reserve, level = 4, margin = 5;
    private boolean automatic, powered;
    private int blackoutTicks, restartTicks;
    private long epoch = Long.MIN_VALUE, total;
    private int comparatorLevel = -1;
    private static final class Supply {
        int energy, capacity;
        long seen;
    }
    private final IdentityHashMap<Object, Supply> sources = new IdentityHashMap<>();

    public PowerUnit(AssemblerTile tile, IndustrialMachine type) {
        this.tile = tile;
        this.type = type;
        distribution = type == JUNCTION_BOX || type == SWITCHBOARD || type == SUBSTATION;
        storage = type == CAPACITOR_BOX || type == BATTERY_CABINET || type == BATTERY_STATION || type == STORAGE_ARRAY;
        capacity = switch (type) {
            case CAPACITOR_BOX -> 64000;
            case BATTERY_CABINET -> 256000;
            case BATTERY_STATION -> 8192000;
            case STORAGE_ARRAY -> 32768000;
            case SUBSTATION, HYDRO_STATION -> 262144;
            case STEP_UP -> 8192;
            case GAS_HOLDER, BULK_TANK, FLUID_STATION -> 256000;
            case TANK_FARM, GAS_SPHERE -> 4096000;
            case CRYO_TANK -> 1024000;
            case JUNCTION_BOX -> 6400;
            case SWITCHBOARD -> 25600;
            default -> 1024;
        };
        rating = switch (type) {
            case CAPACITOR_BOX -> 64;
            case BATTERY_CABINET, JUNCTION_BOX -> 128;
            case STORAGE_ARRAY -> 2048;
            case SUBSTATION, HYDRO_STATION -> 4096;
            default -> 512;
        };
        for (int i = 0; i < ports.length; i++) {
            ports[i] = new Port(i);
            mode[i] = type.compact() ? (i == EnumFace.SOUTH.ordinal() ? IN : OUT) : (i >= 6 ? IN : OUT);
            if (type == BRAKE_BOX) mode[i] = IN;
            if ((type == POWER_METER || type == STEP_UP) && i != EnumFace.SOUTH.ordinal() && i != EnumFace.NORTH.ordinal()) mode[i] = OFF;
            limit[i] = type == CAPACITOR_BOX ? 2 : rating == LIMITS[3] ? 3 : rating >= LIMITS[7] ? 7 : 5;
            priority[i] = 2;
        }
    }

    private boolean alive() { return tile.powerUnit() == this && tile.gridOnline(); }

    public RustedEnergyStorage face(EnumFace face) {
        if (!type.compact()) return null;
        var rotation = AssemblerStructure.rotation(tile.getWorldObj().getBlockMetadata(tile.xCoord, tile.yCoord, tile.zCoord));
        for (EnumFace local : EnumFace.values()) if (rotation.rotate(local) == face) {
            var port = ports[local.ordinal()];
            return type == STEP_UP && port.canReceive() ? new VoltageInput(port, type.supplyVoltage()) : port;
        }
        return null;
    }

    // Output order is left to right, then front to back, as seen from the controller.
    public RustedEnergyStorage endpoint(int x, int y, int z) {
        if (type.compact() || type.vessel() || type == FREIGHT_SILO) return null;
        var rotation = AssemblerStructure.rotation(tile.getWorldObj().getBlockMetadata(tile.xCoord, tile.yCoord, tile.zCoord));
        for (int i = 0; i < 8; i++) {
            BlockPos local;
            if (type == HYDRO_STATION) {
                if (i >= 2) continue;
                local = new BlockPos(i == 0 ? -1 : 1, 2, 0);
            } else if (type == SUBSTATION || type == STORAGE_ARRAY) {
                if (i >= 6) local = new BlockPos(i == 6 ? -2 : 2, 0, 2);
                else if (type == SUBSTATION) local = new BlockPos(1 - i % 3, 3, i / 3 * 2);
                else if (i < 2) local = new BlockPos(0, 3, i * 2);
                else continue;
            } else if (i >= 6) local = new BlockPos(i == 6 ? -1 : 1, 0, type == SWITCHBOARD ? 1 : 2);
            else if (type == SWITCHBOARD) local = new BlockPos(1 - i % 3, 1, i / 3);
            else if (i < 2) local = new BlockPos(0, i == 0 ? 2 : 1, i == 0 ? 0 : 2);
            else continue;
            var delta = rotation.rotate(local);
            if (tile.xCoord + delta.x() == x && tile.yCoord + delta.y() == y && tile.zCoord + delta.z() == z)
                return type == STORAGE_ARRAY && i >= 6 ? new VoltageInput(ports[i], 2048) : ports[i];
        }
        return null;
    }

    public int percent() { return (int) (energy * 100L / capacity); }
    public int atPercent(int percent) { return (int) ((long) capacity * percent / 100); }
    public int comparator() {
        return type == POWER_METER || type == BRAKE_BOX ? Math.min(15, (inRate * 15 + rating - 1) / rating)
                : energy == 0 ? 0 : 1 + energy * 14 / capacity;
    }

    private int trackedPercent() {
        if (sources.isEmpty()) return percent();
        long stored = 0, maximum = 0;
        var it = sources.values().iterator();
        while (it.hasNext()) {
            Supply source = it.next();
            if (epoch - source.seen > 40) {
                it.remove();
                continue;
            }
            stored += source.energy;
            maximum += source.capacity;
        }
        return maximum > 0 ? (int)(stored * 100 / maximum) : percent();
    }

    private void begin(long now) {
        if (epoch == now) return;
        epoch = now;
        // A live feeder can empty the bus each tick. Count a blackout only if no input arrived.
        if (type == SUBSTATION) {
            if (received == 0 && energy == 0) {
                if (++blackoutTicks >= 40) {
                    blackoutTicks = 40;
                    restartTicks = 160;
                }
            } else {
                blackoutTicks = 0;
                if (restartTicks > 0) restartTicks--;
            }
        }
        Arrays.fill(moved, 0);
        received = sent = 0;
        powered = tile.getWorldObj().isBlockIndirectlyGettingPowered(tile.xCoord, tile.yCoord, tile.zCoord);
        int charge = trackedPercent();
        while (level > 0 && charge < thresholds[level - 1]) level--;
        while (level < 4 && charge >= thresholds[level] + margin) level++;
        if (distribution && automatic) {
            for (int i = 0; i < 6; i++)
                if (mode[i] == OUT && priority[i] > level) shedFaces |= usedFaces & (1 << i);
        } else shedFaces = 0;
    }

    // Only the coaxial wheel behind the stator can drive it. The wheel debits its shared tick budget.
    private void drawShaft() {
        var world = tile.getWorldObj();
        var back = AssemblerStructure.front(world.getBlockMetadata(tile.xCoord, tile.yCoord, tile.zCoord)).getOpposite();
        int x = tile.xCoord + 3 * back.getNeighborX(0), y = tile.yCoord + 1, z = tile.zCoord + 3 * back.getNeighborZ(0);
        if (energy >= capacity || !world.blockExists(x, y, z)
                || !(world.getBlockTileEntity(x, y, z) instanceof com.pixulse.machines.machine.waterwheel.WaterWheelTile wheel)) return;
        var shaft = wheel.getEnergyStorage(back.getOpposite());
        if (shaft == null) return;
        int n = shaft.extractEnergy(Math.min(capacity - energy, rating - received), false);
        if (n <= 0) return;
        received += n;
        sumIn += n;
        energy += n;
        changed();
        tile.recordActivity("hydro");
    }

    public boolean tick() {
        if (type.vessel()) energy = tile.fluidTank().getAmount();
        begin(tile.getWorldObj().getTotalWorldTime());
        if (type == HYDRO_STATION) drawShaft();
        if (++ticks == 20) {
            inRate = sumIn / 20;
            outRate = sumOut / 20;
            history[historyNext] = sumOut;
            historyNext = (historyNext + 1) % history.length;
            seconds = Math.min(history.length, seconds + 1);
            average = Arrays.stream(history).sum() / (20 * seconds);
            ticks = sumIn = sumOut = 0;
            int signal = comparator();
            if (signal != comparatorLevel) {
                comparatorLevel = signal;
                tile.getWorldObj().func_96440_m(tile.xCoord, tile.yCoord, tile.zCoord, type.controller.blockID);
            }
        }
        return inRate + outRate > 0 || (storage || type.vessel()) && energy > 0;
    }

    private int enabledTier() {
        return Math.min(automatic ? level : 4, (160 - restartTicks) / 40);
    }

    private boolean allowed(int i) {
        return (signal[i] == 0 || (signal[i] == 1) == powered)
                && (mode[i] != OUT || priority[i] <= enabledTier());
    }

    // Keep room for higher priority branches that recently requested power. Equal ranks rotate.
    private int outputRoom(int i) {
        int cutoff = storage ? Math.max(floor, powered ? 0 : reserve) : 0;
        int available = Math.min(rating - sent, energy - atPercent(cutoff));
        if (!distribution) return available;
        int first = Math.floorMod(epoch, 6);
        for (int j = 0; j < 6; j++) {
            if (mode[j] != OUT || !allowed(j) || epoch - lastDemand[j] > 4) continue;
            if (priority[j] < priority[i] || priority[j] == priority[i]
                    && (j + 6 - first) % 6 < (i + 6 - first) % 6)
                available -= Math.max(0, Math.min(demand[j], LIMITS[limit[j]]) - moved[j]);
        }
        return available;
    }

    // A real delivery qualifies a branch. Simulated capacity checks never count.
    private int usedFaces, shedFaces, priorities;

    private void recordOutput(int face) {
        if (type == POWER_METER && total >= 4000) tile.recordActivity("meter");
        if (storage && powered && reserve > floor && energy < atPercent(reserve))
            tile.recordActivity("reserve");
        if (!distribution) return;
        int bit = 1 << face;
        usedFaces |= bit;
        if (type == JUNCTION_BOX && Integer.bitCount(usedFaces) >= 2) tile.recordActivity("split");
        if (type == SWITCHBOARD) {
            tile.recordActivity("board");
            priorities |= 1 << priority[face];
            if (automatic && (priorities & 1) != 0 && priorities > 1) tile.recordActivity("priority");
        }
        if (automatic && (shedFaces & bit) != 0) tile.recordActivity("restore");
    }

    public void delivered(int voltage) {
        if (type == STEP_UP && voltage == 512) tile.recordActivity("step_up");
        if (type == SUBSTATION && voltage == 2048) tile.recordActivity("substation");
    }

    public final class Port implements StoragePort {
        @Override public Object bank() { return storage ? PowerUnit.this : null; }
        private final int i;
        private Port(int i) { this.i = i; }
        public int voltage() {
            if (type == SUBSTATION) return 2048;
            if (type == STORAGE_ARRAY) return 8192;
            return type == STEP_UP ? 512 : 128;
        }
        public PowerUnit unit() { return PowerUnit.this; }
        @Override public int getEnergyStored() { return energy; }
        @Override public int getMaxEnergyStored() { return capacity; }
        @Override public boolean canReceive() { return mode[i] == IN && alive(); }
        @Override public boolean canExtract() { return mode[i] == OUT && alive(); }

        @Override public int receiveEnergy(int amount, boolean simulate) {
            if (amount <= 0 || !canReceive()) return 0;
            begin(tile.getWorldObj().getTotalWorldTime());
            if (!allowed(i)) return 0;
            int n = Math.min(Math.min(amount, LIMITS[limit[i]] - moved[i]), rating - received);
            n = Math.min(n, atPercent(ceiling) - energy);
            if (n <= 0) return 0;
            if (!simulate) {
                if (type != BRAKE_BOX) energy += n;
                else total += n;
                received += n;
                if (type == STORAGE_ARRAY) tile.recordActivity("storage");
                if (type == BATTERY_STATION) tile.recordActivity("battery");
                moved[i] += n;
                sumIn += n;
                changed();
            }
            return n;
        }

        @Override public int extractEnergy(int amount, boolean simulate) {
            if (amount <= 0 || !canExtract()) return 0;
            begin(tile.getWorldObj().getTotalWorldTime());
            if (!allowed(i)) return 0;
            int n = Math.min(Math.min(amount, LIMITS[limit[i]] - moved[i]), outputRoom(i));
            if (n <= 0) return 0;
            if (!simulate) {
                energy -= n;
                sent += n;
                moved[i] += n;
                sumOut += n;
                total += n;
                peak = Math.max(peak, sent);
                recordOutput(i);
                changed();
            }
            return n;
        }
    }

    public static boolean prepare(RustedEnergyStorage from, RustedEnergyStorage to, int amount, long now) {
        if (to == null || !to.canReceive()) return false;
        if (from instanceof Port a && to instanceof Port b && a.unit() == b.unit()) return false;
        Object bank = StoragePort.bankOf(from);
        if (bank != null) {
            if (bank == StoragePort.bankOf(to)) return false;
            if (to instanceof Port b && b.unit().distribution) {
                var source = b.unit().sources.computeIfAbsent(bank, ignored -> new Supply());
                source.energy = from.getEnergyStored();
                source.capacity = from.getMaxEnergyStored();
                source.seen = now;
            }
        }
        if (from instanceof Port a && a.unit().distribution) {
            PowerUnit u = a.unit();
            u.demand[a.i] = to.receiveEnergy(amount, true);
            u.lastDemand[a.i] = now;
        }
        return true;
    }

    public void dissipate(int amount) {
        if (type == BRAKE_BOX && amount > 0) {
            total += amount;
            sumIn += amount;
            changed();
        }
    }

    private void changed() {
        tile.getWorldObj().markTileEntityChunkModified(tile.xCoord, tile.yCoord, tile.zCoord, tile);
    }

    public boolean action(int code) {
        int i = code / 10, key = code % 10;
        if (code < 0) return false;
        if (i < 6 && (distribution || storage && type.compact())) {
            switch (key) {
                case 0 -> { if (!type.compact()) mode[i] = mode[i] == OUT ? OFF : OUT;
                            else mode[i] = (mode[i] + 1) % 3; }
                case 1 -> limit[i] = LIMITS[limit[i]] >= Math.min(LIMITS[LIMITS.length - 1], rating) ? 0 : limit[i] + 1;
                case 2 -> { if (!distribution) return false; priority[i] = (priority[i] + 1) % 5; }
                case 3 -> signal[i] = (signal[i] + 1) % 3;
                case 4 -> label[i] = (label[i] + 1) % 10;
                default -> { return false; }
            }
        } else if (distribution && code == 60) automatic = !automatic;
        else if (distribution && code >= 61 && code <= 68) {
            int k = (code - 61) / 2;
            int next = thresholds[k] + (code % 2 == 1 ? -5 : 5);
            if (next < (k == 0 ? 5 : thresholds[k - 1] + 5)
                    || next > (k == 3 ? 90 : thresholds[k + 1] - 5)) return false;
            thresholds[k] = next;
        } else if (distribution && code == 69) margin = margin == 10 ? 0 : margin + 5;
        else if (storage && code >= 70 && code <= 75) {
            int delta = code % 2 == 0 ? -5 : 5;
            if (code < 72) ceiling = Math.min(100, Math.max(Math.max(floor, reserve) + 5, ceiling + delta));
            else if (code < 74) floor = Math.min(ceiling - 5, Math.max(0, floor + delta));
            else reserve = Math.min(ceiling - 5, Math.max(0, reserve + delta));
        } else if ((type == BRAKE_BOX || type == POWER_METER) && code == 76) {
            peak = 0;
            total = 0;
        } else return false;
        changed();
        return true;
    }

    // Values are sent as unsigned 16-bit words through the standard container property channel.
    public void snapshot(int[] v) {
        v[0] = energy; v[1] = energy >>> 16; v[2] = inRate; v[3] = outRate;
        v[4] = average; v[5] = peak;
        for (int i = 0; i < 4; i++) v[6 + i] = (int)(total >>> (16 * i));
        v[10] = ceiling; v[11] = floor; v[12] = reserve;
        v[13] = automatic ? 1 : 0; v[14] = enabledTier(); v[15] = margin;
        System.arraycopy(thresholds, 0, v, 16, 4);
        for (int i = 0; i < 6; i++)
            v[20 + i] = mode[i] | limit[i] << 2 | priority[i] << 5 | signal[i] << 8 | label[i] << 10;
        if (type.vessel()) v[2] = tile.fluidTank().getFluid() == null ? 0 : tile.fluidTank().getFluid().ordinal() + 1;
        v[26] = trackedPercent(); v[27] = powered ? 1 : 0;
    }

    public void save(NBTTagCompound tag) {
        var n = new NBTTagCompound();
        n.setInteger("Energy", energy);
        n.setInteger("Peak", peak);
        n.setInteger("Restart", restartTicks);
        n.setInteger("Blackout", blackoutTicks);
        n.setLong("Total", total);
        n.setInteger("UsedFaces", usedFaces);
        n.setInteger("ShedFaces", shedFaces);
        n.setInteger("Priorities", priorities);
        int[] values = new int[28];
        snapshot(values);
        values[14] = level;
        n.setIntArray("Options", Arrays.copyOfRange(values, 10, 26));
        tag.setTag("Grid", n);
    }

    public void load(NBTTagCompound tag) {
        if (!tag.hasKey("Grid")) return;
        var n = tag.getCompoundTag("Grid");
        energy = Math.max(0, Math.min(capacity, n.getInteger("Energy")));
        peak = n.getInteger("Peak");
        if (type == SUBSTATION) {
            restartTicks = Math.max(0, Math.min(160, n.getInteger("Restart")));
            blackoutTicks = Math.max(0, Math.min(40, n.getInteger("Blackout")));
        }
        total = n.getLong("Total");
        usedFaces = n.getInteger("UsedFaces");
        shedFaces = n.getInteger("ShedFaces");
        priorities = n.getInteger("Priorities");
        int[] v = n.getIntArray("Options");
        if (v.length != 16) return;
        if (v[0] >= 5 && v[0] <= 100 && v[1] >= 0 && v[1] < v[0] && v[2] >= 0 && v[2] < v[0]) {
            ceiling = v[0]; floor = v[1]; reserve = v[2];
        }
        automatic = distribution && v[3] == 1;
        level = Math.max(0, Math.min(4, v[4]));
        margin = Math.max(0, Math.min(10, v[5]));
        for (int i = 0; i < 4; i++) thresholds[i] = Math.max(0, Math.min(100, v[6 + i]));
        if (!distribution && !(storage && type.compact())) return;
        for (int i = 0; i < 6; i++) {
            int bits = v[10 + i];
            mode[i] = Math.min(OUT, bits & 3);
            limit[i] = Math.min(LIMITS.length - 1, bits >> 2 & 7);
            priority[i] = Math.min(4, bits >> 5 & 7);
            signal[i] = Math.min(2, bits >> 8 & 3);
            label[i] = Math.min(9, bits >> 10 & 15);
        }
    }
}
