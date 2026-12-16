    // Substitute deterministic demand for the final move only in the scheduler tests.
    private static int[] totals;
    private static int[] supplied;
    private static int blocked = -1;
    private static int calls;

    private static int simulate(Port source, Port target, int amount) {
        if (++calls > PAIRS_PER_NETWORK) throw new AssertionError("exceeded pair budget");
        int x = target.pos.x();
        if (x == blocked) return 0;
        totals[x] += amount;
        supplied[-source.pos.x() - 1] += amount;
        return amount;
    }

    private static Network fixture(PipeBlock pipe, int sources, int targets) {
        var n = new Network(pipe);
        totals = new int[targets];
        supplied = new int[sources];
        for (int i = -sources; i < targets; i++)
            (i < 0 ? n.sources : n.targets).add(new Port(new BlockPos(i, 64, 0), EnumFace.WEST, PortFilter.OPEN));
        return n;
    }

    private static void run(Network n, int start, int end) {
        for (int tick = start; tick < end; tick++) {
            calls = 0;
            if (tick >= n.nextTransferTick) n.transfer(null, tick);
        }
    }

    public static void verifySchedule() {
        {
            var n=fixture(com.pixulse.machines.register.MATEBlocks.conveyor,1,3);
            n.targets.set(2,new Port(new BlockPos(2,64,0),EnumFace.WEST,PortFilter.OPEN.ranked(0)));
            n.rankTargets();
            run(n,0,20);
            if(totals[2]!=128 || totals[0]+totals[1]!=0) throw new AssertionError("priority");
            blocked=2;
            run(n,20,40);
            if(totals[0]!=64 || totals[1]!=64) throw new AssertionError("priority fallback");
            blocked=-1;
            var tag=new net.minecraft.NBTTagCompound();
            PortFilter.OPEN.ranked(4).save(tag);
            if(PortFilter.load(tag).priority()!=4 || PortFilter.load(new net.minecraft.NBTTagCompound()).priority()!=2)
                throw new AssertionError("priority migration");
        }
        var queue = new ArrayDeque<Network>();
        for (int i = 0; i < 512; i++) queue.add(new Network(com.pixulse.machines.register.MATEBlocks.highVoltageBus));
        for (int tick = 0; tick < 200; tick++) {
            dispatch(queue, null, tick, queue.size());
            if (queue.size() != 512) throw new AssertionError("lost grid");
            for (var n : queue) if (n.nextTransferTick != tick + 1) throw new AssertionError("skipped tick");
        }
        queue.clear();
        var bus = com.pixulse.machines.register.MATEBlocks.highVoltageBus;
        for (int i = 0; i < 512; i++) queue.add(fixture(bus, 1, 2));
        for (int tick = 0; tick < 200; tick++) {
            calls = -512;
            dispatch(queue, null, tick, queue.size());
            if (calls != 0) throw new AssertionError("skipped full load");
        }
        if (totals[0] != 512 * 100 * bus.transferLimit() || totals[0] != totals[1])
            throw new AssertionError("large grid throughput");
        for (var pipe : com.pixulse.machines.register.MATEBlocks.pipes()) {
            int half = pipe.transferLimit() * (pipe.medium() == PipeBlock.Medium.ITEM ? 10 : 100);
            var pair = fixture(pipe, 1, 2);
            run(pair, 0, 200);
            if (totals[0] != half || totals[1] != half) throw new AssertionError("unfair " + pipe.registryName());
            blocked = 1;
            run(pair, 200, 400);
            if (totals[0] != 3 * half || totals[1] != half) throw new AssertionError("blocked sink");
            blocked = -1;
            run(pair, 400, 600);
            if (totals[1] != 2 * half) throw new AssertionError("sink did not resume");
            run(fixture(pipe, 2, 1), 0, 200);
            if (supplied[0] != half || supplied[1] != half) throw new AssertionError("source starvation");
            run(fixture(pipe, 16, 16), 0, 200);
            for (int amount : totals) if (amount != 2 * half) throw new AssertionError("parallel throughput");
            run(fixture(pipe, 1, 41), 0, 1000);
            for (int amount : totals) if (amount == 0) throw new AssertionError("large fan out");
            run(fixture(pipe, 41, 1), 0, 1000);
            for (int amount : supplied) if (amount == 0) throw new AssertionError("large fan in");
        }
    }

    static final Map<BlockPos,net.minecraft.TileEntity> testTiles = new HashMap<>();
    static BlockPos unloaded;

    public static int throughFrame(AssemblerTile owner, net.minecraft.TileEntity peer, BlockPos center,
                                   Map.Entry<BlockPos,EnumFace> connection, boolean extract, boolean fluid) {
        BlockPos frame = connection.getKey().offset(connection.getValue().getOpposite());
        var a = new Port(frame, connection.getValue(), PortFilter.OPEN);
        a.controller = center;
        var pos = new BlockPos(2, 64, 2);
        var b = new Port(pos, extract ? EnumFace.TOP : EnumFace.BOTTOM, PortFilter.OPEN);
        testTiles.clear();
        testTiles.put(center, owner);
        testTiles.put(pos, peer);
        var pipe = fluid ? com.pixulse.machines.register.MATEBlocks.brassFluidPipe
                : com.pixulse.machines.register.MATEBlocks.conveyor;
        var from = extract ? a : b;
        var to = extract ? b : a;
        unloaded = center;
        if (PipeTransfer.move(null, pipe, from, to, pipe.transferLimit()) != 0) throw new AssertionError("unloaded");
        unloaded = null;
        int total = 0;
        for (int i = 0; i < 128; i++) {
            int n = PipeTransfer.move(null, pipe, from, to, pipe.transferLimit());
            if (n == 0) break;
            total += n;
            if (extract) break;
        }
        return total;
    }
