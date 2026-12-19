package com.pixulse.machines.client.renderer;

import com.inxups.inxvscore.client.preview.GuideStructurePreview;
import com.inxups.inxvscore.client.preview.StructurePreview;
import com.pixulse.machines.client.blueprint.MultiblockBlueprint;
import com.pixulse.machines.machine.MachinePattern;
import com.pixulse.machines.machine.windmillrotor.WindmillRotorTile;
import com.pixulse.machines.register.MATEBlocks;
import moddedmite.rustedironcore.api.model.JsonBlockModelManager;
import net.minecraft.I18n;

import java.util.List;
import java.util.function.IntSupplier;

import static org.lwjgl.opengl.GL11.glTranslatef;

/** Adapts MATE blueprints, frame choices and special machines for both guide and EMI. */
public final class MultiblockPreview {
    private MultiblockPreview() {}

    public static GuideStructurePreview guide(List<MachinePattern.Layout> layouts) {
        var variants = layouts.stream()
                .map(layout -> create(MultiblockBlueprint.from(layout), () -> WindmillRotorTile.MAX_SAILS))
                .toList();
        return new GuideStructurePreview(variants).materialLabel(I18n.getString("mate.emi.multiblock.swap_frame"));
    }

    public static StructurePreview create(MultiblockBlueprint plan, IntSupplier sails) {
        var preview = new StructurePreview(plan.blueprint());
        if (plan.controller() == MATEBlocks.kineticFlywheel) {
            return preview.renderer(context -> {
                // The flywheel model is authored relative to the bottom corner.
                glTranslatef(-plan.layout().anchorX(), -plan.layout().anchorY(), -plan.layout().anchorZ());
                KineticFlywheelRenderer.renderPreview(context.time() % 4 / 4);
                return true;
            });
        }
        if (plan.isWheel() || plan.controller() == MATEBlocks.windmillRotor) {
            preview.viewport().camera().angles(151, 14);
            preview.modelDiameter(plan.isWheel() ? Math.hypot(plan.height(), 1) : 5.2);
            return preview.renderer(context -> {
                JsonBlockModelManager.INSTANCE.renderBlockAsItemGeometry(plan.controller(), 0, 1);
                if (plan.isWheel()) {
                    glTranslatef(0.5F, 0.5F, 0.5F);
                    double period = 8.0 * plan.wheelRadius();
                    WaterWheelRenderer.renderPreview(plan.wheelRadius(), (float) (360 * (context.time() % period) / period));
                } else {
                    WindmillRotorRenderer.renderSails(0, 0, 0, 0, (float) (context.time() % 8 * 45),
                            0xF000F0, sails.getAsInt());
                }
                return true;
            });
        }
        return preview.renderer(MultiblockMachineRenderer.preview(plan.structureId()));
    }
}
