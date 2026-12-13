package com.pixulse.machines.client.renderer;

import com.pixulse.machines.MachinesAreTooEasy;
import com.pixulse.machines.block.WindmillRotorBlock;
import com.pixulse.machines.machine.windmillrotor.WindmillRotorTile;
import huix.glacier.util.Identifier;
import moddedmite.rustedironcore.api.model.JsonModelRenderType;
import moddedmite.rustedironcore.api.model.blockbench.BlockbenchAppearance;
import moddedmite.rustedironcore.api.model.blockbench.BlockbenchModel;
import moddedmite.rustedironcore.api.model.blockbench.BlockbenchModelRenderer;
import moddedmite.rustedironcore.api.model.blockbench.BlockbenchModels;
import moddedmite.rustedironcore.api.model.blockbench.BlockbenchNode;
import net.minecraft.EnumFace;
import net.minecraft.TileEntity;
import net.minecraft.TileEntitySpecialRenderer;
import org.lwjgl.opengl.GL11;

import java.io.IOException;
import java.util.List;

public final class WindmillRotorRenderer extends TileEntitySpecialRenderer {
    private static final Identifier MODEL_ID = new Identifier(
            MachinesAreTooEasy.NAMESPACE + ":models/animated/windmill_sails.bbmodel");
    private static final List<BlockbenchAppearance> APPEARANCES = List.of(
            new SailAppearance(1), new SailAppearance(2), new SailAppearance(3), new SailAppearance(4));
    private static final int TICKS_PER_ROTATION = 80;
    private static final float SAIL_SCALE = 2.0F;
    private static boolean reportedLoadFailure;

    @Override
    public void renderTileEntityAt(TileEntity tile, double x, double y, double z, float partialTick) {
        if (!(tile instanceof WindmillRotorTile rotor) || rotor.sailCount() == 0 || rotor.getWorldObj() == null) {
            return;
        }
        var world = rotor.getWorldObj();
        int metadata = world.getBlockMetadata(tile.xCoord, tile.yCoord, tile.zCoord);
        float angle = (world.getTotalWorldTime() % TICKS_PER_ROTATION + partialTick) * 360.0F / TICKS_PER_ROTATION;
        EnumFace front = WindmillRotorBlock.front(metadata);
        int light = world.getLightBrightnessForSkyBlocks(
                front.getNeighborX(tile.xCoord), tile.yCoord, front.getNeighborZ(tile.zCoord), 0);
        renderSails(x, y, z, metadata, angle, light, rotor.sailCount());
    }

    public static void renderSails(double x, double y, double z, int metadata, float angle, int light, int count) {
        if (count < 1 || count > APPEARANCES.size()) return;
        BlockbenchModel model;
        try {
            model = BlockbenchModels.INSTANCE.load(MODEL_ID);
            reportedLoadFailure = false;
        } catch (IOException e) {
            if (!reportedLoadFailure) {
                MachinesAreTooEasy.LOGGER.error("Could not load windmill model {}", MODEL_ID, e);
                reportedLoadFailure = true;
            }
            return;
        }

        GL11.glPushMatrix();
        try {
            GL11.glTranslated(x + 0.5, y + 0.5, z + 0.5);
            GL11.glRotatef(-90.0F * (metadata & 3), 0.0F, 1.0F, 0.0F);
            GL11.glRotatef(angle, 0.0F, 0.0F, 1.0F);
            // Scale in the rotor plane around the axle without changing its depth.
            GL11.glScalef(SAIL_SCALE, SAIL_SCALE, 1.0F);
            GL11.glTranslated(-0.5, -0.5, -0.5);
            BlockbenchModelRenderer.render(model, model.bindPose(), BlockbenchModels.INSTANCE.textures(model),
                    JsonModelRenderType.CUTOUT, light, index -> 0xFFFFFF, APPEARANCES.get(count - 1));
        } finally {
            GL11.glPopMatrix();
        }
    }

    private record SailAppearance(int sailCount) implements BlockbenchAppearance {
        @Override
        public boolean isVisible(BlockbenchNode node) {
            String name = node.name();
            return !name.startsWith("sail_") || name.charAt(5) - '0' <= sailCount;
        }
    }
}
