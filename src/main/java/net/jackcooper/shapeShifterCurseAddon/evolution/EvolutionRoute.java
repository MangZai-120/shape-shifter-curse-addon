package net.jackcooper.shapeShifterCurseAddon.evolution;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdMigration;

/**
 * 一条 SSCA 进化路线（一个形态的完整进化加点设计），由单个 route JSON 解析而来。
 *
 * <p>取代旧的硬编码 {@code FamiliarFoxTree}：节点树、布局、消耗、前置、分支、发点等级
 * 全部数据化，加 / 改一个形态的进化树只需写一个 route JSON。</p>
 */
public class EvolutionRoute {
    private static final int[] DEFAULT_MILESTONES = {5, 10, 15, 20, 30, 40, 45};
    /** 路线 id（= 文件名）。 */
    public final String routeId;
    /** 是否开放（false 则开书 / 入口不显示）。 */
    public final boolean enabled;
    /** 路线显示名 lang key。 */
    public final String displayNameKey;
    /** 进入该路线对应的形态 id（如「进化使魔」）；可空。 */
    public final Identifier startForm;
    /** 发放升级点的经验等级里程碑（升序）。 */
    private final int[] levelMilestones;
    /** 自动解锁分支节点的经验等级（<=0 = 关闭）。 */
    public final int autoBranchLevel;
    /** Positive for routes that award one final point for a mutually exclusive form choice. */
    public final int branchChoiceLevel;
    /** 全部节点（保持 JSON 声明顺序）。 */
    public final List<EvolutionNode> nodes;
    /** 分支表（branch id -> 分支定义）。 */
    public final Map<String, Branch> branches;

    private final Map<String, EvolutionNode> byId;
    private final Map<String, List<String>> purchasePaths = new LinkedHashMap<>();
    private final String baseNodeId;

    /** SP 双分支之一：解锁后融合到对应 SSCA SP 形态。 */
    public static class Branch {
        public final String id;
        public final String displayNameKey;
        /** Only an explicitly preview-only branch may omit its destination. */
        public final Identifier spForm;
        public boolean previewOnly() { return spForm == null; }
        public final List<String> requiresNodes;

        public Branch(String id, String displayNameKey, Identifier spForm, List<String> requiresNodes) {
            this.id = id;
            this.displayNameKey = displayNameKey;
            this.spForm = spForm;
            this.requiresNodes = requiresNodes == null ? List.of() : List.copyOf(requiresNodes);
        }
    }

    private EvolutionRoute(String routeId, boolean enabled, String displayNameKey, Identifier startForm,
                           int[] levelMilestones, int autoBranchLevel, int branchChoiceLevel, List<EvolutionNode> nodes,
                           Map<String, Branch> branches, String baseNodeId) {
        this.routeId = routeId;
        this.enabled = enabled;
        this.displayNameKey = displayNameKey;
        this.startForm = startForm;
        this.levelMilestones = levelMilestones.clone();
        this.autoBranchLevel = autoBranchLevel;
        this.branchChoiceLevel = branchChoiceLevel;
        this.nodes = List.copyOf(nodes);
        this.branches = Collections.unmodifiableMap(new LinkedHashMap<>(branches));
        this.baseNodeId = baseNodeId;
        this.byId = new LinkedHashMap<>();
        for (EvolutionNode n : nodes) {
            this.byId.put(n.id, n);
        }
    }

    public EvolutionNode getNode(String id) {
        return byId.get(id);
    }

    public boolean isValidNode(String id) {
        return byId.containsKey(id);
    }

    /** 初始节点 id（route JSON 的 {@code base_node}，或首个 autoUnlock 主线节点）。 */
    public String getBaseNodeId() {
        return baseNodeId;
    }

    public int[] getLevelMilestones() {
        int[] ordinary = getOrdinaryMilestones();
        if (branchChoiceLevel <= 0) return ordinary;
        int[] all = Arrays.copyOf(ordinary, ordinary.length + 1);
        all[ordinary.length] = branchChoiceLevel;
        return all;
    }

    int[] getOrdinaryMilestones() {
        return levelMilestones.length == 0 ? DEFAULT_MILESTONES.clone() : levelMilestones.clone();
    }

    public boolean isBranchChoice(EvolutionNode node) {
        return branchChoiceLevel > 0 && !node.branch.isEmpty();
    }

    /** 旧存档保留已购能力。重排后可要求新加点前补齐整条路径，绘图仍只连直接前置。 */
    public List<String> purchasePrerequisites(EvolutionNode node) {
        return purchasePaths.getOrDefault(node.id, node.prereqs);
    }

    private void collectPath(EvolutionNode node, Set<String> path) {
        for (String id : node.prereqs) {
            if (path.add(id)) collectPath(getNode(id), path);
        }
    }

    public boolean previewOnly(EvolutionNode node) {
        return !node.branch.isEmpty() && branches.get(node.branch).previewOnly();
    }

    public boolean hasOpenChoice() {
        return branchChoiceLevel > 0 && branches.values().stream().anyMatch(branch -> !branch.previewOnly());
    }

    public boolean isUnlocked(EvolutionComponent comp, EvolutionNode node) {
        if (previewOnly(node)) return false;
        if (isBranchChoice(node)) return comp.hasBranchAccess(branchChoiceLevel) && node.branch.equals(comp.getBranch());
        return comp.isUnlocked(node.id);
    }

    public boolean canChoose(EvolutionComponent comp, EvolutionNode node, boolean creative) {
        if (previewOnly(node)) return false;
        return !isBranchChoice(node) || comp.getBranch().isEmpty()
                && (creative || comp.hasGrantedLevel(branchChoiceLevel) && comp.getEvoLevel() >= branchChoiceLevel);
    }

    public int nextMilestone(int level) {
        for (int milestone : getLevelMilestones()) {
            if (milestone > level) return milestone;
        }
        return -1;
    }

    /** 所有分支节点 id（{@code branch} 非空的节点）。 */
    public List<String> getBranchNodeIds() {
        List<String> ids = new ArrayList<>();
        for (EvolutionNode n : nodes) {
            if (!n.branch.isEmpty()) {
                ids.add(n.id);
            }
        }
        return ids;
    }

    public static EvolutionRoute fromJson(String routeId, JsonObject o) {
        if (routeId == null || routeId.isBlank() || routeId.length() > 256
                || routeId.contains("/") || Identifier.tryParse("ssc_addon:" + routeId) == null)
            throw new IllegalArgumentException("Invalid route id: " + routeId);
        boolean enabled = !o.has("enabled") || o.get("enabled").getAsBoolean();
        String displayNameKey = o.has("display_name") ? o.get("display_name").getAsString()
                : "evolution.ssc_addon." + routeId + ".name";
        Identifier startForm = o.has("start_form") ? FormIdMigration
                .canonical(Identifier.tryParse(o.get("start_form").getAsString())) : null;
        int autoBranchLevel = o.has("auto_branch_level") ? EvolutionNode.readInt(o.get("auto_branch_level")) : -1;
        int branchChoiceLevel = o.has("branch_choice_level") ? EvolutionNode.readInt(o.get("branch_choice_level")) : -1;
        int[] milestones = parseIntArray(o, "level_milestones");

        List<EvolutionNode> nodes = new ArrayList<>();
        if (o.has("nodes") && o.get("nodes").isJsonArray()) {
            for (JsonElement e : o.getAsJsonArray("nodes")) {
                nodes.add(EvolutionNode.fromJson(routeId, e.getAsJsonObject()));
            }
        }

        // base 节点：显式 base_node，否则取第一个 autoUnlock 且 branch 为空的主线节点
        String baseNodeId = o.has("base_node") ? o.get("base_node").getAsString() : null;
        if (baseNodeId == null) {
            for (EvolutionNode n : nodes) {
                if (n.autoUnlock && n.branch.isEmpty()) {
                    baseNodeId = n.id;
                    break;
                }
            }
        }

        Map<String, Branch> branches = new LinkedHashMap<>();
        if (o.has("branches") && !o.get("branches").isJsonObject()) throw new IllegalArgumentException("branches must be an object");
        if (o.has("branches") && o.get("branches").isJsonObject()) {
            JsonObject bo = o.getAsJsonObject("branches");
            for (Map.Entry<String, JsonElement> en : bo.entrySet()) {
                String bid = en.getKey();
                JsonObject b = en.getValue().getAsJsonObject();
                String bName = b.has("display_name") ? b.get("display_name").getAsString()
                        : "evolution.ssc_addon." + routeId + ".branch." + bid;
                Identifier spForm = b.has("sp_form") ? FormIdMigration
                        .canonical(Identifier.tryParse(b.get("sp_form").getAsString())) : null;
                boolean preview = b.has("preview_only") && b.get("preview_only").getAsBoolean();
                if (preview ? b.has("sp_form") : spForm == null)
                    throw new IllegalArgumentException("Expected either a valid sp_form or preview_only in " + routeId + "/" + bid);
                List<String> req = new ArrayList<>();
                if (b.has("requires_nodes") && !b.get("requires_nodes").isJsonArray()) throw new IllegalArgumentException("requires_nodes must be an array");
                if (b.has("requires_nodes") && b.get("requires_nodes").isJsonArray()) {
                    for (JsonElement e : b.getAsJsonArray("requires_nodes")) {
                        req.add(e.getAsString());
                    }
                }
                branches.put(bid, new Branch(bid, bName, spForm, req));
            }
        }

        EvolutionRoute route = new EvolutionRoute(routeId, enabled, displayNameKey, startForm, milestones, autoBranchLevel, branchChoiceLevel,
                nodes, branches, baseNodeId);
        if ((enabled || o.has("start_form")) && startForm == null) {
            throw new IllegalArgumentException("Invalid start_form in " + routeId);
        }
        route.validate();
        boolean fullPath = o.has("require_full_path") && o.get("require_full_path").getAsBoolean();
        boolean fullBranchPath = o.has("require_full_branch_path") && o.get("require_full_branch_path").getAsBoolean();
        if (fullPath || fullBranchPath) {
            for (EvolutionNode node : nodes) {
                if ((!fullPath && !route.isBranchChoice(node)) || route.previewOnly(node)) continue;
                Set<String> path = new LinkedHashSet<>();
                route.collectPath(node, path);
                route.purchasePaths.put(node.id, List.copyOf(path));
            }
        }
        return route;
    }

    private void validate() {
        if (nodes.isEmpty() || nodes.size() > 256) throw new IllegalArgumentException("Route must have 1..256 nodes: " + routeId);
        Set<String> ids = new HashSet<>();
        for (EvolutionNode node : nodes) {
            if (node.id.isBlank() || node.id.length() > 256 || !ids.add(node.id) || node.cost < 0
                    || (node.autoUnlock && node.cost != 0)) {
                throw new IllegalArgumentException("Invalid or duplicate node: " + node.id);
            }
            if (!node.branch.isEmpty() && !branches.containsKey(node.branch)) {
                throw new IllegalArgumentException("Unknown branch: " + node.branch);
            }
            if (node.col < -1024 || node.col > 1024 || node.row < -1024 || node.row > 1024)
                throw new IllegalArgumentException("Node layout coordinates out of range: " + node.id);
        }
        if (baseNodeId != null && !ids.contains(baseNodeId)) {
            throw new IllegalArgumentException("Unknown base_node: " + baseNodeId);
        }
        EvolutionNode base = getNode(baseNodeId);
        if (base != null && (!base.autoUnlock || base.cost != 0 || !base.prereqs.isEmpty() || !base.branch.isEmpty()))
            throw new IllegalArgumentException("base_node must be free, automatic and without prerequisites or branch");
        if (autoBranchLevel > EvolutionComponent.EVO_LEVEL_CAP)
            throw new IllegalArgumentException("auto_branch_level exceeds evolution level cap");
        if (branchChoiceLevel != -1) {
            int[] ordinary = getOrdinaryMilestones();
            if (branchChoiceLevel <= ordinary[ordinary.length - 1] || branchChoiceLevel > EvolutionComponent.EVO_LEVEL_CAP)
                throw new IllegalArgumentException("branch_choice_level must follow ordinary milestones and be within the level cap");
            var choices = new HashSet<String>();
            for (EvolutionNode node : nodes) {
                if (isBranchChoice(node) && (node.autoUnlock || node.cost != 1 || !choices.add(node.branch)))
                    throw new IllegalArgumentException("Each final branch must have one manual one-point node: " + node.id);
            }
            if (!choices.equals(branches.keySet()) || choices.size() < 2)
                throw new IllegalArgumentException("Missing final branch choices in " + routeId);
        }
        for (EvolutionNode node : nodes) {
            for (String prerequisite : node.prereqs) {
                if (!ids.contains(prerequisite)) throw new IllegalArgumentException("Unknown prerequisite: " + prerequisite);
            }
        }
        for (Branch branch : branches.values()) {
            if (branch.previewOnly() && branchChoiceLevel <= 0)
                throw new IllegalArgumentException("Preview requires a final branch choice: " + branch.id);
            for (String required : branch.requiresNodes) {
                if (!ids.contains(required)) throw new IllegalArgumentException("Unknown branch prerequisite: " + required);
            }
        }
        Set<String> complete = new HashSet<>();
        for (EvolutionNode node : nodes) validateAcyclic(node.id, new HashSet<>(), complete);
        int previous = 0;
        for (int milestone : levelMilestones) {
            if (milestone <= previous || milestone > EvolutionComponent.EVO_LEVEL_CAP)
                throw new IllegalArgumentException("Milestones must increase within 1.." + EvolutionComponent.EVO_LEVEL_CAP);
            previous = milestone;
        }
    }

    private void validateAcyclic(String id, Set<String> visiting, Set<String> complete) {
        if (complete.contains(id)) return;
        if (!visiting.add(id)) throw new IllegalArgumentException("Cyclic prerequisite: " + id);
        for (String prerequisite : getNode(id).prereqs) validateAcyclic(prerequisite, visiting, complete);
        visiting.remove(id);
        complete.add(id);
    }

    private static int[] parseIntArray(JsonObject o, String key) {
        if (o.has(key) && !o.get(key).isJsonArray()) throw new IllegalArgumentException(key + " must be an array");
        if (o.has(key) && o.get(key).isJsonArray()) {
            JsonArray arr = o.getAsJsonArray(key);
            int[] out = new int[arr.size()];
            for (int i = 0; i < arr.size(); i++) {
                out[i] = EvolutionNode.readInt(arr.get(i));
            }
            return out;
        }
        return new int[0];
    }
}
