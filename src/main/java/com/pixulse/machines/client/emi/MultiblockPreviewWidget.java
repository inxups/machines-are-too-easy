package com.pixulse.machines.client.emi;

import com.pixulse.machines.client.renderer.KineticFlywheelRenderer;
import com.pixulse.machines.client.renderer.MultiblockMachineRenderer;
import com.pixulse.machines.client.renderer.WaterWheelRenderer;
import com.pixulse.machines.client.renderer.WindmillRotorRenderer;
import com.pixulse.machines.client.blueprint.MultiblockBlueprint;
import com.pixulse.machines.machine.MachinePattern;
import com.pixulse.machines.machine.windmillrotor.WindmillRotorTile;
import com.pixulse.machines.register.MATEBlocks;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.Bounds;
import moddedmite.rustedironcore.api.model.JsonBlockModelManager;
import net.minecraft.AABBIntercept;
import net.minecraft.AxisAlignedBB;
import net.minecraft.RenderHelper;
import net.minecraft.Vec3;
import org.lwjgl.BufferUtils;
import org.lwjgl.input.Mouse;
import shims.java.net.minecraft.client.gui.tooltip.TooltipComponent;
import shims.java.net.minecraft.text.Text;

import java.nio.DoubleBuffer;
import java.util.ArrayList;
import java.util.List;

import static org.lwjgl.opengl.GL11.*;

final class MultiblockPreviewWidget {
    private final Bounds bounds;
    private final MachinePattern.Layout layout;
    private final MultiblockBlueprint plan;
    private final DoubleBuffer plane = BufferUtils.createDoubleBuffer(4);
    private final List<Cell> cells = new ArrayList<>();
    private MultiblockMachineRenderer.Preview model;
    private boolean dragging;
    private int lastX, lastY;
    private float yaw = 145, pitch = 28;
    private float offsetX, offsetY;
    private boolean zoomed;
    private float scale, halfHeight;
    int sails = WindmillRotorTile.MAX_SAILS;

    MultiblockPreviewWidget(Bounds bounds, MachinePattern.Layout layout, MultiblockBlueprint plan) {
        this.bounds = bounds;
        this.layout = layout;
        this.plan = plan;
        if (plan.isWheel() || plan.controller() == MATEBlocks.windmillRotor) {
            yaw = 151;
            pitch = 14;
        }
    }

    void show(int count, boolean separated) {
        // The same coordinates drive hit testing and rendering, including gaps between layers.
        float step = separated ? 1.65F : 1;
        halfHeight = (1 + (count - 1) * step) / 2;
        cells.clear();
        for (var part : plan.cells()) {
            if (part.airRequired() || part.layerIndex() >= count) continue;
            int x = part.localX() + plan.anchorX();
            int z = part.localZ() + plan.anchorZ();
            float y = part.layerIndex() * step;
            cells.add(new Cell(part, x, y, z, AxisAlignedBB.getBoundingBox(x, y, z, x + 1, y + 1, z + 1)));
        }
        zoomed = false;
        offsetX = offsetY = 0;
        dragging = false;
    }

    boolean mouseClicked(int x, int y, int button) {
        if (button == 1) {
            zoomed = !zoomed;
            offsetX = zoomed ? bounds.x() + bounds.width() / 2 - x : 0;
            offsetY = zoomed ? bounds.y() + bounds.height() / 2 - y : 0;
            return true;
        }
        if (button != 0) return false;
        dragging = true;
        lastX = x;
        lastY = y;
        return true;
    }

    void draw(int mouseX, int mouseY, boolean assembled, boolean advanced) {
        dragging = dragging && Mouse.isButtonDown(0);
        if (dragging) {
            yaw = (yaw + (mouseX - lastX) * 2) % 360;
            pitch = Math.max(-90, Math.min(90, pitch + (mouseY - lastY) * 2));
            lastX = mouseX;
            lastY = mouseY;
        }
        double diameter = Math.hypot(Math.hypot(plan.width(), plan.depth()), 2 * halfHeight);
        if (assembled && plan.isWheel()) diameter = Math.hypot(plan.height(), 1);
        if (assembled && plan.controller() == MATEBlocks.windmillRotor) diameter = 5.2;
        scale = (Math.min(bounds.width(), bounds.height()) - 9) / (float) diameter * (zoomed ? 2 : 1);

        glPushAttrib(GL_ENABLE_BIT | GL_CURRENT_BIT | GL_DEPTH_BUFFER_BIT | GL_LIGHTING_BIT | GL_TEXTURE_BIT | GL_TRANSFORM_BIT);
        glPushMatrix();
        try {
            // Define clip planes in EMI's local GUI coordinates, before the camera transform.
            if (zoomed) {
                clip(GL_CLIP_PLANE0, 1, 0, -bounds.left() - 1);
                clip(GL_CLIP_PLANE1, -1, 0, bounds.right() - 1);
                clip(GL_CLIP_PLANE2, 0, 1, -bounds.top() - 1);
                clip(GL_CLIP_PLANE3, 0, -1, bounds.bottom() - 1);
            }
            glEnable(GL_DEPTH_TEST);
            glDepthFunc(GL_LEQUAL);
            glDepthMask(true);
            glEnable(GL_NORMALIZE);
            glDisable(GL_CULL_FACE);
            glPushMatrix();
            try {
                glScalef(1, -1, 1);
                RenderHelper.enableStandardItemLighting();
            } finally {
                glPopMatrix();
            }
            glTranslatef(centerX(), centerY(), 180);
            glScalef(scale, -scale, scale);
            glRotatef(pitch, 1, 0, 0);
            glRotatef(yaw, 0, 1, 0);
            glTranslatef(-plan.width() * 0.5F, -halfHeight, -plan.depth() * 0.5F);
            boolean formed = assembled && drawAssembled();
            // The collapser's interchangeable bottom ring remains visible in-world too.
            for (Cell cell : cells) {
                if (formed && !cell.part.flexibleRing()) continue;
                glPushMatrix();
                try {
                    glTranslatef(cell.x, cell.y, cell.z);
                    JsonBlockModelManager.INSTANCE.renderBlockAsItemGeometry(plan.expectedBlock(cell.part, advanced), 0, 1);
                } finally {
                    glPopMatrix();
                }
            }
        } finally {
            glPopMatrix();
            glPopAttrib();
        }
    }

    private boolean drawAssembled() {
        long time = System.nanoTime();
        if (plan.controller() == MATEBlocks.kineticFlywheel) {
            KineticFlywheelRenderer.renderPreview((time % 4_000_000_000L) / 4_000_000_000.0);
            return true;
        }
        glPushMatrix();
        try {
            glTranslatef(plan.anchorX(), plan.anchorY(), plan.anchorZ());
            if (plan.isWheel() || plan.controller() == MATEBlocks.windmillRotor) {
                JsonBlockModelManager.INSTANCE.renderBlockAsItemGeometry(plan.controller(), 0, 1);
                if (plan.isWheel()) {
                    glTranslatef(0.5F, 0.5F, 0.5F);
                    long period = 8_000_000_000L * plan.wheelRadius();
                    WaterWheelRenderer.renderPreview(plan.wheelRadius(), 360F * (time % period) / period);
                } else {
                    WindmillRotorRenderer.renderSails(0, 0, 0, 0, (time % 8_000_000_000L) * 360F / 8_000_000_000L,
                            0xF000F0, sails);
                }
                return true;
            }
            if (model == null) model = new MultiblockMachineRenderer.Preview(layout.id());
            return model.render((time % 240_000_000_000L) / 1_000_000_000.0);
        } finally {
            glPopMatrix();
        }
    }

    private void clip(int index, double x, double y, double distance) {
        plane.clear();
        plane.put(x).put(y).put(0).put(distance).flip();
        glClipPlane(index, plane);
        glEnable(index);
    }

    List<TooltipComponent> tooltip(int mouseX, int mouseY, boolean assembled, boolean advanced) {
        if (dragging || scale == 0) return List.of();
        if (assembled) return List.of(TooltipComponent.of(Text.translatable("mate.emi.multiblock.camera").asOrderedText()));
        float x = (mouseX - centerX()) / scale;
        float y = (centerY() - mouseY) / scale;
        double extent = plan.width() + plan.height() * 2 + plan.depth();
        Vec3 near = viewToModel(x, y, extent);
        Vec3 far = viewToModel(x, y, -extent);
        Cell hovered = null;
        double closest = Double.POSITIVE_INFINITY;
        for (Cell cell : cells) {
            AABBIntercept hit = cell.volume.calculateIntercept(null, near, far);
            if (hit != null && near.distanceTo(hit.position_hit) < closest) {
                closest = near.distanceTo(hit.position_hit);
                hovered = cell;
            }
        }
        if (hovered == null) return List.of();
        var result = new ArrayList<>(EmiStack.of(plan.expectedBlock(hovered.part, advanced)).getTooltip());
        String hint = layout.hints().get(hovered.part.symbol());
        if (hint != null) result.add(TooltipComponent.of(Text.translatable(hint).asOrderedText()));
        return result;
    }

    private Vec3 viewToModel(double x, double y, double z) {
        double p = Math.toRadians(pitch), a = Math.toRadians(yaw);
        double tiltedZ = Math.cos(p) * z - Math.sin(p) * y;
        return Vec3.createVectorHelper(Math.cos(a) * x - Math.sin(a) * tiltedZ + plan.width() * 0.5,
                Math.cos(p) * y + Math.sin(p) * z + halfHeight,
                Math.sin(a) * x + Math.cos(a) * tiltedZ + plan.depth() * 0.5);
    }

    private float centerX() { return bounds.x() + bounds.width() / 2F + offsetX; }
    private float centerY() { return bounds.y() + bounds.height() / 2F + offsetY; }

    private record Cell(MultiblockBlueprint.Cell part, int x, float y, int z, AxisAlignedBB volume) {}
}
