package com.pixulse.machines.machine.assembler;

import com.pixulse.machines.register.MATEAdvancements;

import com.pixulse.machines.recipe.AssemblerRecipe;
import net.minecraft.*;
import java.util.ArrayList;
import java.util.concurrent.ThreadLocalRandom;
import static com.pixulse.machines.register.IndustrialMachine.*;

/** A link is data only. It never keeps another chunk loaded and never transports ingredients. */
final class StockLink {
    private record Address(int x, int y, int z, int dimension, long identity) {
        Address(AssemblerTile a) {
            this(a.xCoord, a.yCoord, a.zCoord, a.getWorldObj().getDimensionId(), a.warehouse().link.identity());
        }
        Address(NBTTagCompound tag) {
            this(tag.getInteger("X"), tag.getInteger("Y"), tag.getInteger("Z"), tag.getInteger("Dim"),
                    tag.getLong("Id"));
        }
        NBTTagCompound save() {
            var tag = new NBTTagCompound();
            tag.setInteger("X", x);
            tag.setInteger("Y", y);
            tag.setInteger("Z", z);
            tag.setInteger("Dim", dimension);
            tag.setLong("Id", identity);
            return tag;
        }
        Warehouse resolve(World w) {
            if (identity == 0 || w == null || dimension != w.getDimensionId() || !w.blockExists(x, y, z))
                return null;
            return w.getBlockTileEntity(x, y, z) instanceof AssemblerTile t && t.gridOnline() && t.warehouse() != null
                            && t.warehouse().link.id == identity
                    ? t.warehouse()
                    : null;
        }
    }

    private final AssemblerTile tile;
    private long id;
    private Address parent;
    private final ArrayList<Address> nodes = new ArrayList<>();
    private boolean filling;
    boolean ready;
    int limit = 64;
    private String recipe = "";
    private ItemStack sample;
    private long refresh;
    private boolean permitted;

    StockLink(AssemblerTile tile) {
        this.tile = tile;
    }

    private long identity() {
        if (id == 0) {
            id = ThreadLocalRandom.current().nextLong(1, Long.MAX_VALUE);
            tile.markDirty();
        }
        return id;
    }
    static void message(ServerPlayer player, String key, Object... values) {
        player.sendChatToPlayer(
                ChatMessageComponent.createFromTranslationWithSubstitutions("mate.stock." + key, values));
    }
    Warehouse parent() {
        return parent == null ? null : parent.resolve(tile.getWorldObj());
    }
    int size() {
        return nodes.size();
    }
    Warehouse node(int index) {
        if (index < 0 || index >= nodes.size())
            return null;
        var node = nodes.get(index).resolve(tile.getWorldObj());
        return node != null && node.link.parent != null && node.link.parent.identity == id ? node : null;
    }
    boolean attached() {
        return parent != null;
    }

    static void click(AssemblerTile tile, ServerPlayer player, ItemStack card) {
        var local = tile.warehouse();
        var tag = card.hasTagCompound() ? card.getTagCompound() : new NBTTagCompound();
        if (local != null && (local.type == STOCK_CENTER || local.stock.capacity > 0)
                && (player.isSneaking() || !tag.hasKey("Source") || local.type == STOCK_CENTER)) {
            tag.setCompoundTag("Source", new Address(tile).save());
            card.setTagCompound(tag);
            player.inventory.onInventoryChanged();
            message(player, "selected", tile.xCoord, tile.yCoord, tile.zCoord);
            return;
        }
        var a = new Address(tag.getCompoundTag("Source"));
        var src = a.resolve(tile.getWorldObj());
        if (src == null || !player.canPlayerEdit(a.x, a.y, a.z, card)) {
            if (tile.order != null) {
                tile.order = null;
                tile.markDirty();
                message(player, "off");
            } else
                message(player, "offline");
            return;
        }
        if (local != null && src.type == STOCK_CENTER && (local.stock.capacity > 0 || local.type == STOCK_TERMINAL)) {
            if (local.type == STOCK_TERMINAL) {
                local.link.parent = a.equals(local.link.parent) ? null : a;
                tile.markDirty();
                message(player, local.link.attached() ? "on" : "off");
                return;
            }
            var target = new Address(tile);
            src.link.nodes.removeIf(old
                    -> old.x == target.x && old.y == target.y && old.z == target.z
                            && old.identity != target.identity);
            if (src.link.nodes.remove(target)) {
                if (a.equals(local.link.parent))
                    local.link.parent = null;
                message(player, "off");
            } else {
                if (src.link.size() >= src.link.limit) {
                    message(player, "full");
                    return;
                }
                src.link.nodes.add(target);
                local.link.parent = a;
                message(player, "on");
            }
            tile.markDirty();
            src.tile.markDirty();
            return;
        }
        if (local != null && local.stock.capacity > 0) {
            tag.setCompoundTag("Source", new Address(tile).save());
            card.setTagCompound(tag);
            player.inventory.onInventoryChanged();
            message(player, "selected", tile.xCoord, tile.yCoord, tile.zCoord);
            return;
        }
        if (src.stock.capacity > 0 && local != null && local.type == STOCK_SENSOR) {
            local.link.parent = a.equals(local.link.parent) ? null : a;
            tile.markDirty();
            message(player, local.link.attached() ? "on" : "off");
            return;
        }
        if (local == null && tile.powerUnit() == null && src.stock.capacity > 0) {
            if (tile.order != null) {
                tile.order = null;
                message(player, "off");
            } else {
                var r = tile.selectedRecipe();
                if (r == null || r.products().isEmpty()) {
                    message(player, "lockFirst");
                    return;
                }
                tile.order = new StockLink(tile);
                tile.order.parent = a;
                tile.order.recipe = r.id();
                MATEAdvancements.activity(player, "bind");
                message(player, "on");
            }
            tile.markDirty();
            return;
        }
        message(player, "invalid");
    }

    void monitor(ItemStack s) {
        sample = s == null ? null : s.copy();
        tile.markDirty();
    }
    int readSensor() {
        var wh = parent();
        if (wh == null)
            return 0;
        if (sample == null)
            return wh.signal;
        var e = wh.stock.find(sample);
        if (e == null)
            return 0;
        if (e.min > 0 && e.count < e.min) tile.recordActivity("alarm");
        return e.min > 0 ? e.count < e.min ? 15 : 0 : e.count > 0 ? 15 : 0;
    }

    // Only the locked recipe runs. Physical input slots reserve its ingredients.
    boolean permit(AssemblerRecipe r) {
        if (r == null || !recipe.equals(r.id()) || r.products().isEmpty())
            return false;
        long now = tile.getWorldObj().getTotalWorldTime();
        if (now < refresh && !permitted)
            return false;
        var wh = parent();
        var center = wh == null ? null : wh.link.parent();
        if (wh == null || center == null || center.type != STOCK_CENTER || !center.powered()) {
            refresh = now + 10;
            return permitted = false;
        }
        var product = r.products().get(0);
        var e = wh.stock.find(product);
        int count = e == null ? 0 : e.count;
        int low = e != null && e.min > 0 ? e.min : 64;
        int high = e != null && e.max > 0 ? e.max : Math.max(256, low * 4);
        low = Math.min(low, high);
        boolean previous = filling;
        if (count <= low)
            filling = true;
        if (count >= high || count + product.stackSize > high && count > low)
            filling = false;
        if (previous != filling)
            tile.markDirty();
        refresh = now + 10;
        return permitted = filling && wh.stock.acceptsBatch(product, high, now);
    }

    void dispatched(AssemblerRecipe r) {
        var wh = parent();
        if (wh != null && !r.products().isEmpty()) {
            var product = r.products().get(0);
            wh.stock.dispatched(product, tile.getWorldObj().getTotalWorldTime());
            tile.recordActivity("dispatch");
        }
        permitted = false;
        refresh = 0;
    }

    void save(NBTTagCompound root) {
        var tag = new NBTTagCompound();
        tag.setLong("Id", id);
        tag.setInteger("Limit", limit);
        if (parent != null)
            tag.setCompoundTag("Parent", parent.save());
        var list = new NBTTagList();
        for (var n : nodes) list.appendTag(n.save());
        tag.setTag("Nodes", list);
        tag.setBoolean("Fill", filling);
        tag.setString("Recipe", recipe);
        if (sample != null)
            tag.setCompoundTag("Sample", sample.writeToNBT(new NBTTagCompound()));
        root.setCompoundTag("StockLink", tag);
    }
    void load(NBTTagCompound root) {
        var tag = root.getCompoundTag("StockLink");
        id = tag.getLong("Id");
        limit = Math.min(512, Math.max(64, tag.getInteger("Limit")));
        if (tag.hasKey("Parent"))
            parent = new Address(tag.getCompoundTag("Parent"));
        var list = tag.getTagList("Nodes");
        for (int i = 0; i < Math.min(limit, list.tagCount()); i++)
            nodes.add(new Address((NBTTagCompound) list.tagAt(i)));
        filling = tag.getBoolean("Fill");
        recipe = tag.getString("Recipe");
        if (tag.hasKey("Sample"))
            sample = ItemStack.loadItemStackFromNBT(tag.getCompoundTag("Sample"));
    }
}
