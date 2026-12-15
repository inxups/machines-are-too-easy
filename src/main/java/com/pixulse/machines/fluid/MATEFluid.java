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
    REFINED_OIL("refined_oil", MATEMaterials.REFINED_OIL, "mate.fluid.refined_oil", 0xFF957329, 0xFFE2C35E),

    // Closed pipe fluids have no placeable world block or bucket.
    COAL_TAR("coal_tar", 0xFF49332A),
    COKE_GAS("coke_gas", 0xFFA27456),
    AMMONIA_WATER("ammonia_water", 0xFF9FCABA),
    SOLVENT("solvent", 0xFFC4C5BF),
    WOOD_TAR("wood_tar", 0xFF803921),
    WOOD_VINEGAR("wood_vinegar", 0xFFB75D2E),
    BLAST_GAS("blast_gas", 0xFF655E5A),
    MOLTEN_IRON("molten_iron", 0xFFD83A15),
    MOLTEN_STEEL("molten_steel", 0xFFE48E43),
    CLEAN_OIL("clean_oil", 0xFF403139),
    LPG("lpg", 0xFFD59276),
    NAPHTHA("naphtha", 0xFFD6AE77),
    KEROSENE("kerosene", 0xFFAFA8C8),
    DIESEL("diesel", 0xFFCC6B0E),
    HEAVY_OIL("heavy_oil", 0xFF46263A),
    BRINE("brine", 0xFF4A9EB2),
    HYDROGEN("hydrogen", 0xFF86D3E2),
    OXYGEN("oxygen", 0xFF4698E2),
    CHLORINE("chlorine", 0xFFB1BC25),
    ACID("acid", 0xFFABCE32),
    PLANT_OIL("plant_oil", 0xFFA8A11E),
    LUBRICANT("lubricant", 0xFF927039),
    ETHANOL("ethanol", 0xFF93CED1),
    BIOGAS("biogas", 0xFF659B56),
    CARBON_DIOXIDE("carbon_dioxide", 0xFF84929F),
    STEAM("steam", 0xFFBBCFE0),
    EXHAUST_STEAM("exhaust_steam", 0xFF637791),
    COMPRESSED_AIR("compressed_air", 0xFF47849A),
    MOLTEN_BRONZE("molten_bronze", 0xFFBD621F),
    MOLTEN_CAST_IRON("molten_cast_iron", 0xFF643938),
    MOLTEN_CUPRONICKEL("molten_cupronickel", 0xFFAA9278),
    MOLTEN_SILVER_COPPER("molten_silver_copper", 0xFFD67C70),
    MOLTEN_MANGANESE_STEEL("molten_manganese_steel", 0xFF79465D),
    MOLTEN_CHROMIUM_STEEL("molten_chromium_steel", 0xFF6389B9),
    MOLTEN_STAINLESS_STEEL("molten_stainless_steel", 0xFF9EB1B9),
    MOLTEN_HEAT_RESISTANT_STEEL("molten_heat_resistant_steel", 0xFFAB4930),
    MOLTEN_SPRING_STEEL("molten_spring_steel", 0xFF50897D),
    MOLTEN_CHROMOLY_STEEL("molten_chromoly_steel", 0xFF415984),
    MOLTEN_HIGH_SPEED_STEEL("molten_high_speed_steel", 0xFF9A7A3A),
    MOLTEN_NICHROME("molten_nichrome", 0xFFA65E86),
    MOLTEN_CONSTANTAN("molten_constantan", 0xFFC2493A),
    MOLTEN_ALUMINUM_BRONZE("molten_aluminum_bronze", 0xFFE99719),
    MOLTEN_SILICON_STEEL("molten_silicon_steel", 0xFF406B71),
    MOLTEN_FUSIBLE_ALLOY("molten_fusible_alloy", 0xFF9E8DC4),
    MOLTEN_BEARING_ALLOY("molten_bearing_alloy", 0xFFA18A70),
    MOLTEN_DURALUMIN("molten_duralumin", 0xFF89BAC3),
    MOLTEN_ANCIENT_STEEL("molten_ancient_steel", 0xFF687239),
    MOLTEN_ANCIENT_BRONZE("molten_ancient_bronze", 0xFF95812A),
    MOLTEN_MITHRIL_COPPER("molten_mithril_copper", 0xFF1C9A8D),
    MOLTEN_MITHRIL_STEEL("molten_mithril_steel", 0xFF257DDA),
    MOLTEN_ADAMANTIUM_STEEL("molten_adamantium_steel", 0xFF6549B8),
    MOLTEN_ADAMANTIUM_TUNGSTEN("molten_adamantium_tungsten", 0xFF433E89),
    MOLTEN_BRASS("molten_brass", 0xFFEAB33C),
    NITROGEN("nitrogen", 0xFF7391BD),
    ETHYLENE("ethylene", 0xFF87C9B8),
    PYGAS("pygas", 0xFFB4643D),
    AMMONIA("ammonia", 0xFFB4B485),
    LIQUID_AIR("liquid_air", 0xFF6CBBEA),
    ARGON("argon", 0xFFBA94D0),
    LIQUID_NITROGEN("liquid_nitrogen", 0xFF7CE1F1),
    REFORMATE("reformate", 0xFF907238),
    VACUUM_OIL("vacuum_oil", 0xFF83734A),
    VACUUM_RESIDUE("vacuum_residue", 0xFF493043),
    CRACKED_GAS("cracked_gas", 0xFFC38F63),
    PROPYLENE("propylene", 0xFF89AC79),
    BUTADIENE("butadiene", 0xFFD1AC85),
    TAIL_GAS("tail_gas", 0xFF808378),
    SYNGAS("syngas", 0xFF93909D),
    METHANOL("methanol", 0xFF9FCECF),
    TITANIUM_CHLORIDE("titanium_chloride", 0xFFC6C599),

    SALINE_CRUDE("saline_crude", 0xFF322B36),
    MOLTEN_REFINED_STEEL("molten_refined_steel", 0xFFF69A4A),
    PHENOL_FRACTION("phenol_fraction", 0xFFC1775B),
    OIL_ADDITIVE("oil_additive", 0xFFA76127),
    INDUSTRIAL_LUBRICANT("industrial_lubricant", 0xFF816831),
    PRECISION_CLEANER("precision_cleaner", 0xFF55AAA3),
    INSULATING_OIL("insulating_oil", 0xFFDABD56),
    DISTILLED_WATER("distilled_water", 0xFFA7D7E4),
    CUTTING_FLUID("cutting_fluid", 0xFFA3C2A6),
    QUENCH_OIL("quench_oil", 0xFF522E29),
    COOLANT("coolant", 0xFF4187B0),
    ELECTROLYTE("electrolyte", 0xFF969E44),
    SULFUR_DIOXIDE("sulfur_dioxide", 0xFFC8C386),
    SULFUR_TRIOXIDE("sulfur_trioxide", 0xFFC3CDD5),
    SULFURIC_ACID("sulfuric_acid", 0xFFD1C763),
    BATTERY_ACID("battery_acid", 0xFF86A7A5),
    FLUE_GAS("flue_gas", 0xFF995B3B),
    LOOP_WATER("loop_water", 0xFF4586A0),
    HOT_RETURN("hot_return", 0xFF978477),
    HP_STEAM("hp_steam", 0xFFD8E9EF);

    private final String id;
    private final Material material;
    private final String translationKey;
    private final int colorArgb;
    private final int highlightArgb;

    MATEFluid(String id, int color) {
        this(id, null, "mate.fluid." + id, color, (color & 0x00FEFEFE) / 2 + 0xFF808080);
    }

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

    public boolean emissive() {
        return this == LAVA || id.startsWith("molten_");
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
