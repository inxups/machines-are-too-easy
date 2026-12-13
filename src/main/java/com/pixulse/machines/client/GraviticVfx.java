package com.pixulse.machines.client;

import com.pixulse.machines.MachinesAreTooEasy;
import com.pixulse.machines.machine.gravitic.GraviticTier;
import net.minecraft.Minecraft;
import net.minecraft.OpenGlHelper;
import net.minecraft.RenderManager;
import net.minecraft.ResourceLocation;
import net.minecraft.Tessellator;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

/**
 * Monumental hardcore sci-fi GL11 visual effects for the Gravitic Collapser multiblock family.
 * Combines custom procedural 256x256 RGBA textures (boiling singularity plasma, spiral accretion swirl,
 * smooth Einstein photon halo, hexagonal containment shield, flowing beam plasma) with 3D structural
 * containment gimbals, curved gravitational lensing arches, slow weighty cosmic pacing, and
 * full-array hexagonal shockwave detonations.
 */
public final class GraviticVfx {
    private static final ResourceLocation TEX_PLASMA = new ResourceLocation(
            MachinesAreTooEasy.NAMESPACE, "textures/vfx/singularity_plasma.png");
    private static final ResourceLocation TEX_ACCRETION = new ResourceLocation(
            MachinesAreTooEasy.NAMESPACE, "textures/vfx/accretion_swirl.png");
    private static final ResourceLocation TEX_HALO = new ResourceLocation(
            MachinesAreTooEasy.NAMESPACE, "textures/vfx/lensing_halo.png");
    private static final ResourceLocation TEX_HEX = new ResourceLocation(
            MachinesAreTooEasy.NAMESPACE, "textures/vfx/containment_hex.png");
    private static final ResourceLocation TEX_BEAM = new ResourceLocation(
            MachinesAreTooEasy.NAMESPACE, "textures/vfx/beam_flow.png");

    private static final double[][] CHAMBER_PILLARS = {
            {-1.82D, -1.82D},
            {1.82D, -1.82D},
            {1.82D, 1.82D},
            {-1.82D, 1.82D}
    };

    private GraviticVfx() {
    }

    public static void disableLightmap() {
        OpenGlHelper.setActiveTexture(OpenGlHelper.lightmapTexUnit);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        OpenGlHelper.setActiveTexture(OpenGlHelper.defaultTexUnit);
    }

    public static void enableLightmap() {
        OpenGlHelper.setActiveTexture(OpenGlHelper.lightmapTexUnit);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        OpenGlHelper.setActiveTexture(OpenGlHelper.defaultTexUnit);
    }

    private static void setupBaseOverlayState() {
        disableLightmap();
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        GL11.glDisable(GL11.GL_FOG);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glShadeModel(GL11.GL_SMOOTH);
    }

    private static boolean bindVfxTexture(ResourceLocation tex, boolean repeat) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc == null || mc.getTextureManager() == null) {
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            return false;
        }
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        mc.getTextureManager().bindTexture(tex);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        int wrap = repeat ? GL11.GL_REPEAT : GL12.GL_CLAMP_TO_EDGE;
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, wrap);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, wrap);
        return true;
    }

    private static void applyBillboard(float localYawDeg) {
        if (localYawDeg != 0.0F) {
            GL11.glRotatef(-localYawDeg, 0.0F, 1.0F, 0.0F);
        }
        RenderManager rm = RenderManager.instance;
        if (rm != null) {
            GL11.glRotatef(-rm.playerViewY, 0.0F, 1.0F, 0.0F);
            float pitchSign = (rm.options != null && rm.options.thirdPersonView == 2) ? -1.0F : 1.0F;
            GL11.glRotatef(rm.playerViewX * pitchSign, 1.0F, 0.0F, 0.0F);
        }
    }

    public static void renderSingularity(double cx, double cy, double cz, float structureYawDeg, int tier,
                                         boolean running, float chargeRatio, boolean imploding,
                                         boolean triRealmConvergence, float shockwaveProgress, double phaseTicks) {
        float charge = Math.max(0.0F, Math.min(1.0F, chargeRatio));
        boolean pinch = running && (imploding || charge >= 0.90F);

        // Monumental event-horizon radius commanding the 3x4x3 chamber cavity (diameter 1.56 -> 2.48 blocks).
        double radius;
        if (!running) {
            radius = 0.78D + 0.016D * Math.sin(phaseTicks * 0.18D);
        } else if (pinch) {
            float pinchT = Math.min(1.0F, Math.max(0.0F, (charge - 0.90F) / 0.10F));
            double smoothPinch = pinchT * pinchT * (3.0D - 2.0D * pinchT);
            double tremor = 0.018D * Math.sin(phaseTicks * 0.65D);
            radius = Math.max(0.56D, (1.24D - 0.64D * smoothPinch) + tremor);
        } else {
            double smoothCharge = charge / 0.90D;
            double breathe = 0.020D * Math.sin(phaseTicks * 0.18D);
            radius = 0.88D + 0.36D * smoothCharge + breathe;
        }

        int primaryRgb = GraviticTier.primaryColorArgb(tier);
        int glowRgb = GraviticTier.glowColorArgb(tier);
        int deepRgb = darkenRgb(primaryRgb, 0.58F);
        int hotRgb = blendWhite(glowRgb, running ? (0.58F + 0.34F * charge) : 0.34F);

        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(cx, cy, cz);
            setupBaseOverlayState();

            // =========================================================================
            // 1. OPAQUE ABYSSAL EVENT HORIZON CORE (high-tessellation pitch-black sphere)
            // =========================================================================
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glDepthMask(true);
            drawSolidSphere(radius, 28, 18, 0.008F, 0.008F, 0.018F, 1.0F);

            // =========================================================================
            // 2. NORMAL-BLENDED STRUCTURAL & TEXTURED DAYLIGHT-READABLE CORE LAYERS
            // =========================================================================
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glDepthMask(false);

            // 2A. Inner boiling turbulent plasma skin hugging the massive black core.
            if (bindVfxTexture(TEX_PLASMA, true)) {
                double uScroll1 = phaseTicks * 0.0042D;
                double vScroll1 = phaseTicks * 0.0018D;
                GL11.glPushMatrix();
                GL11.glRotatef((float) (phaseTicks * 0.36D), 0.0F, 1.0F, 0.15F);
                drawTexturedSphere(radius * 1.032D, 26, 16, 2.0D, 1.5D, uScroll1, vScroll1,
                        running ? glowRgb : primaryRgb, running ? (0.58F + 0.24F * charge) : 0.34F);
                GL11.glPopMatrix();
            }

            // 2B. Floor & ceiling calibrated holographic containment emitters (textured hex + precision ticks).
            drawChamberEmitter(-1.93D, primaryRgb, glowRgb, hotRgb, running, charge, phaseTicks, 1.0D);
            drawChamberEmitter(1.93D, primaryRgb, glowRgb, hotRgb, running, charge, phaseTicks, -1.0D);

            // 2C. Heavy 3-axis structural sci-fi containment gimbal rings (iconographic Dyson/Event-Horizon cage).
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            double gimbalBaseR = Math.max(radius + 0.20D, running ? (1.38D + 0.06D * charge) : 1.18D);
            // Outer equatorial heavy gimbal (always present, slow & majestic on standby)
            GL11.glPushMatrix();
            GL11.glRotatef(14.0F, 1.0F, 0.0F, 0.25F);
            GL11.glRotatef((float) (phaseTicks * 0.85D), 0.0F, 1.0F, 0.0F);
            drawSciFiGimbalRing(gimbalBaseR, 0.075D, 0.052D, 36, 8,
                    deepRgb, running ? glowRgb : primaryRgb, hotRgb,
                    running ? (0.72F + 0.18F * charge) : 0.44F);
            GL11.glPopMatrix();

            if (running) {
                // Mid inclined containment gimbal (counter-precessing)
                GL11.glPushMatrix();
                GL11.glRotatef(58.0F, 1.0F, 0.0F, -0.35F);
                GL11.glRotatef((float) (-phaseTicks * 1.15D), 0.0F, 1.0F, 0.0F);
                drawSciFiGimbalRing(gimbalBaseR + 0.17D, 0.064D, 0.044D, 36, 6,
                        deepRgb, primaryRgb, hotRgb, 0.56F + 0.28F * charge);
                GL11.glPopMatrix();

                // High-tilt meridian gyroscopic ring (engages smoothly as charge climbs)
                float thirdAlpha = Math.min(1.0F, 0.35F + charge * 0.65F);
                GL11.glPushMatrix();
                GL11.glRotatef(-54.0F, 0.25F, 0.0F, 1.0F);
                GL11.glRotatef((float) (phaseTicks * 1.48D), 0.0F, 1.0F, 0.0F);
                drawSciFiGimbalRing(gimbalBaseR + 0.33D, 0.055D, 0.038D, 32, 4,
                        deepRgb, glowRgb, hotRgb, thirdAlpha * 0.68F);
                GL11.glPopMatrix();
            }

            // 2D. Volumetric curved 3D spiral accretion disk (textured accretion_swirl.png, slow & heavy).
            if (bindVfxTexture(TEX_ACCRETION, false)) {
                double diskInner = radius * 1.04D;
                double diskOuter = running ? (2.25D + 0.55D * charge) : 1.72D;
                GL11.glPushMatrix();
                GL11.glRotatef(15.0F, 1.0F, 0.0F, 0.0F);
                GL11.glRotatef(9.0F, 0.0F, 0.0F, 1.0F);
                GL11.glRotatef((float) (phaseTicks * 1.45D), 0.0F, 1.0F, 0.0F);
                drawWarpedAccretionDisk(diskInner, diskOuter, running ? 0.16D : 0.07D, 36, 4,
                        primaryRgb, glowRgb, running ? (0.76F + 0.18F * charge) : 0.38F);
                GL11.glPopMatrix();
            }

            // 2E. Camera-facing razor-sharp Einstein photon ring (normal-blend core silhouette).
            if (bindVfxTexture(TEX_HALO, false)) {
                GL11.glPushMatrix();
                applyBillboard(structureYawDeg);
                double haloHalf = radius * 2.08D;
                drawTexturedQuadXY(haloHalf, hotRgb, running ? (0.78F + 0.20F * charge) : 0.48F);
                GL11.glPopMatrix();
            }

            // =========================================================================
            // 3. ADDITIVE VOLUMETRIC PLASMA CORONA, LENSING ARCHES, HEX DOME & JETS
            // =========================================================================
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);

            // 3A. Counter-scrolling outer boiling plasma shell (creates hypnotic living interference).
            if (bindVfxTexture(TEX_PLASMA, true)) {
                double uScroll2 = -phaseTicks * 0.0058D;
                double vScroll2 = -phaseTicks * 0.0024D;
                GL11.glPushMatrix();
                GL11.glRotatef(36.0F, 1.0F, 0.0F, 0.4F);
                GL11.glRotatef((float) (-phaseTicks * 0.54D), 0.0F, 1.0F, 0.0F);
                drawTexturedSphere(radius * 1.095D, 24, 15, 2.5D, 2.0D, uScroll2, vScroll2,
                        running ? hotRgb : glowRgb, running ? (0.48F + 0.34F * charge) : 0.22F);
                GL11.glPopMatrix();
            }

            // 3B. Additive glowing accretion halo + secondary counter-tilted plasma veil.
            if (bindVfxTexture(TEX_ACCRETION, false)) {
                double diskInner = radius * 1.02D;
                double diskOuter = running ? (2.40D + 0.60D * charge) : 1.82D;
                GL11.glPushMatrix();
                GL11.glRotatef(15.0F, 1.0F, 0.0F, 0.0F);
                GL11.glRotatef(9.0F, 0.0F, 0.0F, 1.0F);
                GL11.glRotatef((float) (phaseTicks * 1.45D), 0.0F, 1.0F, 0.0F);
                drawWarpedAccretionDisk(diskInner, diskOuter, running ? 0.22D : 0.08D, 36, 4,
                        glowRgb, hotRgb, running ? (0.58F + 0.28F * charge) : 0.22F);
                GL11.glPopMatrix();

                if (running) {
                    GL11.glPushMatrix();
                    GL11.glRotatef(-20.0F, 1.0F, 0.0F, 0.4F);
                    GL11.glRotatef((float) (-phaseTicks * 0.95D), 0.0F, 1.0F, 0.0F);
                    drawWarpedAccretionDisk(radius * 1.06D, 1.98D + 0.35D * charge, -0.14D, 32, 3,
                            primaryRgb, glowRgb, 0.34F + 0.24F * charge);
                    GL11.glPopMatrix();
                }
            }

            // 3C. Camera-facing volumetric Einstein bloom + Gargantua bent upper/lower lensing arches.
            GL11.glPushMatrix();
            applyBillboard(structureYawDeg);
            if (bindVfxTexture(TEX_HALO, false)) {
                double bloomHalf = radius * (running ? (2.25D + 0.42D * charge + (pinch ? 0.35D : 0.0D)) : 2.10D);
                drawTexturedQuadXY(bloomHalf, running ? glowRgb : primaryRgb,
                        running ? (0.56F + 0.34F * charge) : 0.26F);
            }
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glRotatef(10.0F, 0.0F, 0.0F, 1.0F);
            float archAlpha = running ? (0.50F + 0.34F * charge) : 0.20F;
            drawGargantuaLensingArch(radius * 1.04D, radius * (running ? 1.56D : 1.32D), 28,
                    hotRgb, primaryRgb, archAlpha, 1.0D);
            drawGargantuaLensingArch(radius * 1.04D, radius * (running ? 1.48D : 1.26D), 28,
                    glowRgb, primaryRgb, archAlpha * 0.85F, -1.0D);
            if (pinch) {
                drawStarburstXY(radius * 3.1D, 0.14D, hotRgb, 0.85F, (float) (phaseTicks * 0.55D));
            }
            GL11.glPopMatrix();

            // 3D. Hexagonal magnetic containment dome (shimmers into existence under running load!).
            if (running && charge > 0.18F && bindVfxTexture(TEX_HEX, true)) {
                float hexFade = Math.min(1.0F, (charge - 0.18F) / 0.55F);
                float pulse = 0.84F + 0.16F * (float) Math.sin(phaseTicks * 0.18D);
                double domeR = Math.max(radius + 0.46D, 1.66D);
                GL11.glPushMatrix();
                GL11.glRotatef((float) (phaseTicks * 0.22D), 0.0F, 1.0F, 0.0F);
                drawTexturedSphere(domeR, 24, 14, 3.0D, 2.0D,
                        phaseTicks * 0.0014D, -phaseTicks * 0.0024D,
                        pinch ? hotRgb : glowRgb, hexFade * pulse * (pinch ? 0.42F : 0.28F));
                GL11.glPopMatrix();
            }

            // 3E. Slow-drifting crystalline orbital debris shards (active only, graceful gravity-well drift).
            if (running) {
                GL11.glDisable(GL11.GL_TEXTURE_2D);
                int shardCount = 8;
                for (int i = 0; i < shardCount; i++) {
                    double orbitR = (1.58D + (i % 3) * 0.28D) * (pinch ? 0.82D : 1.0D);
                    double angDeg = phaseTicks * (0.85D + (i % 4) * 0.24D) + i * (360.0D / shardCount);
                    double angRad = Math.toRadians(angDeg);
                    double sx = Math.cos(angRad) * orbitR;
                    double sz = Math.sin(angRad) * orbitR;
                    double sy = Math.sin(angRad * 2.0D + i) * 0.34D;
                    double szSize = 0.068D + (i % 2) * 0.024D;
                    drawOctahedron(sx, sy, sz, szSize,
                            red(i % 2 == 0 ? hotRgb : glowRgb),
                            green(i % 2 == 0 ? hotRgb : glowRgb),
                            blue(i % 2 == 0 ? hotRgb : glowRgb),
                            0.62F + 0.28F * charge);
                }
            }

            // 3F. Relativistic vertical polar jets (UV-scrolling beam_flow.png, tier-escalated sky spire!).
            drawRelativisticPolarJets(tier, running, charge, triRealmConvergence, primaryRgb, glowRgb, hotRgb, phaseTicks);

            // 3G. Slow-cadence high-voltage containment arcs from chamber corners & magnetic poles (running only).
            if (running) {
                GL11.glDisable(GL11.GL_TEXTURE_2D);
                long arcBucket = (long) Math.floor(phaseTicks * 0.24D);
                int activeArcs = charge > 0.60F ? 4 : (charge > 0.25F ? 2 : 1);
                for (int i = 0; i < activeArcs; i++) {
                    int pillarIdx = (int) (Math.abs(hashLong(arcBucket * 19L + i * 37L)) % 4L);
                    double px = CHAMBER_PILLARS[pillarIdx][0];
                    double pz = CHAMBER_PILLARS[pillarIdx][1];
                    double py = ((pillarIdx & 1) == 0 ? 1.05D : -1.05D)
                            * Math.sin(phaseTicks * 0.055D + pillarIdx * 1.4D);
                    double dist = Math.sqrt(px * px + py * py + pz * pz);
                    double ex = px * (radius * 1.04D / dist);
                    double ey = py * (radius * 1.04D / dist);
                    double ez = pz * (radius * 1.04D / dist);
                    drawLightningArc(px, py, pz, ex, ey, ez, 9, 0.16D, 0.036D,
                            hotRgb, glowRgb, 0.62F + 0.30F * charge, arcBucket * 131L + i * 53L);
                }
                if (charge > 0.45F || pinch) {
                    drawLightningArc(0.0D, 1.92D, 0.0D, 0.0D, radius * 1.04D, 0.0D, 7, 0.13D, 0.038D,
                            hotRgb, primaryRgb, 0.78F, arcBucket * 211L + 7L);
                    drawLightningArc(0.0D, -1.92D, 0.0D, 0.0D, -radius * 1.04D, 0.0D, 7, 0.13D, 0.038D,
                            hotRgb, primaryRgb, 0.78F, arcBucket * 223L + 13L);
                }
            }

            // 3H. Tri-Realm Convergence harmonic crown (calm slow rotating triad rings).
            if (triRealmConvergence && running) {
                GL11.glDisable(GL11.GL_TEXTURE_2D);
                int[] triad = {
                        GraviticTier.glowColorArgb(GraviticTier.TIER_1),
                        GraviticTier.glowColorArgb(GraviticTier.TIER_2),
                        GraviticTier.glowColorArgb(GraviticTier.TIER_3)
                };
                for (int i = 0; i < 3; i++) {
                    GL11.glPushMatrix();
                    GL11.glRotatef(60.0F * i, 0.0F, 1.0F, 0.0F);
                    GL11.glRotatef(38.0F, 1.0F, 0.0F, 0.0F);
                    GL11.glRotatef((float) (phaseTicks * (0.65D + i * 0.22D)), 0.0F, 1.0F, 0.0F);
                    drawFlatRing(1.92D + i * 0.10D, 2.00D + i * 0.10D, 40, triad[i], 0.48F, 0.015F);
                    GL11.glPopMatrix();
                }
            }

            // 3I. Monumental slow-rolling hexagonal + plasma spherical implosion shockwave!
            if (shockwaveProgress >= 0.0F && shockwaveProgress <= 1.0F) {
                renderImplosionShockwave(shockwaveProgress, structureYawDeg, primaryRgb, glowRgb, hotRgb, phaseTicks);
            }
        } finally {
            GL11.glDepthMask(true);
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
            GL11.glPopMatrix();
            GL11.glPopAttrib();
            enableLightmap();
        }
    }

    private static void drawChamberEmitter(double yPos, int primaryRgb, int glowRgb, int hotRgb,
                                           boolean running, float charge, double phaseTicks, double dir) {
        GL11.glPushMatrix();
        GL11.glTranslated(0.0D, yPos, 0.0D);

        // Textured hexagonal emitter plate
        if (bindVfxTexture(TEX_HEX, true)) {
            GL11.glPushMatrix();
            GL11.glRotatef((float) (phaseTicks * 0.42D * dir), 0.0F, 1.0F, 0.0F);
            drawTexturedDiscXZ(1.42D, 28, 2.0D, 0.0D, phaseTicks * 0.0018D * dir,
                    running ? glowRgb : primaryRgb, running ? (0.34F + 0.24F * charge) : 0.16F);
            GL11.glPopMatrix();
        }

        // Precision calibrated concentric containment rings
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        float baseAlpha = running ? (0.52F + 0.32F * charge) : 0.24F;
        GL11.glPushMatrix();
        GL11.glRotatef((float) (phaseTicks * 0.72D * dir), 0.0F, 1.0F, 0.0F);
        drawSegmentedRing(1.26D, 1.44D, 8, 5, 0.65D, running ? glowRgb : primaryRgb, baseAlpha);
        GL11.glPopMatrix();

        GL11.glPushMatrix();
        GL11.glRotatef((float) (-phaseTicks * 1.05D * dir), 0.0F, 1.0F, 0.0F);
        drawSegmentedRing(0.80D, 0.94D, 6, 4, 0.56D, running ? hotRgb : glowRgb, baseAlpha * 0.88F);
        GL11.glPopMatrix();

        drawFlatRing(0.32D, running ? 0.46D : 0.40D, 24, running ? hotRgb : primaryRgb, baseAlpha * 0.92F, 0.0F);
        GL11.glPopMatrix();
    }

    private static void drawRelativisticPolarJets(int tier, boolean running, float charge,
                                                  boolean triRealmConvergence,
                                                  int primaryRgb, int glowRgb, int hotRgb, double phaseTicks) {
        if (!running) {
            // Restrained calm vertical magnetic alignment shaft inside chamber
            if (bindVfxTexture(TEX_BEAM, true)) {
                emitTexturedCrossBeam(0.0D, -1.93D, 0.0D, 0.0D, 1.93D, 0.0D,
                        1.0D, 0.0D, 0.0D, 0.0D, 0.0D, 1.0D,
                        0.12D, 1.5D, -phaseTicks * 0.045D, primaryRgb, 0.26F);
            }
            return;
        }

        double upTop;
        double beamHalf;
        if (tier >= GraviticTier.TIER_3 || triRealmConvergence) {
            upTop = 26.0D;
            beamHalf = 0.28D + 0.14D * charge;
        } else if (tier == GraviticTier.TIER_2) {
            upTop = 16.0D;
            beamHalf = 0.22D + 0.10D * charge;
        } else {
            upTop = 3.6D + 1.8D * charge;
            beamHalf = 0.18D + 0.08D * charge;
        }

        if (bindVfxTexture(TEX_BEAM, true)) {
            double vFlow = -phaseTicks * 0.052D;
            double vRepeat = Math.max(1.5D, (upTop + 1.93D) * 0.28D);
            // Blazing inner core shaft
            emitTexturedCrossBeam(0.0D, -1.93D, 0.0D, 0.0D, upTop, 0.0D,
                    1.0D, 0.0D, 0.0D, 0.0D, 0.0D, 1.0D,
                    beamHalf * 0.56D, vRepeat, vFlow, hotRgb, 0.72F + 0.22F * charge);
            // Wide plasma sheath
            emitTexturedCrossBeam(0.0D, -1.93D, 0.0D, 0.0D, upTop, 0.0D,
                    1.0D, 0.0D, 0.0D, 0.0D, 0.0D, 1.0D,
                    beamHalf * 1.35D, vRepeat * 0.75D, vFlow * 0.65D, primaryRgb, 0.42F + 0.22F * charge);
        }

        // Slow majestic sky-spire helix & ascending shock rings for Tier II/III
        if (upTop > 8.0D) {
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            drawHelixRibbon(0.0D, 2.2D, 0.0D, 0.0D, upTop - 2.2D, 0.0D,
                    1.0D, 0.0D, 0.0D, 0.0D, 0.0D, 1.0D,
                    0.56D + 0.14D * charge, 0.075D, 3.5D, 34,
                    -phaseTicks * 0.12D, glowRgb, 0.46F + 0.22F * charge);
            drawHelixRibbon(0.0D, 2.2D, 0.0D, 0.0D, upTop - 2.2D, 0.0D,
                    1.0D, 0.0D, 0.0D, 0.0D, 0.0D, 1.0D,
                    0.56D + 0.14D * charge, 0.075D, 3.5D, 34,
                    -phaseTicks * 0.12D + Math.PI, primaryRgb, 0.36F + 0.20F * charge);

            for (int i = 0; i < 3; i++) {
                double p = (phaseTicks * 0.013D + i / 3.0D) % 1.0D;
                double ry = 2.5D + p * (upTop - 3.5D);
                float a = (float) Math.sin(p * Math.PI) * (0.48F + 0.20F * charge);
                GL11.glPushMatrix();
                GL11.glTranslated(0.0D, ry, 0.0D);
                drawFlatRing(0.55D + p * 0.55D, 0.72D + p * 0.65D, 26, glowRgb, a, 0.0F);
                GL11.glPopMatrix();
            }
        }
    }

    private static void renderImplosionShockwave(float p, float structureYawDeg,
                                                 int primaryRgb, int glowRgb, int hotRgb, double phaseTicks) {
        double ease = 1.0D - Math.pow(1.0D - p, 2.4D);
        float fade = (float) Math.pow(1.0D - p, 1.35D);

        // 1. Massive expanding 3D hexagonal forcefield shockwave sweeping across all 8 pylons!
        if (bindVfxTexture(TEX_HEX, true)) {
            double hexR = 0.95D + ease * 7.85D;
            GL11.glPushMatrix();
            GL11.glRotatef((float) (phaseTicks * 0.35D), 0.0F, 1.0F, 0.0F);
            drawTexturedSphere(hexR, 26, 16, 4.0D, 2.5D,
                    phaseTicks * 0.002D, -p * 0.65D, glowRgb, fade * 0.68F);
            GL11.glPopMatrix();
        }

        // 2. Inner boiling plasma blast sphere
        if (bindVfxTexture(TEX_PLASMA, true)) {
            double blastR = 0.75D + ease * 6.40D;
            drawTexturedSphere(blastR, 22, 14, 2.5D, 2.0D,
                    p * 0.45D, -p * 0.30D, primaryRgb, fade * 0.52F);
        }

        // 3. Sweeping equatorial textured spiral wave
        if (bindVfxTexture(TEX_ACCRETION, false)) {
            double waveOuter = 1.40D + ease * 8.40D;
            double waveInner = Math.max(0.50D, waveOuter - 2.40D * (1.0D - p * 0.35D));
            GL11.glPushMatrix();
            GL11.glRotatef(12.0F, 1.0F, 0.0F, 0.0F);
            GL11.glRotatef((float) (phaseTicks * 0.9D), 0.0F, 1.0F, 0.0F);
            drawWarpedAccretionDisk(waveInner, waveOuter, 0.10D, 36, 3, hotRgb, glowRgb, fade * 0.78F);
            GL11.glPopMatrix();
        }

        // 4. Initial white-hot Einstein detonation flash
        if (p < 0.35F && bindVfxTexture(TEX_HALO, false)) {
            float flashFade = 1.0F - (p / 0.35F);
            GL11.glPushMatrix();
            applyBillboard(structureYawDeg);
            drawTexturedQuadXY(2.2D + ease * 4.5D, hotRgb, flashFade * 0.95F);
            GL11.glPopMatrix();
        }
    }

    /**
     * Renders complete sci-fi Pylon VFX with UV-scrolling plasma beams, slow dignified helical coils,
     * travelling plasma nodes, smooth billboarded crown halo, and heavy rising charge rings.
     */
    public static void renderPylonArrayVfx(double tileX, double tileY, double tileZ,
                                           double targetDx, double targetDy, double targetDz,
                                           int tier, boolean active, double phaseTicks, long seed) {
        double sx = tileX + 0.5D;
        double sy = tileY + 4.52D;
        double sz = tileZ + 0.5D;
        double ex = tileX + targetDx + 0.5D;
        double ey = tileY + targetDy + 0.5D;
        double ez = tileZ + targetDz + 0.5D;

        double dx = ex - sx;
        double dy = ey - sy;
        double dz = ez - sz;
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 0.05D) {
            return;
        }
        double dirX = dx / len;
        double dirY = dy / len;
        double dirZ = dz / len;

        double refX = Math.abs(dirY) > 0.92D ? 1.0D : 0.0D;
        double refY = Math.abs(dirY) > 0.92D ? 0.0D : 1.0D;
        double refZ = 0.0D;

        double ux = dirY * refZ - dirZ * refY;
        double uy = dirZ * refX - dirX * refZ;
        double uz = dirX * refY - dirY * refX;
        double uLen = Math.sqrt(ux * ux + uy * uy + uz * uz);
        if (uLen < 1.0E-5D) {
            return;
        }
        ux /= uLen;
        uy /= uLen;
        uz /= uLen;

        double vx = dirY * uz - dirZ * uy;
        double vy = dirZ * ux - dirX * uz;
        double vz = dirX * uy - dirY * ux;

        int primaryRgb = GraviticTier.primaryColorArgb(tier);
        int glowRgb = GraviticTier.glowColorArgb(tier);
        int hotRgb = blendWhite(glowRgb, active ? 0.72F : 0.34F);

        double innerHalf = active ? 0.088D : 0.036D;
        double outerHalf = active ? 0.24D : 0.105D;

        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        try {
            setupBaseOverlayState();
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glDepthMask(false);

            // 1. Normal-blended crisp inner plasma stream (textured beam_flow.png, smooth deliberate flow).
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            double flowOffset = -phaseTicks * 0.045D + (seed & 7) * 0.13D;
            double beamRepeat = Math.max(1.0D, len * 0.35D);
            if (bindVfxTexture(TEX_BEAM, true)) {
                emitTexturedCrossBeam(sx, sy, sz, ex, ey, ez, ux, uy, uz, vx, vy, vz,
                        innerHalf * 1.45D, beamRepeat, flowOffset, hotRgb, active ? 0.92F : 0.62F);
            } else {
                emitCrossBeam(sx, sy, sz, ex, ey, ez, ux, uy, uz, vx, vy, vz, innerHalf, hotRgb, active ? 0.90F : 0.60F);
            }

            // Slow, graceful helical plasma ribbon(s)
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            int helixCount = active ? 2 : 1;
            double helixR = active ? 0.22D : 0.12D;
            double helixW = active ? 0.044D : 0.020D;
            double turns = active ? 2.5D : 1.4D;
            for (int h = 0; h < helixCount; h++) {
                double phaseOff = (Math.PI * 2.0D * h) / helixCount + seed * 0.5D;
                drawHelixRibbon(sx, sy, sz, dx, dy, dz, ux, uy, uz, vx, vy, vz,
                        helixR, helixW, turns, 26, -phaseTicks * 0.15D + phaseOff,
                        h == 0 ? glowRgb : primaryRgb, active ? 0.72F : 0.34F);
            }

            // Slow deliberate energy pulses travelling from pylon to singularity
            int pulseCount = active ? 3 : 1;
            double baseSize = active ? 0.145D : 0.085D;
            for (int i = 0; i < pulseCount; i++) {
                double phase = (phaseTicks * 0.024D + (i / (double) pulseCount) + (seed & 7) * 0.11D) % 1.0D;
                float alpha = (float) Math.sin(phase * Math.PI) * (active ? 0.92F : 0.62F);
                double px = sx + dx * phase;
                double py = sy + dy * phase;
                double pz = sz + dz * phase;
                drawOctahedron(px, py, pz, baseSize, red(hotRgb), green(hotRgb), blue(hotRgb), alpha);
            }

            // Pylon crown heavy gimbal ring & textured plasma orb
            GL11.glPushMatrix();
            GL11.glTranslated(sx, sy, sz);
            double orbR = (active ? 0.42D : 0.32D) + (active ? 0.022D : 0.012D) * Math.sin(phaseTicks * 0.16D);
            if (bindVfxTexture(TEX_PLASMA, true)) {
                drawTexturedSphere(orbR, 14, 10, 1.5D, 1.5D,
                        phaseTicks * 0.0038D, -phaseTicks * 0.0025D, glowRgb, active ? 0.58F : 0.30F);
            }
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glPushMatrix();
            GL11.glRotatef((float) (phaseTicks * 1.85D), 0.0F, 1.0F, 0.0F);
            drawSciFiGimbalRing(active ? 0.64D : 0.52D, 0.036D, 0.024D, 24, 4,
                    primaryRgb, glowRgb, hotRgb, active ? 0.78F : 0.42F);
            GL11.glPopMatrix();

            if (active) {
                GL11.glPushMatrix();
                GL11.glRotatef(64.0F, 1.0F, 0.0F, 0.35F);
                GL11.glRotatef((float) (-phaseTicks * 1.55D), 0.0F, 1.0F, 0.0F);
                drawFlatRing(0.44D, 0.58D, 22, primaryRgb, 0.62F, 0.025F);
                GL11.glPopMatrix();
            }
            GL11.glPopMatrix();

            // 2. Additive volumetric beam sheath, slow rising coil rings, crown Einstein halo & arcs.
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);

            if (bindVfxTexture(TEX_BEAM, true)) {
                emitTexturedCrossBeam(sx, sy, sz, ex, ey, ez, ux, uy, uz, vx, vy, vz,
                        outerHalf, beamRepeat * 0.8D, flowOffset * 0.72D, primaryRgb, active ? 0.58F : 0.24F);
            }

            // Slow rising magnetic coil charge rings climbing the pylon tower
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            int ringCount = active ? 2 : 1;
            for (int i = 0; i < ringCount; i++) {
                double p = (phaseTicks * 0.016D + i / (double) ringCount + (seed & 3) * 0.23D) % 1.0D;
                double ry = tileY + 1.05D + p * 3.35D;
                float rAlpha = (float) Math.sin(p * Math.PI) * (active ? 0.72F : 0.28F);
                GL11.glPushMatrix();
                GL11.glTranslated(sx, ry, sz);
                drawFlatRing(0.54D, active ? 0.74D : 0.64D, 22, active ? hotRgb : glowRgb, rAlpha, 0.0F);
                GL11.glPopMatrix();
            }

            // Smooth crown billboard bloom
            if (bindVfxTexture(TEX_HALO, false)) {
                GL11.glPushMatrix();
                GL11.glTranslated(sx, sy, sz);
                applyBillboard(0.0F);
                drawTexturedQuadXY(active ? 1.15D : 0.72D, active ? glowRgb : primaryRgb, active ? 0.68F : 0.30F);
                GL11.glPopMatrix();
            }

            // Slow-cadence jagged lightning tendril along active beams
            if (active) {
                GL11.glDisable(GL11.GL_TEXTURE_2D);
                long bucket = (long) Math.floor(phaseTicks * 0.26D);
                if ((Math.abs(hashLong(bucket * 29L + seed)) % 3L) != 0L) {
                    drawLightningArc(sx, sy, sz, ex, ey, ez, 10, 0.26D, 0.032D,
                            hotRgb, glowRgb, 0.74F, bucket * 97L + seed);
                }
            }
        } finally {
            GL11.glDepthMask(true);
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
            GL11.glPopAttrib();
            enableLightmap();
        }
    }

    /**
     * Renders the anchored Transmitter's monumental dimensional rift, slow gimbal containment ring,
     * and textured skyward gravity spire.
     */
    public static void renderTransmitterRift(double cx, double cy, double cz, float structureYawDeg,
                                             int tier, float ignitionProgress, double timeTicks) {
        int primaryRgb = GraviticTier.primaryColorArgb(tier);
        int glowRgb = GraviticTier.glowColorArgb(tier);
        int hotRgb = blendWhite(glowRgb, 0.72F);
        double scale = 0.72D + 0.28D * Math.max(0.0F, Math.min(1.0F, ignitionProgress));
        double coreR = (0.54D + 0.025D * Math.sin(timeTicks * 0.08D)) * scale;
        double beamHeight = tier >= GraviticTier.TIER_3 ? 24.0D : 18.0D;

        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(cx, cy, cz);
            setupBaseOverlayState();

            // 1. Opaque abyssal rift sphere
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glDepthMask(true);
            drawSolidSphere(coreR, 22, 14, 0.010F, 0.008F, 0.022F, 1.0F);

            // 2. Boiling plasma rift surface + heavy gimbal ring
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glDepthMask(false);

            if (bindVfxTexture(TEX_PLASMA, true)) {
                drawTexturedSphere(coreR * 1.05D, 20, 12, 2.0D, 1.5D,
                        timeTicks * 0.0032D, -timeTicks * 0.0018D, glowRgb, 0.62F);
            }

            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glPushMatrix();
            GL11.glRotatef(22.0F, 1.0F, 0.0F, 0.25F);
            GL11.glRotatef((float) (timeTicks * 0.65D), 0.0F, 1.0F, 0.0F);
            drawSciFiGimbalRing(coreR + 0.36D, 0.048D, 0.032D, 28, 6, primaryRgb, glowRgb, hotRgb, 0.72F);
            GL11.glPopMatrix();

            // 3. Additive smooth Einstein corona, textured skyward spire & slow ascending rings
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);

            if (bindVfxTexture(TEX_HALO, false)) {
                GL11.glPushMatrix();
                applyBillboard(structureYawDeg);
                drawTexturedQuadXY(coreR * 2.35D, hotRgb, 0.78F);
                GL11.glPopMatrix();
            }

            if (bindVfxTexture(TEX_BEAM, true)) {
                double vFlow = -timeTicks * 0.036D;
                emitTexturedCrossBeam(0.0D, 0.0D, 0.0D, 0.0D, beamHeight, 0.0D,
                        1.0D, 0.0D, 0.0D, 0.0D, 0.0D, 1.0D,
                        0.22D * scale, beamHeight * 0.25D, vFlow, hotRgb, 0.78F);
                emitTexturedCrossBeam(0.0D, 0.0D, 0.0D, 0.0D, beamHeight, 0.0D,
                        1.0D, 0.0D, 0.0D, 0.0D, 0.0D, 1.0D,
                        0.48D * scale, beamHeight * 0.20D, vFlow * 0.7D, primaryRgb, 0.44F);
            }

            GL11.glDisable(GL11.GL_TEXTURE_2D);
            drawHelixRibbon(0.0D, 0.4D, 0.0D, 0.0D, beamHeight - 0.8D, 0.0D,
                    1.0D, 0.0D, 0.0D, 0.0D, 0.0D, 1.0D,
                    0.52D * scale, 0.068D, 3.5D, 34, -timeTicks * 0.11D, glowRgb, 0.56F);
            drawHelixRibbon(0.0D, 0.4D, 0.0D, 0.0D, beamHeight - 0.8D, 0.0D,
                    1.0D, 0.0D, 0.0D, 0.0D, 0.0D, 1.0D,
                    0.52D * scale, 0.068D, 3.5D, 34, -timeTicks * 0.11D + Math.PI, primaryRgb, 0.44F);

            for (int i = 0; i < 4; i++) {
                double p = (timeTicks * 0.011D + i * 0.25D) % 1.0D;
                double ry = 0.8D + p * (beamHeight - 2.0D);
                float a = (float) Math.sin(p * Math.PI) * 0.62F;
                GL11.glPushMatrix();
                GL11.glTranslated(0.0D, ry, 0.0D);
                drawFlatRing((0.46D + p * 0.42D) * scale, (0.64D + p * 0.52D) * scale, 24, glowRgb, a, 0.0F);
                GL11.glPopMatrix();
            }

            long bucket = (long) Math.floor(timeTicks * 0.22D);
            for (int i = 0; i < 3; i++) {
                double ang = Math.toRadians(i * 120.0D + timeTicks * 0.45D);
                drawLightningArc(Math.cos(ang) * 1.12D, -1.65D, Math.sin(ang) * 1.12D,
                        0.0D, 0.0D, 0.0D, 8, 0.16D, 0.032D, hotRgb, glowRgb, 0.72F, bucket * 71L + i * 19L);
            }
        } finally {
            GL11.glDepthMask(true);
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
            GL11.glPopMatrix();
            GL11.glPopAttrib();
            enableLightmap();
        }
    }

    // ==================== 3D Structural & Textured Geometry Primitives ====================

    private static void drawSolidSphere(double radius, int slices, int stacks, float r, float g, float b, float a) {
        Tessellator tess = Tessellator.instance;
        GL11.glColor4f(r, g, b, a);
        for (int stack = 0; stack < stacks; stack++) {
            double phi0 = Math.PI * (-0.5D + (double) stack / stacks);
            double phi1 = Math.PI * (-0.5D + (double) (stack + 1) / stacks);
            double y0 = Math.sin(phi0) * radius;
            double r0 = Math.cos(phi0) * radius;
            double y1 = Math.sin(phi1) * radius;
            double r1 = Math.cos(phi1) * radius;

            tess.startDrawing(GL11.GL_QUAD_STRIP);
            for (int slice = 0; slice <= slices; slice++) {
                double theta = (Math.PI * 2.0D * slice) / slices;
                double cos = Math.cos(theta);
                double sin = Math.sin(theta);
                tess.addVertex(cos * r1, y1, sin * r1);
                tess.addVertex(cos * r0, y0, sin * r0);
            }
            tess.draw();
        }
    }

    private static void drawTexturedSphere(double radius, int slices, int stacks,
                                           double uScale, double vScale, double uOff, double vOff,
                                           int rgb, float alpha) {
        if (alpha <= 0.005F) {
            return;
        }
        Tessellator tess = Tessellator.instance;
        GL11.glColor4f(red(rgb), green(rgb), blue(rgb), alpha);
        for (int stack = 0; stack < stacks; stack++) {
            double f0 = (double) stack / stacks;
            double f1 = (double) (stack + 1) / stacks;
            double phi0 = Math.PI * (-0.5D + f0);
            double phi1 = Math.PI * (-0.5D + f1);
            double y0 = Math.sin(phi0) * radius;
            double r0 = Math.cos(phi0) * radius;
            double y1 = Math.sin(phi1) * radius;
            double r1 = Math.cos(phi1) * radius;
            double v0 = f0 * vScale + vOff;
            double v1 = f1 * vScale + vOff;

            tess.startDrawing(GL11.GL_QUAD_STRIP);
            for (int slice = 0; slice <= slices; slice++) {
                double fs = (double) slice / slices;
                double theta = Math.PI * 2.0D * fs;
                double cos = Math.cos(theta);
                double sin = Math.sin(theta);
                double u = fs * uScale + uOff;
                tess.addVertexWithUV(cos * r1, y1, sin * r1, u, v1);
                tess.addVertexWithUV(cos * r0, y0, sin * r0, u, v0);
            }
            tess.draw();
        }
    }

    /**
     * Draws a 3D warped/flared gravitational accretion disk mapped directly onto the polar
     * accretion_swirl.png texture so spiral filaments curve through 3D space.
     */
    private static void drawWarpedAccretionDisk(double innerR, double outerR, double flareY,
                                                int segments, int radialRings,
                                                int outerRgb, int innerRgb, float alpha) {
        if (alpha <= 0.005F || outerR <= innerR) {
            return;
        }
        Tessellator tess = Tessellator.instance;
        // Texture content spans rTex = 0.28..0.98 (center at 0.5, 0.5)
        double texRMin = 0.16D;
        double texRMax = 0.49D;

        for (int ring = 0; ring < radialRings; ring++) {
            double t0 = (double) ring / radialRings;
            double t1 = (double) (ring + 1) / radialRings;
            double r0 = innerR + (outerR - innerR) * t0;
            double r1 = innerR + (outerR - innerR) * t1;
            double tr0 = texRMin + (texRMax - texRMin) * t0;
            double tr1 = texRMin + (texRMax - texRMin) * t1;
            double yBase0 = flareY * Math.sin(t0 * Math.PI);
            double yBase1 = flareY * Math.sin(t1 * Math.PI);
            int rgb0 = lerpRgb(innerRgb, outerRgb, (float) t0);
            int rgb1 = lerpRgb(innerRgb, outerRgb, (float) t1);

            tess.startDrawing(GL11.GL_QUAD_STRIP);
            for (int i = 0; i <= segments; i++) {
                double ang = (Math.PI * 2.0D * i) / segments;
                double cos = Math.cos(ang);
                double sin = Math.sin(ang);
                // Gentle relativistic saddle warp for rich 3D parallax
                double warp0 = yBase0 * (0.45D + 0.55D * Math.sin(ang * 2.0D));
                double warp1 = yBase1 * (0.45D + 0.55D * Math.sin(ang * 2.0D));
                // Subtle Doppler boost on approaching side
                float doppler = 0.84F + 0.24F * (float) (0.5D + 0.5D * cos);
                float a0 = Math.min(1.0F, alpha * doppler);
                float a1 = Math.min(1.0F, alpha * doppler * (1.0F - (float) t1 * 0.15F));

                tess.setColorRGBA_F(red(rgb0), green(rgb0), blue(rgb0), a0);
                tess.addVertexWithUV(cos * r0, warp0, sin * r0, 0.5D + cos * tr0, 0.5D + sin * tr0);
                tess.setColorRGBA_F(red(rgb1), green(rgb1), blue(rgb1), a1);
                tess.addVertexWithUV(cos * r1, warp1, sin * r1, 0.5D + cos * tr1, 0.5D + sin * tr1);
            }
            tess.draw();
        }
    }

    /**
     * Draws a heavy 3D structural sci-fi gimbal ring (beveled prism cross-section + segmented outer energy ribs
     * + glowing stabilizer nodes) so the singularity is cradled by a true Dyson/Event-Horizon containment cage.
     */
    private static void drawSciFiGimbalRing(double midR, double halfWidth, double halfHeight,
                                            int segments, int nodeCount,
                                            int frameRgb, int trimRgb, int nodeRgb, float alpha) {
        if (alpha <= 0.005F) {
            return;
        }
        double rIn = midR - halfWidth;
        double rOut = midR + halfWidth;
        Tessellator tess = Tessellator.instance;

        // Top & bottom glowing beveled faces
        drawBevelBand(rIn, rOut, halfHeight, halfHeight * 0.75D, segments, frameRgb, trimRgb, alpha * 0.86F);
        drawBevelBand(rIn, rOut, -halfHeight, -halfHeight * 0.75D, segments, frameRgb, trimRgb, alpha * 0.86F);

        // Outer & inner vertical structural rims
        tess.startDrawing(GL11.GL_QUAD_STRIP);
        for (int i = 0; i <= segments; i++) {
            double a = (Math.PI * 2.0D * i) / segments;
            double cos = Math.cos(a);
            double sin = Math.sin(a);
            tess.setColorRGBA_F(red(trimRgb), green(trimRgb), blue(trimRgb), alpha * 0.92F);
            tess.addVertex(cos * rOut, halfHeight * 0.75D, sin * rOut);
            tess.setColorRGBA_F(red(frameRgb), green(frameRgb), blue(frameRgb), alpha * 0.78F);
            tess.addVertex(cos * rOut, -halfHeight * 0.75D, sin * rOut);
        }
        tess.draw();

        tess.startDrawing(GL11.GL_QUAD_STRIP);
        for (int i = 0; i <= segments; i++) {
            double a = (Math.PI * 2.0D * i) / segments;
            double cos = Math.cos(a);
            double sin = Math.sin(a);
            tess.setColorRGBA_F(red(nodeRgb), green(nodeRgb), blue(nodeRgb), alpha);
            tess.addVertex(cos * rIn, halfHeight, sin * rIn);
            tess.setColorRGBA_F(red(trimRgb), green(trimRgb), blue(trimRgb), alpha * 0.90F);
            tess.addVertex(cos * rIn, -halfHeight, sin * rIn);
        }
        tess.draw();

        // Outer segmented telemetry brackets + glowing node beacons
        drawSegmentedRing(rOut + 0.025D, rOut + 0.075D, nodeCount, 4, 0.52D, trimRgb, alpha * 0.82F);
        for (int n = 0; n < nodeCount; n++) {
            double a = (Math.PI * 2.0D * n) / nodeCount;
            double nx = Math.cos(a) * (rOut + 0.045D);
            double nz = Math.sin(a) * (rOut + 0.045D);
            drawOctahedron(nx, 0.0D, nz, halfHeight * 1.45D,
                    red(nodeRgb), green(nodeRgb), blue(nodeRgb), Math.min(1.0F, alpha * 1.15F));
        }
    }

    private static void drawBevelBand(double rIn, double rOut, double yIn, double yOut,
                                      int segments, int outerRgb, int innerRgb, float alpha) {
        Tessellator tess = Tessellator.instance;
        tess.startDrawing(GL11.GL_QUAD_STRIP);
        for (int i = 0; i <= segments; i++) {
            double a = (Math.PI * 2.0D * i) / segments;
            double cos = Math.cos(a);
            double sin = Math.sin(a);
            tess.setColorRGBA_F(red(innerRgb), green(innerRgb), blue(innerRgb), alpha);
            tess.addVertex(cos * rIn, yIn, sin * rIn);
            tess.setColorRGBA_F(red(outerRgb), green(outerRgb), blue(outerRgb), alpha * 0.85F);
            tess.addVertex(cos * rOut, yOut, sin * rOut);
        }
        tess.draw();
    }

    private static void drawTexturedQuadXY(double halfSize, int rgb, float alpha) {
        if (alpha <= 0.005F) {
            return;
        }
        Tessellator tess = Tessellator.instance;
        GL11.glColor4f(red(rgb), green(rgb), blue(rgb), alpha);
        tess.startDrawingQuads();
        tess.addVertexWithUV(-halfSize, -halfSize, 0.0D, 0.0D, 1.0D);
        tess.addVertexWithUV(halfSize, -halfSize, 0.0D, 1.0D, 1.0D);
        tess.addVertexWithUV(halfSize, halfSize, 0.0D, 1.0D, 0.0D);
        tess.addVertexWithUV(-halfSize, halfSize, 0.0D, 0.0D, 0.0D);
        tess.draw();
    }

    private static void drawTexturedDiscXZ(double radius, int segments, double uvScale, double uOff, double vOff,
                                           int rgb, float alpha) {
        if (alpha <= 0.005F) {
            return;
        }
        Tessellator tess = Tessellator.instance;
        tess.startDrawing(GL11.GL_TRIANGLE_FAN);
        tess.setColorRGBA_F(red(rgb), green(rgb), blue(rgb), alpha);
        tess.addVertexWithUV(0.0D, 0.0D, 0.0D, 0.5D * uvScale + uOff, 0.5D * uvScale + vOff);
        for (int i = 0; i <= segments; i++) {
            double a = (Math.PI * 2.0D * i) / segments;
            double cos = Math.cos(a);
            double sin = Math.sin(a);
            tess.setColorRGBA_F(red(rgb), green(rgb), blue(rgb), 0.0F);
            tess.addVertexWithUV(cos * radius, 0.0D, sin * radius,
                    (0.5D + cos * 0.5D) * uvScale + uOff, (0.5D + sin * 0.5D) * uvScale + vOff);
        }
        tess.draw();
    }

    private static void drawGargantuaLensingArch(double innerR, double outerR, int segments,
                                                 int innerRgb, int outerRgb, float alpha, double ySign) {
        if (alpha <= 0.005F) {
            return;
        }
        Tessellator tess = Tessellator.instance;
        tess.startDrawing(GL11.GL_QUAD_STRIP);
        for (int i = 0; i <= segments; i++) {
            double t = (double) i / segments;
            double angle = t * Math.PI; // 0..PI
            double sinA = Math.sin(angle);
            double cosA = Math.cos(angle);
            double crescent = Math.pow(sinA, 0.72D);
            double rOut = innerR + (outerR - innerR) * crescent;
            // Relativistic Doppler asymmetry: left side hotter/brighter
            float doppler = 0.72F + 0.42F * (float) (0.5D - 0.5D * cosA);
            float aIn = Math.min(1.0F, alpha * (float) crescent * doppler);
            tess.setColorRGBA_F(red(innerRgb), green(innerRgb), blue(innerRgb), aIn);
            tess.addVertex(cosA * innerR, ySign * sinA * innerR, 0.0D);
            tess.setColorRGBA_F(red(outerRgb), green(outerRgb), blue(outerRgb), 0.0F);
            tess.addVertex(cosA * rOut, ySign * sinA * rOut, 0.0D);
        }
        tess.draw();
    }

    private static void drawStarburstXY(double length, double halfWidth, int rgb, float alpha, float rotDeg) {
        if (alpha <= 0.005F) {
            return;
        }
        GL11.glPushMatrix();
        GL11.glRotatef(rotDeg, 0.0F, 0.0F, 1.0F);
        float r = red(rgb), g = green(rgb), b = blue(rgb);
        Tessellator tess = Tessellator.instance;
        for (int axis = 0; axis < 2; axis++) {
            GL11.glPushMatrix();
            if (axis == 1) {
                GL11.glRotatef(90.0F, 0.0F, 0.0F, 1.0F);
            }
            double len = axis == 0 ? length : length * 0.62D;
            tess.startDrawing(GL11.GL_TRIANGLE_FAN);
            tess.setColorRGBA_F(r, g, b, alpha);
            tess.addVertex(0.0D, 0.0D, 0.0D);
            tess.setColorRGBA_F(r, g, b, 0.0F);
            tess.addVertex(-len, 0.0D, 0.0D);
            tess.addVertex(0.0D, halfWidth, 0.0D);
            tess.addVertex(len, 0.0D, 0.0D);
            tess.addVertex(0.0D, -halfWidth, 0.0D);
            tess.addVertex(-len, 0.0D, 0.0D);
            tess.draw();
            GL11.glPopMatrix();
        }
        GL11.glPopMatrix();
    }

    private static void drawFlatRing(double innerR, double outerR, int segments, int rgb, float alpha, float yWave) {
        if (alpha <= 0.005F) {
            return;
        }
        Tessellator tess = Tessellator.instance;
        float r = red(rgb), g = green(rgb), b = blue(rgb);
        tess.startDrawing(GL11.GL_QUAD_STRIP);
        for (int i = 0; i <= segments; i++) {
            double a = (Math.PI * 2.0D * i) / segments;
            double cos = Math.cos(a);
            double sin = Math.sin(a);
            double wave = yWave == 0.0F ? 0.0D : Math.sin(a * 3.0D) * yWave;
            tess.setColorRGBA_F(r, g, b, alpha);
            tess.addVertex(cos * innerR, wave, sin * innerR);
            tess.setColorRGBA_F(r, g, b, alpha * 0.16F);
            tess.addVertex(cos * outerR, -wave * 0.5D, sin * outerR);
        }
        tess.draw();
    }

    private static void drawSegmentedRing(double innerR, double outerR, int arcCount, int subSteps,
                                          double dutyCycle, int rgb, float alpha) {
        if (alpha <= 0.005F) {
            return;
        }
        Tessellator tess = Tessellator.instance;
        float r = red(rgb), g = green(rgb), b = blue(rgb);
        double sector = (Math.PI * 2.0D) / arcCount;
        double arcSpan = sector * dutyCycle;
        for (int arc = 0; arc < arcCount; arc++) {
            double start = arc * sector;
            tess.startDrawing(GL11.GL_QUAD_STRIP);
            for (int s = 0; s <= subSteps; s++) {
                double t = (double) s / subSteps;
                double ang = start + t * arcSpan;
                double cos = Math.cos(ang);
                double sin = Math.sin(ang);
                float edge = (float) Math.sin(t * Math.PI);
                float a = alpha * (0.35F + 0.65F * edge);
                tess.setColorRGBA_F(r, g, b, a);
                tess.addVertex(cos * innerR, 0.0D, sin * innerR);
                tess.setColorRGBA_F(r, g, b, a * 0.55F);
                tess.addVertex(cos * outerR, 0.0D, sin * outerR);
            }
            tess.draw();
        }
    }

    private static void drawHelixRibbon(double sx, double sy, double sz,
                                        double dx, double dy, double dz,
                                        double ux, double uy, double uz,
                                        double vx, double vy, double vz,
                                        double helixRadius, double ribbonHalfWidth,
                                        double turns, int steps, double phaseOffset,
                                        int rgb, float alpha) {
        if (alpha <= 0.005F) {
            return;
        }
        Tessellator tess = Tessellator.instance;
        float r = red(rgb), g = green(rgb), b = blue(rgb);
        tess.startDrawing(GL11.GL_QUAD_STRIP);
        for (int i = 0; i <= steps; i++) {
            double t = (double) i / steps;
            double env = Math.sin(t * Math.PI);
            double rad = helixRadius * (0.25D + 0.75D * env);
            double ang = t * Math.PI * 2.0D * turns + phaseOffset;
            double cos = Math.cos(ang);
            double sin = Math.sin(ang);

            double rx = ux * cos + vx * sin;
            double ry = uy * cos + vy * sin;
            double rz = uz * cos + vz * sin;

            double bx = sx + dx * t + rx * rad;
            double by = sy + dy * t + ry * rad;
            double bz = sz + dz * t + rz * rad;

            double ox = rx * ribbonHalfWidth;
            double oy = ry * ribbonHalfWidth;
            double oz = rz * ribbonHalfWidth;
            float a = alpha * (float) (0.20D + 0.80D * env);

            tess.setColorRGBA_F(r, g, b, a);
            tess.addVertex(bx - ox, by - oy, bz - oz);
            tess.setColorRGBA_F(r, g, b, a * 0.45F);
            tess.addVertex(bx + ox, by + oy, bz + oz);
        }
        tess.draw();
    }

    private static void drawLightningArc(double sx, double sy, double sz,
                                         double ex, double ey, double ez,
                                         int segments, double jitterAmp, double halfWidth,
                                         int coreRgb, int glowRgb, float alpha, long seed) {
        if (alpha <= 0.005F || segments < 2) {
            return;
        }
        double dx = ex - sx;
        double dy = ey - sy;
        double dz = ez - sz;
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 0.05D) {
            return;
        }
        double dirX = dx / len, dirY = dy / len, dirZ = dz / len;
        double refX = Math.abs(dirY) > 0.9D ? 1.0D : 0.0D;
        double refY = Math.abs(dirY) > 0.9D ? 0.0D : 1.0D;
        double ux = dirY * 0.0D - dirZ * refY;
        double uy = dirZ * refX - dirX * 0.0D;
        double uz = dirX * refY - dirY * refX;
        double uLen = Math.sqrt(ux * ux + uy * uy + uz * uz);
        if (uLen < 1.0E-5D) {
            return;
        }
        ux /= uLen; uy /= uLen; uz /= uLen;
        double vx = dirY * uz - dirZ * uy;
        double vy = dirZ * ux - dirX * uz;
        double vz = dirX * uy - dirY * ux;

        double[] px = new double[segments + 1];
        double[] py = new double[segments + 1];
        double[] pz = new double[segments + 1];
        for (int i = 0; i <= segments; i++) {
            double t = (double) i / segments;
            double env = Math.sin(t * Math.PI);
            double jU = (i == 0 || i == segments) ? 0.0D : signedNoise(seed + i * 31L) * jitterAmp * env;
            double jV = (i == 0 || i == segments) ? 0.0D : signedNoise(seed + i * 67L + 17L) * jitterAmp * env;
            px[i] = sx + dx * t + ux * jU + vx * jV;
            py[i] = sy + dy * t + uy * jU + vy * jV;
            pz[i] = sz + dz * t + uz * jU + vz * jV;
        }

        emitPolylineCross(px, py, pz, ux, uy, uz, vx, vy, vz, halfWidth * 2.1D, glowRgb, alpha * 0.42F);
        emitPolylineCross(px, py, pz, ux, uy, uz, vx, vy, vz, halfWidth, coreRgb, alpha);
    }

    private static void emitPolylineCross(double[] px, double[] py, double[] pz,
                                          double ux, double uy, double uz,
                                          double vx, double vy, double vz,
                                          double halfWidth, int rgb, float alpha) {
        Tessellator tess = Tessellator.instance;
        float r = red(rgb), g = green(rgb), b = blue(rgb);
        tess.startDrawing(GL11.GL_QUAD_STRIP);
        tess.setColorRGBA_F(r, g, b, alpha);
        for (int i = 0; i < px.length; i++) {
            tess.addVertex(px[i] - ux * halfWidth, py[i] - uy * halfWidth, pz[i] - uz * halfWidth);
            tess.addVertex(px[i] + ux * halfWidth, py[i] + uy * halfWidth, pz[i] + uz * halfWidth);
        }
        tess.draw();

        tess.startDrawing(GL11.GL_QUAD_STRIP);
        tess.setColorRGBA_F(r, g, b, alpha);
        for (int i = 0; i < px.length; i++) {
            tess.addVertex(px[i] - vx * halfWidth, py[i] - vy * halfWidth, pz[i] - vz * halfWidth);
            tess.addVertex(px[i] + vx * halfWidth, py[i] + vy * halfWidth, pz[i] + vz * halfWidth);
        }
        tess.draw();
    }

    private static void emitTexturedCrossBeam(double sx, double sy, double sz,
                                              double ex, double ey, double ez,
                                              double ux, double uy, double uz,
                                              double vx, double vy, double vz,
                                              double halfWidth, double vRepeat, double vOffset,
                                              int rgb, float alpha) {
        if (alpha <= 0.005F) {
            return;
        }
        Tessellator tess = Tessellator.instance;
        GL11.glColor4f(red(rgb), green(rgb), blue(rgb), alpha);
        double v0 = vOffset;
        double v1 = vOffset + vRepeat;

        tess.startDrawingQuads();
        // Plane U
        tess.addVertexWithUV(sx - ux * halfWidth, sy - uy * halfWidth, sz - uz * halfWidth, 0.0D, v0);
        tess.addVertexWithUV(sx + ux * halfWidth, sy + uy * halfWidth, sz + uz * halfWidth, 1.0D, v0);
        tess.addVertexWithUV(ex + ux * halfWidth, ey + uy * halfWidth, ez + uz * halfWidth, 1.0D, v1);
        tess.addVertexWithUV(ex - ux * halfWidth, ey - uy * halfWidth, ez - uz * halfWidth, 0.0D, v1);

        // Plane V
        tess.addVertexWithUV(sx - vx * halfWidth, sy - vy * halfWidth, sz - vz * halfWidth, 0.0D, v0);
        tess.addVertexWithUV(sx + vx * halfWidth, sy + vy * halfWidth, sz + vz * halfWidth, 1.0D, v0);
        tess.addVertexWithUV(ex + vx * halfWidth, ey + vy * halfWidth, ez + vz * halfWidth, 1.0D, v1);
        tess.addVertexWithUV(ex - vx * halfWidth, ey - vy * halfWidth, ez - vz * halfWidth, 0.0D, v1);
        tess.draw();
    }

    private static void emitCrossBeam(double sx, double sy, double sz,
                                      double ex, double ey, double ez,
                                      double ux, double uy, double uz,
                                      double vx, double vy, double vz,
                                      double halfWidth, int rgb, float alpha) {
        if (alpha <= 0.005F) {
            return;
        }
        Tessellator tess = Tessellator.instance;
        GL11.glColor4f(red(rgb), green(rgb), blue(rgb), alpha);
        tess.startDrawingQuads();
        tess.addVertex(sx - ux * halfWidth, sy - uy * halfWidth, sz - uz * halfWidth);
        tess.addVertex(sx + ux * halfWidth, sy + uy * halfWidth, sz + uz * halfWidth);
        tess.addVertex(ex + ux * halfWidth, ey + uy * halfWidth, ez + uz * halfWidth);
        tess.addVertex(ex - ux * halfWidth, ey - uy * halfWidth, ez - uz * halfWidth);

        tess.addVertex(sx - vx * halfWidth, sy - vy * halfWidth, sz - vz * halfWidth);
        tess.addVertex(sx + vx * halfWidth, sy + vy * halfWidth, sz + vz * halfWidth);
        tess.addVertex(ex + vx * halfWidth, ey + vy * halfWidth, ez + vz * halfWidth);
        tess.addVertex(ex - vx * halfWidth, ey - vy * halfWidth, ez - vz * halfWidth);
        tess.draw();
    }

    private static void drawOctahedron(double cx, double cy, double cz, double s,
                                       float r, float g, float b, float a) {
        if (a <= 0.005F) {
            return;
        }
        Tessellator tess = Tessellator.instance;
        GL11.glColor4f(r, g, b, a);
        tess.startDrawing(GL11.GL_TRIANGLES);
        // Upper 4 faces
        tess.addVertex(cx, cy + s, cz); tess.addVertex(cx + s, cy, cz); tess.addVertex(cx, cy, cz + s);
        tess.addVertex(cx, cy + s, cz); tess.addVertex(cx, cy, cz + s); tess.addVertex(cx - s, cy, cz);
        tess.addVertex(cx, cy + s, cz); tess.addVertex(cx - s, cy, cz); tess.addVertex(cx, cy, cz - s);
        tess.addVertex(cx, cy + s, cz); tess.addVertex(cx, cy, cz - s); tess.addVertex(cx + s, cy, cz);
        // Lower 4 faces
        tess.addVertex(cx, cy - s, cz); tess.addVertex(cx, cy, cz + s); tess.addVertex(cx + s, cy, cz);
        tess.addVertex(cx, cy - s, cz); tess.addVertex(cx - s, cy, cz); tess.addVertex(cx, cy, cz + s);
        tess.addVertex(cx, cy - s, cz); tess.addVertex(cx, cy, cz - s); tess.addVertex(cx - s, cy, cz);
        tess.addVertex(cx, cy - s, cz); tess.addVertex(cx + s, cy, cz); tess.addVertex(cx, cy, cz - s);
        tess.draw();
    }

    private static long hashLong(long x) {
        x ^= (x >>> 33);
        x *= 0xff51afd7ed558ccdL;
        x ^= (x >>> 33);
        x *= 0xc4ceb9fe1a85ec53L;
        x ^= (x >>> 33);
        return x;
    }

    private static double signedNoise(long seed) {
        long h = hashLong(seed) & 0xFFFFL;
        return (h / 32767.5D) - 1.0D;
    }

    private static int blendWhite(int rgb, float amount) {
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        int nr = Math.min(255, Math.round(r + (255 - r) * amount));
        int ng = Math.min(255, Math.round(g + (255 - g) * amount));
        int nb = Math.min(255, Math.round(b + (255 - b) * amount));
        return (nr << 16) | (ng << 8) | nb;
    }

    private static int darkenRgb(int rgb, float factor) {
        int r = Math.max(0, Math.round(((rgb >> 16) & 0xFF) * factor));
        int g = Math.max(0, Math.round(((rgb >> 8) & 0xFF) * factor));
        int b = Math.max(0, Math.round((rgb & 0xFF) * factor));
        return (r << 16) | (g << 8) | b;
    }

    private static int lerpRgb(int a, int b, float t) {
        float clamped = Math.max(0.0F, Math.min(1.0F, t));
        int ar = (a >> 16) & 0xFF, ag = (a >> 8) & 0xFF, ab = a & 0xFF;
        int br = (b >> 16) & 0xFF, bg = (b >> 8) & 0xFF, bb = b & 0xFF;
        int r = Math.round(ar + (br - ar) * clamped);
        int g = Math.round(ag + (bg - ag) * clamped);
        int bl = Math.round(ab + (bb - ab) * clamped);
        return (r << 16) | (g << 8) | bl;
    }

    private static float red(int rgb) {
        return ((rgb >> 16) & 0xFF) / 255.0F;
    }

    private static float green(int rgb) {
        return ((rgb >> 8) & 0xFF) / 255.0F;
    }

    private static float blue(int rgb) {
        return (rgb & 0xFF) / 255.0F;
    }
}
