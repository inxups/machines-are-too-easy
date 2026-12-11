package com.pixulse.machines.register;

import net.minecraft.EnumQuality;
import net.minecraft.MapColor;
import net.minecraft.Material;
import net.minecraft.MaterialLiquid;

public final class MATEMaterials {
    public static final Material TIN = new MetalMaterial("tin", MapColor.silverColor, 4.0F, 20, EnumQuality.excellent, 2);
    public static final Material BRASS = new MetalMaterial("brass", MapColor.goldColor, 6.0F, 25, EnumQuality.excellent, 2);
    public static final Material STEEL = new MetalMaterial("steel", MapColor.ironColor, 12.0F, 35, EnumQuality.masterwork, 3);
    public static final Material KINETIC_MITHRIL = new MetalMaterial("kinetic_mithril", MapColor.mithrilColor, 64.0F, 100, EnumQuality.legendary, 4);
    public static final MaterialLiquid OIL = new MaterialLiquid("oil", MapColor.obsidianColor);
    public static final MaterialLiquid LIQUID_RUBBER = new MaterialLiquid("liquid_rubber", MapColor.silverColor);
    public static final MaterialLiquid REFINED_OIL = new MaterialLiquid("refined_oil", MapColor.goldColor);

    private MATEMaterials() {
    }

    private static final class MetalMaterial extends Material {
        private MetalMaterial(String name, MapColor mapColor, float durability, int enchantability, EnumQuality maxQuality, int minHarvestLevel) {
            super(name, mapColor);
            setMetal(true);
            setRequiresTool();
            setDurability(durability);
            setEnchantability(enchantability);
            setMaxQuality(maxQuality);
            setMinHarvestLevel(minHarvestLevel);
        }
    }
}
