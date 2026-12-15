package com.pixulse.machines.register;

import net.minecraft.EnumQuality;
import net.minecraft.Item;
import net.minecraft.ItemNugget;
import net.minecraft.MapColor;
import net.minecraft.Material;

import java.util.Locale;

/** Names are used as resource IDs. Append new entries to preserve item allocation order. */
enum IndustrialAlloy {
    BRONZE(MapColor.goldColor, 7, 2),
    CAST_IRON(MapColor.ironColor, 8, 2),
    CUPRONICKEL(MapColor.silverColor, 9, 2),
    SILVER_COPPER(MapColor.silverColor, 7, 2),

    MANGANESE_STEEL(MapColor.ironColor, 16, 3),
    CHROMIUM_STEEL(MapColor.ironColor, 16, 3),
    STAINLESS_STEEL(MapColor.silverColor, 18, 3),
    HEAT_RESISTANT_STEEL(MapColor.ironColor, 18, 3),
    SPRING_STEEL(MapColor.ironColor, 16, 3),
    CHROMOLY_STEEL(MapColor.ironColor, 22, 3),
    HIGH_SPEED_STEEL(MapColor.ironColor, 24, 3),

    NICHROME(MapColor.silverColor, 14, 3),
    CONSTANTAN(MapColor.goldColor, 9, 2),
    ALUMINUM_BRONZE(MapColor.goldColor, 12, 3),
    SILICON_STEEL(MapColor.ironColor, 14, 3),
    FUSIBLE_ALLOY(MapColor.silverColor, 4, 2),
    BEARING_ALLOY(MapColor.silverColor, 8, 2),
    DURALUMIN(MapColor.silverColor, 10, 3),

    ANCIENT_STEEL(MapColor.goldColor, 26, 3),
    ANCIENT_BRONZE(MapColor.goldColor, 20, 3),
    MITHRIL_COPPER(MapColor.mithrilColor, 32, 4),
    MITHRIL_STEEL(MapColor.mithrilColor, 48, 4),
    ADAMANTIUM_STEEL(MapColor.ironColor, 80, 4),
    ADAMANTIUM_TUNGSTEN(MapColor.ironColor, 96, 4);

    final String key;
    final Material material;
    Item ingot;
    ItemNugget nugget;
    Item plate;
    Item rod;
    Item wire;

    IndustrialAlloy(MapColor color, int durability, int harvestLevel) {
        key = name().toLowerCase(Locale.ROOT);
        EnumQuality quality = switch (harvestLevel) {
            case 2 -> EnumQuality.excellent;
            case 3 -> EnumQuality.masterwork;
            default -> EnumQuality.legendary;
        };
        material = new MATEMaterials.MetalMaterial(key, color, durability, 10 * harvestLevel, quality, harvestLevel);
    }
}
