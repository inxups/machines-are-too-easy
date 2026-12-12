package com.pixulse.machines.client.emi;

import com.pixulse.machines.client.WindmillRotorRenderer;
import com.pixulse.machines.machine.WindmillRotorTile;
import com.pixulse.machines.register.MATEBlocks;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.Bounds;
import dev.emi.emi.api.widget.Widget;
import dev.emi.emi.runtime.EmiDrawContext;
import moddedmite.rustedironcore.api.model.JsonBlockModelManager;
import net.minecraft.AABBIntercept;
import net.minecraft.AxisAlignedBB;
import net.minecraft.Block;
import net.minecraft.RenderHelper;
import net.minecraft.Vec3;
import org.lwjgl.input.Mouse;
import shims.java.net.minecraft.client.gui.DrawContext;
import shims.java.net.minecraft.client.gui.tooltip.TooltipComponent;
import shims.java.net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.lwjgl.opengl.GL11.*;

final class MultiblockPreviewWidget extends Widget {
    private static final Text ROTATE = Text.translatable("mate.emi.multiblock.rotate");

    private final Bounds bounds;
    private final List<Cell> cells = new ArrayList<>();
    private final int height;
    private final float halfWidth;
    private final float halfDepth;
    private final float scale;

    private int visibleLayers;
    private boolean advancedFrame;
    private boolean dragging;
    private int lastMouseX;
    private int lastMouseY;
    private float yaw = 145;
    private float pitch = 28;

    MultiblockPreviewWidget(Bounds bounds, List<List<String>> layers, Map<Character, Block> parts,
                            Map<Character, Text> cellHints) {
        this.bounds = bounds;
        if (parts.get('C') == MATEBlocks.waterWheel) {
            yaw = 180;
            pitch = 0;
        }
        height = layers.size();
        visibleLayers = height;
        int depth = layers.get(0).size();
        int width = layers.get(0).get(0).length();
        halfWidth = width * 0.5F;
        halfDepth = depth * 0.5F;
        // The installed sails extend beyond the one-block rotor in both axes.
        scale = parts.get('C') == MATEBlocks.windmillRotor ? (bounds.height() - 16) / 5.2F
                : (Math.min(bounds.width(), bounds.height() - 12) - 6)
                / (float) Math.sqrt(width * width + height * height + depth * depth);

        for (int y = 0; y < height; y++) {
            List<String> layer = layers.get(y);
            for (int z = 0; z < depth; z++) {
                String row = layer.get(z);
                for (int x = 0; x < width; x++) {
                    char symbol = row.charAt(x);
                    if (symbol != '.' && symbol != ' ') {
                        cells.add(new Cell(x, y, z, symbol == 'F', parts.get(symbol), cellHints.get(symbol),
                                AxisAlignedBB.getBoundingBox(x, y, z, x + 1, y + 1, z + 1)));
                    }
                }
            }
        }
    }

    int visibleLayers() {
        return visibleLayers;
    }

    void changeLayers(int delta) {
        visibleLayers = Math.max(1, Math.min(height, visibleLayers + delta));
    }

    boolean advancedFrame() {
        return advancedFrame;
    }

    void swapFrame() {
        advancedFrame = !advancedFrame;
    }

    @Override
    public Bounds getBounds() {
        return bounds;
    }

    @Override
    public boolean mouseClicked(int mouseX, int mouseY, int button) {
        if (button != 0) {
            return false;
        }
        dragging = true;
        lastMouseX = mouseX;
        lastMouseY = mouseY;
        return true;
    }

    @Override
    public void render(DrawContext draw, int mouseX, int mouseY, float delta) {
        // EMI widgets receive presses, but have no drag or release callback.
        dragging = dragging && Mouse.isButtonDown(0);
        if (dragging) {
            yaw = (yaw + (mouseX - lastMouseX) * 2) % 360;
            pitch = Math.max(-80, Math.min(80, pitch + (mouseY - lastMouseY) * 2));
            lastMouseX = mouseX;
            lastMouseY = mouseY;
        }

        EmiDrawContext context = EmiDrawContext.wrap(draw);
        context.fill(bounds.x(), bounds.y(), bounds.width(), bounds.height(), 0xff252529);
        context.resetColor();
        drawModel();
        context.drawCenteredTextWithShadow(ROTATE, centerX(), bounds.y() + bounds.height() - 11);
    }

    private void drawModel() {
        glPushAttrib(GL_ENABLE_BIT | GL_CURRENT_BIT | GL_DEPTH_BUFFER_BIT | GL_LIGHTING_BIT | GL_TEXTURE_BIT);
        glPushMatrix();
        try {
            glEnable(GL_DEPTH_TEST);
            glDepthFunc(GL_LEQUAL);
            glDepthMask(true);
            glEnable(GL_NORMALIZE);
            glDisable(GL_CULL_FACE);
            glPushMatrix();
            glScalef(1, -1, 1);
            RenderHelper.enableStandardItemLighting();
            glPopMatrix();

            glTranslatef(centerX(), centerY(), 180);
            glScalef(scale, -scale, scale);
            glRotatef(pitch, 1, 0, 0);
            glRotatef(yaw, 0, 1, 0);
            glTranslatef(-halfWidth, -visibleLayers * 0.5F, -halfDepth);
            for (Cell cell : cells) {
                if (cell.y() >= visibleLayers) {
                    break;
                }
                glPushMatrix();
                try {
                    glTranslatef(cell.x(), cell.y(), cell.z());
                    Block part = block(cell);
                    if (part == MATEBlocks.wheelSpoke || part == MATEBlocks.wheelPaddle) {
                        alignWheelPart(cell, part);
                    }
                    JsonBlockModelManager.INSTANCE.renderBlockAsItemGeometry(part, 0, 1);
                    if (part == MATEBlocks.windmillRotor) {
                        WindmillRotorRenderer.renderSails(0, 0, 0, 0, 20, 0xF000F0, WindmillRotorTile.MAX_SAILS);
                    }
                } finally {
                    glPopMatrix();
                }
            }
        } finally {
            glPopMatrix();
            glPopAttrib();
        }
    }

    private void alignWheelPart(Cell cell, Block part) {
        int dx = Integer.signum(cell.x() - height / 2);
        int dy = Integer.signum(cell.y() - height / 2);
        float step = (float) Math.hypot(dx, dy);
        glTranslatef(0.5F, 0.5F, 0.5F);
        glRotatef((float) Math.toDegrees(Math.atan2(-dx, dy)), 0, 0, 1);
        // Diagonal cells are sqrt(2) apart. The paddle body spans only 12 of 16 pixels.
        if (part == MATEBlocks.wheelPaddle) {
            glTranslatef(0, -0.125F * step, 0);
        }
        // Bridge the space between the inner cell boundary and the six-pixel axle.
        if (Math.max(Math.abs(cell.x() - height / 2), Math.abs(cell.y() - height / 2)) == 1) {
            float extension = step * 0.5F - 0.125F;
            glTranslatef(0, -extension / 2, 0);
            step += extension * (part == MATEBlocks.wheelPaddle ? 4F / 3F : 1F);
        }
        glScalef(1, step, 1);
        glTranslatef(-0.5F, -0.5F, -0.5F);
    }

    @Override
    public List<TooltipComponent> getTooltip(int mouseX, int mouseY) {
        if (dragging) {
            return List.of();
        }
        float x = (mouseX - centerX()) / scale;
        float y = (centerY() - mouseY) / scale;
        Vec3 near = viewToModel(x, y, 8);
        Vec3 far = viewToModel(x, y, -8);
        Cell hovered = null;
        double closest = Double.POSITIVE_INFINITY;
        for (Cell cell : cells) {
            if (cell.y() >= visibleLayers) {
                break;
            }
            AABBIntercept hit = cell.volume().calculateIntercept(null, near, far);
            if (hit != null) {
                double distance = near.distanceTo(hit.position_hit);
                if (distance < closest) {
                    closest = distance;
                    hovered = cell;
                }
            }
        }
        if (hovered == null) {
            return List.of();
        }
        List<TooltipComponent> tooltip = new ArrayList<>(EmiStack.of(block(hovered)).getTooltip());
        if (hovered.hint() != null) {
            tooltip.add(TooltipComponent.of(hovered.hint().asOrderedText()));
        }
        return tooltip;
    }

    private Vec3 viewToModel(double x, double y, double z) {
        double pitchRadians = Math.toRadians(pitch);
        double yawRadians = Math.toRadians(yaw);
        double tiltedY = Math.cos(pitchRadians) * y + Math.sin(pitchRadians) * z;
        double tiltedZ = Math.cos(pitchRadians) * z - Math.sin(pitchRadians) * y;
        return Vec3.createVectorHelper(
                Math.cos(yawRadians) * x - Math.sin(yawRadians) * tiltedZ + halfWidth,
                tiltedY + visibleLayers * 0.5,
                Math.sin(yawRadians) * x + Math.cos(yawRadians) * tiltedZ + halfDepth);
    }

    private int centerX() {
        return bounds.x() + bounds.width() / 2;
    }

    private int centerY() {
        return bounds.y() + (bounds.height() - 12) / 2;
    }

    private Block block(Cell cell) {
        if (!cell.frame()) {
            return cell.block();
        }
        return advancedFrame ? MATEBlocks.advancedMachineFrame : MATEBlocks.basicMachineStructure;
    }

    private record Cell(int x, int y, int z, boolean frame, Block block, Text hint, AxisAlignedBB volume) {
    }
}
