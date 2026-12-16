package com.pixulse.machines.pipe;

import com.pixulse.machines.fluid.MATEFluid;
import net.minecraft.IInventory;
import net.minecraft.ItemStack;
import net.minecraft.NBTTagCompound;

/** One endpoint on a pipe. Stock sets the maximum at a destination and the reserve at a source. */
record PortFilter(int item, int subtype, MATEFluid fluid, int stock, int priority) {
    PortFilter(int item, int subtype, MATEFluid fluid, int stock) { this(item,subtype,fluid,stock,2); }
    PortFilter ranked(int rank) { return new PortFilter(item,subtype,fluid,stock,rank); }
    static final PortFilter OPEN = new PortFilter(0, 0, null, 0);

    boolean accepts(ItemStack stack) {
        return fluid == null && (item == 0 || item == stack.itemID && subtype == stack.getItemSubtype());
    }

    boolean accepts(MATEFluid type) {
        return item == 0 && (fluid == null || fluid == type);
    }

    int room(IInventory inventory, int[] slots) {
        if (stock == 0 || item == 0) return Integer.MAX_VALUE;
        int left = stock;
        int count = slots == null ? inventory.getSizeInventory() : slots.length;
        for (int i = 0; i < count && left > 0; i++) {
            ItemStack existing = inventory.getStackInSlot(slots == null ? i : slots[i]);
            if (existing != null && accepts(existing)) left -= existing.stackSize;
        }
        return Math.max(0, left);
    }

    void save(NBTTagCompound tag) {
        tag.setInteger("Item", item);
        tag.setInteger("Subtype", subtype);
        if (fluid != null) tag.setString("Fluid", fluid.id());
        tag.setInteger("Stock", stock);
        tag.setInteger("Priority",priority);
    }

    static PortFilter load(NBTTagCompound tag) {
        return new PortFilter(tag.getInteger("Item"), tag.getInteger("Subtype"),
                MATEFluid.byId(tag.getString("Fluid")), Math.max(0, tag.getInteger("Stock")),
                tag.hasKey("Priority") ? Math.floorMod(tag.getInteger("Priority"),5) : 2);
    }
}
