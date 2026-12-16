package com.pixulse.machines.machine;

import com.pixulse.machines.register.MATEAdvancements;
import net.minecraft.NBTTagCompound;
import net.minecraft.ServerPlayer;
import net.minecraft.TileEntity;

import java.util.HashSet;
import java.util.Set;

/** Facts about completed work, shared by everyone who can inspect this controller.
 * Only stable, server-defined event names belong here, never player or item data. */
public final class ActivityLog {
    private static final String KEY = "FactoryActivities";
    private final TileEntity owner;
    private Set<String> events;

    public ActivityLog(TileEntity owner) {
        this.owner = owner;
    }

    public void record(String event) {
        if (events == null) events = new HashSet<>();
        if (!events.add(event)) return;
        var world = owner.getWorldObj();
        if (world != null && !world.isRemote)
            world.markTileEntityChunkModified(owner.xCoord, owner.yCoord, owner.zCoord, owner);
    }

    public void inspect(ServerPlayer player) {
        if (events != null) MATEAdvancements.inspectActivities(player, events::contains);
    }

    public void save(NBTTagCompound tag) {
        if (events != null) tag.setString(KEY, String.join(",", events));
    }

    public void load(NBTTagCompound tag) {
        events = null;
        if (!tag.hasKey(KEY)) return;
        String saved = tag.getString(KEY);
        if (!saved.isEmpty()) events = new HashSet<>(java.util.Arrays.asList(saved.split(",")));
    }
}
