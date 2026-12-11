package com.pixulse.machines.machine;

import com.pixulse.machines.register.MATEBlocks;
import moddedmite.rustedironcore.api.multiblock.BlockMatcher;
import net.minecraft.Block;

public final class MachineFrames {
    private static final String FRAME_ID = "frame_id";

    private MachineFrames() {
    }

    public static boolean isFrame(Block block) {
        return block != null && (block == MATEBlocks.basicMachineStructure || block == MATEBlocks.advancedMachineFrame);
    }

    static BlockMatcher uniformMatcher() {
        return BlockMatcher.blocks(MATEBlocks.basicMachineStructure, MATEBlocks.advancedMachineFrame)
                .and((view, x, y, z, blockId, meta, tile, context) -> {
                    Integer firstFrameId = context.get(FRAME_ID, Integer.class);
                    if (firstFrameId == null) {
                        context.put(FRAME_ID, blockId);
                        return true;
                    }
                    return firstFrameId == blockId;
                })
                .described("uniform_machine_frame");
    }
}
