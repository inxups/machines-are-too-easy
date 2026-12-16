package com.pixulse.machines.machine.assembler;

import net.minecraft.ItemStack;
import net.minecraft.NBTTagCompound;
import net.minecraft.NBTTagList;
import java.util.*;

/** Counts, never oversized stacks. Samples are private copies and never handed to an inventory. */
public final class Stock {
    record Key(int id, int sub, int damage, net.minecraft.EnumQuality quality, boolean artifact, NBTTagCompound tag) {
        // ItemStack.writeToNBT renames its root tag. A mutable tag must never be a map key.
        private static NBTTagCompound normalized(NBTTagCompound tag) {
            return tag == null ? null : (NBTTagCompound) tag.copy().setName("tag");
        }
        Key(ItemStack s) {
            this(s.itemID, s.getItemSubtype(), s.getItemDamage(), s.getQuality(), s.isArtifact(),
                    normalized(s.getTagCompound()));
        }
    }
    public static final class Entry {
        final ItemStack sample;
        final Key key;
        int count, min, max;
        int automaticTarget;
        Entry(ItemStack s) {
            sample = s.copy();
            sample.stackSize = 1;
            key = new Key(sample);
        }
        int index;
        public ItemStack preview() {
            return sample;
        }
        public ItemStack copy(int amount) {
            var out = sample.copy();
            out.stackSize = amount;
            return out;
        }
        public int available() {
            return Math.max(0, count - min);
        }
    }

    final Map<Key, Entry> entries = new LinkedHashMap<>();
    private final Map<Long, Integer> totals = new HashMap<>();
    private final ArrayList<Entry> active = new ArrayList<>();
    private int cursor;
    final boolean bulk;
    int capacity, used, total, revision;
    boolean lock;
    Runnable notify;
    java.util.function.LongSupplier clock;
    private List<Entry> ordered, sorted;
    private final Map<Key, Shipment> shipments = new HashMap<>();
    private record Shipment(int amount, long expires) {}
    private long bucket = -1;
    private final int[][] traffic = new int[2][6];

    List<Entry> pageIndex(boolean sort) {
        if (ordered == null || ordered.size() != entries.size()) {
            ordered = List.copyOf(entries.values());
            sorted = null;
        }
        if (!sort)
            return ordered;
        if (sorted == null) {
            sorted = new ArrayList<>(ordered);
            sorted.sort(Comparator.comparingInt((Entry e) -> e.sample.itemID)
                            .thenComparingInt(e -> e.sample.getItemSubtype()));
        }
        return sorted;
    }
    void invalidateIndex() {
        ordered = sorted = null;
    }

    int pending(Key key, long now) {
        var lot = shipments.get(key);
        if (lot == null)
            return 0;
        if (now < lot.expires)
            return lot.amount;
        shipments.remove(key);
        return 0;
    }
    void dispatched(ItemStack product, long now) {
        Key key = new Key(product);
        shipments.put(key, new Shipment(pending(key, now) + product.stackSize, now + 1200));
    }
    boolean acceptsBatch(ItemStack product, int high, long now) {
        Entry e = find(product);
        int stock = e == null ? 0 : e.count;
        int due = pending(new Key(product), now);
        return product.stackSize + due <= Math.min(room(product), high - stock);
    }
    private void rotate(long now) {
        long target = now / 200;
        if (target == bucket)
            return;
        for (long i = Math.max(bucket + 1, target - 5); i <= target; i++) {
            traffic[0][(int) (i % 6)] = 0;
            traffic[1][(int) (i % 6)] = 0;
        }
        bucket = target;
    }
    int rate(int side, long now) {
        rotate(now);
        int n = 0;
        for (int count : traffic[side]) n += count;
        return n;
    }

    Stock(int capacity, boolean bulk) {
        this.capacity = capacity;
        this.bulk = bulk;
    }
    private static long id(int id, int subtype) {
        return ((long) id << 32) | (subtype & 0xffffffffL);
    }
    public int count(int item, int sub) {
        return item == 0 ? total : totals.getOrDefault(id(item, sub), 0);
    }
    public Entry find(ItemStack s) {
        return entries.get(new Key(s));
    }
    private final Map<Long, ArrayDeque<Entry>> byType = new HashMap<>();
    public Entry next(int item, int sub) {
        if (item != 0) {
            var q = byType.get(id(item, sub));
            if (q == null)
                return null;
            var e = q.removeFirst();
            q.addLast(e);
            return e;
        }
        if (active.isEmpty())
            return null;
        if (cursor >= active.size())
            cursor = 0;
        return active.get(cursor++);
    }
    public int size() {
        return active.size();
    }
    int stack(ItemStack s) {
        return bulk || !s.isStackable() ? 1 : Math.max(1, s.getMaxStackSize());
    }
    int units(int n, int size) {
        return n == 0 ? 0 : (n - 1) / size + 1;
    }

    public int room(ItemStack s) {
        if (capacity <= 0 || s == null || s.stackSize <= 0)
            return 0;
        if (bulk && Freight.pod(s))
            return 0;
        if (bulk && (s.hasTagCompound() || s.isArtifact() || !s.isStackable() || s.isItemStackDamageable()))
            return 0;
        Entry e = find(s);
        if (e == null && (lock || bulk) && !entries.isEmpty())
            return 0;
        int n = e == null ? 0 : e.count, size = stack(s);
        int room = (capacity - used + units(n, size)) * size - n;
        if (e != null && e.max > 0)
            room = Math.min(room, e.max - n);
        return Math.max(0, room);
    }

    public int insert(ItemStack s, int limit) {
        int n = Math.min(Math.min(limit, s.stackSize), room(s));
        if (n <= 0)
            return 0;
        Entry e = find(s);
        if (e == null) {
            e = new Entry(s);
            entries.put(e.key, e);
            invalidateIndex();
        }
        e.automaticTarget = 0;
        change(e, n);
        return n;
    }

    public void take(Entry e, int n) {
        if (n <= 0 || n > e.count || entries.get(e.key) != e)
            throw new IllegalArgumentException("Invalid withdrawal");
        change(e, -n);
    }

    private void change(Entry e, int delta) {
        int size = stack(e.sample);
        used += units(e.count + delta, size) - units(e.count, size);
        if (e.count == 0) {
            e.index = active.size();
            active.add(e);
            byType.computeIfAbsent(id(e.key.id, e.key.sub), k -> new ArrayDeque<>()).add(e);
        }
        e.count += delta;
        total += delta;
        if (clock != null && notify != null) {
            rotate(clock.getAsLong());
            traffic[delta > 0 ? 0 : 1][(int) (bucket % 6)] += Math.abs(delta);
            if (delta > 0 && !shipments.isEmpty()) {
                var lot = shipments.get(e.key);
                if (lot != null) {
                    if (lot.amount <= delta)
                        shipments.remove(e.key);
                    else
                        shipments.put(e.key, new Shipment(lot.amount - delta, lot.expires));
                }
            }
        }
        long key = id(e.key.id, e.key.sub);
        if (totals.merge(key, delta, Integer::sum) == 0)
            totals.remove(key);
        if (e.count == 0) {
            var q = byType.get(key);
            q.remove(e);
            if (q.isEmpty())
                byType.remove(key);
            int i = e.index;
            Entry last = active.remove(active.size() - 1);
            if (i < active.size()) {
                last.index = i;
                active.set(i, last);
            }
            if (!lock && e.min == 0 && e.max == 0) {
                entries.remove(e.key);
                invalidateIndex();
            }
        }
        changed();
    }
    void changed() {
        revision++;
        if (notify != null)
            notify.run();
    }
    void toggle() {
        lock = !lock;
        invalidateIndex();
        if (!lock)
            entries.values().removeIf(e -> e.count == 0 && e.min == 0 && e.max == 0);
        changed();
    }
    void save(NBTTagCompound tag) {
        var list = new NBTTagList();
        for (var e : entries.values()) {
            var row = new NBTTagCompound();
            e.sample.writeToNBT(row);
            row.setInteger("Quantity", e.count);
            row.setInteger("Floor", e.min);
            row.setInteger("Ceiling", e.max);
            list.appendTag(row);
        }
        tag.setTag("Stock", list);
        tag.setBoolean("Whitelist", lock);
    }
    void load(NBTTagCompound tag) {
        var list = tag.getTagList("Stock");
        for (int i = 0; i < list.tagCount(); i++) {
            var row = (NBTTagCompound) list.tagAt(i);
            var s = ItemStack.loadItemStackFromNBT(row);
            if (s == null)
                continue;
            var e = new Entry(s);
            e.min = Math.max(0, row.getInteger("Floor"));
            e.max = Math.max(0, row.getInteger("Ceiling"));
            if (entries.putIfAbsent(e.key, e) != null)
                continue;
            int n = Math.min(row.getInteger("Quantity"), (capacity - used) * stack(s));
            if (n > 0)
                change(e, n);
        }
        lock = tag.getBoolean("Whitelist");
    }
}
