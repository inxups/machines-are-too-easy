package com.pixulse.machines.machine.assembler;

import com.pixulse.machines.register.IndustrialMachine;
import net.minecraft.*;
import static com.pixulse.machines.register.IndustrialMachine.*;
import static com.pixulse.machines.register.IndustrialPart.*;

public final class Warehouse {
    final AssemblerTile tile;
    final IndustrialMachine type;
    public final Stock stock;
    static final int TERMINAL_COST = 32;
    final int power, throughput;
    int mode, signal, racks;
    private final int[] modules = new int[3];
    void dropModules() {
        for (int i = 0; i < racks; i++) {
            var item = switch (modules[i]) {
                case 512 -> RACK_MODULE.item;
                case 1024 -> DENSE_MODULE.item;
                case 2048 -> ROBOT_MODULE.item;
                default -> null;
            };
            if (item != null)
                tile.getWorldObj().spawnEntityInWorld(new EntityItem(tile.getWorldObj(), tile.xCoord + .5,
                        tile.yCoord + .5, tile.zCoord + .5, new ItemStack(item, 1)));
        }
        racks = 0;
    }
    private long epoch = Long.MIN_VALUE;
    private int spent;
    final StockLink link;

    Warehouse(AssemblerTile tile, IndustrialMachine type) {
        this.tile = tile;
        this.type = type;
        int capacity = switch (type) {
            case STEEL_CABINET -> 108;
            case BULK_BIN -> 65536;
            case RACK_WAREHOUSE -> 512;
            case TOWER_SILO -> 1048576;
            case AUTO_WAREHOUSE -> 2048;
            case FREIGHT_STATION -> 256;
            case CONTAINER_DEPOT -> 1024;
            default -> 0;
        };
        stock = new Stock(capacity, type == TOWER_SILO || type == BULK_BIN);
        stock.notify = this::changed;
        power = switch (type) {
            case RACK_WAREHOUSE, STOCK_TERMINAL -> 32;
            case TOWER_SILO, FREIGHT_STATION -> 64;
            case AUTO_WAREHOUSE, CONTAINER_DEPOT -> 256;
            default -> 0;
        };
        throughput = switch (type) {
            case TOWER_SILO, AUTO_WAREHOUSE, CONTAINER_DEPOT -> 512;
            case RACK_WAREHOUSE -> 256;
            case FREIGHT_STATION -> 128;
            default -> 384;
        };
        link = new StockLink(tile);
        stock.clock = () -> tile.getWorldObj() == null ? 0L : tile.getWorldObj().getTotalWorldTime();
    }

    boolean station() {
        return type == FREIGHT_STATION || type == CONTAINER_DEPOT;
    }
    boolean hub() {
        return type == STOCK_CENTER || type == STOCK_TERMINAL;
    }
    boolean powered() {
        return tile.gridOnline() && (type != STOCK_CENTER || link.ready);
    }

    private void changed() {
        tile.markDirty();
        if (stock.capacity > 0)
            setSignal(stock.used == 0 ? 0 : 1 + stock.used * 14 / stock.capacity);
    }
    void setSignal(int n) {
        if (n == signal)
            return;
        signal = n;
        if (tile.gridOnline())
            tile.getWorldObj().func_96440_m(tile.xCoord, tile.yCoord, tile.zCoord, type.controller.blockID);
    }

    boolean tick() {
        long now = tile.getWorldObj().getTotalWorldTime();
        if (type == STOCK_CENTER) {
            link.ready = tile.pay(32);
            return link.ready;
        }
        if (type == STOCK_SENSOR && now % 5 == 0)
            setSignal(link.readSensor());
        if (station() && mode != 0 && now % 10 == 0)
            Freight.transfer(tile, mode);
        return spent > 0 && epoch == now / 10;
    }

    public int allowance() {
        if (!tile.gridOnline() || stock.capacity == 0)
            return 0;
        long period = tile.getWorldObj().getTotalWorldTime() / 10;
        if (period != epoch) {
            epoch = period;
            spent = 0;
        }
        if (spent == 0 && tile.energyBuffer().getEnergyStored() < power * 10)
            return 0;
        return throughput - spent;
    }
    /** Only actual pipe arrivals can close an automatic order. Manual deposits do not qualify. */
    public void deliver(ItemStack stack, int count, IInventory source) {
        long now = stock.clock.getAsLong();
        Stock.Entry before = stock.find(stack);
        int previous = before == null ? 0 : before.automaticTarget;
        int due = stock.pending(new Stock.Key(stack), now);
        int accepted = stock.insert(stack, count);
        if (accepted <= 0 || due <= 0) return;
        tile.recordActivity("receipt");
        if (accepted > due || !(source instanceof AssemblerTile machine)
                || machine.order == null || machine.order.parent() != this) return;
        var recipe = machine.selectedRecipe();
        if (recipe == null || recipe.products().isEmpty()
                || !new Stock.Key(recipe.products().get(0)).equals(new Stock.Key(stack))) return;
        Stock.Entry entry = stock.find(stack);
        int low = entry.min > 0 ? entry.min : 64;
        int high = entry.max > 0 ? entry.max : Math.max(256, low * 4);
        if (previous != high && entry.count - accepted > low) return;
        if (accepted == due && entry.count == high) tile.recordActivity("restocked");
        else entry.automaticTarget = high;
    }

    public void charge(int n) {
        if (spent == 0)
            tile.pay(power * 10);
        spent += n;
    }

    boolean install(ServerPlayer player, ItemStack held) {
        if (held == null || type != AUTO_WAREHOUSE && type != STOCK_CENTER || racks >= 3)
            return false;
        int extra = held.getItem() == RACK_MODULE.item ? 512
                : held.getItem() == DENSE_MODULE.item  ? 1024
                : held.getItem() == ROBOT_MODULE.item  ? 2048
                                                       : 0;
        if (extra == 0 || type == STOCK_CENTER && link.limit >= 512)
            return false;
        if (type == STOCK_CENTER)
            link.limit = Math.min(512, link.limit + extra / 8);
        else
            stock.capacity += extra;
        modules[racks++] = extra;
        player.inventory.decrStackSize(player.inventory.currentItem, 1);
        changed();
        StockLink.message(player, "upgrade", type == STOCK_CENTER ? link.limit : stock.capacity);
        return true;
    }

    void save(NBTTagCompound tag) {
        tag.setInteger("RackSlots", stock.capacity);
        tag.setInteger("RackCount", racks);
        tag.setIntArray("InstalledModules", modules.clone());
        tag.setInteger("DockMode", mode);
        stock.save(tag);
        link.save(tag);
    }
    void load(NBTTagCompound tag) {
        racks = Math.min(3, Math.max(0, tag.getInteger("RackCount")));
        int[] installed = tag.getIntArray("InstalledModules");
        System.arraycopy(installed, 0, modules, 0, Math.min(3, installed.length));
        if (type == AUTO_WAREHOUSE)
            stock.capacity = Math.min(8192, Math.max(2048, tag.getInteger("RackSlots")));
        mode = Math.floorMod(tag.getInteger("DockMode"), 3);
        stock.notify = null;
        stock.load(tag);
        stock.notify = this::changed;
        signal = stock.used == 0 ? 0 : 1 + stock.used * 14 / stock.capacity;
        link.load(tag);
    }
}
