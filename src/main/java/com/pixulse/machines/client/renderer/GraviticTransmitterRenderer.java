package com.pixulse.machines.client.renderer;

import com.pixulse.machines.MachinesAreTooEasy;
import com.pixulse.machines.machine.gravitic.GraviticTier;
import com.pixulse.machines.machine.gravitic.transmitter.GraviticTransmitterStructure;
import com.pixulse.machines.machine.gravitic.transmitter.GraviticTransmitterTile;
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

public final class GraviticTransmitterRenderer extends TileEntitySpecialRenderer {
    private static final Identifier MODEL_ID = new Identifier(
            MachinesAreTooEasy.NAMESPACE + ":models/animated/gravitic_transmitter.bbmodel");
    private boolean reportedLoadFailure;

    @Override
    public void renderTileEntityAt(TileEntity tile, double x, double y, double z, float partialTick) {
        if (!(tile instanceof GraviticTransmitterTile tx) || tile.getWorldObj() == null) {
            return;
        }
        var world = tile.getWorldObj();
        int meta = world.getBlockMetadata(tile.xCoord, tile.yCoord, tile.zCoord);
        if ((meta & GraviticTransmitterStructure.FORMED) == 0) {
            return;
        }
        BlockbenchModel model;
        try {
            model = BlockbenchModels.INSTANCE.load(MODEL_ID);
            reportedLoadFailure = false;
        } catch (IOException e) {
            if (!reportedLoadFailure) {
                MachinesAreTooEasy.LOGGER.error("Could not load gravitic transmitter model {}", MODEL_ID, e);
                reportedLoadFailure = true;
            }
            return;
        }

        boolean anchored = (meta & GraviticTransmitterStructure.RUNNING) != 0 || tx.isAnchored();
        int tier = tx.anchoredTier() >= GraviticTier.TIER_2 ? tx.anchoredTier() : tx.detectedTier();
        double visualPhase = ((world.getTotalWorldTime() % 240000L) + (double) partialTick) * 0.55D;
        double elapsedSeconds = visualPhase / 20.0D * 0.70D;
        BlockbenchPose pose = anchored && model.animations().containsKey("run")
                ? BlockbenchPose.evaluate(model, "run", elapsedSeconds, BlockbenchExpressionEvaluator.NUMBERS)
                : model.bindPose();

        int light = world.getLightBrightnessForSkyBlocks(tile.xCoord, tile.yCoord + 2, tile.zCoord, 0);
        BlockbenchAppearance appearance = new TransmitterAppearance(anchored, tier);

        float structureYaw = -90.0F * GraviticTransmitterStructure.rotation(meta).ordinal();
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(x + 0.5D, y, z + 0.5D);
            GL11.glRotatef(structureYaw, 0.0F, 1.0F, 0.0F);
            GL11.glTranslated(-0.5D, 0.0D, -0.5D);
            BlockbenchModelRenderer.render(model, pose, BlockbenchModels.INSTANCE.textures(model),
                    JsonModelRenderType.CUTOUT, light, tint -> 0xFFFFFF, appearance);
            if (anchored) {
                GraviticVfx.renderTransmitterRift(
                        0.5D, 4.95D, 1.5D,
                        structureYaw,
                        tier,
                        tx.ignitionProgress(partialTick),
                        visualPhase);
            }
        } finally {
            GL11.glPopMatrix();
        }
    }

    record TransmitterAppearance(boolean anchored, int tier) implements BlockbenchAppearance {
        @Override
        public boolean isVisible(BlockbenchNode node) {
            String name = node.name();
            if (name.startsWith("idle_")) {
                return !anchored;
            }
            if (name.startsWith("tier2_")) {
                return anchored && tier == GraviticTier.TIER_2;
            }
            if (name.startsWith("tier3_")) {
                return anchored && tier == GraviticTier.TIER_3;
            }
            if (name.equals("rift_void")) {
                return anchored;
            }
            return true;
        }

        @Override
        public int packedLight(BlockbenchNode node, int worldLight) {
            return node.name().startsWith("tier") ? 0xF000F0 : worldLight;
        }
    }
}
