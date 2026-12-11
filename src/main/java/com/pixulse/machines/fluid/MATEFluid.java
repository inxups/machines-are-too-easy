package com.pixulse.machines.fluid;

import com.pixulse.machines.register.MATEMaterials;
import net.minecraft.Material;

/**
 * Lightweight fluid definitions backed by MITE liquid materials.
 */
public enum MATEFluid {
    WATER("water", Material.water, "mate.fluid.water", 0xFF3A7BD5, 0xFF6BB2F8),
    LAVA("lava", Material.lava, "mate.fluid.lava", 0xFFD95B26, 0xFFF2A141),
    MILK("milk", Material.milk, "mate.fluid.milk", 0xFFE6E1D3, 0xFFF8F6EF),
    OIL("oil", MATEMaterials.OIL, "mate.fluid.oil", 0xFF252B32, 0xFF566271),
    LIQUID_RUBBER("liquid_rubber", MATEMaterials.LIQUID_RUBBER, "mate.fluid.liquid_rubber", 0xFFCAAC7C, 0xFFF0DDB6),
    REFINED_OIL("refined_oil", MATEMaterials.REFINED_OIL, "mate.fluid.refined_oil", 0xFF957329, 0xFFE2C35E);

    private final String id;
    private final Material material;
    private final String translationKey;
    private final int colorArgb;
    private final int highlightArgb;

    MATEFluid(String id, Material material, String translationKey, int colorArgb, int highlightArgb) {
        this.id = id;
        this.material = material;
        this.translationKey = translationKey;
        this.colorArgb = colorArgb;
        this.highlightArgb = highlightArgb;
    }

    public String id() {
        return id;
    }

    public Material material() {
        return material;
    }

    public String translationKey() {
        return translationKey;
    }

    public int colorArgb() {
        return colorArgb;
    }

    public int highlightArgb() {
        return highlightArgb;
    }

    public static MATEFluid byId(String id) {
        if (id == null || id.isEmpty()) {
            return null;
        }
        for (MATEFluid fluid : values()) {
            if (fluid.id.equals(id)) {
                return fluid;
            }
        }
        return null;
    }

    public static MATEFluid byOrdinal(int ordinal) {
        MATEFluid[] values = values();
        return ordinal >= 0 && ordinal < values.length ? values[ordinal] : null;
    }

    public static MATEFluid byMaterial(Material material) {
        if (material == null) {
            return null;
        }
        for (MATEFluid fluid : values()) {
            if (fluid.material == material) {
                return fluid;
            }
        }
        return null;
    }
}
