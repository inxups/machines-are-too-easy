    // The test uses in-memory blocks, tanks and chunk visibility in place of a saved world.
    private FluidTank[] testPorts;
    private Set<BlockPos> testFrames;
    public static void verifyPorts() {
        int tested = 0;
        var center = new BlockPos(15, 64, 15);
        for (var machine : IndustrialMachine.values()) {
            if (machine.electrical()) continue;
            var layout = com.pixulse.machines.machine.MachinePattern.registered().stream()
                    .filter(l -> l.controller() == machine.controller).findFirst().orElseThrow();
            for (var rotation : moddedmite.rustedironcore.api.multiblock.StructureTransform.HORIZONTAL_ROTATIONS) {
                var blocks = new java.util.HashMap<BlockPos, Block>();
                var tanks = new java.util.HashMap<BlockPos, TileEntity>();
                int anchor = layout.layers().get(0).get(0).indexOf('C');
                for (int y = 0; y < layout.layers().size(); y++) {
                    var layer = layout.layers().get(y);
                    for (int z = 0; z < layer.size(); z++) for (int x = 0; x < layer.get(z).length(); x++) {
                        char c = layer.get(z).charAt(x);
                        if (c == '.') continue;
                        var pos = rotation.toWorld(center, new BlockPos(x - anchor, y, z));
                        blocks.put(pos, layout.parts().get(c));
                        if (machine.port(c) != null) tanks.put(pos, new FluidTankTile());
                    }
                }
                var view = new BlockView() {
                    public boolean isLoaded(int x, int y, int z) { return true; }
                    public int getBlockId(int x, int y, int z) {
                        Block b = blocks.get(new BlockPos(x,y,z));
                        return b == null ? 0 : b.blockID;
                    }
                    public int getBlockMetadata(int x, int y, int z) { return 0; }
                    public TileEntity getTileEntity(int x, int y, int z) { return tanks.get(new BlockPos(x,y,z)); }
                };
                if (!machine.pattern.match(view, center, rotation).isSuccess()) throw new AssertionError(machine.key);
                // Pick three separate faces on the exterior, leaving the bottom free for service tanks.
                var faces = new java.util.LinkedHashMap<BlockPos, EnumFace>();
                for (var e : blocks.entrySet()) {
                    if (!IndustrialPart.isFrame(e.getValue())) continue;
                    for (var face : EnumFace.values()) {
                        var outside = e.getKey().offset(face);
                        if (face != EnumFace.BOTTOM && !blocks.containsKey(outside))
                            faces.put(outside, face);
                    }
                }
                for (var r : machine.recipes) {
                    if (r.products().isEmpty() || r.itemInputs().isEmpty()
                            || r.fluidInput() == null && !machine.waterCooled()) continue;
                    String key = machine.key + "/" + r.id();
                    var t = new AssemblerTile(machine);
                    t.formed = true;
                    t.testFrames = blocks.keySet();
                    t.testPorts = new FluidTank[128];
                    for (char c : "S12345".toCharArray())
                        if (machine.port(c) != null) t.testPorts[c] = new FluidTank(16000, null);
                    if (!t.configureFeed(machine.recipes.indexOf(r) + 1)) throw new AssertionError(key);
                    if (t.cooling != null) t.cooling.cold.fill(MATEFluid.LOOP_WATER, 16000, false);
                    var ports = faces.entrySet().iterator();
                    var input = ports.next();
                    var output = ports.next();
                    var fluid = ports.next();
                    for (int batch = 1; batch <= 2; batch++) {
                        for (var in : r.itemInputs()) {
                            var src = new AssemblerTile();
                            src.items[SLOT_OUTPUT] = new ItemStack(in.item(), in.count(), Math.max(0, in.subtype()));
                            int n = com.pixulse.machines.pipe.PipeNetworks.throughFrame(t, src, center, input, false, false);
                            boolean tool = r.id().equals("diamond") && (in.item() == IndustrialPart.POWER_MODULE.item
                                    || in.item() == IndustrialPart.PRESSURE_DIE.item);
                            if (n != (tool && batch > 1 ? 0 : in.count())) throw new AssertionError(key + " input " + n);
                        }
                        if (r.fluidInput() != null) {
                            var tank = new FluidTankTile();
                            tank.tank().fill(r.fluidInput(), r.fluidAmount(), false);
                            if (com.pixulse.machines.pipe.PipeNetworks.throughFrame(t, tank, center, fluid, false, true)
                                    != r.fluidAmount()) throw new AssertionError(key + " fluid");
                        }
                        if (r.secondary() != null) t.port('S').fill(r.secondary().fluid(), r.secondary().amount(), false);
                        for (int tick = 0; tick < 20000 && t.completed() < batch; tick++) {
                            t.energyBuffer.receiveEnergyInternal(machine.inputLimit(), false);
                            if (t.cooling != null && t.cooling.hot.getAmount() >= 1000) {
                                t.cooling.hot.drain(1000, false);
                                t.cooling.cold.fill(MATEFluid.LOOP_WATER, 1000, false);
                            }
                            t.processBatch();
                        }
                        if (t.completed() != batch) throw new AssertionError(key + " stalled");
                        var dst = new AssemblerTile();
                        for (var product : r.products()) {
                            int moved = com.pixulse.machines.pipe.PipeNetworks.throughFrame(t, dst, center, output, true, false);
                            if (moved != product.stackSize) throw new AssertionError(key + " output");
                        }
                    }
                    tested++;
                }
            }
        }
        if (tested < 27 * 4) throw new AssertionError("too few frame routes " + tested);
        System.out.println("FRAME_ROUTES_OK " + tested);
    }
