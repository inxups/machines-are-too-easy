package com.pixulse.machines.machine.waterwheel;

import com.pixulse.machines.MachinesAreTooEasy;
import com.pixulse.machines.register.MATEBlocks;
import net.minecraft.ResourceLocation;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import com.pixulse.machines.machine.MachinePattern;

public final class WaterWheelStructure {
    static final int MAX_RADIUS = 3;
    record Ray(int x, int y) {}
    static final List<Ray> RAYS = List.of(
            new Ray(-1, -1), new Ray(-1, 0), new Ray(-1, 1),
            new Ray(0, -1), new Ray(0, 1),
            new Ray(1, -1), new Ray(1, 0), new Ray(1, 1));

    private WaterWheelStructure() {}

    public static int capacity(int radius) {
        return radius == 0 ? 0 : 256 << (radius - 1);
    }

    // Assembly consumes the spokes and paddles. Only the eight rays are checked.
    public static void register() {
        for (int radius = 1; radius <= MAX_RADIUS; radius++) {
            int size = 2 * radius + 1;
            char[][] grid = new char[size][size];
            for (char[] row : grid) Arrays.fill(row, ' ');
            grid[radius][radius] = 'C';
            for (Ray ray : RAYS) {
                for (int r = 1; r <= radius; r++) {
                    grid[radius + r * ray.y()][radius + r * ray.x()] = r == radius ? 'P' : 'S';
                }
            }
            List<List<String>> layers = new ArrayList<>();
            for (char[] row : grid) layers.add(List.of(new String(row)));
            var id = new ResourceLocation(MachinesAreTooEasy.NAMESPACE, "water_wheel_" + radius);
            MachinePattern.of(id, layers, 'C')
                    .block('C', MATEBlocks.waterWheel)
                    .block('P', MATEBlocks.wheelPaddle)
                    .block('S', MATEBlocks.wheelSpoke)
                    .hint('C', "mate.emi.multiblock.assemble")
                    .register();
        }
    }
}
