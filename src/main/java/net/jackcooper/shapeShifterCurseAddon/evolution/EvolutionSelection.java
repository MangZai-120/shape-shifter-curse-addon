package net.jackcooper.shapeShifterCurseAddon.evolution;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.Objects;

/** 客户端暂存与服务端批量解锁共用的依赖规则。 */
public final class EvolutionSelection {
    private EvolutionSelection() { }

    public static boolean prerequisitesMet(EvolutionComponent comp, EvolutionNode node, Set<String> pending) {
        return prerequisitesMet(comp, node.prereqs, pending);
    }

    public static boolean prerequisitesMet(EvolutionComponent comp, List<String> prerequisites, Set<String> pending) {
        for (String prerequisite : prerequisites) {
            if (!comp.isUnlocked(prerequisite) && !pending.contains(prerequisite)) return false;
        }
        return true;
    }

    /** 按依赖排序，移除失去前置、重复、已解锁或超出点数预算的选择。 */
    public static List<String> resolve(EvolutionRoute route, EvolutionComponent comp, Collection<String> requested, boolean creative) {
        if (route == null || comp == null) return List.of();
        Set<String> remaining = new LinkedHashSet<>(requested);
        // A request naming both final forms does not express a player's choice.
        if (route.branchChoiceLevel > 0) {
            List<String> choices = remaining.stream().map(route::getNode).filter(Objects::nonNull)
                    .filter(route::isBranchChoice).map(node -> node.id).toList();
            if (choices.size() > 1) remaining.removeAll(choices);
        }
        Set<String> accepted = new LinkedHashSet<>();
        int points = comp.getPoints();
        boolean changed;
        do {
            changed = false;
            for (var iterator = remaining.iterator(); iterator.hasNext();) {
                String id = iterator.next();
                EvolutionNode node = route.getNode(id);
                if (node == null || node.autoUnlock || route.isUnlocked(comp, node) || !route.canChoose(comp, node, creative)) {
                    iterator.remove();
                } else if (node.cost >= 0 && node.pointCost(creative) <= points
                        && prerequisitesMet(comp, route.purchasePrerequisites(node), accepted)) {
                    points -= node.pointCost(creative);
                    accepted.add(id);
                    iterator.remove();
                    changed = true;
                }
            }
        } while (changed);
        return new ArrayList<>(accepted);
    }
}
