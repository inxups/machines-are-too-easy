    public static void verifyFactory() {
        {
            var bulk = new AssemblerTile(IndustrialMachine.BULK_TANK);
            if (!bulk.acceptsPipeFluid(MATEFluid.WATER) || bulk.acceptsPipeFluid(MATEFluid.ARGON))
                throw new Error("vessel family");
            bulk.fluidTank.fill(MATEFluid.WATER, 245000, false);
            var n = new NBTTagCompound();
            bulk.writeToNBT(n);
            var copy = new AssemblerTile();
            copy.readFromNBT(n);
            if (copy.fluidTank.getAmount()!=245000) throw new Error("bulk save");
            var silo = new AssemblerTile(IndustrialMachine.FREIGHT_SILO);
            silo.formed = true;
            silo.setInventorySlotContents(53, new ItemStack(net.minecraft.Item.coal, 12, 0));
            n = new NBTTagCompound();
            silo.writeToNBT(n);
            copy = new AssemblerTile();
            copy.readFromNBT(n);
            copy.formed = true;
            if (copy.getAccessibleSlotsFromSide(1).length != 54 || copy.items[53].stackSize != 12)
                throw new Error("silo save");
            var cart = new net.minecraft.InventoryBasic("cargo", false, 27);
            com.pixulse.machines.pipe.PipeTransfer.freight(copy, cart, true);
            if (cart.getStackInSlot(0).stackSize != 12 || copy.items[53]!=null) throw new Error("load");
            com.pixulse.machines.pipe.PipeTransfer.freight(copy, cart, false);
            if (cart.getStackInSlot(0)!=null || copy.items[0].stackSize != 12) throw new Error("unload");
            var loop = new AssemblerTile(IndustrialMachine.ARC_FURNACE).cooling;
            loop.cold.fill(MATEFluid.LOOP_WATER, 1000, false);
            for (int i=0; i<10; i++) loop.advance(true);
            n = new NBTTagCompound();
            loop.save(n);
            loop.load(n);
            loop.select("diamond");
            for (int i=0; i<10; i++) loop.advance(true);
            loop.ready(false);
            if (loop.hot.getAmount()!=300 || loop.cold.getAmount()!=700) throw new Error("coolant switching");
            System.out.println("FACTORY FREIGHT AND COOLING OK");
        }
    }
