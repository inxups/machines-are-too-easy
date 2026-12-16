package com.pixulse.machines.register;

import com.pixulse.machines.MachinesAreTooEasy;
import huix.glacier.api.extension.item.GlacierItem;
import huix.glacier.api.registry.MinecraftRegistry;
import net.minecraft.ChatMessageComponent;
import net.minecraft.CreativeTabs;
import net.minecraft.EntityPlayer;
import net.minecraft.ServerPlayer;
import net.minecraft.World;
import net.xiaoyu233.fml.reload.utils.IdUtil;

import java.util.WeakHashMap;

/** Surveys existing terrain only. Never load a chunk in response to a client click. */
final class OilProbe extends GlacierItem {
    private final WeakHashMap<ServerPlayer, Long> lastScan = new WeakHashMap<>();

    OilProbe(MinecraftRegistry registry, CreativeTabs tab) {
        super(registry, IdUtil.getNextItemID(), MATEMaterials.STEEL, MachinesAreTooEasy.NAMESPACE + ":oil_probe");
        setUnlocalizedName("oil_probe").setMaxStackSize(1).setCreativeTab(tab).setCraftingDifficultyAsComponent(100);
    }

    @Override
    public boolean onItemRightClick(EntityPlayer player, float partialTick, boolean shift) {
        if (player.onClient()) {
            player.bobItem();
            return true;
        }
        if (!(player instanceof ServerPlayer server)) return false;
        World world = server.worldObj;
        long now = world.getTotalWorldTime();
        Long last = lastScan.get(server);
        if (last != null && now >= last && now - last < 80) return true;
        lastScan.put(server, now);
        int px = (int) Math.floor(player.posX), pz = (int) Math.floor(player.posZ);
        int best = Integer.MAX_VALUE, bx = 0, by = 0, bz = 0;
        int target = MATEBlocks.oil.still().blockID;
        for (int cx = (px >> 4) - 3; cx <= (px >> 4) + 3; cx++) {
            for (int cz = (pz >> 4) - 3; cz <= (pz >> 4) + 3; cz++) {
                var chunk = world.getChunkFromBlockCoordsIfItExists(cx << 4, cz << 4);
                if (chunk == null) continue;
                for (var section : chunk.getBlockStorageArray()) {
                    if (section == null || section.isEmpty() || section.getYLocation() > (world.isUnderworld() ? 120 : 24)) continue;
                    for (int y = 15; y >= 0; y--) {
                        for (int z = 0; z < 16; z++) {
                            for (int x = 0; x < 16; x++) {
                                if (section.getExtBlockID(x, y, z) != target || section.getExtBlockMetadata(x, y, z) != 0) continue;
                                int wx = (cx << 4) + x, wz = (cz << 4) + z, wy = section.getYLocation() + y;
                                int distance = (wx - px) * (wx - px) + (wz - pz) * (wz - pz);
                                if (distance < best || distance == best && wy > by) {
                                    best = distance;
                                    bx = wx;
                                    by = wy;
                                    bz = wz;
                                }
                            }
                        }
                    }
                }
            }
        }
        if (best != Integer.MAX_VALUE) MATEAdvancements.activity(server, "survey_oil");
        server.sendChatToPlayer(best == Integer.MAX_VALUE
                ? ChatMessageComponent.createFromTranslationKey("mate.probe.empty")
                : ChatMessageComponent.createFromTranslationWithSubstitutions("mate.probe.found", bx, by, bz));
        return true;
    }
}
