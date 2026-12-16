package com.pixulse.machines.machine.assembler;

import com.pixulse.machines.fluid.FluidTank;
import com.pixulse.machines.pipe.PipeTransfer;
import net.minecraft.*;
import static com.pixulse.machines.register.IndustrialPart.*;

/** Pods ride ordinary chest carts so vanilla movement and chunk unloading remain authoritative. */
final class Freight {
    static void transfer(AssemblerTile tile, int mode) {
        World w = tile.getWorldObj();
        int x = tile.xCoord, y = tile.yCoord, z = tile.zCoord;
        var face = AssemblerStructure.front(w.getBlockMetadata(x, y, z));
        int cx = face.getNeighborX(x), cz = face.getNeighborZ(z);
        if (!w.blockExists(cx, y, cz))
            return;
        var box = AxisAlignedBB.getBoundingBox(cx + .1, y, cz + .1, cx + .9, y + 1, cz + .9);
        for (Object entity : w.getEntitiesWithinAABB(EntityMinecartChest.class, box)) {
            if (!(entity instanceof EntityMinecartChest cart) || cart.isDead)
                continue;
            boolean load = mode == 1;
            var dock = tile.warehouse();
            boolean pods = false;
            for (int i = 0; i < cart.getSizeInventory(); i++) {
                var s = cart.getStackInSlot(i);
                if (s == null || !pod(s))
                    continue;
                pods = true;
                var tag = s.hasTagCompound() ? s.getTagCompound() : new NBTTagCompound();
                boolean moved = false;
                if (dock == null && s.getItem() == FLUID_POD.item) {
                    var tank = new FluidTank(64000, null);
                    tank.readFromNBT(tag);
                    var src = load ? tile.fluidTank() : tank;
                    var dst = load ? tank : tile.fluidTank();
                    var fluid = src.getFluid();
                    int n = dst.fill(fluid, src.drain(8000, true), true);
                    if (n > 0) {
                        dst.fill(fluid, src.drain(n, false), false);
                        tank.writeToNBT(tag);
                        moved = true;
                    }
                } else if (dock != null && s.getItem() != FLUID_POD.item && dock.allowance() > 0) {
                    boolean bulk = s.getItem() == BULK_POD.item;
                    var cargo = new Stock(bulk ? 4096 : 54, bulk);
                    cargo.load(tag);
                    int n = pack(load ? dock.stock : cargo, load ? cargo : dock.stock, dock.allowance());
                    if (n > 0) {
                        dock.charge(n);
                        cargo.save(tag);
                        moved = true;
                    }
                }
                if (moved) {
                    if (s.getItem() == FLUID_POD.item) tile.recordActivity(load ? "fill_pod" : "drain_pod");
                    else if (s.getItem() == BULK_POD.item) {
                        if (!load) tile.recordActivity("unload_bulk");
                        else if (dock.type == com.pixulse.machines.register.IndustrialMachine.FREIGHT_STATION)
                            tile.recordActivity("load_bulk");
                    } else if (!load) {
                        tile.recordActivity("unload_cargo");
                        if (dock.type == com.pixulse.machines.register.IndustrialMachine.CONTAINER_DEPOT)
                            tile.recordActivity("depot");
                    }
                    s.setTagCompound(tag);
                    cart.onInventoryChanged();
                    return;
                }
            }
            if (!pods && dock != null) {
                for (int i = 0; i < 8 && dock.allowance() > 0; i++)
                    if (PipeTransfer.freightItems(tile, cart, load, dock.allowance()) == 0)
                        break;
            }
            return;
        }
    }

    static boolean pod(ItemStack s) {
        return s.getItem() == BULK_POD.item || s.getItem() == CARGO_POD.item || s.getItem() == FLUID_POD.item;
    }

    static int pack(Stock src, Stock dst, int budget) {
        int moved = 0;
        for (int i = 0, cap = Math.min(12, src.size()); i < cap && moved < budget; i++) {
            var e = src.next(0, 0);
            if (e == null || pod(e.sample) || e.sample.hasTagCompound())
                continue;
            int n = Math.min(e.available(), Math.min(budget - moved, dst.room(e.sample)));
            if (n <= 0)
                continue;
            int actual = dst.insert(e.copy(n), n);
            if (actual > 0) {
                src.take(e, actual);
                moved += actual;
            }
        }
        return moved;
    }
}
