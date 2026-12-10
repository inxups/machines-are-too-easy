package com.pixulse.machines.pipe;

import moddedmite.rustedironcore.api.event.Handlers;
import moddedmite.rustedironcore.api.event.listener.IChunkLoadListener;
import moddedmite.rustedironcore.api.multiblock.BlockPos;
import moddedmite.rustedironcore.network.Network;
import moddedmite.rustedironcore.network.Packet;
import moddedmite.rustedironcore.network.PacketByteBuf;
import moddedmite.rustedironcore.network.PacketReader;
import net.minecraft.Chunk;
import net.minecraft.EntityPlayer;
import net.minecraft.ResourceLocation;
import net.minecraft.ServerPlayer;
import net.minecraft.World;
import net.minecraft.WorldServer;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

public final class PipePortSync {
    private static final ResourceLocation CHANNEL = new ResourceLocation("mate", "pipe_ports");
    private static final int MODE_BITS = 12;
    private static final int MODE_MASK = (1 << MODE_BITS) - 1;
    private static final int BATCH_SIZE = 4096;
    private static final Map<World, Map<Long, Map<Integer, Integer>>> CLIENT_CHUNKS = new WeakHashMap<>();

    private PipePortSync() {
    }

    public static void registerClient() {
        PacketReader.registerClientPacketReader(CHANNEL, PortPacket::new);
        Handlers.ChunkLoad.register(new IChunkLoadListener() {
            @Override
            public void onClientChunkUnload(Chunk chunk) {
                var chunks = CLIENT_CHUNKS.get(chunk.worldObj);
                if (chunks != null) {
                    chunks.remove(PipeSettings.chunk(chunk.xPosition, chunk.zPosition));
                }
            }
        });
    }

    static int clientMask(World world, int x, int y, int z) {
        if (y < 0 || y >= 256) {
            return 0;
        }
        var chunks = CLIENT_CHUNKS.get(world);
        var masks = chunks == null ? null : chunks.get(PipeSettings.chunk(x >> 4, z >> 4));
        return masks == null ? 0 : masks.getOrDefault(localIndex(x, y, z), 0);
    }

    static void sendChunk(ServerPlayer player, Chunk chunk, PipeSettings settings) {
        var positions = settings.inChunk(PipeSettings.chunk(chunk.xPosition, chunk.zPosition)).iterator();
        if (!positions.hasNext()) {
            return;
        }
        int[] changes = new int[BATCH_SIZE];
        while (positions.hasNext()) {
            int count = 0;
            while (count < changes.length && positions.hasNext()) {
                BlockPos pos = positions.next();
                changes[count++] = encode(pos, settings.mask(pos));
            }
            Network.sendToClient(player, new PortPacket(chunk.worldObj.provider.dimensionId,
                    chunk.xPosition, chunk.zPosition, Arrays.copyOf(changes, count)));
        }
    }

    static void sendUpdate(World world, BlockPos pos, int mask) {
        if (!(world instanceof WorldServer server)) {
            return;
        }
        int chunkX = pos.x() >> 4;
        int chunkZ = pos.z() >> 4;
        var packet = new PortPacket(world.provider.dimensionId, chunkX, chunkZ, new int[]{encode(pos, mask)});
        for (Object entity : world.playerEntities) {
            if (entity instanceof ServerPlayer player
                    && server.getPlayerManager().isPlayerWatchingChunk(player, chunkX, chunkZ)) {
                Network.sendToClient(player, packet);
            }
        }
    }

    private static int localIndex(int x, int y, int z) {
        return (y << 8) | ((z & 15) << 4) | (x & 15);
    }

    private static int encode(BlockPos pos, int mask) {
        return (localIndex(pos.x(), pos.y(), pos.z()) << MODE_BITS) | mask;
    }

    private record PortPacket(int dimension, int chunkX, int chunkZ, int[] entries) implements Packet {
        private PortPacket(PacketByteBuf buf) {
            this(buf.readInt(), buf.readInt(), buf.readInt(), readEntries(buf));
        }

        private static int[] readEntries(PacketByteBuf buf) {
            int size = buf.readUnsignedShort();
            if (size > BATCH_SIZE) {
                throw new IllegalArgumentException("Too many pipe port entries: " + size);
            }
            int[] entries = new int[size];
            for (int i = 0; i < entries.length; i++) {
                entries[i] = buf.readInt();
            }
            return entries;
        }

        @Override
        public void write(PacketByteBuf buf) {
            buf.writeInt(dimension);
            buf.writeInt(chunkX);
            buf.writeInt(chunkZ);
            buf.writeShort(entries.length);
            for (int entry : entries) {
                buf.writeInt(entry);
            }
        }

        @Override
        public void apply(EntityPlayer player) {
            World world = player == null ? null : player.worldObj;
            if (world == null || !world.isRemote || world.provider.dimensionId != dimension) {
                return;
            }
            var chunks = CLIENT_CHUNKS.computeIfAbsent(world, ignored -> new HashMap<>());
            long key = PipeSettings.chunk(chunkX, chunkZ);
            var masks = chunks.computeIfAbsent(key, ignored -> new HashMap<>());
            int minX = 16, minY = 256, minZ = 16;
            int maxX = -1, maxY = -1, maxZ = -1;
            for (int entry : entries) {
                int index = entry >>> MODE_BITS;
                int mask = entry & MODE_MASK;
                Integer previous = mask == 0 ? masks.remove(index) : masks.put(index, mask);
                if ((previous == null ? 0 : previous) == mask) {
                    continue;
                }
                int x = index & 15, y = index >>> 8, z = (index >>> 4) & 15;
                minX = Math.min(minX, x);
                minY = Math.min(minY, y);
                minZ = Math.min(minZ, z);
                maxX = Math.max(maxX, x);
                maxY = Math.max(maxY, y);
                maxZ = Math.max(maxZ, z);
            }
            if (masks.isEmpty()) {
                chunks.remove(key);
            }
            if (maxY >= 0) {
                int x = chunkX << 4, z = chunkZ << 4;
                // A disconnected face also changes the neighboring pipe's mesh.
                world.markBlockRangeForRenderUpdate(x + minX - 1, minY - 1, z + minZ - 1,
                        x + maxX + 1, maxY + 1, z + maxZ + 1);
            }
        }

        @Override
        public ResourceLocation getChannel() {
            return CHANNEL;
        }
    }
}
