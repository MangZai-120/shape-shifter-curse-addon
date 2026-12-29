package net.jackcooper.shapeShifterCurseAddon.evolution;

import dev.onyxstudios.cca.api.v3.component.sync.AutoSyncedComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdMigration;

/**
 * SSCA 进化加点系统 - 玩家进化数据组件（服务端权威，自动同步到客户端）。
 *
 * 保存进度、迁移版本和转职支付；规则由 EvolutionManager 与路线 JSON 解释。
 *
 * 设计依据：见 附属根目录 SSCA进化加点系统_设计文档.txt
 */
public class EvolutionComponent implements AutoSyncedComponent {
    /** 玩家选择的进化路线 id（空字符串 = 未选择 / 走原版 SSC 路线）。 */
    private String route = "";
    /** Remember the entered form independently of later datapack edits. */
    private String routeStartForm = "";
    /** 已选择的 SP 分支 id（空字符串 = 未选择）。 */
    private String branch = "";
    // Creative choices must survive the old-save branch cleanup without granting a paid milestone.
    private boolean creativeBranch;
    /** 已投入的原版经验点数；旧存档累计的进度沿用同一单位。 */
    private int exp = 0;
    /** 已解锁的天赋节点 id 集合。 */
    private final Set<String> unlockedNodes = new HashSet<>();
    /** 管理指令强制全解锁标记（/ssc_addon evolution unlock_all）。 */
    private boolean unlockAll = false;
    /** 可用升级点数（攒点用于解锁节点）。 */
    private int points = 0;
    /** 已发放过升级点的经验等级里程碑（防重复发放）。 */
    private final Set<Integer> grantedLevels = new HashSet<>();
    /** 是否已真正变身进入过进化形态（用于「进入后再离开则重置进度」判定，避免变身动画期间误重置）。 */
    private boolean started = false;
    /** 转职事务跨存档保留；演出回调和超时计数只属于当前玩家实体。 */
    private String jobChangeId = "";
    private String jobChangeRoute = "";
    private String jobChangeForm = "";
    private int jobChangeLevel = 0;
    private ItemStack jobChangePayment = ItemStack.EMPTY;
    private transient boolean jobChanging = false;
    private transient int jobChangeTicks = 0;
    /** 是否已迁移到内置 exp 机制（旧存档首次打开加点界面时按点数定级并置 true，防重复迁移）。 */
    private boolean migrated = false;
    /** 旧版 migrated=true 也可能跳过恢复，升级后按新版本再核对一次。 */
    private int expMigrationVersion = 0;
    // 路线重载会替换对象。读档和换形后必须重新比对 Apoli 保留的来源。
    private transient EvolutionRoute checkedPowerRoute;
    private transient boolean powersDirty = true;

    /** 进化等级上限。 */
    public static final int EVO_LEVEL_CAP = 50;
    public static final int MAX_INVESTED_XP = levelToTotalExp(EVO_LEVEL_CAP) * 2;

    // ---------------- 路线 / 分支 ----------------

    public boolean isOnSscaRoute() {
        return route != null && !route.isEmpty();
    }

    public String getRoute() {
        return route == null ? "" : route;
    }

    public void setRoute(String route) {
        String next = route == null ? "" : route;
        if (!next.equals(getRoute())) routeStartForm = "";
        this.route = next;
    }

    public String getRouteStartForm() { return routeStartForm; }
    public void setRouteStartForm(String id) { routeStartForm = id == null ? "" : id; }

    public String getBranch() {
        return branch == null ? "" : branch;
    }

    boolean hasBranchAccess(int level) {
        return creativeBranch || hasGrantedLevel(level);
    }

    public void setBranch(String branch) {
        setBranch(branch, false);
    }

    void setBranch(String branch, boolean creative) {
        creativeBranch = creative;
        this.branch = branch == null ? "" : branch;
        powersDirty = true;
    }

    // ---------------- EXP ----------------

    public int getExp() {
        return exp;
    }

    public void setExp(int exp) {
        int next = Math.max(0, exp);
        if (this.exp != next) powersDirty = true;
        this.exp = next;
    }

    public void addExp(int delta) {
        setExp(saturatingAdd(this.exp, delta));
    }

    /**
     * 当前进化等级：由累积经验换算（每 2 点原版经验 = 1 点进化 exp，即用 exp/2 走原版经验曲线），封顶 {@link #EVO_LEVEL_CAP}。
     */
    public int getEvoLevel() {
        return exp >= MAX_INVESTED_XP ? EVO_LEVEL_CAP : expToLevel(this.exp / 2);
    }

    /** 原版经验曲线：从 level 升到 level+1 需要的经验（1.20.1，与 PlayerEntity#getNextLevelExperience 一致）。 */
    static long levelUpCost(int level) {
        if (level >= 30) return 112 + (level - 30) * 9L;
        if (level >= 15) return 37 + (level - 15) * 5;
        return 7 + level * 2;
    }

    /** 达到 level 级所需的累积经验总量（levelUpCost 前缀和）。 */
    public static int levelToTotalExp(int level) {
        long total = 0;
        for (int i = 0; i < level; i++) {
            total += levelUpCost(i);
            if (total >= Integer.MAX_VALUE) return Integer.MAX_VALUE;
        }
        return (int) total;
    }

    /** 累积经验总量换算成等级（levelToTotalExp 的反函数）。 */
    public static int expToLevel(int totalExp) {
        int level = 0;
        int remaining = Math.max(0, totalExp);
        while (remaining >= levelUpCost(level)) {
            remaining -= levelUpCost(level);
            level++;
        }
        return level;
    }

    // ---------------- 升级点数 ----------------

    public int getPoints() {
        return points;
    }

    public void setPoints(int points) {
        this.points = Math.max(0, points);
    }

    public void addPoints(int delta) {
        setPoints(saturatingAdd(this.points, delta));
    }

    private static int saturatingAdd(int value, int delta) {
        return (int) Math.max(0, Math.min(Integer.MAX_VALUE, (long) value + delta));
    }

    /** 尝试消耗点数，足够则扣除返回 true。 */
    public boolean spendPoints(int cost) {
        if (cost < 0) return false;
        if (cost == 0) return true;
        if (this.points < cost) return false;
        this.points -= cost;
        return true;
    }

    /** 该经验等级里程碑是否已发放过点数。 */
    public boolean hasGrantedLevel(int level) {
        return grantedLevels.contains(level);
    }

    public void markGrantedLevel(int level) {
        if (level > 0 && level <= EVO_LEVEL_CAP && grantedLevels.add(level)) powersDirty = true;
    }

    // ---------------- 进化形态驻留标志 ----------------

    /** 玩家是否已真正变身进入过进化形态。 */
    public boolean hasStarted() {
        return started;
    }

    /** 标记玩家已变身进入进化形态。 */
    public void markStarted() {
        this.started = true;
    }

    // ---------------- 解锁状态 ----------------

    public void setUnlockAll(boolean unlockAll) {
        this.unlockAll = unlockAll;
        powersDirty = true;
    }

    boolean needsPowerUpdate(EvolutionRoute activeRoute) {
        if (!powersDirty && checkedPowerRoute == activeRoute) return false;
        checkedPowerRoute = activeRoute;
        powersDirty = false;
        return true;
    }

    /** 解锁资格记录，含管理全解锁；实际生效请查询 {@link EvolutionTalents#isActive}。 */
    public boolean isUnlocked(String nodeId) {
        return unlockAll || (nodeId != null && unlockedNodes.contains(nodeId));
    }

    public void unlock(String nodeId) {
        if (nodeId != null && !nodeId.isEmpty()) {
            if (unlockedNodes.add(nodeId)) powersDirty = true;
        }
    }

    /** 清空已解锁节点（转职换形态时新技能树重开用）。 */
    public void clearUnlockedNodes() {
        unlockedNodes.clear();
        powersDirty = true;
    }

    void clearLegacyBranches(EvolutionRoute route) {
        if (creativeBranch) return;
        unlockedNodes.removeAll(route.getBranchNodeIds());
        setBranch("");
    }

    /** dev.99 sold Rockbreaker separately and gave the calf one extra point at level 45. */
    boolean mergeOrcafisMining(EvolutionRoute route) {
        if (!"orcafis_baby".equals(route.routeId) || route.isValidNode("orca_mining")
                || !route.isValidNode("orca_bite")) return false;
        boolean hadMining = unlockedNodes.remove("orca_mining");
        if (hadMining && !unlockedNodes.add("orca_bite") && points < grantedLevels.size()) {
            addPoints(1);
        }
        if (!grantedLevels.contains(45) || Arrays.binarySearch(route.getLevelMilestones(), 45) >= 0) return hadMining;
        grantedLevels.remove(45);
        // If the ninth point was already spent, preserve the purchase and count it toward level 50.
        if (!spendPoints(1)) grantedLevels.add(50);
        return true;
    }

    /** 清空已发放里程碑记录（转职 / 迁移后按新进化等级重发用）。 */
    public void clearGrantedLevels() {
        grantedLevels.clear();
        powersDirty = true;
    }

    /** 已发放里程碑数量（迁移检测：旧存档 exp=0 但发过点=有里程碑记录）。 */
    public int getGrantedLevelCount() {
        return grantedLevels.size();
    }

    // ---------------- 转职 / 迁移状态 ----------------

    public boolean isJobChanging() {
        return !jobChangeRoute.isEmpty();
    }

    public String getJobChangeId() { return jobChangeId; }
    public String getJobChangeRoute() { return jobChangeRoute; }
    public String getJobChangeForm() { return jobChangeForm; }
    public int getJobChangeLevel() { return jobChangeLevel; }
    public ItemStack getJobChangePayment() { return jobChangePayment.copy(); }
    public boolean isJobAnimationActive() { return jobChanging; }

    public void beginJobChange(String targetRoute, int targetLevel, ItemStack payment) {
        beginJobChange(targetRoute, "", targetLevel, payment);
    }

    public void beginJobChange(String targetRoute, String targetForm, int targetLevel, ItemStack payment) {
        jobChangeId = UUID.randomUUID().toString();
        jobChangeRoute = targetRoute;
        jobChangeForm = targetForm;
        jobChangeLevel = Math.max(0, Math.min(EVO_LEVEL_CAP, targetLevel));
        jobChangePayment = payment.copy();
        jobChanging = false;
        jobChangeTicks = 0;
    }

    public void startJobAnimation(int duration) {
        jobChanging = true;
        jobChangeTicks = duration;
    }

    public void stopJobAnimation() {
        jobChanging = false;
        jobChangeTicks = 0;
    }

    /** 回调被其他变身替换时也不能永久卡在转职状态。 */
    public boolean tickJobAnimation() {
        return jobChanging && --jobChangeTicks > 0;
    }

    public void clearJobChange() {
        jobChangeId = "";
        jobChangeRoute = "";
        jobChangeForm = "";
        jobChangeLevel = 0;
        jobChangePayment = ItemStack.EMPTY;
        jobChanging = false;
        jobChangeTicks = 0;
    }

    public boolean hasMigrated() {
        return migrated && expMigrationVersion >= 1;
    }

    public void markMigrated() {
        this.migrated = true;
        this.expMigrationVersion = 1;
    }

    /** 重置全部进化数据（/ssc_addon evolution reset）。 */
    public void reset() {
        powersDirty = true;
        this.route = "";
        this.routeStartForm = "";
        setBranch("");
        this.exp = 0;
        this.unlockAll = false;
        this.unlockedNodes.clear();
        this.points = 0;
        this.grantedLevels.clear();
        this.started = false;
        clearJobChange();
        // migrated 保持：重置后仍是内置 exp 机制，无需再次迁移
    }

    // ---------------- 持久化 / 同步 ----------------

    @Override
    public void readFromNbt(NbtCompound nbt) {
        powersDirty = true;
        this.route = nbt.getString("route");
        this.routeStartForm = FormIdMigration
                .canonical(nbt.getString("routeStartForm"));
        setBranch(nbt.getString("branch"), nbt.getBoolean("creativeBranch"));
        setExp(nbt.getInt("exp"));
        this.unlockAll = nbt.getBoolean("unlockAll");
        setPoints(nbt.getInt("points"));
        this.unlockedNodes.clear();
        NbtList list = nbt.getList("unlocked", NbtElement.STRING_TYPE);
        for (int i = 0; i < list.size(); i++) {
            this.unlockedNodes.add(list.getString(i));
        }
        this.grantedLevels.clear();
        for (int g : nbt.getIntArray("grantedLevels")) {
            markGrantedLevel(g);
        }
        this.started = nbt.getBoolean("started");
        this.migrated = nbt.getBoolean("migrated");
        this.expMigrationVersion = nbt.getInt("expMigrationVersion");
        this.jobChangeId = nbt.getString("jobChangeId");
        this.jobChangeRoute = nbt.getString("jobChangeRoute");
        this.jobChangeForm = FormIdMigration.canonical(nbt.getString("jobChangeForm"));
        this.jobChangeLevel = Math.max(0, Math.min(EVO_LEVEL_CAP, nbt.getInt("jobChangeLevel")));
        this.jobChangePayment = nbt.contains("jobChangePayment", NbtElement.COMPOUND_TYPE)
                ? ItemStack.fromNbt(nbt.getCompound("jobChangePayment")) : ItemStack.EMPTY;
        this.jobChanging = false;
        this.jobChangeTicks = 0;
    }

    @Override
    public void writeToNbt(NbtCompound nbt) {
        nbt.putString("route", getRoute());
        nbt.putString("routeStartForm", routeStartForm);
        nbt.putString("branch", getBranch());
        nbt.putBoolean("creativeBranch", creativeBranch);
        nbt.putInt("exp", this.exp);
        nbt.putBoolean("unlockAll", this.unlockAll);
        nbt.putInt("points", this.points);
        NbtList list = new NbtList();
        for (String node : this.unlockedNodes) {
            list.add(NbtString.of(node));
        }
        nbt.put("unlocked", list);
        int[] granted = new int[this.grantedLevels.size()];
        int gi = 0;
        for (int g : this.grantedLevels) {
            granted[gi++] = g;
        }
        nbt.putIntArray("grantedLevels", granted);
        nbt.putBoolean("started", this.started);
        nbt.putBoolean("migrated", this.migrated);
        nbt.putInt("expMigrationVersion", this.expMigrationVersion);
        if (isJobChanging()) {
            nbt.putString("jobChangeId", this.jobChangeId);
            nbt.putString("jobChangeRoute", this.jobChangeRoute);
            nbt.putString("jobChangeForm", this.jobChangeForm);
            nbt.putInt("jobChangeLevel", this.jobChangeLevel);
            if (!jobChangePayment.isEmpty()) {
                nbt.put("jobChangePayment", jobChangePayment.writeNbt(new NbtCompound()));
            } else {
                nbt.remove("jobChangePayment");
            }
        } else {
            nbt.remove("jobChangeId");
            nbt.remove("jobChangeRoute");
            nbt.remove("jobChangeForm");
            nbt.remove("jobChangeLevel");
            nbt.remove("jobChangePayment");
        }
    }
}
