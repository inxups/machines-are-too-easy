package com.pixulse.machines.client;

import com.pixulse.machines.MachinesAreTooEasy;
import com.pixulse.machines.fluid.MATEFluid;
import net.minecraft.Icon;
import net.minecraft.IconRegister;
import net.minecraft.Minecraft;
import net.minecraft.Tessellator;
import net.minecraft.TextureMap;
import org.lwjgl.opengl.GL11;

import java.util.EnumMap;

public final class FluidSprites {
    private static final EnumMap<MATEFluid, Icon> SPRITES = new EnumMap<>(MATEFluid.class);

    private FluidSprites() {
    }

    /** Rebind on every block atlas reload, including resource pack changes. */
    public static void register(IconRegister atlas) {
        for (MATEFluid fluid : MATEFluid.values()) {
            SPRITES.put(fluid, atlas.registerIcon(MachinesAreTooEasy.NAMESPACE + ":fluids/" + fluid.id()));
        }
    }

    public static Icon still(MATEFluid fluid) {
        return SPRITES.get(fluid);
    }

    /** Clip the final tile in each direction without stretching its pixels. */
    public static void drawTiled(Minecraft mc, MATEFluid fluid, float x, float y, float width, float height) {
        Icon icon = still(fluid);
        if (icon == null || width <= 0 || height <= 0) return;
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT | GL11.GL_TEXTURE_BIT);
        try {
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glColor4f(1, 1, 1, 1);
            mc.getTextureManager().bindTexture(TextureMap.locationBlocksTexture);
            Tessellator tess = Tessellator.instance;
            tess.startDrawingQuads();
            float u = icon.getMinU(), v = icon.getMinV();
            for (int dx = 0; dx < width; dx += 16) {
                float w = Math.min(16, width - dx);
                float maxU = icon.getInterpolatedU(w);
                for (int dy = 0; dy < height; dy += 16) {
                    float h = Math.min(16, height - dy);
                    float maxV = icon.getInterpolatedV(h);
                    float px = x + dx, py = y + dy;
                    tess.addVertexWithUV(px, py + h, 0, u, maxV);
                    tess.addVertexWithUV(px + w, py + h, 0, maxU, maxV);
                    tess.addVertexWithUV(px + w, py, 0, maxU, v);
                    tess.addVertexWithUV(px, py, 0, u, v);
                }
            }
            tess.draw();
        } finally {
            GL11.glPopAttrib();
        }
    }
}
