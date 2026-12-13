package com.pixulse.machines.client.renderer;

import com.pixulse.machines.MachinesAreTooEasy;
import com.pixulse.machines.machine.gravitic.pylon.GraviticPylonStructure;
import com.pixulse.machines.machine.gravitic.pylon.GraviticPylonTile;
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

public final class GraviticPylonRenderer extends TileEntitySpecialRenderer {
    private static final Identifier MODEL_ID = new Identifier(
            MachinesAreTooEasy.NAMESPACE + ":models/animated/gravitic_pylon.bbmodel");
    private boolean reportedLoadFailure;

    @Override
    public void renderTileEntityAt(TileEntity tile, double x, double y, double z, float partialTick) {
        if (!(tile instanceof GraviticPylonTile pylon) || tile.getWorldObj() == null) {
            return;
        }
        var world = tile.getWorldObj();
        int meta = world.getBlockMetadata(tile.xCoord, tile.yCoord, tile.zCoord);
        if ((meta & GraviticPylonStructure.FORMED) == 0) {
            return;
        }
        BlockbenchModel model;
        try {
            model = BlockbenchModels.INSTANCE.load(MODEL_ID);
            reportedLoadFailure = false;
        } catch (IOException e) {
            if (!reportedLoadFailure) {
                MachinesAreTooEasy.LOGGER.error("Could not load gravitic pylon model {}", MODEL_ID, e);
                reportedLoadFailure = true;
            }
            return;
        }

        boolean hasTarget = pylon.hasTarget();
        boolean activeBeam = hasTarget && (pylon.isRunningBeam() || (meta & GraviticPylonStructure.RUNNING) != 0);
        int tier = Math.max(GraviticTier.TIER_1, pylon.effectiveTier());
        double visualPhase = pylon.visualPhase(partialTick);
        double elapsedSeconds = visualPhase / 20.0D * 0.70D;
        BlockbenchPose pose = hasTarget && model.animations().containsKey("run")
                ? BlockbenchPose.evaluate(model, "run", elapsedSeconds, BlockbenchExpressionEvaluator.NUMBERS)
                : model.bindPose();

        int light = world.getLightBrightnessForSkyBlocks(tile.xCoord, tile.yCoord + 4, tile.zCoord, 0);
        BlockbenchAppearance appearance = new PylonAppearance(hasTarget, tier);

        GL11.glPushMatrix();
        try {
            GL11.glTranslated(x, y, z);
            BlockbenchModelRenderer.render(model, pose, BlockbenchModels.INSTANCE.textures(model),
                    JsonModelRenderType.CUTOUT, light, tint -> 0xFFFFFF, appearance);
        } finally {
            GL11.glPopMatrix();
        }

        if (hasTarget) {
            long seed = tile.xCoord * 31L + tile.zCoord * 17L + tile.yCoord;
            GraviticVfx.renderPylonArrayVfx(
                    x, y, z,
                    pylon.targetX() - tile.xCoord,
                    pylon.targetY() - tile.yCoord,
                    pylon.targetZ() - tile.zCoord,
                    tier,
                    activeBeam,
                    visualPhase,
                    seed);
        }
    }

    record PylonAppearance(boolean hasTarget, int tier) implements BlockbenchAppearance {
        @Override
        public boolean isVisible(BlockbenchNode node) {
            String name = node.name();
            if (name.startsWith("idle_")) {
                return !hasTarget;
            }
            if (name.startsWith("tier1_")) {
                return hasTarget && tier == GraviticTier.TIER_1;
            }
            if (name.startsWith("tier2_")) {
                return hasTarget && tier == GraviticTier.TIER_2;
            }
            if (name.startsWith("tier3_")) {
                return hasTarget && tier == GraviticTier.TIER_3;
            }
            return true;
        }

        @Override
        public int packedLight(BlockbenchNode node, int worldLight) {
            return node.name().startsWith("tier") ? 0xF000F0 : worldLight;
        }
    }
}
