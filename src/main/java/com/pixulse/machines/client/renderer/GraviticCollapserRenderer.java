package com.pixulse.machines.client.renderer;

import com.pixulse.machines.MachinesAreTooEasy;
import com.pixulse.machines.machine.gravitic.collapser.GraviticCollapserStructure;
import com.pixulse.machines.machine.gravitic.collapser.GraviticCollapserTile;
import com.pixulse.machines.machine.gravitic.GraviticTier;
import huix.glacier.util.Identifier;
import moddedmite.rustedironcore.api.model.JsonModelRenderType;
import moddedmite.rustedironcore.api.model.blockbench.BlockbenchAppearance;
import moddedmite.rustedironcore.api.model.blockbench.BlockbenchExpressionEvaluator;
import moddedmite.rustedironcore.api.model.blockbench.BlockbenchModel;
import moddedmite.rustedironcore.api.model.blockbench.BlockbenchModelRenderer;
import moddedmite.rustedironcore.api.model.blockbench.BlockbenchModels;
import moddedmite.rustedironcore.api.model.blockbench.BlockbenchNode;
import moddedmite.rustedironcore.api.model.blockbench.BlockbenchPose;
import net.minecraft.TileEntity;
import net.minecraft.TileEntitySpecialRenderer;
import org.lwjgl.opengl.GL11;

import java.io.IOException;
import com.pixulse.machines.client.GraviticVfx;

public final class GraviticCollapserRenderer extends TileEntitySpecialRenderer {
    private static final Identifier MODEL_ID = new Identifier(
            MachinesAreTooEasy.NAMESPACE + ":models/animated/gravitic_collapser.bbmodel");
    private boolean reportedLoadFailure;

    @Override
    public void renderTileEntityAt(TileEntity tile, double x, double y, double z, float partialTick) {
        if (!(tile instanceof GraviticCollapserTile collapser) || tile.getWorldObj() == null) {
            return;
        }
        var world = tile.getWorldObj();
        int meta = world.getBlockMetadata(tile.xCoord, tile.yCoord, tile.zCoord);
        if ((meta & GraviticCollapserStructure.FORMED) == 0) {
            return;
        }
        BlockbenchModel model;
        try {
            model = BlockbenchModels.INSTANCE.load(MODEL_ID);
            reportedLoadFailure = false;
        } catch (IOException e) {
            if (!reportedLoadFailure) {
                MachinesAreTooEasy.LOGGER.error("Could not load gravitic collapser model {}", MODEL_ID, e);
                reportedLoadFailure = true;
            }
            return;
        }

        boolean running = (meta & GraviticCollapserStructure.RUNNING) != 0 || collapser.isRunning();
        boolean linked = collapser.linkedCount() >= GraviticCollapserTile.MAX_PYLONS;
        boolean lit = running || linked;
        float shockwave = collapser.shockwaveProgress(partialTick);
        boolean showSingularity = running || linked || shockwave >= 0.0F;
        int tier = Math.max(GraviticTier.TIER_1, collapser.activeTier());
        double visualPhase = collapser.visualPhase(partialTick);
        double elapsedSeconds = visualPhase / 20.0D * 0.65D;
        BlockbenchPose pose = lit && model.animations().containsKey("run")
                ? BlockbenchPose.evaluate(model, "run", elapsedSeconds, BlockbenchExpressionEvaluator.NUMBERS)
                : model.bindPose();

        int light = world.getLightBrightnessForSkyBlocks(tile.xCoord, tile.yCoord + 3, tile.zCoord, 0);
        BlockbenchAppearance appearance = new CollapserAppearance(lit, showSingularity, tier);

        float structureYaw = -90.0F * GraviticCollapserStructure.rotation(meta).ordinal();
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(x + 0.5D, y, z + 0.5D);
            GL11.glRotatef(structureYaw, 0.0F, 1.0F, 0.0F);
            GL11.glTranslated(-0.5D, 0.0D, -0.5D);
            BlockbenchModelRenderer.render(model, pose, BlockbenchModels.INSTANCE.textures(model),
                    JsonModelRenderType.CUTOUT, light, tint -> 0xFFFFFF, appearance);
            if (showSingularity) {
                GraviticVfx.renderSingularity(
                        0.5D, 3.0D, 2.5D,
                        structureYaw,
                        tier,
                        running,
                        collapser.visualCharge(partialTick),
                        collapser.isImplodingVisual(),
                        collapser.isTriRealmConvergence(),
                        shockwave,
                        visualPhase);
            }
        } finally {
            GL11.glPopMatrix();
        }
    }

    record CollapserAppearance(boolean lit, boolean hideCoreCube, int tier) implements BlockbenchAppearance {
        @Override
        public boolean isVisible(BlockbenchNode node) {
            String name = node.name();
            if (hideCoreCube && (name.equals("core_void") || name.contains("_core_"))) {
                return false;
            }
            if (name.startsWith("idle_")) {
                return !lit;
            }
            if (name.startsWith("tier1_")) {
                return lit && tier == GraviticTier.TIER_1;
            }
            if (name.startsWith("tier2_")) {
                return lit && tier == GraviticTier.TIER_2;
            }
            if (name.startsWith("tier3_")) {
                return lit && tier == GraviticTier.TIER_3;
            }
            return true;
        }

        @Override
        public int packedLight(BlockbenchNode node, int worldLight) {
            String name = node.name();
            if (name.startsWith("tier")) {
                return 0xF000F0;
            }
            return worldLight;
        }
    }
}
