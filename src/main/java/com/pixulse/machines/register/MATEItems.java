package com.pixulse.machines.register;

import com.pixulse.machines.MachinesAreTooEasy;
import huix.glacier.api.extension.item.GlacierItem;
import huix.glacier.api.registry.MinecraftRegistry;
import net.minecraft.CreativeTabs;
import net.minecraft.Item;
import net.minecraft.Material;
import net.xiaoyu233.fml.reload.utils.IdUtil;

public final class MATEItems {
    public static Item ironPlate;
    public static Item ceramicInsulator;

    static void register(MinecraftRegistry registry, CreativeTabs tab) {
        ironPlate = registerComponent(registry, tab, "iron_plate", Material.iron)
                .setCraftingDifficultyAsComponent(Item.ingotIron.getCraftingDifficultyAsComponent(null));
        ceramicInsulator = registerComponent(registry, tab, "ceramic_insulator", Material.hardened_clay)
                .setCraftingDifficultyAsComponent(Item.brick.getCraftingDifficultyAsComponent(null) / 2.0F);
    }

    private static Item registerComponent(MinecraftRegistry registry, CreativeTabs tab, String name, Material material) {
        return new GlacierItem(registry, IdUtil.getNextItemID(), material, MachinesAreTooEasy.MOD_ID + ":" + name)
                .setUnlocalizedName(name).setMaxStackSize(64).setCreativeTab(tab);
    }
}
