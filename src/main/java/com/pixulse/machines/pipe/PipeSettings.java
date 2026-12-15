package com.pixulse.machines.pipe;

import moddedmite.rustedironcore.api.multiblock.BlockPos;
import net.minecraft.EnumFace;
import net.minecraft.NBTTagCompound;
import net.minecraft.NBTTagList;
import net.minecraft.World;
import net.minecraft.WorldSavedData;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public final class PipeSettings extends WorldSavedData {
    public enum Mode {
        UNSET, EXTRACT, INSERT, DISCONNECTED
    }

    private static final Mode[] MODES = Mode.values();
    private final Map<BlockPos, Map<EnumFace, PortFilter>> filters = new HashMap<>();

    PortFilter filter(BlockPos pos, EnumFace side) {
        var sides = filters.get(pos);
        return sides == null ? PortFilter.OPEN : sides.getOrDefault(side, PortFilter.OPEN);
    }

    void setFilter(BlockPos pos, EnumFace side, PortFilter filter) {
        if (filter.equals(PortFilter.OPEN)) {
            var sides = filters.get(pos);
            if (sides == null) return;
            sides.remove(side);
            if (sides.isEmpty()) {
                filters.remove(pos);
                if (mask(pos) == 0) remove(pos);
            }
        } else {
            filters.computeIfAbsent(pos, key -> new java.util.EnumMap<>(EnumFace.class)).put(side, filter);
            put(pos, mask(pos));
        }
        markDirty();
    }

    private final Map<BlockPos, Integer> settings = new HashMap<>();
    private final Map<Long, Set<BlockPos>> chunks = new HashMap<>();

    public PipeSettings(String name) {
        super(name);
    }

    static PipeSettings get(World world) {
        String name = "mate_pipe_ports_" + world.provider.dimensionId;
        if (world.loadItemData(PipeSettings.class, name) instanceof PipeSettings existing) {
            return existing;
        }
        PipeSettings created = new PipeSettings(name);
        world.setItemData(name, created);
        return created;
    }

    boolean hasSettings(BlockPos pos) {
        return settings.containsKey(pos);
    }


    int mask(BlockPos pos) {
        return settings.getOrDefault(pos, 0);
    }

    static Mode mode(int mask, EnumFace face) {
        return MODES[(mask >> (face.ordinal() * 2)) & 3];
    }

    Mode mode(BlockPos pos, EnumFace face) {
        return mode(mask(pos), face);
    }

    void setMode(BlockPos pos, EnumFace face, Mode mode) {
        int shift = face.ordinal() * 2;
        int updated = (mask(pos) & ~(3 << shift)) | (mode.ordinal() << shift);
        if (updated == 0 && !filters.containsKey(pos)) {
            remove(pos);
        } else {
            put(pos, updated);
            markDirty();
        }
    }

    boolean remove(BlockPos pos) {
        filters.remove(pos);
        if (settings.remove(pos) != null) {
            long key = chunk(pos.x() >> 4, pos.z() >> 4);
            Set<BlockPos> entries = chunks.get(key);
            entries.remove(pos);
            if (entries.isEmpty()) {
                chunks.remove(key);
            }
            markDirty();
            return true;
        }
        return false;
    }

    Iterable<BlockPos> inChunk(long key) {
        return chunks.getOrDefault(key, Set.of());
    }

    Iterable<BlockPos> positions() {
        return settings.keySet();
    }

    private void put(BlockPos pos, int value) {
        settings.put(pos, value);
        chunks.computeIfAbsent(chunk(pos.x() >> 4, pos.z() >> 4), key -> new HashSet<>()).add(pos);
    }

    static long chunk(int x, int z) {
        return ((long) x << 32) | (z & 0xffffffffL);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        filters.clear();
        settings.clear();
        chunks.clear();
        NBTTagList list = tag.getTagList("Ports");
        if (list == null) {
            return;
        }
        for (int i = 0; i < list.tagCount(); i++) {
            if (list.tagAt(i) instanceof NBTTagCompound entry) {
                int mask = entry.getShort("Modes") & 0xfff;
                BlockPos pos = new BlockPos(entry.getInteger("X"), entry.getInteger("Y"), entry.getInteger("Z"));
                for (var face : EnumFace.values()) {
                    if (entry.hasKey(face.name())) {
                        filters.computeIfAbsent(pos, key -> new java.util.EnumMap<>(EnumFace.class))
                                .put(face, PortFilter.load(entry.getCompoundTag(face.name())));
                    }
                }
                if (mask != 0 || filters.containsKey(pos)) put(pos, mask);
            }
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        NBTTagList list = new NBTTagList();
        settings.forEach((pos, modes) -> {
            NBTTagCompound entry = new NBTTagCompound();
            entry.setInteger("X", pos.x());
            entry.setInteger("Y", pos.y());
            entry.setInteger("Z", pos.z());
            entry.setShort("Modes", modes.shortValue());
            var sides = filters.get(pos);
            if (sides != null) sides.forEach((face, filter) -> {
                var data = new NBTTagCompound();
                filter.save(data);
                entry.setTag(face.name(), data);
            });
            list.appendTag(entry);
        });
        tag.setTag("Ports", list);
    }
}
