package com.pixulse.machines.register;

import com.pixulse.machines.block.StructuralBlock;
import huix.glacier.api.registry.MinecraftRegistry;
import net.minecraft.Block;
import net.minecraft.CreativeTabs;
import net.minecraft.Item;
import net.minecraft.Material;
import net.xiaoyu233.fml.reload.utils.IdUtil;

import java.util.Locale;

/** Append entries to keep the numerical IDs of existing saves stable. */
public enum IndustrialPart {
    MECHANICAL_FRAME(Kind.FRAME),
    CONDUCTIVE_FRAME(Kind.FRAME),
    THERMAL_FRAME(Kind.FRAME),
    CHEMICAL_FRAME(Kind.FRAME),
    PRESSURE_FRAME(Kind.FRAME),
    PRECISION_FRAME(Kind.FRAME),
    INDUSTRIAL_CONCRETE(Kind.ROCK),
    SLAG_BRICKS(Kind.ROCK),
    LIMESTONE(Kind.ROCK),
    ROCK_SALT(Kind.ROCK),
    KAOLIN(Kind.ROCK),
    SULFUR_ORE(Kind.ROCK),
    CHROMITE(Kind.ROCK),
    LATERITE(Kind.ROCK),
    BAUXITE(Kind.ROCK),
    COAL_DUST,
    COKE,
    PITCH,
    RESIN,
    CARBON_DUST,
    CARBON_ROD,
    ELECTRODE,
    QUICKLIME,
    CEMENT,
    QUARTZ_SAND,
    CERAMIC,
    SLAG,
    SULFUR,
    CAUSTIC_SODA,
    FERTILIZER,
    OIL_CAKE,
    RAW_RUBBER,
    RUBBER_SHEET,
    SEAL,
    BELT,
    INSULATION,
    GEAR_BLANK,
    GEAR,
    BEARING,
    SHAFT,
    SPRING,
    IMPELLER,
    HEATER_WIRE,
    IRON_CORE,
    RESISTOR,
    SOLDER,
    BOLT,
    WASHER,
    HOUSING,
    ELECTRIC_PUMP,
    GEARBOX,
    VALVE,
    HEATING_ELEMENT,
    CUTTING_TOOL,
    SENSOR,
    TRANSFORMER,
    HEATING_CORE,
    PRESSURE_UNIT,
    PIG_IRON,
    PRECISION_SHAFT,
    COMPRESSED_CELL,
    IRON_CRUSHED,
    IRON_CONCENTRATE,
    IRON_TAILINGS,
    COPPER_CRUSHED,
    COPPER_CONCENTRATE,
    COPPER_TAILINGS,
    TIN_CRUSHED,
    TIN_CONCENTRATE,
    TIN_TAILINGS,
    SILVER_CRUSHED,
    SILVER_CONCENTRATE,
    SILVER_TAILINGS,
    GOLD_CRUSHED,
    GOLD_CONCENTRATE,
    GOLD_TAILINGS,
    PURE_COPPER_INGOT,
    POLYETHYLENE,
    ALUMINUM_HYDROXIDE,
    ALUMINA,
    ALUMINUM_INGOT,
    ALUMINUM_PLATE,
    SCRAP_STEEL,
    REDUCED_IRON,
    PURE_GRAPHITE,
    UREA,
    COOLING_UNIT,
    PARAFFIN,
    PETROLEUM_COKE,
    POLYPROPYLENE,
    INSULATING_BOARD,
    PRECISION_COIL,
    PURE_SILICON,
    WAFER,
    CONTROL_BOARD,
    VACUUM_CHAMBER,
    TUNGSTEN_BLANK,
    TUNGSTEN_ROD,
    POWER_MODULE,
    TITANIUM_CONCENTRATE,
    TITANIUM_PLATE,
    PRECURSOR_FIBER,
    CARBON_FIBER,
    COMPOSITE_PLATE,
    SAPPHIRE,
    PRESSURE_DIE,

    REFINED_STEEL_INGOT,
    REFINED_STEEL_PLATE,
    REFINED_STEEL_ROD,
    PURE_STEEL_INGOT,
    PICKLED_STEEL,
    PICKLED_COPPER,
    PICKLED_CHROME,
    CLEAN_STEEL,
    CLEAN_COPPER,
    CLEAN_BEARING,
    QUENCHED_ROD,
    HARDENED_TOOL_STEEL,
    TEMPERED_WIRE,
    STEEL_GEAR_BLANK,
    STEEL_BILLET,
    HARDENED_BLANK,
    HARDENED_GEAR,
    CARBON_BLACK,
    PHENOLIC_RESIN,
    ENGINEERING_PLASTIC,
    PHENOLIC_INSULATOR,
    INDUSTRIAL_RUBBER,
    INDUSTRIAL_SEAL,
    PRECISION_BEARING,
    PRECISION_WIRE,
    PRECISION_MOTOR,
    PRECISION_HOUSING,
    PITCH_ELECTRODE,
    OIL_PROBE,
    LEAD_ORE(Kind.ROCK),
    LEAD_CRUSHED,
    LEAD_CONCENTRATE,
    LEAD_INGOT,
    LEAD_PLATE,
    LEAD_GRID,
    LEAD_OXIDE,
    LEAD_CELL,
    BATTERY_MODULE(Kind.FRAME),
    CAPACITOR,
    COPPER_BUSBAR,
    RELAY,
    FUSE,
    BREAKER,
    RESISTOR_BANK,
    GRID_IN(Kind.FRAME),
    GRID_OUT(Kind.FRAME),
    GRID_PROBE,
    BREAKER_STACK,
    CERAMIC_BUSHING,
    CAPACITOR_BANK,
    VACUUM_GASKET,
    CLEAN_WAFER,
    RACK_MODULE,
    DENSE_MODULE,
    ROBOT_MODULE,
    BULK_POD,
    CARGO_POD,
    FLUID_POD,
    LINK_CARD;

    enum Kind { FRAME, ROCK, COMPONENT }
    private final Kind kind;
    public final String key = name().toLowerCase(Locale.ROOT);
    public Block block;
    public Item item;

    IndustrialPart() { this(Kind.COMPONENT); }
    IndustrialPart(Kind kind) { this.kind = kind; }

    // Keep retired entries in their original registration slots for existing worlds.
    public IndustrialPart current() {
        return switch (this) {
            case CONDUCTIVE_FRAME -> MECHANICAL_FRAME;
            case CHEMICAL_FRAME -> PRESSURE_FRAME;
            default -> this;
        };
    }

    public static Block legacyFrame(Block expected) {
        if (expected == MECHANICAL_FRAME.block) return CONDUCTIVE_FRAME.block;
        if (expected == PRESSURE_FRAME.block) return CHEMICAL_FRAME.block;
        return null;
    }

    public static boolean isFrame(Block block) {
        return block != null && (block == MECHANICAL_FRAME.block || block == CONDUCTIVE_FRAME.block
                || block == THERMAL_FRAME.block || block == CHEMICAL_FRAME.block
                || block == PRESSURE_FRAME.block || block == PRECISION_FRAME.block);
    }

    public static boolean gridPart(Block block) {
        return block != null && (block == GRID_IN.block || block == GRID_OUT.block || block == BATTERY_MODULE.block);
    }

    static void register(MinecraftRegistry registry, CreativeTabs tab, boolean grid) {
        for (var part : values()) {
            if ((part.ordinal() >= LEAD_ORE.ordinal()) != grid) continue;
            if (part == GRID_PROBE || part.ordinal() >= BULK_POD.ordinal()) {
                part.item = MATEItems.registerComponent(registry, tab, part.key, MATEMaterials.STEEL)
                        .setMaxStackSize(1).setCraftingDifficultyAsComponent(100);
            } else if (part == OIL_PROBE) {
                part.item = MATEAdvancements.index(part.key, new OilProbe(registry, tab));
            } else if (part.kind == Kind.COMPONENT) {
                part.item = MATEItems.registerComponent(registry, tab, part.key, MATEMaterials.STEEL)
                        .setCraftingDifficultyAsComponent(100.0F);
            } else {
                boolean frame = part.kind == Kind.FRAME;
                CreativeTabs group = part.current() == part ? tab : null;
                part.block = MATEBlocks.registerBlock(registry, group, part.key, new StructuralBlock(
                        IdUtil.getNextBlockID(), frame ? MATEMaterials.STEEL : Material.stone,
                        frame ? Block.soundMetalFootstep : Block.soundStoneFootstep, false));
                part.item = Item.getItem(part.block);
            }
        }
    }
}
