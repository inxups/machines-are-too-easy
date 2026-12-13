package com.pixulse.machines.machine.gravitic;

import net.minecraft.NBTTagCompound;
import net.minecraft.NBTTagList;
import net.minecraft.World;
import net.minecraft.WorldServer;
import net.minecraft.WorldSavedData;
import net.minecraft.server.MinecraftServer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public final class GraviticLinkRegistry extends WorldSavedData {
    public static final String DATA_NAME = "mate_gravity_links";
    public static final int MAX_PYLONS_PER_TRANSMITTER = 4;

    private final Map<UUID, TransmitterRecord> records = new HashMap<>();

    public GraviticLinkRegistry(String name) {
        super(name);
    }

    public record PylonRef(int dimensionId, int x, int y, int z) {
    }

    public static final class TransmitterRecord {
        private final UUID linkId;
        private final int dimensionId;
        private final int x;
        private final int y;
        private final int z;
        private int tier;
        private boolean anchored;
        private boolean active;
        private long lastVerifiedTick;
        private final List<PylonRef> boundPylons = new ArrayList<>();

        private TransmitterRecord(UUID linkId, int dimensionId, int x, int y, int z, int tier,
                                  boolean anchored, boolean active, long lastVerifiedTick) {
            this.linkId = Objects.requireNonNull(linkId, "linkId");
            this.dimensionId = dimensionId;
            this.x = x;
            this.y = y;
            this.z = z;
            this.tier = tier;
            this.anchored = anchored;
            this.active = active;
            this.lastVerifiedTick = lastVerifiedTick;
        }

        public UUID linkId() {
            return linkId;
        }

        public int dimensionId() {
            return dimensionId;
        }

        public int x() {
            return x;
        }

        public int y() {
            return y;
        }

        public int z() {
            return z;
        }

        public int tier() {
            return tier;
        }

        public boolean anchored() {
            return anchored;
        }

        public boolean active() {
            return active;
        }

        public long lastVerifiedTick() {
            return lastVerifiedTick;
        }

        public int boundCount() {
            return boundPylons.size();
        }

        public boolean hasPylon(PylonRef ref) {
            return boundPylons.contains(ref);
        }

        public boolean matchesPos(int dim, int tx, int ty, int tz) {
            return dimensionId == dim && x == tx && y == ty && z == tz;
        }
    }

    public static GraviticLinkRegistry get(World world) {
        if (world == null || world.isRemote) {
            return null;
        }
        MinecraftServer server = MinecraftServer.getServer();
        WorldServer overworld = server != null ? server.getOverworld() : null;
        World storageWorld = overworld != null ? overworld : world;
        if (storageWorld.loadItemData(GraviticLinkRegistry.class, DATA_NAME) instanceof GraviticLinkRegistry existing) {
            return existing;
        }
        GraviticLinkRegistry created = new GraviticLinkRegistry(DATA_NAME);
        storageWorld.setItemData(DATA_NAME, created);
        return created;
    }

    public TransmitterRecord anchorTransmitter(World world, int x, int y, int z, int tier) {
        if (world == null || world.isRemote || tier < GraviticTier.TIER_2) {
            return null;
        }
        int dim = world.provider.dimensionId;
        removeAtInternal(dim, x, y, z);
        UUID id = UUID.randomUUID();
        TransmitterRecord created = new TransmitterRecord(id, dim, x, y, z, tier, true, true, world.getTotalWorldTime());
        records.put(id, created);
        markDirty();
        return created;
    }

    public boolean revokeAt(int dimensionId, int x, int y, int z) {
        if (removeAtInternal(dimensionId, x, y, z)) {
            markDirty();
            return true;
        }
        return false;
    }

    public boolean verifyLive(UUID linkId, int dimensionId, int x, int y, int z, int tier, boolean active, long worldTime) {
        TransmitterRecord record = linkId == null ? findByPos(dimensionId, x, y, z) : records.get(linkId);
        if (record == null || !record.matchesPos(dimensionId, x, y, z)) {
            return false;
        }
        if (!active || tier < GraviticTier.TIER_2 || record.tier != tier) {
            revokeAt(dimensionId, x, y, z);
            return false;
        }
        boolean changed = !record.active;
        record.active = true;
        record.lastVerifiedTick = worldTime;
        if (changed) {
            markDirty();
        }
        return true;
    }

    public TransmitterRecord findRecord(UUID linkId) {
        return linkId == null ? null : records.get(linkId);
    }

    public TransmitterRecord findByPos(int dimensionId, int x, int y, int z) {
        for (TransmitterRecord record : records.values()) {
            if (record.matchesPos(dimensionId, x, y, z)) {
                return record;
            }
        }
        return null;
    }

    public enum BindStatus {
        SUCCESS,
        NOT_FOUND,
        INACTIVE,
        LIMIT_REACHED
    }

    public BindStatus bindPylon(UUID linkId, PylonRef pylon) {
        if (linkId == null || pylon == null) {
            return BindStatus.NOT_FOUND;
        }
        TransmitterRecord record = records.get(linkId);
        if (record == null) {
            return BindStatus.NOT_FOUND;
        }
        if (!record.anchored || !record.active || record.tier < GraviticTier.TIER_2) {
            return BindStatus.INACTIVE;
        }
        if (record.boundPylons.contains(pylon)) {
            return BindStatus.SUCCESS;
        }
        if (record.boundPylons.size() >= MAX_PYLONS_PER_TRANSMITTER) {
            return BindStatus.LIMIT_REACHED;
        }
        unbindPylonEverywhere(pylon);
        record.boundPylons.add(pylon);
        markDirty();
        return BindStatus.SUCCESS;
    }

    public void unbindPylon(UUID linkId, PylonRef pylon) {
        if (pylon == null) {
            return;
        }
        if (linkId == null) {
            unbindPylonEverywhere(pylon);
            return;
        }
        TransmitterRecord record = records.get(linkId);
        if (record != null && record.boundPylons.remove(pylon)) {
            markDirty();
        }
    }

    private void unbindPylonEverywhere(PylonRef pylon) {
        boolean changed = false;
        for (TransmitterRecord record : records.values()) {
            if (record.boundPylons.remove(pylon)) {
                changed = true;
            }
        }
        if (changed) {
            markDirty();
        }
    }

    private boolean removeAtInternal(int dimensionId, int x, int y, int z) {
        boolean removed = false;
        Iterator<Map.Entry<UUID, TransmitterRecord>> it = records.entrySet().iterator();
        while (it.hasNext()) {
            if (it.next().getValue().matchesPos(dimensionId, x, y, z)) {
                it.remove();
                removed = true;
            }
        }
        return removed;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        records.clear();
        NBTTagList list = tag.getTagList("Links");
        if (list == null) {
            return;
        }
        for (int i = 0; i < list.tagCount(); i++) {
            if (!(list.tagAt(i) instanceof NBTTagCompound entry)) {
                continue;
            }
            long most = entry.getLong("IdMost");
            long least = entry.getLong("IdLeast");
            if (most == 0L && least == 0L) {
                continue;
            }
            UUID id = new UUID(most, least);
            int dim = entry.getInteger("Dim");
            int x = entry.getInteger("X");
            int y = entry.getInteger("Y");
            int z = entry.getInteger("Z");
            int tier = entry.getByte("Tier") & 0xFF;
            boolean anchored = entry.getBoolean("Anchored");
            boolean active = entry.getBoolean("Active");
            long verified = entry.getLong("VerifiedTick");
            if (tier < GraviticTier.TIER_2 || tier > GraviticTier.TIER_3) {
                continue;
            }
            TransmitterRecord record = new TransmitterRecord(id, dim, x, y, z, tier, anchored, active, verified);
            NBTTagList pylons = entry.getTagList("Pylons");
            if (pylons != null) {
                for (int j = 0; j < pylons.tagCount() && record.boundPylons.size() < MAX_PYLONS_PER_TRANSMITTER; j++) {
                    if (pylons.tagAt(j) instanceof NBTTagCompound pTag) {
                        PylonRef ref = new PylonRef(
                                pTag.getInteger("Dim"),
                                pTag.getInteger("X"),
                                pTag.getInteger("Y"),
                                pTag.getInteger("Z"));
                        if (!record.boundPylons.contains(ref)) {
                            record.boundPylons.add(ref);
                        }
                    }
                }
            }
            records.put(id, record);
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        NBTTagList list = new NBTTagList();
        for (TransmitterRecord record : records.values()) {
            NBTTagCompound entry = new NBTTagCompound();
            entry.setLong("IdMost", record.linkId.getMostSignificantBits());
            entry.setLong("IdLeast", record.linkId.getLeastSignificantBits());
            entry.setInteger("Dim", record.dimensionId);
            entry.setInteger("X", record.x);
            entry.setInteger("Y", record.y);
            entry.setInteger("Z", record.z);
            entry.setByte("Tier", (byte) record.tier);
            entry.setBoolean("Anchored", record.anchored);
            entry.setBoolean("Active", record.active);
            entry.setLong("VerifiedTick", record.lastVerifiedTick);
            NBTTagList pylons = new NBTTagList();
            for (PylonRef ref : record.boundPylons) {
                NBTTagCompound pTag = new NBTTagCompound();
                pTag.setInteger("Dim", ref.dimensionId());
                pTag.setInteger("X", ref.x());
                pTag.setInteger("Y", ref.y());
                pTag.setInteger("Z", ref.z());
                pylons.appendTag(pTag);
            }
            entry.setTag("Pylons", pylons);
            list.appendTag(entry);
        }
        tag.setTag("Links", list);
    }
}
