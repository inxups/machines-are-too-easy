package com.pixulse.machines.client.blueprint;

import com.pixulse.machines.MachinesAreTooEasy;
import com.pixulse.machines.machine.waterwheel.WaterWheelTile;
import com.pixulse.machines.register.MATEBlocks;
import moddedmite.rustedironcore.api.event.Handlers;
import moddedmite.rustedironcore.api.event.listener.ITickListener;
import moddedmite.rustedironcore.api.keybinding.KeybindingV1;
import moddedmite.rustedironcore.api.multiblock.BlockPos;
import moddedmite.rustedironcore.api.multiblock.StructureRotation;
import net.minecraft.EnumFace;
import net.minecraft.MathHelper;
import net.minecraft.Minecraft;
import net.minecraft.RaycastCollision;
import net.minecraft.ResourceLocation;
import net.minecraft.Vec3;
import net.minecraft.World;
import org.lwjgl.input.Keyboard;

public final class MultiblockBlueprintManager {
    public enum LayerMode {
        ALL,
        AUTO,
        SINGLE
    }

    public enum HoverState {
        MISSING,
        WRONG,
        AIR_BLOCKED
    }

    public record HoveredInfo(MultiblockBlueprint.Cell cell, HoverState state, int worldX, int worldY, int worldZ) {
    }

    private static final int FORMED_BIT = 4;
    private static final int FORMED_DISMISS_TICKS = 25;

    private static boolean registered;
    private static KeybindingV1.Category category;
    private static KeybindingV1 keyLock;
    private static KeybindingV1 keyRotate;
    private static KeybindingV1 keyLayerUp;
    private static KeybindingV1 keyLayerDown;

    private static MultiblockBlueprint active;
    private static boolean locked;
    private static boolean snappedToController;
    private static int dimensionId;
    private static int anchorX;
    private static int anchorY;
    private static int anchorZ;
    private static StructureRotation rotation = StructureRotation.NONE;
    private static int manualRotationSteps;
    private static LayerMode layerMode = LayerMode.ALL;
    private static int selectedLayer;

    static final java.util.Map<net.minecraft.Block, Integer> missing = new java.util.LinkedHashMap<>();
    private static int totalParts;
    private static int placedParts;
    private static int wrongParts;
    private static int blockedAir;
    private static int firstIncompleteLayer;
    private static int energyHatches;
    private static int itemHatches;
    private static int fluidHatches;
    private static int pylonsPlaced;
    private static boolean formed;
    private static int formedTicks;
    private static HoveredInfo hovered;

    private MultiblockBlueprintManager() {
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;

        Handlers.Keybinding.register(event -> {
            if (category == null) {
                category = event.registerCategory(new ResourceLocation(MachinesAreTooEasy.NAMESPACE, "blueprint"));
            }
            if (keyLock == null) {
                keyLock = new KeybindingV1("key.mate.blueprint.lock", Keyboard.KEY_V, category);
                keyRotate = new KeybindingV1("key.mate.blueprint.rotate", Keyboard.KEY_H, category);
                keyLayerUp = new KeybindingV1("key.mate.blueprint.layer_up", Keyboard.KEY_RBRACKET, category);
                keyLayerDown = new KeybindingV1("key.mate.blueprint.layer_down", Keyboard.KEY_LBRACKET, category);
            }
            event.register(keyLock);
            event.register(keyRotate);
            event.register(keyLayerUp);
            event.register(keyLayerDown);
        });

        Handlers.Tick.register(new ITickListener() {
            @Override
            public void onClientTick(Minecraft client) {
                onClientTickInternal(client);
            }
        });
    }

    public static boolean isActive() {
        return active != null;
    }

    public static boolean isActive(ResourceLocation structureId) {
        return active != null && structureId != null && structureId.equals(active.structureId());
    }

    public static MultiblockBlueprint active() {
        return active;
    }

    public static boolean isLocked() {
        return locked;
    }

    public static boolean isSnappedToController() {
        return snappedToController;
    }

    public static int dimensionId() {
        return dimensionId;
    }

    public static int anchorX() {
        return anchorX;
    }

    public static int anchorY() {
        return anchorY;
    }

    public static int anchorZ() {
        return anchorZ;
    }

    public static StructureRotation rotation() {
        return rotation;
    }

    public static LayerMode layerMode() {
        return layerMode;
    }

    public static int effectiveVisibleLayer() {
        if (active == null || layerMode == LayerMode.ALL) {
            return -1;
        }
        int maxLayer = Math.max(0, active.height() - 1);
        if (layerMode == LayerMode.AUTO) {
            return Math.max(0, Math.min(maxLayer, firstIncompleteLayer));
        }
        return Math.max(0, Math.min(maxLayer, selectedLayer));
    }

    public static int totalParts() {
        return totalParts;
    }

    public static int placedParts() {
        return placedParts;
    }

    public static int wrongParts() {
        return wrongParts;
    }

    public static int blockedAir() {
        return blockedAir;
    }

    public static int energyHatches() {
        return energyHatches;
    }

    public static int itemHatches() {
        return itemHatches;
    }

    public static int fluidHatches() {
        return fluidHatches;
    }

    public static int pylonsPlaced() {
        return pylonsPlaced;
    }

    public static boolean isFormed() {
        return formed;
    }

    public static HoveredInfo hovered() {
        return hovered;
    }

    public static KeybindingV1 keyLock() {
        return keyLock;
    }

    public static KeybindingV1 keyRotate() {
        return keyRotate;
    }

    public static KeybindingV1 keyLayerUp() {
        return keyLayerUp;
    }

    public static KeybindingV1 keyLayerDown() {
        return keyLayerDown;
    }

    public static void activate(MultiblockBlueprint blueprint) {
        active = blueprint;
        locked = false;
        snappedToController = false;
        manualRotationSteps = 0;
        layerMode = LayerMode.ALL;
        selectedLayer = 0;
        resetScan();
    }

    public static void clear() {
        active = null;
        locked = false;
        snappedToController = false;
        manualRotationSteps = 0;
        layerMode = LayerMode.ALL;
        selectedLayer = 0;
        resetScan();
    }

    private static void resetScan() {
        totalParts = 0;
        placedParts = 0;
        wrongParts = 0;
        blockedAir = 0;
        firstIncompleteLayer = 0;
        energyHatches = 0;
        itemHatches = 0;
        fluidHatches = 0;
        pylonsPlaced = 0;
        formed = false;
        formedTicks = 0;
        hovered = null;
    }

    private static void onClientTickInternal(Minecraft mc) {
        if (mc == null) {
            return;
        }
        if (active == null) {
            drainKeyClicks();
            return;
        }
        if (mc.theWorld == null || mc.thePlayer == null) {
            clear();
            return;
        }
        if (locked && mc.theWorld.provider.dimensionId != dimensionId) {
            clear();
            return;
        }

        if (mc.currentScreen == null) {
            handleKeybindings(mc);
            if (active == null) {
                return;
            }
        } else {
            drainKeyClicks();
        }

        if (!locked) {
            updateAim(mc);
        }

        scanWorld(mc);
    }

    private static void drainKeyClicks() {
        drain(keyLock);
        drain(keyRotate);
        drain(keyLayerUp);
        drain(keyLayerDown);
    }

    private static void drain(KeybindingV1 key) {
        if (key == null) {
            return;
        }
        while (key.consumeClick()) {
            // Discard stale clicks while inactive or inside a GUI screen.
        }
    }

    private static void handleKeybindings(Minecraft mc) {
        boolean shift = Keyboard.isKeyDown(Keyboard.KEY_LSHIFT)
                || Keyboard.isKeyDown(Keyboard.KEY_RSHIFT)
                || mc.thePlayer.isSneaking();

        if (keyLock != null && keyLock.consumeClick()) {
            if (shift) {
                clear();
                playClick(mc);
                return;
            }
            locked = !locked;
            if (locked) {
                dimensionId = mc.theWorld.provider.dimensionId;
                if (active.height() > 1 && layerMode == LayerMode.ALL) {
                    layerMode = LayerMode.AUTO;
                }
            } else {
                layerMode = LayerMode.ALL;
            }
            playClick(mc);
        }

        if (keyRotate != null && keyRotate.consumeClick()) {
            if (shift && active.hasFrames()) {
                active = active.withAdvancedFrame(!active.advancedFrame());
            } else if (!active.isGraviticPylon()) {
                if (locked) {
                    rotation = rotation.then(StructureRotation.CLOCKWISE_90);
                } else {
                    manualRotationSteps = (manualRotationSteps + 1) & 3;
                }
            }
            playClick(mc);
        }

        if (keyLayerUp != null && keyLayerUp.consumeClick()) {
            if (shift) {
                layerMode = layerMode == LayerMode.AUTO ? LayerMode.ALL : LayerMode.AUTO;
            } else {
                if (layerMode != LayerMode.SINGLE) {
                    selectedLayer = Math.max(0, Math.min(active.height() - 1, firstIncompleteLayer));
                    layerMode = LayerMode.SINGLE;
                } else {
                    selectedLayer = (selectedLayer + 1) % active.height();
                }
            }
            playClick(mc);
        }

        if (keyLayerDown != null && keyLayerDown.consumeClick()) {
            if (shift) {
                layerMode = layerMode == LayerMode.ALL ? LayerMode.AUTO : LayerMode.ALL;
            } else {
                if (layerMode != LayerMode.SINGLE) {
                    selectedLayer = Math.max(0, Math.min(active.height() - 1, firstIncompleteLayer));
                    layerMode = LayerMode.SINGLE;
                } else {
                    selectedLayer = (selectedLayer - 1 + active.height()) % active.height();
                }
            }
            playClick(mc);
        }
    }

    private static void playClick(Minecraft mc) {
        if (mc.sndManager != null) {
            mc.sndManager.playSoundFX("random.click", 1.0F, 1.0F);
        }
    }

    private static void updateAim(Minecraft mc) {
        dimensionId = mc.theWorld.provider.dimensionId;
        RaycastCollision hit = mc.objectMouseOver;
        if (hit != null && hit.isBlock()) {
            int hx = hit.block_hit_x;
            int hy = hit.block_hit_y;
            int hz = hit.block_hit_z;
            if (mc.theWorld.getBlockId(hx, hy, hz) == active.controller().blockID) {
                anchorX = hx;
                anchorY = hy;
                anchorZ = hz;
                snappedToController = true;
                rotation = active.isGraviticPylon()
                        ? StructureRotation.NONE
                        : StructureRotation.values()[mc.theWorld.getBlockMetadata(hx, hy, hz) & 3];
                return;
            }
            snappedToController = false;
            anchorX = hit.neighbor_block_x;
            anchorY = hit.neighbor_block_y + active.anchorY();
            anchorZ = hit.neighbor_block_z;
            rotation = aimRotation(mc);
            return;
        }

        snappedToController = false;
        Vec3 look = mc.thePlayer.getLookVec();
        anchorX = MathHelper.floor_double(mc.thePlayer.posX + look.xCoord * 5.0D);
        anchorY = MathHelper.floor_double(mc.thePlayer.posY + 1.5D + look.yCoord * 5.0D) + active.anchorY();
        anchorZ = MathHelper.floor_double(mc.thePlayer.posZ + look.zCoord * 5.0D);
        rotation = aimRotation(mc);
    }

    private static StructureRotation aimRotation(Minecraft mc) {
        if (active.isGraviticPylon()) {
            return StructureRotation.NONE;
        }
        EnumFace facing = EnumFace.valueOf(mc.thePlayer.getDirectionFromYaw().name()).getOpposite();
        StructureRotation base = StructureRotation.fromHorizontalFace(facing);
        return base.then(StructureRotation.values()[manualRotationSteps & 3]);
    }

    private static void scanWorld(Minecraft mc) {
        World world = mc.theWorld;
        int prevVisLayer = effectiveVisibleLayer();
        RaycastCollision hit = mc.objectMouseOver;
        boolean hasBlockHit = hit != null && hit.isBlock();

        int countTotal = 0;
        int countPlaced = 0;
        int countWrong = 0;
        int countBlockedAir = 0;
        int earliestIncomplete = active.height();
        int countEnergy = 0;
        int countItem = 0;
        int countFluid = 0;
        HoveredInfo foundHover = null;
        missing.clear();

        for (MultiblockBlueprint.Cell cell : active.cells()) {
            BlockPos wp = active.toWorld(anchorX, anchorY, anchorZ, rotation,
                    cell.localX(), cell.localY(), cell.localZ());
            int wx = wp.x();
            int wy = wp.y();
            int wz = wp.z();
            int id = (wy >= 0 && wy < 256 && world.blockExists(wx, wy, wz)) ? world.getBlockId(wx, wy, wz) : -1;
            boolean matched = id >= 0 && active.matchesWorldBlock(cell, id, active.advancedFrame());

            if (!cell.airRequired()) {
                countTotal++;
                if (!matched) {
                    var expected = active.expectedBlock(cell, active.advancedFrame());
                    if (expected != null) missing.merge(expected, 1, Integer::sum);
                }
                if (matched) {
                    countPlaced++;
                    if (cell.flexibleRing()) {
                        if (id == MATEBlocks.graviticEnergyHatch.blockID) {
                            countEnergy++;
                        } else if (id == MATEBlocks.graviticItemHatch.blockID) {
                            countItem++;
                        } else if (id == MATEBlocks.graviticFluidHatch.blockID) {
                            countFluid++;
                        }
                    }
                } else if (id > 0) {
                    countWrong++;
                }
            } else if (id > 0) {
                countBlockedAir++;
            }

            if (!matched && cell.layerIndex() < earliestIncomplete) {
                earliestIncomplete = cell.layerIndex();
            }

            if (!matched && hasBlockHit) {
                if (wx == hit.block_hit_x && wy == hit.block_hit_y && wz == hit.block_hit_z && id > 0
                        && (prevVisLayer < 0 || cell.layerIndex() <= prevVisLayer)) {
                    HoverState state = cell.airRequired() ? HoverState.AIR_BLOCKED : HoverState.WRONG;
                    foundHover = new HoveredInfo(cell, state, wx, wy, wz);
                } else if (!cell.airRequired() && id == 0
                        && wx == hit.neighbor_block_x && wy == hit.neighbor_block_y && wz == hit.neighbor_block_z
                        && (prevVisLayer < 0 || cell.layerIndex() == prevVisLayer)
                        && (foundHover == null || foundHover.state() == HoverState.MISSING)) {
                    foundHover = new HoveredInfo(cell, HoverState.MISSING, wx, wy, wz);
                }
            }
        }

        int countPylons = 0;
        if (active.isGraviticCollapser()) {
            for (BlockPos offset : active.pylonGuideOffsets()) {
                BlockPos wp = active.toWorld(anchorX, anchorY, anchorZ, rotation,
                        offset.x(), offset.y(), offset.z());
                if (wp.y() >= 0 && wp.y() < 256 && world.blockExists(wp.x(), wp.y(), wp.z())
                        && world.getBlockId(wp.x(), wp.y(), wp.z()) == MATEBlocks.graviticPylonController.blockID) {
                    countPylons++;
                }
            }
        }

        totalParts = countTotal;
        placedParts = countPlaced;
        wrongParts = countWrong;
        blockedAir = countBlockedAir;
        firstIncompleteLayer = earliestIncomplete >= active.height() ? active.height() - 1 : earliestIncomplete;
        energyHatches = countEnergy;
        itemHatches = countItem;
        fluidHatches = countFluid;
        pylonsPlaced = countPylons;
        hovered = foundHover;

        boolean nowFormed = false;
        if (locked && anchorY >= 0 && anchorY < 256 && world.blockExists(anchorX, anchorY, anchorZ)) {
            if (active.isWheel()) {
                nowFormed = world.getBlockId(anchorX, anchorY, anchorZ) == MATEBlocks.waterWheel.blockID
                        && world.getBlockTileEntity(anchorX, anchorY, anchorZ) instanceof WaterWheelTile wheel
                        && wheel.radius() >= active.wheelRadius();
            } else {
                nowFormed = world.getBlockId(anchorX, anchorY, anchorZ) == active.controller().blockID
                        && (world.getBlockMetadata(anchorX, anchorY, anchorZ) & FORMED_BIT) != 0;
            }
        }

        if (nowFormed) {
            formed = true;
            placedParts = totalParts;
            wrongParts = 0;
            blockedAir = 0;
            hovered = null;
            formedTicks++;
            if (formedTicks == 1 && mc.sndManager != null) {
                mc.sndManager.playSoundFX("random.orb", 0.6F, 1.1F);
            } else if (formedTicks >= FORMED_DISMISS_TICKS) {
                clear();
            }
        } else {
            formed = false;
            formedTicks = 0;
        }
    }
}
