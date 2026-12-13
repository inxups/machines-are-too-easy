package com.pixulse.machines.client.renderer;

import com.pixulse.machines.fluid.MATEFluid;
import com.pixulse.machines.machine.gravitic.hatch.GraviticFluidHatchTile;
import net.minecraft.Icon;
import net.minecraft.Tessellator;
import net.minecraft.TextureMap;
import net.minecraft.TileEntity;
import net.minecraft.TileEntitySpecialRenderer;
import org.lwjgl.opengl.GL11;
import com.pixulse.machines.client.FluidSprites;

public final class GraviticFluidHatchRenderer extends TileEntitySpecialRenderer {
    private static final double INSET = 1.0 / 1024;
    private static final double MIN = 2.0 / 16 + INSET;
    private static final double MAX = 14.0 / 16 - INSET;
    private static final double SPAN = MAX - MIN;
    private static final double[] CORNER_X = {MIN, MAX, MAX, MIN, MIN};
    private static final double[] CORNER_Z = {MIN, MIN, MAX, MAX, MIN};

    @Override
    public void renderTileEntityAt(TileEntity tile, double x, double y, double z, float partialTick) {
        if (!(tile instanceof GraviticFluidHatchTile hatch) || tile.getWorldObj() == null) {
            return;
        }
        var tank = hatch.tank();
        MATEFluid fluid = tank.getFluid();
        int amount = tank.getAmount();
        if (fluid == null || amount <= 0) {
            return;
        }
        double height = SPAN * amount / Math.max(1, tank.getCapacity());
        Icon icon = FluidSprites.still(fluid);
        int light = fluid == MATEFluid.LAVA ? 0xF000F0
                : tile.getWorldObj().getLightBrightnessForSkyBlocks(tile.xCoord, tile.yCoord, tile.zCoord, 0);

        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_TEXTURE_BIT | GL11.GL_CURRENT_BIT | GL11.GL_COLOR_BUFFER_BIT);
        try {
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glEnable(GL11.GL_CULL_FACE);
            if (icon != null) {
                GL11.glEnable(GL11.GL_TEXTURE_2D);
                bindTexture(TextureMap.locationBlocksTexture);
            } else {
                GL11.glDisable(GL11.GL_TEXTURE_2D);
            }
            drawFluid(fluid, icon, x, y, z, height, light);
        } finally {
            GL11.glPopAttrib();
        }
    }

    private static void drawFluid(MATEFluid fluid, Icon icon, double x, double y, double z, double height, int light) {
        double bottom = y + MIN;
        double top = bottom + height;
        double u0 = icon == null ? 0 : icon.getMinU();
        double u1 = icon == null ? 0 : icon.getInterpolatedU(SPAN * 16);
        double v0 = icon == null ? 0 : icon.getMinV();
        double topV = icon == null ? 0 : icon.getInterpolatedV(SPAN * 16);
        double sideV = icon == null ? 0 : icon.getInterpolatedV(Math.min(height * 16, 15.99));

        Tessellator tess = Tessellator.instance;
        tess.startDrawingQuads();
        tess.setBrightness(light);
        tess.setColorOpaque_I(switch (fluid) {
            case LAVA -> 0xE8B994;
            case OIL -> 0xFFFFFF;
            default -> fluid.colorArgb();
        });
        for (int i = 0; i < CORNER_X.length - 1; i++) {
            double x0 = x + CORNER_X[i], x1 = x + CORNER_X[i + 1];
            double z0 = z + CORNER_Z[i], z1 = z + CORNER_Z[i + 1];
            tess.addVertexWithUV(x0, bottom, z0, u0, sideV);
            tess.addVertexWithUV(x0, top, z0, u0, v0);
            tess.addVertexWithUV(x1, top, z1, u1, v0);
            tess.addVertexWithUV(x1, bottom, z1, u1, sideV);
        }
        tess.setColorOpaque_I(switch (fluid) {
            case LAVA, OIL -> 0xFFFFFF;
            default -> fluid.highlightArgb();
        });
        tess.addVertexWithUV(x + MIN, top, z + MAX, u0, topV);
        tess.addVertexWithUV(x + MAX, top, z + MAX, u1, topV);
        tess.addVertexWithUV(x + MAX, top, z + MIN, u1, v0);
        tess.addVertexWithUV(x + MIN, top, z + MIN, u0, v0);
        tess.draw();
    }
}
