package com.pixulse.machines.machine.assembler;

import com.pixulse.machines.register.MATEAdvancements;

import com.pixulse.machines.register.IndustrialMachine;
import moddedmite.rustedironcore.network.Network;
import moddedmite.rustedironcore.network.Packet;
import moddedmite.rustedironcore.network.PacketByteBuf;
import moddedmite.rustedironcore.network.PacketReader;
import net.minecraft.*;
import java.util.*;

import static com.pixulse.machines.register.IndustrialMachine.*;

/** No virtual inventory slots are exposed to vanilla click or shift-click handling. */
public final class StockContainer extends Container {
    public static final int ROWS = 12;
    private static final ResourceLocation PAGE = new ResourceLocation("mate", "stock_page");
    private static final ResourceLocation ACTION = new ResourceLocation("mate", "stock_action");
    public final IndustrialMachine type;
    private final Warehouse local;
    private Warehouse viewed;
    private Page lastPage;
    private int node, page, pages, nodes, revision = -1, nonce, lastTick, lastAction = -1;
    private boolean filter, sort;
    private final Stock.Entry[] entries = new Stock.Entry[ROWS];
    public final ItemStack[] icons = new ItemStack[ROWS];
    public final int[] counts = new int[ROWS], floors = new int[ROWS], ceilings = new int[ROWS];
    public final int[] inTransit = new int[ROWS];
    public int incoming, outgoing, matched, offline;
    private int found, missing;
    public int current, pageCount, index, length, used, capacity, flags, x, y, z, energy;
    public StockContainer(EntityPlayer p, AssemblerTile tile) {
        super(p);
        local = tile.warehouse();
        type = tile.industrialMachine();
        for (int i = 0; i < 36; i++)
            addSlotToContainer(new Slot(p.inventory, i, 9 + i % 9 * 18, i < 9 ? 206 : 148 + (i / 9 - 1) * 18));
    }
    public static void registerClient() {
        PacketReader.registerClientPacketReader(PAGE, Page::new);
    }
    public static void registerServer() {
        PacketReader.registerServerPacketReader(ACTION, Action::new);
    }

    private record Action(int window, int nonce, int button) implements Packet {
        Action(PacketByteBuf b) {
            this(b.readInt(), b.readInt(), b.readInt());
        }
        public ResourceLocation getChannel() {
            return ACTION;
        }
        public void write(PacketByteBuf b) {
            b.writeInt(window);
            b.writeInt(nonce);
            b.writeInt(button);
        }
        public void apply(EntityPlayer p) {
            if (p instanceof ServerPlayer && p.openContainer instanceof StockContainer m && window == m.windowId
                    && nonce == m.nonce && m.canInteractWith(p))
                m.act(button);
        }
    }
    public void request(int button) {
        Network.sendToServer(new Action(windowId, nonce, button));
    }

    private static final class Page implements Packet {
        final int[] state;
        final ItemStack[] items = new ItemStack[ROWS];
        Page(StockContainer m) {
            var w = m.viewed;
            int bits = (m.filter ? 2 : 0) | (m.sort ? 4 : 0) | (w != null && w.stock.lock ? 1 : 0);
            state = new int[18 + 4 * ROWS];
            int[] header = {m.windowId, m.nonce, m.page, m.pages, m.node, m.nodes, bits, w == null ? 0 : w.stock.used,
                    w == null ? 0 : w.stock.capacity, w == null ? 0 : w.tile.xCoord, w == null ? 0 : w.tile.yCoord,
                    w == null ? 0 : w.tile.zCoord, w == null ? 0 : w.tile.energyBuffer().getEnergyStored(), 0};
            System.arraycopy(header, 0, state, 0, header.length);
            long now = m.world.getTotalWorldTime();
            state[14] = w == null ? 0 : w.stock.rate(0, now);
            state[15] = w == null ? 0 : w.stock.rate(1, now);
            state[16] = m.found;
            state[17] = m.missing;
            for (int i = 0; i < ROWS; i++) {
                var e = m.entries[i];
                if (e == null)
                    continue;
                items[i] = e.copy(1);
                int offset = 18 + 4 * i;
                state[offset] = e.count;
                state[offset + 1] = e.min;
                state[offset + 2] = e.max;
                state[offset + 3] = w.stock.pending(e.key, now);
            }
        }
        Page(PacketByteBuf b) {
            state = new int[18 + 4 * ROWS];
            for (int i = 0; i < state.length; i++) state[i] = b.readInt();
            for (int i = 0; i < ROWS; i++)
                if (b.readInt() != 0)
                    items[i] = b.readItemStack();
        }
        public ResourceLocation getChannel() {
            return PAGE;
        }
        public void write(PacketByteBuf b) {
            for (int v : state) b.writeInt(v);
            for (var item : items) {
                b.writeInt(item == null ? 0 : 1);
                if (item != null)
                    b.writeItemStack(item);
            }
        }
        public void apply(EntityPlayer p) {
            if (!p.worldObj.isRemote || !(p.openContainer instanceof StockContainer m) || m.windowId != state[0])
                return;
            m.nonce = state[1];
            m.current = state[2];
            m.pageCount = state[3];
            m.index = state[4];
            m.length = state[5];
            m.flags = state[6];
            m.used = state[7];
            m.capacity = state[8];
            m.x = state[9];
            m.y = state[10];
            m.z = state[11];
            m.energy = state[12];
            m.incoming = state[14];
            m.outgoing = state[15];
            m.matched = state[16];
            m.offline = state[17];
            for (int i = 0; i < ROWS; i++) {
                m.icons[i] = items[i];
                m.counts[i] = state[18 + 4 * i];
                m.floors[i] = state[19 + 4 * i];
                m.ceilings[i] = state[20 + 4 * i];
                m.inTransit[i] = state[21 + 4 * i];
            }
        }
    }

    @Override
    public boolean canInteractWith(EntityPlayer p) {
        return world.isRemote || local.tile.warehouse() == local && local.tile.canUseGui(p);
    }

    private Warehouse resolve() {
        nodes = 0;
        if (!local.hub())
            return local;
        if (type == STOCK_TERMINAL && local.tile.energyBuffer().getEnergyStored() < Warehouse.TERMINAL_COST)
            return null;
        var center = type == STOCK_CENTER ? local : local.link.parent();
        if (center == null || center.type != STOCK_CENTER || !center.powered())
            return null;
        nodes = center.link.size();
        if (nodes == 0)
            return null;
        node = Math.floorMod(node, nodes);
        var w = center.link.node(node);
        return w != null && w.stock.capacity > 0
                        && player.canPlayerEdit(
                                w.tile.xCoord, w.tile.yCoord, w.tile.zCoord, player.getHeldItemStack())
                ? w
                : null;
    }

    @Override
    public void detectAndSendChanges() {
        super.detectAndSendChanges();
        if (world.isRemote || player.openContainer != this || !(player instanceof ServerPlayer server))
            return;
        if (nonce != 0 && player.ticksExisted - lastTick < 5)
            return;
        lastTick = player.ticksExisted;
        sync(server, false);
    }

    private void sync(ServerPlayer server, boolean force) {
        int prev = nodes;
        var w = resolve();
        if (!force && player.ticksExisted % 20 >= 5 && nonce != 0 && prev == nodes && w == viewed
                && (w == null || revision == w.stock.revision))
            return;
        viewed = w;
        if (w != null && type == STOCK_TERMINAL && nonce == 0) MATEAdvancements.activity(server, "directory");
        Arrays.fill(entries, null);
        pages = 1;
        if (w != null) {
            var stock = w.stock;
            revision = stock.revision;
            if (filter) {
                ItemStack held = player.getHeldItemStack();
                if (held != null)
                    entries[0] = stock.find(held);
                page = 0;
            } else {
                var rows = stock.pageIndex(sort);
                pages = Math.max(1, (rows.size() + ROWS - 1) / ROWS);
                page = Math.floorMod(page, pages);
                for (int i = 0; i < ROWS && page * ROWS + i < rows.size(); i++)
                    entries[i] = rows.get(page * ROWS + i);
            }
        }
        Page packet = new Page(this);
        if (!force && lastPage != null && Arrays.equals(lastPage.state, packet.state)) {
            boolean same = true;
            for (int i = 0; i < ROWS; i++) {
                if (!ItemStack.areItemStacksEqual(lastPage.items[i], packet.items[i])) {
                    same = false;
                    break;
                }
            }
            if (same)
                return;
        }
        packet.state[1] = ++nonce;
        lastPage = packet;
        Network.sendToClient(server, packet);
    }

    private void act(int id) {
        if (id < 0 || id >= 70 || lastAction == player.ticksExisted)
            return;
        lastAction = player.ticksExisted;
        if (id == 0 || id == 1)
            page += id == 0 ? -1 : 1;
        else if (id == 2 || id == 3) {
            node += id == 2 ? -1 : 1;
            page = 0;
        } else if (id == 4) {
            filter = !filter;
            page = 0;
            found = missing = 0;
            if (filter && local.hub() && player.getHeldItemStack() != null) {
                var center = type == STOCK_CENTER ? local : local.link.parent();
                if (center != null && center.powered()) {
                    int first = -1;
                    var key = new Stock.Key(player.getHeldItemStack());
                    for (int i = 0; i < center.link.size(); i++) {
                        var w = center.link.node(i);
                        if (w == null
                                || !player.canPlayerEdit(
                                        w.tile.xCoord, w.tile.yCoord, w.tile.zCoord, player.getHeldItemStack())) {
                            missing++;
                            continue;
                        }
                        var e = w.stock.entries.get(key);
                        if (e != null && e.count > 0) {
                            if (first < 0)
                                first = i;
                            found += e.count;
                        }
                    }
                    if (first >= 0)
                        node = first;
                    if (first >= 0 && type == STOCK_TERMINAL)
                        MATEAdvancements.activity((ServerPlayer) player, "lookup");
                    StockLink.message((ServerPlayer) player, "result", found, missing);
                }
            }
        } else if (id == 5) {
            sort = !sort;
            page = 0;
        } else if (viewed != null && viewed == resolve()) {
            var stock = viewed.stock;
            boolean remote = local != viewed;
            if (id == 6)
                stock.toggle();
            else if (id >= 7 && id <= 9) {
                for (int i = 0; i < player.inventory.mainInventory.length; i++) {
                    if (id == 7 && i != player.inventory.currentItem)
                        continue;
                    var s = player.inventory.mainInventory[i];
                    if (s == null || id == 8 && stock.find(s) == null)
                        continue;
                    int room = remote ? viewed.allowance() : Integer.MAX_VALUE;
                    if (room <= 0 || remote && local.tile.energyBuffer().getEnergyStored() < Warehouse.TERMINAL_COST)
                        break;
                    int n = stock.insert(s, room);
                    if (n > 0) {
                        player.inventory.decrStackSize(i, n);
                        if (remote) {
                            viewed.charge(n);
                            local.tile.pay(Warehouse.TERMINAL_COST);
                        }
                    }
                }
            } else if (id >= 10 && id < 70) {
                int i = (id - 10) % ROWS, op = (id - 10) / ROWS;
                var e = entries[i];
                if (e != null && stock.entries.get(e.key) == e) {
                    if (op <= 1) {
                        int n = Math.min(e.count, op == 1 ? 1 : e.sample.getMaxStackSize());
                        if (remote)
                            n = Math.min(n, Math.min(e.available(), viewed.allowance()));
                        if (n > 0 && (!remote || local.tile.energyBuffer().getEnergyStored() >= Warehouse.TERMINAL_COST)) {
                            for (int slot = 0; slot < player.inventory.mainInventory.length && n > 0; slot++) {
                                var s = player.inventory.mainInventory[slot];
                                if (s != null && (!s.isStackable() || !e.key.equals(new Stock.Key(s))))
                                    continue;
                                int old = s == null ? 0 : s.stackSize;
                                int take = Math.min(n,
                                        Math.min(
                                                player.inventory.getInventoryStackLimit(), e.sample.getMaxStackSize())
                                                - old);
                                if (take <= 0)
                                    continue;
                                stock.take(e, take);
                                if (type == STOCK_TERMINAL) MATEAdvancements.activity((ServerPlayer) player, "remote");
                                player.inventory.setInventorySlotContents(slot, e.copy(old + take));
                                if (remote)
                                    viewed.charge(take);
                                n -= take;
                                if (remote) {
                                    local.tile.pay(Warehouse.TERMINAL_COST);
                                    break;
                                }
                            }
                        }
                    } else {
                        if (op == 2)
                            e.min = next(e.min);
                        if (op == 3)
                            e.max = next(e.max);
                        if (op == 4)
                            e.min = e.max = 0;
                        if (e.max > 0 && e.min > e.max) {
                            if (op == 2)
                                e.max = 0;
                            else
                                e.min = 0;
                        }
                        if (e.count == 0 && e.min == 0 && e.max == 0 && !stock.lock) {
                            stock.entries.remove(e.key);
                            stock.invalidateIndex();
                        }
                        e.automaticTarget = 0;
                        if (e.min > 0 && e.max > e.min) MATEAdvancements.activity((ServerPlayer) player, "limits");
                        stock.changed();
                    }
                }
            }
            player.inventory.onInventoryChanged();
            super.detectAndSendChanges();
        }
        sync((ServerPlayer) player, true);
    }
    private static int next(int n) {
        return n >= 1048576 ? 0 : n == 0 ? 1 : n * 4;
    }
}
