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
    GOLD_TAILINGS;

    enum Kind { FRAME, ROCK, COMPONENT }
    private final Kind kind;
    public final String key = name().toLowerCase(Locale.ROOT);
    public Block block;
    public Item item;

    IndustrialPart() { this(Kind.COMPONENT); }
    IndustrialPart(Kind kind) { this.kind = kind; }

    public static boolean isFrame(Block block) {
        return block != null && (block == MECHANICAL_FRAME.block || block == CONDUCTIVE_FRAME.block
                || block == THERMAL_FRAME.block || block == CHEMICAL_FRAME.block
                || block == PRESSURE_FRAME.block || block == PRECISION_FRAME.block);
    }

    static void register(MinecraftRegistry registry, CreativeTabs tab) {
        for (var part : values()) {
            if (part.kind == Kind.COMPONENT) {
                part.item = MATEItems.registerComponent(registry, tab, part.key, MATEMaterials.STEEL)
                        .setCraftingDifficultyAsComponent(100.0F);
            } else {
                boolean frame = part.kind == Kind.FRAME;
                part.block = MATEBlocks.registerBlock(registry, tab, part.key, new StructuralBlock(
                        IdUtil.getNextBlockID(), frame ? MATEMaterials.STEEL : Material.stone,
                        frame ? Block.soundMetalFootstep : Block.soundStoneFootstep, false));
                part.item = Item.getItem(part.block);
            }
        }
    }
}
