package com.pixulse.machines.register;

import com.pixulse.machines.MachinesAreTooEasy;
import com.pixulse.machines.machine.gravitic.GraviticLinkCardItem;
import huix.glacier.api.extension.item.GlacierItem;
import huix.glacier.api.registry.MinecraftRegistry;
import moddedmite.rustedironcore.api.fluid.Fluids;
import moddedmite.rustedironcore.api.fluid.RegisteredFluid;
import moddedmite.rustedironcore.api.item.IngotItem;
import moddedmite.rustedironcore.api.item.NuggetItem;
import net.minecraft.CreativeTabs;
import net.minecraft.Item;
import net.minecraft.ItemBucket;
import net.minecraft.ItemNugget;
import net.minecraft.Material;
import net.minecraft.ResourceLocation;
import net.xiaoyu233.fml.api.item.IItem;
import net.xiaoyu233.fml.reload.utils.IdUtil;

public final class MATEItems {
    public static Item ironPlate;
    public static Item ceramicInsulator;
    public static Item pipeWrench;
    public static Item tinIngot;
    public static ItemNugget tinNugget;
    public static Item brassIngot;
    public static ItemNugget brassNugget;

    public static Item copperPlate;
    public static Item tinPlate;
    public static Item silverPlate;
    public static Item goldPlate;
    public static Item brassPlate;
    public static Item ancientMetalPlate;
    public static Item mithrilPlate;
    public static Item adamantiumPlate;

    public static Item tinWire;
    public static Item silverWire;
    public static Item goldWire;
    public static Item brassWire;
    public static Item ironWire;
    public static Item ancientMetalWire;
    public static Item mithrilWire;
    public static Item adamantiumWire;

    public static Item copperRod;
    public static Item tinRod;
    public static Item silverRod;
    public static Item goldRod;
    public static Item brassRod;
    public static Item ironRod;
    public static Item ancientMetalRod;
    public static Item mithrilRod;
    public static Item adamantiumRod;

    public static Item steelIngot;
    public static Item steelDust;
    public static ItemNugget steelNugget;
    public static Item steelPlate;
    public static Item steelWire;
    public static Item steelRod;

    public static Item copperCoil;
    public static Item rotor;
    public static Item woolSail;
    public static Item electricMotor;
    public static Item silicon;
    public static Item rawPlastic;
    public static Item oilResidue;

    public static Item kineticMithrilIngot;
    public static ItemNugget kineticMithrilNugget;
    public static Item kineticMithrilPlate;
    public static Item kineticMithrilWire;
    public static Item kineticMithrilRod;
    public static ItemBucket ancientMetalOilBucket;
    public static ItemBucket ancientMetalRefinedOilBucket;
    public static Item graviticLinkCard;
    public static Item graviticAlloyIngot;
    public static Item singularityCore;

    public static Item zincDust;
    public static Item nickelDust;
    public static Item manganeseDust;
    public static Item chromiumDust;
    public static Item molybdenumDust;
    public static Item tungstenDust;
    public static Item aluminumDust;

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

        copperPlate = registerPlate(registry, tab, "copper_plate", Material.copper, Item.ingotCopper);
        tinPlate = registerPlate(registry, tab, "tin_plate", MATEMaterials.TIN, tinIngot);
        silverPlate = registerPlate(registry, tab, "silver_plate", Material.silver, Item.ingotSilver);
        goldPlate = registerPlate(registry, tab, "gold_plate", Material.gold, Item.ingotGold);
        brassPlate = registerPlate(registry, tab, "brass_plate", MATEMaterials.BRASS, brassIngot);
        ancientMetalPlate = registerPlate(registry, tab, "ancient_metal_plate", Material.ancient_metal, Item.ingotAncientMetal);
        mithrilPlate = registerPlate(registry, tab, "mithril_plate", Material.mithril, Item.ingotMithril);
        adamantiumPlate = registerPlate(registry, tab, "adamantium_plate", Material.adamantium, Item.ingotAdamantium);

        tinWire = registerWire(registry, tab, "tin_wire", MATEMaterials.TIN, tinIngot);
        silverWire = registerWire(registry, tab, "silver_wire", Material.silver, Item.ingotSilver);
        goldWire = registerWire(registry, tab, "gold_wire", Material.gold, Item.ingotGold);
        brassWire = registerWire(registry, tab, "brass_wire", MATEMaterials.BRASS, brassIngot);
        ironWire = registerWire(registry, tab, "iron_wire", Material.iron, Item.ingotIron);
        ancientMetalWire = registerWire(registry, tab, "ancient_metal_wire", Material.ancient_metal, Item.ingotAncientMetal);
        mithrilWire = registerWire(registry, tab, "mithril_wire", Material.mithril, Item.ingotMithril);
        adamantiumWire = registerWire(registry, tab, "adamantium_wire", Material.adamantium, Item.ingotAdamantium);

        copperRod = registerRod(registry, tab, "copper_rod", Material.copper, Item.ingotCopper);
        tinRod = registerRod(registry, tab, "tin_rod", MATEMaterials.TIN, tinIngot);
        silverRod = registerRod(registry, tab, "silver_rod", Material.silver, Item.ingotSilver);
        goldRod = registerRod(registry, tab, "gold_rod", Material.gold, Item.ingotGold);
        brassRod = registerRod(registry, tab, "brass_rod", MATEMaterials.BRASS, brassIngot);
        ironRod = registerRod(registry, tab, "iron_rod", Material.iron, Item.ingotIron);
        ancientMetalRod = registerRod(registry, tab, "ancient_metal_rod", Material.ancient_metal, Item.ingotAncientMetal);
        mithrilRod = registerRod(registry, tab, "mithril_rod", Material.mithril, Item.ingotMithril);
        adamantiumRod = registerRod(registry, tab, "adamantium_rod", Material.adamantium, Item.ingotAdamantium);

        steelIngot = registerMetalItem(registry, tab, "steel_ingot",
                new IngotItem(IdUtil.getNextItemID(), MATEMaterials.STEEL).setXPReward(20));
        steelPlate = registerPlate(registry, tab, "steel_plate", MATEMaterials.STEEL, steelIngot);
        steelWire = registerWire(registry, tab, "steel_wire", MATEMaterials.STEEL, steelIngot);
        steelRod = registerRod(registry, tab, "steel_rod", MATEMaterials.STEEL, steelIngot);

        copperCoil = registerComponent(registry, tab, "copper_coil", Material.copper)
                .setCraftingDifficultyAsComponent(Item.ingotCopper.getCraftingDifficultyAsComponent(null));
        electricMotor = registerComponent(registry, tab, "electric_motor", Material.iron)
                .setCraftingDifficultyAsComponent(Item.ingotIron.getCraftingDifficultyAsComponent(null) * 2.0F);
        silicon = registerComponent(registry, tab, "silicon", Material.stone)
                .setCraftingDifficultyAsComponent(Item.flint.getCraftingDifficultyAsComponent(null));
        rawPlastic = registerComponent(registry, tab, "raw_plastic", Material.clay)
                .setCraftingDifficultyAsComponent(Item.brick.getCraftingDifficultyAsComponent(null) / 2.0F);
        steelNugget = registerMetalItem(registry, tab, "steel_nugget",
                new NuggetItem(IdUtil.getNextItemID(), MATEMaterials.STEEL));

        kineticMithrilIngot = registerMetalItem(registry, tab, "kinetic_mithril_ingot",
                new IngotItem(IdUtil.getNextItemID(), MATEMaterials.KINETIC_MITHRIL).setXPReward(45));
        kineticMithrilNugget = registerMetalItem(registry, tab, "kinetic_mithril_nugget",
                new NuggetItem(IdUtil.getNextItemID(), MATEMaterials.KINETIC_MITHRIL));
        kineticMithrilPlate = registerPlate(registry, tab, "kinetic_mithril_plate",
                MATEMaterials.KINETIC_MITHRIL, kineticMithrilIngot);
        kineticMithrilWire = registerWire(registry, tab, "kinetic_mithril_wire",
                MATEMaterials.KINETIC_MITHRIL, kineticMithrilIngot);
        kineticMithrilRod = registerRod(registry, tab, "kinetic_mithril_rod",
                MATEMaterials.KINETIC_MITHRIL, kineticMithrilIngot);
        pipeWrench = registerComponent(registry, tab, "pipe_wrench", Material.iron)
                .setMaxStackSize(1).setCraftingDifficultyAsComponent(ironPlate.getCraftingDifficultyAsComponent(null));
    }

    static void registerSteelDust(MinecraftRegistry registry, CreativeTabs tab) {
        steelDust = registerComponent(registry, tab, "steel_dust", MATEMaterials.STEEL)
                .setCraftingDifficultyAsComponent(steelIngot.getCraftingDifficultyAsComponent(null));
    }

    static void registerOilResidue(MinecraftRegistry registry, CreativeTabs tab) {
        oilResidue = registerComponent(registry, tab, "oil_residue", Material.clay);
    }

    static void registerRotor(MinecraftRegistry registry, CreativeTabs tab) {
        rotor = registerComponent(registry, tab, "rotor", MATEMaterials.STEEL)
                .setCraftingDifficultyAsComponent(2.0F * brassPlate.getCraftingDifficultyAsComponent(null)
                        + steelRod.getCraftingDifficultyAsComponent(null));
    }

    static void registerWoolSail(MinecraftRegistry registry, CreativeTabs tab) {
        woolSail = registerComponent(registry, tab, "wool_sail", Material.cloth).setMaxStackSize(4);
    }

    static void registerOilBuckets(CreativeTabs tab) {
        ancientMetalOilBucket = registerBucket(MATEBlocks.oil, tab, Item.bucketAncientMetalEmpty, "ancient_metal_oil_bucket");
        registerBucket(MATEBlocks.oil, tab, Item.bucketMithrilEmpty, "mithril_oil_bucket");
        registerBucket(MATEBlocks.oil, tab, Item.bucketAdamantiumEmpty, "adamantium_oil_bucket");
    }

    static void registerRefinedOilBuckets(CreativeTabs tab) {
        ancientMetalRefinedOilBucket = registerBucket(MATEBlocks.refinedOil, tab, Item.bucketAncientMetalEmpty,
                "ancient_metal_refined_oil_bucket");
        registerBucket(MATEBlocks.refinedOil, tab, Item.bucketMithrilEmpty, "mithril_refined_oil_bucket");
        registerBucket(MATEBlocks.refinedOil, tab, Item.bucketAdamantiumEmpty, "adamantium_refined_oil_bucket");
    }

    static void registerGraviticItems(MinecraftRegistry registry, CreativeTabs tab) {
        graviticLinkCard = new GraviticLinkCardItem(registry, IdUtil.getNextItemID(), Material.iron,
                MachinesAreTooEasy.NAMESPACE + ":gravitic_link_card")
                .setUnlocalizedName("gravitic_link_card")
                .setCreativeTab(tab);
        MATEAdvancements.index("gravitic_link_card", graviticLinkCard);
        graviticAlloyIngot = registerComponent(registry, tab, "gravitic_alloy_ingot", Material.adamantium);
        singularityCore = registerComponent(registry, tab, "singularity_core", Material.adamantium)
                .setMaxStackSize(16);
    }

    static void registerAlloys(MinecraftRegistry registry, CreativeTabs tab) {
        for (IndustrialAlloy alloy : IndustrialAlloy.values()) {
            alloy.ingot = registerMetalItem(registry, tab, alloy.key + "_ingot",
                    new IngotItem(IdUtil.getNextItemID(), alloy.material).setXPReward(20));
            alloy.nugget = registerMetalItem(registry, tab, alloy.key + "_nugget",
                    new NuggetItem(IdUtil.getNextItemID(), alloy.material));
            alloy.plate = registerPlate(registry, tab, alloy.key + "_plate", alloy.material, alloy.ingot);
            alloy.rod = registerRod(registry, tab, alloy.key + "_rod", alloy.material, alloy.ingot);
            alloy.wire = registerWire(registry, tab, alloy.key + "_wire", alloy.material, alloy.ingot);
        }
        zincDust = registerComponent(registry, tab, "zinc_dust", Material.stone);
        nickelDust = registerComponent(registry, tab, "nickel_dust", Material.stone);
        manganeseDust = registerComponent(registry, tab, "manganese_dust", Material.stone);
        chromiumDust = registerComponent(registry, tab, "chromium_dust", Material.stone);
        molybdenumDust = registerComponent(registry, tab, "molybdenum_dust", Material.stone);
        tungstenDust = registerComponent(registry, tab, "tungsten_dust", Material.stone);
        aluminumDust = registerComponent(registry, tab, "aluminum_dust", Material.stone);
    }

    private static ItemBucket registerBucket(RegisteredFluid fluid, CreativeTabs tab, ItemBucket empty, String name) {
        ResourceLocation id = new ResourceLocation(MachinesAreTooEasy.NAMESPACE, name);
        return Fluids.registerBucket(fluid, empty, id, id, tab);
    }

    private static Item registerPlate(MinecraftRegistry registry, CreativeTabs tab, String name, Material material, Item ingot) {
        return registerComponent(registry, tab, name, material)
                .setCraftingDifficultyAsComponent(ingot.getCraftingDifficultyAsComponent(null));
    }

    private static Item registerWire(MinecraftRegistry registry, CreativeTabs tab, String name, Material material, Item ingot) {
        return registerComponent(registry, tab, name, material)
                .setCraftingDifficultyAsComponent(ingot.getCraftingDifficultyAsComponent(null) / 4.0F);
    }

    private static Item registerRod(MinecraftRegistry registry, CreativeTabs tab, String name, Material material, Item ingot) {
        return registerComponent(registry, tab, name, material)
                .setCraftingDifficultyAsComponent(ingot.getCraftingDifficultyAsComponent(null) / 2.0F);
    }

    static Item registerComponent(MinecraftRegistry registry, CreativeTabs tab, String name, Material material) {
        Item item = new GlacierItem(registry, IdUtil.getNextItemID(), material, MachinesAreTooEasy.NAMESPACE + ":" + name)
                .setUnlocalizedName(name).setMaxStackSize(64).setCreativeTab(tab);
        return MATEAdvancements.index(name, item);
    }

    private static <T extends Item> T registerMetalItem(MinecraftRegistry registry, CreativeTabs tab, String name, T item) {
        item.setUnlocalizedName(name);
        item.setCreativeTab(tab);
        ((IItem) item).setNamespace(registry.getNameSpace());
        ((IItem) item).setItemTextureName(MachinesAreTooEasy.NAMESPACE + ":" + name);
        return MATEAdvancements.index(name, item);
    }
}
