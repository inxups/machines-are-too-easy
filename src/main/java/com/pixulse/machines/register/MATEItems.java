package com.pixulse.machines.register;

import com.pixulse.machines.MachinesAreTooEasy;
import huix.glacier.api.extension.item.GlacierItem;
import huix.glacier.api.registry.MinecraftRegistry;
import moddedmite.rustedironcore.api.item.IngotItem;
import moddedmite.rustedironcore.api.item.NuggetItem;
import net.minecraft.CreativeTabs;
import net.minecraft.Item;
import net.minecraft.ItemNugget;
import net.minecraft.Material;
import net.xiaoyu233.fml.api.item.IItem;
import net.xiaoyu233.fml.reload.utils.IdUtil;

public final class MATEItems {
    public static Item ironPlate;
    public static Item ceramicInsulator;
    public static Item tinIngot;
    public static ItemNugget tinNugget;
    public static Item brassIngot;
    public static ItemNugget brassNugget;

    static void register(MinecraftRegistry registry, CreativeTabs tab) {
        ironPlate = registerComponent(registry, tab, "iron_plate", Material.iron)
                .setCraftingDifficultyAsComponent(Item.ingotIron.getCraftingDifficultyAsComponent(null));
        ceramicInsulator = registerComponent(registry, tab, "ceramic_insulator", Material.hardened_clay)
                .setCraftingDifficultyAsComponent(Item.brick.getCraftingDifficultyAsComponent(null) / 2.0F);
        tinIngot = registerMetalItem(registry, tab, "tin_ingot",
                new IngotItem(IdUtil.getNextItemID(), MATEMaterials.TIN).setXPReward(10));
        tinNugget = registerMetalItem(registry, tab, "tin_nugget",
                new NuggetItem(IdUtil.getNextItemID(), MATEMaterials.TIN));
        brassIngot = registerMetalItem(registry, tab, "brass_ingot",
                new IngotItem(IdUtil.getNextItemID(), MATEMaterials.BRASS).setXPReward(15));
        brassNugget = registerMetalItem(registry, tab, "brass_nugget",
                new NuggetItem(IdUtil.getNextItemID(), MATEMaterials.BRASS));
    }

    private static Item registerComponent(MinecraftRegistry registry, CreativeTabs tab, String name, Material material) {
        return new GlacierItem(registry, IdUtil.getNextItemID(), material, MachinesAreTooEasy.MOD_ID + ":" + name)
                .setUnlocalizedName(name).setMaxStackSize(64).setCreativeTab(tab);
    }

    private static <T extends Item> T registerMetalItem(MinecraftRegistry registry, CreativeTabs tab, String name, T item) {
        item.setUnlocalizedName(name);
        item.setCreativeTab(tab);
        ((IItem) item).setNamespace(registry.getNameSpace());
        ((IItem) item).setItemTextureName(MachinesAreTooEasy.MOD_ID + ":" + name);
        return item;
    }
}
