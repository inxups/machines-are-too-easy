package com.pixulse.machines.pipe;

import com.pixulse.machines.machine.energy.StoragePort;
import com.pixulse.machines.machine.energy.VoltageInput;

import com.pixulse.machines.block.PipeBlock;
import moddedmite.rustedironcore.api.event.Handlers;
import moddedmite.rustedironcore.api.event.listener.IChunkLoadListener;
import moddedmite.rustedironcore.api.event.listener.ITickListener;
import moddedmite.rustedironcore.api.multiblock.BlockPos;
import net.minecraft.Chunk;
import net.minecraft.Block;
import net.minecraft.EnumFace;
import net.minecraft.ServerPlayer;
import net.minecraft.World;
import net.minecraft.server.MinecraftServer;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

public final class PipeNetworks {
    private static final EnumFace[] FACES = EnumFace.values();
    private static final int TOPOLOGY_BUDGET = 256;
    private static final int LOGISTICS_BUDGET = 128;
    private static final int PAIRS_PER_NETWORK = 16;
    private static final Map<World, PipeNetworks> WORLDS = new WeakHashMap<>();

    private final PipeSettings settings;
    private final Map<BlockPos, Network> membership = new HashMap<>();
    private final Map<Long, Set<Network>> watchers = new HashMap<>();
    private final Set<BlockPos> pending = new LinkedHashSet<>();
    private final ArrayDeque<Network> power = new ArrayDeque<>();
    private final ArrayDeque<Network> fluids = new ArrayDeque<>();
    private final ArrayDeque<Network> items = new ArrayDeque<>();
    private final ArrayDeque<Network> retired = new ArrayDeque<>();
    private Network building;

    private PipeNetworks(World world) {
        this.settings = PipeSettings.get(world);
        settings.positions().forEach(pending::add);
    }

    public static void register() {
        Handlers.Tick.register(new ITickListener() {
            @Override
            public void onServerTick(MinecraftServer server) {
                if (server.worldServers != null) {
                    for (World world : server.worldServers) {
                        if (world != null) {
                            networks(world).tick(world);
                        }
                    }
                }
            }
        });
        Handlers.ChunkLoad.register(new IChunkLoadListener() {
            @Override
            public void onServerChunkLoad(Chunk chunk) {
                // RIC publishes this before Chunk.onChunkLoad. World access is deferred to tick.
                chunkChanged(chunk, true);
            }

            @Override
            public void onServerChunkUnload(Chunk chunk) {
                chunkChanged(chunk, false);
            }
        });
    }

    private static PipeNetworks networks(World world) {
        return WORLDS.computeIfAbsent(world, PipeNetworks::new);
    }

    public static void useWrench(World world, BlockPos pos, PipeBlock pipe, EnumFace face) {
        BlockPos next = neighbor(pos, face);
        if (!loaded(world, next)) {
            return;
        }
        Block neighbor = block(world, next);
        boolean samePipe = neighbor == pipe;
        if (!samePipe && !pipe.hasEndpoint(world, next.x(), next.y(), next.z(), neighbor, face)) {
            return;
        }

        PipeNetworks networks = networks(world);
        PipeSettings.Mode current = networks.settings.mode(pos, face);
        EnumFace opposite = face.getOpposite();
        boolean oppositeDisconnected = samePipe
                && networks.settings.mode(next, opposite) == PipeSettings.Mode.DISCONNECTED;
        PipeSettings.Mode mode = oppositeDisconnected ? PipeSettings.Mode.UNSET : switch (current) {
            case UNSET -> PipeSettings.Mode.EXTRACT;
            case EXTRACT -> PipeSettings.Mode.INSERT;
            case INSERT -> PipeSettings.Mode.DISCONNECTED;
            case DISCONNECTED -> PipeSettings.Mode.UNSET;
        };
        networks.settings.setMode(pos, face, mode);
        if (oppositeDisconnected) {
            networks.settings.setMode(next, opposite, PipeSettings.Mode.UNSET);
            PipePortSync.sendUpdate(world, next, networks.settings.mask(next));
        }
        networks.invalidateNear(pos);
        PipePortSync.sendUpdate(world, pos, networks.settings.mask(pos));
    }

    public static PipeSettings.Mode portMode(World world, int x, int y, int z, EnumFace face) {
        if (world == null) {
            return PipeSettings.Mode.UNSET;
        }
        if (world.isRemote) {
            return PipeSettings.mode(PipePortSync.clientMask(world, x, y, z), face);
        }
        PipeNetworks networks = WORLDS.get(world);
        return networks == null ? PipeSettings.Mode.UNSET : networks.settings.mode(new BlockPos(x, y, z), face);
    }

    public static void sendChunkPorts(ServerPlayer player, Chunk chunk) {
        PipeNetworks networks = WORLDS.get(chunk.worldObj);
        PipeSettings settings = networks == null ? PipeSettings.get(chunk.worldObj) : networks.settings;
        PipePortSync.sendChunk(player, chunk, settings);
    }

    static void filter(World world, BlockPos pos, EnumFace face, PortFilter filter) {
        var networks = networks(world);
        networks.settings.setFilter(pos, face, filter);
        networks.invalidateNear(pos);
    }

    public static void changed(World world, BlockPos pos) {
        PipeNetworks networks = WORLDS.get(world);
        if (!world.isRemote && networks != null) {
            networks.invalidateNear(pos);
        }
    }

    public static void removed(World world, BlockPos pos) {
        if (!world.isRemote) {
            PipeNetworks networks = networks(world);
            if (networks.settings.remove(pos)) {
                PipePortSync.sendUpdate(world, pos, 0);
            }
            networks.invalidateNear(pos);
        }
    }

    private static void chunkChanged(Chunk chunk, boolean loaded) {
        if (chunk.worldObj == null || chunk.worldObj.isRemote) {
            return;
        }
        PipeNetworks networks = WORLDS.get(chunk.worldObj);
        if (networks == null) {
            return;
        }
        long key = PipeSettings.chunk(chunk.xPosition, chunk.zPosition);
        Set<Network> affected = networks.watchers.get(key);
        if (affected != null) {
            affected.forEach(networks::invalidate);
        }
        if (loaded) {
            networks.settings.inChunk(key).forEach(networks.pending::add);
        }
    }

    private void invalidateNear(BlockPos pos) {
        invalidate(membership.get(pos));
        for (EnumFace face : FACES) {
            invalidate(membership.get(neighbor(pos, face)));
        }
        pending.add(pos);
    }

    private void invalidate(Network network) {
        if (network == null || !network.valid) {
            return;
        }
        network.valid = false;
        if (building == network) {
            building = null;
        }
        retired.addLast(network);
    }

    private void tick(World world) {
        for (int i = 0; i < TOPOLOGY_BUDGET && topologyStep(world); i++) {
            // Both removal and flood filling share the same per-world budget.
        }
        long tick = world.getTotalWorldTime();
        dispatch(power, world, tick, power.size());
        dispatch(fluids, world, tick, LOGISTICS_BUDGET);
        dispatch(items, world, tick, LOGISTICS_BUDGET);
    }

    // Visit each queued grid once. Sleeping logistics networks consume no transfer budget.
    private static void dispatch(ArrayDeque<Network> active, World world, long tick, int budget) {
        int count = active.size();
        for (int i = 0; i < count && budget > 0; i++) {
            Network network = active.removeFirst();
            if (network.valid) {
                if (tick >= network.nextTransferTick) {
                    network.transfer(world, tick);
                    budget--;
                }
                if (network.valid) {
                    active.addLast(network);
                }
            }
        }
    }

    private boolean topologyStep(World world) {
        Network old = retired.peekFirst();
        if (old != null) {
            if (old.remainingPositions == null) {
                old.remainingPositions = old.positions.iterator();
                old.remainingChunks = old.chunks.iterator();
            }
            if (old.remainingPositions.hasNext()) {
                BlockPos pos = old.remainingPositions.next();
                membership.remove(pos, old);
                if (settings.hasSettings(pos)) {
                    pending.add(pos);
                }
            } else if (old.remainingChunks.hasNext()) {
                Long key = old.remainingChunks.next();
                Set<Network> indexed = watchers.get(key);
                indexed.remove(old);
                if (indexed.isEmpty()) {
                    watchers.remove(key);
                }
            } else {
                retired.removeFirst();
            }
            return true;
        }
        if (building != null) {
            expand(world, building);
            return true;
        }
        Iterator<BlockPos> seeds = pending.iterator();
        if (!seeds.hasNext()) {
            return false;
        }
        BlockPos seed = seeds.next();
        seeds.remove();
        if (!membership.containsKey(seed) && settings.hasSettings(seed)
                && loaded(world, seed) && block(world, seed) instanceof PipeBlock pipe) {
            building = new Network(pipe);
            include(building, seed);
        }
        return true;
    }

    private void include(Network network, BlockPos pos) {
        membership.put(pos, network);
        network.positions.add(pos);
        network.frontier.addLast(pos);
    }

    private void watch(Network network, BlockPos pos) {
        long key = PipeSettings.chunk(pos.x() >> 4, pos.z() >> 4);
        if (network.chunks.add(key)) {
            watchers.computeIfAbsent(key, ignored -> new HashSet<>()).add(network);
        }
    }

    private void expand(World world, Network network) {
        BlockPos pos = network.frontier.removeFirst();
        watch(network, pos);
        for (EnumFace face : FACES) {
            BlockPos next = neighbor(pos, face);
            PipeSettings.Mode mode = settings.mode(pos, face);
            if (mode == PipeSettings.Mode.DISCONNECTED) {
                continue;
            }
            watch(network, next);
            if (!loaded(world, next)) {
                continue;
            }
            Block neighbor = block(world, next);
            EnumFace endpointSide = face.getOpposite();
            if (neighbor == network.pipe) {
                PipeSettings.Mode other = settings.mode(next, endpointSide);
                if (other != PipeSettings.Mode.DISCONNECTED && !membership.containsKey(next)) {
                    include(network, next);
                }
            } else if (network.pipe.hasEndpoint(world, next.x(), next.y(), next.z(), neighbor, face)) {
                List<Port> ports = mode == PipeSettings.Mode.EXTRACT ? network.sources : network.targets;
                ports.add(new Port(next, endpointSide, settings.filter(pos, face)));
            }
        }
        if (network.frontier.isEmpty()) {
            building = null;
            if (!network.sources.isEmpty() && !network.targets.isEmpty()) {
                switch (network.pipe.medium()) {
                    case ENERGY -> power.addLast(network);
                    case ITEM -> items.addLast(network);
                    case FLUID -> fluids.addLast(network);
                }
            }
        }
    }

    /** Only walk the already-built component. Never request chunks to take a reading. */
    public static void inspect(World world, BlockPos pos, ServerPlayer player) {
        Network n = networks(world).membership.get(pos);
        if (n == null || !n.valid || !n.frontier.isEmpty()) {
            player.sendChatToPlayer(net.minecraft.ChatMessageComponent.createFromTranslationKey("mate.grid.offline"));
            return;
        }
        var banks = new HashSet<Object>();
        long energy = 0, capacity = 0;
        int inputs = 0, outputs = 0, busy = 0, supply = 0, required = 0;
        if (n.pipe.medium() != PipeBlock.Medium.ENERGY) {
            player.sendChatToPlayer(net.minecraft.ChatMessageComponent.createFromTranslationWithSubstitutions(
                    "mate.grid.logistics", n.sources.size(), n.targets.size(), n.input,
                    n.pipe.medium() == PipeBlock.Medium.ITEM ? "items" : "mB"));
            return;
        }
        long tick = world.getTotalWorldTime();
        for (var ports : List.of(n.sources, n.targets)) {
            for (var port : ports) {
                var loc = port.pos;
                if (!loaded(world, loc)) continue;
                var end = moddedmite.rustedironcore.api.energy.RustedEnergy.find(world, loc.x(), loc.y(), loc.z(), port.side);
                if (end == null) continue;
                if (ports == n.sources && end.canExtract()) {
                    inputs++;
                    supply = Math.max(supply, VoltageInput.delivered(end, n.pipe.insulation()));
                } else if (ports == n.targets && end.canReceive()) {
                    outputs++;
                    required = Math.max(required, end instanceof VoltageInput gate ? gate.required() : 32);
                }
                else continue;
                if (port.period >= tick - 1 && port.moved >= n.pipe.transferLimit()) busy++;
                Object bank = StoragePort.bankOf(end);
                if (bank != null && banks.add(bank)) {
                    energy += end.getEnergyStored();
                    capacity += end.getMaxEnergyStored();
                }
            }
        }
        player.sendChatToPlayer(net.minecraft.ChatMessageComponent.createFromTranslationWithSubstitutions(
                "mate.grid.flow", n.pipe.transferLimit(), inputs, outputs, busy, n.pipe.insulation()));
        player.sendChatToPlayer(net.minecraft.ChatMessageComponent.createFromTranslationWithSubstitutions(
                "mate.grid.voltage", supply, required, n.liveVoltage));
        if (supply < required)
            player.sendChatToPlayer(net.minecraft.ChatMessageComponent.createFromTranslationKey(
                    n.pipe.insulation() < required ? "mate.grid.weakCable" : "mate.grid.weakSource"));
        player.sendChatToPlayer(net.minecraft.ChatMessageComponent.createFromTranslationWithSubstitutions(
                "mate.grid.stats", n.input, n.output, n.input - n.output, energy, capacity));
    }

    public static boolean managesEnergy(World world, BlockPos pos) {
        return loaded(world, pos) && block(world, pos) instanceof PipeBlock pipe
                && pipe.medium() == PipeBlock.Medium.ENERGY;
    }

    static Block block(World world, BlockPos pos) {
        return world.getBlock(pos.x(), pos.y(), pos.z());
    }

    static boolean loaded(World world, BlockPos pos) {
        return pos.y() >= 0 && pos.y() < 256 && world.getChunkIfItExists(pos.x() >> 4, pos.z() >> 4) != null;
    }

    static BlockPos neighbor(BlockPos pos, EnumFace face) {
        return new BlockPos(face.getNeighborX(pos.x()), face.getNeighborY(pos.y()), face.getNeighborZ(pos.z()));
    }

    private static final class Network {
        private final PipeBlock pipe;
        private final List<BlockPos> positions = new ArrayList<>();
        private final Set<Long> chunks = new HashSet<>();
        private final ArrayDeque<BlockPos> frontier = new ArrayDeque<>();
        private final List<Port> sources = new ArrayList<>();
        private final List<Port> targets = new ArrayList<>();
        private Iterator<BlockPos> remainingPositions;
        private Iterator<Long> remainingChunks;
        private boolean valid = true;
        private int sourceIndex;
        private int targetIndex;
        private int targetsTried;
        private long nextTransferTick;
        private long sampleStart = -1;
        private long supply, load, input, output;
        private int voltage, liveVoltage;

        private Network(PipeBlock pipe) {
            this.pipe = pipe;
        }

        private void transfer(World world, long tick) {
            if (sampleStart < 0) sampleStart = tick;
            if (tick - sampleStart >= 20) {
                input = supply * (pipe.medium() == PipeBlock.Medium.ENERGY ? 1 : 20) / (tick - sampleStart);
                liveVoltage = voltage;
                voltage = 0;
                output = load / (tick - sampleStart);
                supply = load = 0;
                sampleStart = tick;
            }
            boolean progressed = false;
            long period = pipe.medium() == PipeBlock.Medium.ITEM ? Math.floorDiv(tick, 10) : tick;
            int limit = pipe.transferLimit();
            int attempts = (int) Math.min(PAIRS_PER_NETWORK, (long) sources.size() * targets.size());
            for (int i = 0; i < attempts && valid; i++) {
                Port source = sources.get(sourceIndex);
                Port target = targets.get(targetIndex);
                int allowed = Math.min(source.remaining(period, limit), target.remaining(period, limit));
                if (allowed > 0 && !source.pos.equals(target.pos)) {
                    int moved = PipeTransfer.move(world, pipe, source, target, allowed);
                    if (pipe.medium() == PipeBlock.Medium.ENERGY) {
                        if (moved > 0) voltage = Math.max(voltage, source.voltage);
                        if (!source.bank) supply += moved;
                        if (!target.bank) load += moved;
                    } else supply += moved;
                    source.moved += moved;
                    target.moved += moved;
                    progressed |= moved > 0;
                }
                targetIndex = (targetIndex + 1) % targets.size();
                targetsTried++;
                if (source.remaining(period, limit) == 0 || targetsTried >= targets.size()) {
                    sourceIndex = (sourceIndex + 1) % sources.size();
                    targetsTried = 0;
                }
            }
            nextTransferTick = tick + (progressed || pipe.medium() == PipeBlock.Medium.ENERGY ? 1 : 4);
        }
    }

    static final class Port {
        final BlockPos pos;
        final EnumFace side;
        private long period = Long.MIN_VALUE;
        private int moved;
        boolean bank;
        int voltage;

        final PortFilter filter;

        private Port(BlockPos pos, EnumFace side, PortFilter filter) {
            this.filter = filter;
            this.pos = pos;
            this.side = side;
        }

        private int remaining(long now, int limit) {
            if (now != period) {
                period = now;
                moved = 0;
            }
            return limit - moved;
        }
    }
}
