package com.pixulse.machines.client.gui;

import com.inxups.inxvscore.client.guide.CraftingPreview;
import com.inxups.inxvscore.client.guide.GuideContent;
import com.inxups.inxvscore.client.guide.GuideRecipePreview;
import com.inxups.inxvscore.client.guide.ItemGuide;
import com.inxups.inxvscore.client.guide.SmeltingPreview;
import com.pixulse.machines.MachinesAreTooEasy;
import com.pixulse.machines.block.PipeBlock;
import com.pixulse.machines.client.renderer.MultiblockPreview;
import net.minecraft.Block;
import net.minecraft.I18n;
import net.minecraft.Item;
import net.minecraft.ItemBlock;
import net.minecraft.ItemStack;

import java.util.ArrayList;
import java.util.List;

public final class MATEGuide {
    private MATEGuide() {}

    public static void register() {
        ItemGuide.register(MachinesAreTooEasy.NAMESPACE, "MATE", MATEGuide::chapter, MATEGuide::describe);
    }

    private static String key(Item item) {
        String name = item.getUnlocalizedName();
        return name.substring(Math.max(name.lastIndexOf('.'), name.lastIndexOf(':')) + 1);
    }

    private static String chapter(ItemStack stack) {
        Item item = stack.getItem();
        String key = key(item);
        if (key.startsWith("gravitic_") || key.equals("singularity_core")) return tr("group.gravity");
        if (item instanceof ItemBlock block && block.getBlock() instanceof PipeBlock pipe) {
            return tr(pipe.medium() == PipeBlock.Medium.ENERGY ? "group.power" : "group.logistics");
        }
        var machine = GuideIndex.INSTANCE.entry(item).machine;
        if (machine != null) {
            if (machine.warehouse() || machine.vessel()) return tr("group.logistics");
            return switch (machine) {
                case FREIGHT_SILO, DISPATCH_PANEL -> tr("group.logistics");
                case BOILER, PRESSURE_BOILER, HEAT_RECOVERY, COOLING_TOWER, CONDENSER -> tr("group.power");
                case PUMPJACK, DESALTER, DISTILLATION_COLUMN, ELECTROLYZER, REACTOR, OIL_PRESS, FERMENTER,
                        COMPRESSOR, HV_ELECTROLYZER, ADSORBER, SALT_CELL, SYNTHESIS_TOWER, COLD_BOX,
                        AIR_COLUMN, VACUUM_COLUMN, OLEFIN_COLUMN, GASIFIER, FLARE_STACK, TREATMENT_PLANT ->
                        tr("group.chemistry");
                default -> tr(machine.electrical() || machine.generator() ? "group.power" : "group.machines");
            };
        }
        if (key.endsWith("_tank") || key.endsWith("_bucket")
                || key.endsWith("_pod") || key.equals("pipe_wrench") || key.equals("link_card")
                || (key.endsWith("_module") && !key.equals("battery_module"))) return tr("group.logistics");
        return switch (key) {
            case "generator_controller", "oil_generator_controller", "power_inlet", "power_outlet",
                    "industrial_lamp", "industrial_lamp_lit", "water_wheel", "windmill_rotor", "kinetic_flywheel",
                    "grid_probe", "grid_in", "grid_out", "battery_module" -> tr("group.power");
            case "refinery_controller", "extractor_controller", "oil_probe" -> tr("group.chemistry");
            case "processing_station", "crusher", "basic_alloy_furnace", "assembler_controller", "foundry_controller" ->
                    tr("group.machines");
            case "limestone", "rock_salt", "kaolin", "chromite", "laterite", "bauxite" -> tr("group.ores");
            default -> switch (key.substring(key.lastIndexOf('_') + 1)) {
                case "ore", "crushed", "concentrate", "tailings", "dust" -> tr("group.ores");
                case "ingot", "nugget" -> tr("group.metals");
                case "plate" -> tr("group.plates");
                case "rod", "wire" -> tr("group.rods");
                default -> tr(item instanceof ItemBlock ? "group.structures" : "group.parts");
            };
        };
    }

    private static GuideContent describe(ItemStack stack) {
        var entry = GuideIndex.INSTANCE.entry(stack.getItem());
        String key = key(stack.getItem());
        String purpose = tr("use." + key);
        if (purpose.startsWith("mate.guide.")) {
            String type = key.substring(key.lastIndexOf('_') + 1);
            purpose = tr("type." + type);
            if (purpose.startsWith("mate.guide.")) {
                if (!entry.structures.isEmpty()) purpose = tr("structural");
                else purpose = null;
            }
        }
        GuideContent page = new GuideContent(tr("title"));
        if (!entry.layouts.isEmpty()) page.preview(MultiblockPreview.guide(entry.layouts));
        if (purpose != null) page.section(tr("purpose"), purpose);
        List<String> methods = new ArrayList<>();
        var crafting = entry.crafting.stream().filter(r -> matches(stack, r.getRecipeOutput())).toList();
        if (!crafting.isEmpty()) {
            page.recipe(CraftingPreview.of(crafting));
            methods.add(tr("craft"));
        }
        var smelting = entry.smelting.stream().filter(r -> matches(stack, r.output()))
                .map(r -> SmeltingPreview.layout(new ItemStack(r.input()), r.output())).toList();
        if (!smelting.isEmpty()) {
            page.recipe(new GuideRecipePreview(smelting));
            methods.add(I18n.getString("inxvscore.recipe.smelting"));
        }
        var production = entry.production.stream().filter(r -> matches(stack, r.output())).toList();
        if (!production.isEmpty()) {
            page.recipe(new GuideRecipePreview(production.stream().map(r -> r.layout().get()).toList()));
            production.stream().map(GuideIndex.Production::station).distinct().map(item ->
                    item == Item.getItem(Block.anvil)
                            ? I18n.getString("emi.category.machines_are_too_easy.falling_anvil")
                            : itemName(item)).forEach(methods::add);
        }
        var machine = entry.machine;
        if (machine != null && machine.recipes.stream().anyMatch(recipe -> recipe.energyPerTick() > 0)) {
            page.section(tr("supply"), machine.supplyVoltage() + " V" + (machine.waterCooled() ? "   " + tr("cool") : ""));
        }
        page.list(tr("parts"), entry.structures.stream().map(MATEGuide::itemName).toList());
        if (methods.isEmpty() && purpose == null && entry.layouts.isEmpty() && machine == null) {
            page.section(tr("sources"), tr("noRecipe"));
        } else {
            page.list(tr("sources"), methods);
        }
        return page;
    }

    private static boolean matches(ItemStack stack, ItemStack output) {
        return stack.itemID == output.itemID
                && (!stack.getHasSubtypes() || stack.getItemSubtype() == output.getItemSubtype());
    }

    private static String tr(String key) { return I18n.getString("mate.guide." + key); }

    private static String itemName(Item item) {
        String name = new ItemStack(item, 1).getDisplayName();
        if (!name.endsWith(".name")) return name;
        // MITE's optional language pack may be absent.
        String fallback = tr("fallback." + name.substring(0, name.length() - 5));
        return fallback.startsWith("mate.guide.") ? name : fallback;
    }
}
