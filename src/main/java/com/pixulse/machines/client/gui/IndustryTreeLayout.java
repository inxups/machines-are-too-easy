package com.pixulse.machines.client.gui;

import moddedmite.rustedironcore.api.advancement.Advancement;
import moddedmite.rustedironcore.internal.client.advancement.AdvancementNode;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class IndustryTreeLayout {
    // RIC rows are 52 pixels apart and icons are 26 pixels tall.
    private static final float ROW_SPACING = 0.75f;

    private IndustryTreeLayout() {}

    public static void arrange(Advancement root, Map<String, AdvancementNode> nodes) {
        Map<String, List<Advancement>> children = new HashMap<>();
        for (AdvancementNode node : nodes.values()) {
            Advancement child = node.advancement();
            if (child.parent() == null) continue;
            String parent = child.parent().toString();
            if (!nodes.containsKey(parent)) return; // Let RIC handle invisible intermediate nodes.
            children.computeIfAbsent(parent, key -> new ArrayList<>()).add(child);
        }
        List<AdvancementNode> placed = place(root, 0, children);
        if (placed.size() != nodes.size()) return;
        for (AdvancementNode node : placed) nodes.put(node.advancement().id().toString(), node);
    }

    private static List<AdvancementNode> place(Advancement parent, int column,
                                                Map<String, List<Advancement>> children) {
        List<List<AdvancementNode>> branches = new ArrayList<>();
        for (Advancement child : children.getOrDefault(parent.id().toString(), List.of())) {
            branches.add(place(child, column + 1, children));
        }
        // Keep the largest branch level with the parent. Fit smaller branches
        // above or below it, reusing free space beyond shorter branches.
        branches.sort(Comparator.comparingInt(List<AdvancementNode>::size).reversed());
        List<AdvancementNode> placed = new ArrayList<>();
        placed.add(new AdvancementNode(parent, column, 0));
        for (List<AdvancementNode> branch : branches) {
            float above = 0, below = 0;
            for (AdvancementNode next : branch) {
                for (AdvancementNode existing : placed) {
                    if (existing.column() != next.column()) continue;
                    float distance = existing.row() - next.row();
                    above = Math.min(above, distance - ROW_SPACING);
                    below = Math.max(below, distance + ROW_SPACING);
                }
            }
            float offset = -above < below ? above : below;
            for (AdvancementNode node : branch) {
                placed.add(new AdvancementNode(node.advancement(), node.column(), node.row() + offset));
            }
        }
        return placed;
    }
}
