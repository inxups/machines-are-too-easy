package com.pixulse.machines.client.blueprint;

import com.pixulse.machines.register.MATEBlocks;
import moddedmite.rustedironcore.api.model.JsonBlockModelManager;
import moddedmite.rustedironcore.api.multiblock.BlockPos;
import moddedmite.rustedironcore.api.multiblock.StructureRotation;
import net.minecraft.Block;
import net.minecraft.EntityLivingBase;
import net.minecraft.Minecraft;
import net.minecraft.World;
import org.lwjgl.opengl.GL11;

public final class MultiblockBlueprintRenderer {
    private MultiblockBlueprintRenderer() {
    }

    public static void render(float partialTicks) {
        if (!MultiblockBlueprintManager.isActive()) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc == null || mc.theWorld == null || mc.renderViewEntity == null) {
            return;
        }
        World world = mc.theWorld;
        if (world.provider.dimensionId != MultiblockBlueprintManager.dimensionId()) {
            return;
        }

        MultiblockBlueprint blueprint = MultiblockBlueprintManager.active();
        if (blueprint == null) {
            return;
        }

        EntityLivingBase view = mc.renderViewEntity;
        double camX = view.lastTickPosX + (view.posX - view.lastTickPosX) * partialTicks;
        double camY = view.lastTickPosY + (view.posY - view.lastTickPosY) * partialTicks;
        double camZ = view.lastTickPosZ + (view.posZ - view.lastTickPosZ) * partialTicks;

        int anchorX = MultiblockBlueprintManager.anchorX();
        int anchorY = MultiblockBlueprintManager.anchorY();
        int anchorZ = MultiblockBlueprintManager.anchorZ();
        StructureRotation rotation = MultiblockBlueprintManager.rotation();
        int visLayer = MultiblockBlueprintManager.effectiveVisibleLayer();
        boolean locked = MultiblockBlueprintManager.isLocked();
        boolean formed = MultiblockBlueprintManager.isFormed();
        MultiblockBlueprintManager.HoveredInfo hovered = MultiblockBlueprintManager.hovered();

        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(-camX, -camY, -camZ);
            GL11.glDisable(GL11.GL_FOG);

            if (!formed) {
                renderMissingModels(blueprint, world, anchorX, anchorY, anchorZ, rotation, visLayer, hovered);
            }

            renderOverlayGuides(blueprint, world, anchorX, anchorY, anchorZ, rotation, visLayer,
                    locked, formed, hovered, partialTicks);
        } finally {
            GL11.glLineWidth(1.0F);
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }

    private static void renderMissingModels(
            MultiblockBlueprint blueprint,
            World world,
            int anchorX,
            int anchorY,
            int anchorZ,
            StructureRotation rotation,
            int visLayer,
            MultiblockBlueprintManager.HoveredInfo hovered
    ) {
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glDepthMask(true);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);

        float rotYaw = switch (rotation) {
            case NONE -> 0.0F;
            case CLOCKWISE_90 -> -90.0F;
            case CLOCKWISE_180 -> 180.0F;
            case COUNTERCLOCKWISE_90 -> 90.0F;
        };

        for (MultiblockBlueprint.Cell cell : blueprint.cells()) {
            if (cell.airRequired()) {
                continue;
            }
            if (visLayer >= 0 && cell.layerIndex() != visLayer) {
                continue;
            }
            BlockPos wp = blueprint.toWorld(anchorX, anchorY, anchorZ, rotation,
                    cell.localX(), cell.localY(), cell.localZ());
            int wx = wp.x();
            int wy = wp.y();
            int wz = wp.z();
            if (wy < 0 || wy >= 256 || !world.blockExists(wx, wy, wz)) {
                continue;
            }
            if (world.getBlockId(wx, wy, wz) != 0) {
                continue;
            }

            Block target = blueprint.expectedBlock(cell, blueprint.advancedFrame());
            if (target == null) {
                continue;
            }

            boolean isHovered = hovered != null
                    && hovered.worldX() == wx && hovered.worldY() == wy && hovered.worldZ() == wz;
            float scale = (cell.controller() || isHovered) ? 0.62F : 0.56F;

            GL11.glPushMatrix();
            try {
                GL11.glTranslatef(wx + 0.5F, wy + 0.5F, wz + 0.5F);
                GL11.glRotatef(rotYaw, 0.0F, 1.0F, 0.0F);
                GL11.glScalef(scale, scale, scale);
                GL11.glTranslatef(-0.5F, -0.5F, -0.5F);
                if (target == MATEBlocks.wheelSpoke || target == MATEBlocks.wheelPaddle) {
                    alignWheelPart(cell, target, blueprint.height());
                }
                JsonBlockModelManager.INSTANCE.renderBlockAsItemGeometry(target, 0, 1.0F);
            } finally {
                GL11.glPopMatrix();
            }
        }
    }

    private static void alignWheelPart(MultiblockBlueprint.Cell cell, Block part, int height) {
        int half = height / 2;
        int dx = Integer.signum(cell.gridX() - half);
        int dy = Integer.signum(cell.gridY() - half);
        float step = (float) Math.hypot(dx, dy);
        GL11.glTranslatef(0.5F, 0.5F, 0.5F);
        GL11.glRotatef((float) Math.toDegrees(Math.atan2(-dx, dy)), 0.0F, 0.0F, 1.0F);
        if (part == MATEBlocks.wheelPaddle) {
            GL11.glTranslatef(0.0F, -0.125F * step, 0.0F);
        }
        if (Math.max(Math.abs(cell.gridX() - half), Math.abs(cell.gridY() - half)) == 1) {
            float extension = step * 0.5F - 0.125F;
            GL11.glTranslatef(0.0F, -extension / 2.0F, 0.0F);
            step += extension * (part == MATEBlocks.wheelPaddle ? 4.0F / 3.0F : 1.0F);
        }
        GL11.glScalef(1.0F, step, 1.0F);
        GL11.glTranslatef(-0.5F, -0.5F, -0.5F);
    }

    private static void renderOverlayGuides(
            MultiblockBlueprint blueprint,
            World world,
            int anchorX,
            int anchorY,
            int anchorZ,
            StructureRotation rotation,
            int visLayer,
            boolean locked,
            boolean formed,
            MultiblockBlueprintManager.HoveredInfo hovered,
            float partialTicks
    ) {
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glDepthMask(false);

        float pulse = 0.5F + 0.5F * (float) Math.sin((world.getTotalWorldTime() + partialTicks) * 0.25D);

        if (!formed) {
            for (MultiblockBlueprint.Cell cell : blueprint.cells()) {
                BlockPos wp = blueprint.toWorld(anchorX, anchorY, anchorZ, rotation,
                        cell.localX(), cell.localY(), cell.localZ());
                int wx = wp.x();
                int wy = wp.y();
                int wz = wp.z();
                if (wy < 0 || wy >= 256 || !world.blockExists(wx, wy, wz)) {
                    continue;
                }
                int id = world.getBlockId(wx, wy, wz);
                if (blueprint.matchesWorldBlock(cell, id, blueprint.advancedFrame())) {
                    continue;
                }

                boolean isHovered = hovered != null
                        && hovered.worldX() == wx && hovered.worldY() == wy && hovered.worldZ() == wz;

                if (id > 0) {
                    if (visLayer < 0 || cell.layerIndex() <= visLayer) {
                        drawFilledBox(wx - 0.015, wy - 0.015, wz - 0.015,
                                wx + 1.015, wy + 1.015, wz + 1.015,
                                1.0F, 0.22F, 0.22F, 0.20F + 0.12F * pulse);
                        GL11.glLineWidth(isHovered ? 3.2F : 2.4F);
                        drawWireBox(wx - 0.015, wy - 0.015, wz - 0.015,
                                wx + 1.015, wy + 1.015, wz + 1.015,
                                1.0F, 0.28F, 0.28F, 0.96F);
                    }
                    continue;
                }

                if (cell.airRequired()) {
                    continue;
                }
                if (visLayer >= 0 && cell.layerIndex() != visLayer) {
                    continue;
                }

                float r;
                float g;
                float b;
                float fillAlpha;
                float edgeAlpha;
                if (cell.controller()) {
                    r = 1.0F;
                    g = 0.82F;
                    b = 0.28F;
                    fillAlpha = 0.20F;
                    edgeAlpha = 0.90F;
                } else if (cell.flexibleRing()) {
                    r = 0.30F;
                    g = 0.96F;
                    b = 0.78F;
                    fillAlpha = 0.15F;
                    edgeAlpha = 0.80F;
                } else {
                    r = 0.26F;
                    g = 0.84F;
                    b = 0.94F;
                    fillAlpha = 0.14F;
                    edgeAlpha = 0.76F;
                }

                if (isHovered) {
                    fillAlpha += 0.08F;
                    edgeAlpha = 0.98F;
                    GL11.glLineWidth(2.6F);
                } else {
                    GL11.glLineWidth(1.4F);
                }

                drawFilledBox(wx + 0.02, wy + 0.02, wz + 0.02,
                        wx + 0.98, wy + 0.98, wz + 0.98,
                        r, g, b, fillAlpha);
                drawWireBox(wx + 0.02, wy + 0.02, wz + 0.02,
                        wx + 0.98, wy + 0.98, wz + 0.98,
                        r, g, b, edgeAlpha);
            }
        }

        if (blueprint.isGraviticCollapser()) {
            for (BlockPos offset : blueprint.pylonGuideOffsets()) {
                BlockPos wp = blueprint.toWorld(anchorX, anchorY, anchorZ, rotation,
                        offset.x(), offset.y(), offset.z());
                int px = wp.x();
                int py = wp.y();
                int pz = wp.z();
                if (py < 0 || py >= 256 || !world.blockExists(px, py, pz)) {
                    continue;
                }
                boolean placed = world.getBlockId(px, py, pz) == MATEBlocks.graviticPylonController.blockID;
                float r = placed ? 0.28F : 0.30F;
                float g = placed ? 0.92F : 0.82F;
                float b = placed ? 0.52F : 0.96F;
                drawFilledBox(px + 0.08, py + 0.01, pz + 0.08,
                        px + 0.92, py + 0.07, pz + 0.92,
                        r, g, b, placed ? 0.22F : 0.14F);
                GL11.glLineWidth(1.5F);
                drawWireBox(px + 0.08, py + 0.01, pz + 0.08,
                        px + 0.92, py + 0.07, pz + 0.92,
                        r, g, b, placed ? 0.85F : 0.70F);
            }
        }

        if (!locked) {
            renderFootprintOutline(blueprint, anchorX, anchorY, anchorZ, rotation);
        }
    }

    private static void renderFootprintOutline(
            MultiblockBlueprint blueprint,
            int anchorX,
            int anchorY,
            int anchorZ,
            StructureRotation rotation
    ) {
        int minLX = -blueprint.anchorX();
        int maxLX = blueprint.width() - 1 - blueprint.anchorX();
        int minLZ = -blueprint.anchorZ();
        int maxLZ = blueprint.depth() - 1 - blueprint.anchorZ();
        int baseLY = -blueprint.anchorY();

        BlockPos c1 = blueprint.toWorld(anchorX, anchorY, anchorZ, rotation, minLX, baseLY, minLZ);
        BlockPos c2 = blueprint.toWorld(anchorX, anchorY, anchorZ, rotation, maxLX, baseLY, maxLZ);
        int minX = Math.min(c1.x(), c2.x());
        int maxX = Math.max(c1.x(), c2.x()) + 1;
        int minZ = Math.min(c1.z(), c2.z());
        int maxZ = Math.max(c1.z(), c2.z()) + 1;
        double y = anchorY + baseLY + 0.025D;

        GL11.glLineWidth(1.6F);
        GL11.glColor4f(0.75F, 0.96F, 1.0F, 0.72F);
        GL11.glBegin(GL11.GL_LINE_LOOP);
        GL11.glVertex3d(minX, y, minZ);
        GL11.glVertex3d(maxX, y, minZ);
        GL11.glVertex3d(maxX, y, maxZ);
        GL11.glVertex3d(minX, y, maxZ);
        GL11.glEnd();
    }

    private static void drawFilledBox(double x0, double y0, double z0,
                                      double x1, double y1, double z1,
                                      float r, float g, float b, float a) {
        GL11.glColor4f(r, g, b, a);
        GL11.glBegin(GL11.GL_QUADS);
        // Bottom (-Y)
        GL11.glVertex3d(x0, y0, z0);
        GL11.glVertex3d(x1, y0, z0);
        GL11.glVertex3d(x1, y0, z1);
        GL11.glVertex3d(x0, y0, z1);
        // Top (+Y)
        GL11.glVertex3d(x0, y1, z0);
        GL11.glVertex3d(x0, y1, z1);
        GL11.glVertex3d(x1, y1, z1);
        GL11.glVertex3d(x1, y1, z0);
        // North (-Z)
        GL11.glVertex3d(x0, y0, z0);
        GL11.glVertex3d(x0, y1, z0);
        GL11.glVertex3d(x1, y1, z0);
        GL11.glVertex3d(x1, y0, z0);
        // South (+Z)
        GL11.glVertex3d(x0, y0, z1);
        GL11.glVertex3d(x1, y0, z1);
        GL11.glVertex3d(x1, y1, z1);
        GL11.glVertex3d(x0, y1, z1);
        // West (-X)
        GL11.glVertex3d(x0, y0, z0);
        GL11.glVertex3d(x0, y0, z1);
        GL11.glVertex3d(x0, y1, z1);
        GL11.glVertex3d(x0, y1, z0);
        // East (+X)
        GL11.glVertex3d(x1, y0, z0);
        GL11.glVertex3d(x1, y1, z0);
        GL11.glVertex3d(x1, y1, z1);
        GL11.glVertex3d(x1, y0, z1);
        GL11.glEnd();
    }

    private static void drawWireBox(double x0, double y0, double z0,
                                    double x1, double y1, double z1,
                                    float r, float g, float b, float a) {
        GL11.glColor4f(r, g, b, a);
        GL11.glBegin(GL11.GL_LINES);
        // Bottom loop
        line(x0, y0, z0, x1, y0, z0);
        line(x1, y0, z0, x1, y0, z1);
        line(x1, y0, z1, x0, y0, z1);
        line(x0, y0, z1, x0, y0, z0);
        // Top loop
        line(x0, y1, z0, x1, y1, z0);
        line(x1, y1, z0, x1, y1, z1);
        line(x1, y1, z1, x0, y1, z1);
        line(x0, y1, z1, x0, y1, z0);
        // Verticals
        line(x0, y0, z0, x0, y1, z0);
        line(x1, y0, z0, x1, y1, z0);
        line(x1, y0, z1, x1, y1, z1);
        line(x0, y0, z1, x0, y1, z1);
        GL11.glEnd();
    }

    private static void line(double x0, double y0, double z0, double x1, double y1, double z1) {
        GL11.glVertex3d(x0, y0, z0);
        GL11.glVertex3d(x1, y1, z1);
    }
}
