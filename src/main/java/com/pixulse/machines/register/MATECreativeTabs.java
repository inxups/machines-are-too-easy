package com.pixulse.machines.register;

import com.pixulse.machines.MachinesAreTooEasy;
import huix.glacier.api.extension.creativetab.GlacierCreativeTabs;
import net.minecraft.CreativeTabs;

final class MATECreativeTabs {
    static final CreativeTabs TECHNOLOGY = new GlacierCreativeTabs(MachinesAreTooEasy.MOD_ID) {
        @Override
        public int getTabIconItemIndex() {
            return MATEBlocks.basicMachineStructure.blockID;
        }
    };
}
