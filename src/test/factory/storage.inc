    public static void verifyStorage() {
        var array = new AssemblerTile(IndustrialMachine.STORAGE_ARRAY).grid;
        var arrayTag = new NBTTagCompound();
        var gridData = new NBTTagCompound();
        gridData.setInteger("Energy", 32_768_000);
        arrayTag.setTag("Grid", gridData);
        array.load(arrayTag);
        if (array.percent() != 100 || array.atPercent(100) != 32_768_000
                || array.atPercent(75) != 24_576_000 || array.rating != 2048)
            throw new AssertionError("storage array overflow");
        for (var machine : IndustrialMachine.values()) {
            var machineTile = new AssemblerTile(machine);
            for (var recipe : machine.recipes) {
                if (recipe.energyPerTick() > machine.inputLimit()
                        || recipe.generatedEnergy() > machineTile.energyBuffer.getMaxEnergyStored())
                    throw new AssertionError("power limits " + machine + "/" + recipe.id());
            }
        }
        var tile = new AssemblerTile(IndustrialMachine.TOWER_SILO);
        var stock = tile.warehouse.stock;
        var coal = new ItemStack(net.minecraft.Item.coal,64,0);
        var charcoal = new ItemStack(net.minecraft.Item.coal,64,1);
        for(int i=0;i<16384;i++) if(stock.insert(coal,64)!=64) throw new AssertionError("bulk insert");
        if(stock.used!=1048576 || stock.room(coal)!=0 || stock.entries.size()!=1) throw new AssertionError("bulk cap");
        stock.toggle();
        var tag = new NBTTagCompound();
        tile.writeToNBT(tag);
        var copy = new AssemblerTile();
        copy.readFromNBT(tag);
        var s = copy.warehouse.stock;
        if(s.total!=1048576 || s.entries.size()!=1 || !s.lock || s.find(coal)==null) throw new AssertionError("bulk reload");
        var pod = new Stock(4096,true);
        for(int i=0;i<8;i++) if(Freight.pack(s,pod,512)!=512) throw new AssertionError("load pod");
        if(Freight.pack(s,pod,512)!=0 || s.total+pod.total!=1048576) throw new AssertionError("overflow");
        if(Freight.pack(pod,s,512)!=512 || s.total+pod.total!=1048576) throw new AssertionError("return");
        s.take(s.find(coal),s.total);
        if(s.room(charcoal)!=0 || s.room(coal)!=1048576) throw new AssertionError("lock");
        var variant=coal.copy();
        var custom=new NBTTagCompound();
        custom.setString("Test","unique");
        variant.setTagCompound(custom);
        if(s.room(variant)!=0) throw new AssertionError("bulk NBT");
        var mixed=new Stock(3,false);
        for(var item:new ItemStack[]{coal,charcoal,variant}) if(mixed.insert(item,1)!=1) throw new AssertionError("mixed");
        if(mixed.used!=3 || mixed.entries.size()!=3 || mixed.room(coal)!=coal.getMaxStackSize()-1) throw new AssertionError("types");
        mixed.find(coal).min=1;
        mixed.find(charcoal).max=1;
        var data=new NBTTagCompound();
        mixed.save(data);
        var loaded=new Stock(3,false);
        loaded.load(data);
        if(loaded.find(variant)==null || loaded.find(coal).available()!=0 || loaded.room(charcoal)!=0) throw new AssertionError("limits "+loaded.find(variant)+" "+loaded.find(coal).available()+" "+loaded.room(charcoal));
        for(var type:new IndustrialMachine[]{IndustrialMachine.GAS_SPHERE,IndustrialMachine.TANK_FARM,IndustrialMachine.CRYO_TANK}) {
            var vessel=new AssemblerTile(type);
            var fluid=type==IndustrialMachine.GAS_SPHERE?MATEFluid.ARGON:type==IndustrialMachine.TANK_FARM?MATEFluid.WATER:MATEFluid.LIQUID_NITROGEN;
            int amount=type==IndustrialMachine.CRYO_TANK?1024000:4096000;
            if(!vessel.acceptsPipeFluid(fluid) || vessel.fluidTank.fill(fluid,Integer.MAX_VALUE,false)!=amount)
                throw new AssertionError(type);
            var n=new NBTTagCompound();
            vessel.writeToNBT(n);
            var v=new AssemblerTile();
            v.readFromNBT(n);
            if(v.fluidTank.getAmount()!=amount || !v.hasStoredGoods()) throw new AssertionError("tank reload");
        }
        var dock=new AssemblerTile(IndustrialMachine.AUTO_WAREHOUSE);
        dock.formed=true;
        var cart=new net.minecraft.InventoryBasic("cargo",false,27);
        cart.setInventorySlotContents(0,coal.copy());
        if(com.pixulse.machines.pipe.PipeTransfer.freightItems(dock,cart,false,64)!=0) throw new AssertionError("no power");
        dock.energyBuffer.receiveEnergyInternal(2560,false);
        int n=com.pixulse.machines.pipe.PipeTransfer.freightItems(dock,cart,false,64);
        if(n!=64 || dock.warehouse.stock.total!=64 || dock.energyBuffer.getEnergyStored()!=0) throw new AssertionError("power cost");
        var entry=dock.warehouse.stock.find(coal);
        entry.min=60;
        if(com.pixulse.machines.pipe.PipeTransfer.freightItems(dock,cart,true,64)!=4 || entry.count!=60)
            throw new AssertionError("safety stock");
        entry.max=61;
        if(com.pixulse.machines.pipe.PipeTransfer.freightItems(dock,cart,false,64)!=1 || entry.count!=61)
            throw new AssertionError("cap");
        var order=new Stock(20,false);
        order.clock=()->0L;
        order.notify=()->{};
        var product=coal.copy(); product.stackSize=4;
        for(int i=0;i<4;i++) {
            if(!order.acceptsBatch(product,16,0)) throw new AssertionError("premature stop");
            order.dispatched(product,0);
        }
        if(order.acceptsBatch(product,16,1)) throw new AssertionError("parallel order overflow");
        if(order.insert(product,4)!=4 || order.pending(new Stock.Key(product),2)!=12 || order.acceptsBatch(product,16,2))
            throw new AssertionError("delivery accounting");
        if(!order.acceptsBatch(product,16,1201)) throw new AssertionError("reservation timeout");
        var full=new Stock(1,false);
        full.insert(coal,64);
        int before=order.total;
        if(Freight.pack(order,full,128)!=0 || order.total!=before) throw new AssertionError("backpressure");
        System.out.println("STOCK_TEST_OK");
    }
