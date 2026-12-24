package net.jackcooper.shapeShifterCurseAddon.evolution;

import net.jackcooper.shapeShifterCurseAddon.ability.OrcafisIncubation;
import net.jackcooper.shapeShifterCurseAddon.forms.OrcafisBabyForm;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import net.jackcooper.shapeShifterCurseAddon.item.RegAddonItems;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.onixary.shapeShifterCurseFabric.ShapeShifterCurseFabric;
import net.onixary.shapeShifterCurseFabric.data.StaticParams;
import net.onixary.shapeShifterCurseFabric.player_form.IForm;
import net.onixary.shapeShifterCurseFabric.player_form.RegPlayerForms;
import net.onixary.shapeShifterCurseFabric.player_form.utils.RegPlayerFormComponent;
import net.onixary.shapeShifterCurseFabric.player_form.utils.TransformManager;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import net.jackcooper.shapeShifterCurseAddon.compat.TransformSessionCleanup;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdMigration;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.onixary.shapeShifterCurseFabric.player_form.utils.FormUtils;

/**
 * SSCA 进化加点系统的服务端校验、经验累计、存档迁移与转职结算。
 */
public final class EvolutionManager {
    private EvolutionManager() {
    }

    public static EvolutionComponent get(ServerPlayerEntity player) {
        return RegEvolutionComponent.EVOLUTION.get(player);
    }

    public static void sync(ServerPlayerEntity player) {
        EvolutionTalents.reconcilePowers(player, get(player));
        RegEvolutionComponent.EVOLUTION.sync(player);
    }

    /**
     * 进化形态继续进化的门控：当前形态若是某条进化路线的起点形态，
     * 内置路线须已确认最终形态。旧数据包仍按各自的自动分支条件判断。
     *
     * <p>当前形态不是任何路线的起点形态时恒为 true（不施加门控）。</p>
     */
    public static boolean canUpgradeFoxEvolve(ServerPlayerEntity player) {
        return canEvolveTo(player, null);
    }

    public static boolean canEvolveTo(ServerPlayerEntity player, Identifier targetForm) {
        IForm nowForm = RegPlayerFormComponent.PLAYER_FORM.get(player).nowForm;
        Identifier nowFormId = (nowForm == null) ? null : nowForm.getFormID();
        EvolutionRoute route = EvolutionRegistry.INSTANCE.getRouteByStartForm(nowFormId);
        if (route == null) {
            // Missing configuration must not turn an existing evolution gate into a free upgrade.
            return !get(player).isOnSscaRoute()
                    && !FormIdentifiers.UPGRADE_FAMILIAR_FOX.equals(nowFormId)
                    && !FormIdentifiers.UPGRADE_AXOLOTL.equals(nowFormId)
                    && !FormIdentifiers.UPGRADE_SNOW_FOX.equals(nowFormId)
                    && !FormIdentifiers.UPGRADE_BAT.equals(nowFormId)
                    && !FormIdentifiers.UPGRADE_OCELOT.equals(nowFormId)
                    && !FormIdentifiers.UPGRADE_ANUBIS_WOLF.equals(nowFormId)
                    && !FormIdentifiers.UPGRADE_SIKA_DEER.equals(nowFormId)
                    && !FormIdentifiers.UPGRADE_SPIDER.equals(nowFormId)
                    && !FormIdentifiers.ORCAFIS_BABY.equals(nowFormId);
        }
        EvolutionComponent comp = get(player);
        if (!route.routeId.equals(comp.getRoute()) || comp.isJobChanging()) {
            return false;
        }
        if (route.branchChoiceLevel > 0) {
            EvolutionRoute.Branch chosen = route.branches.get(comp.getBranch());
            return chosen != null && !chosen.previewOnly() && comp.hasBranchAccess(route.branchChoiceLevel)
                    && (targetForm == null || chosen.spForm.equals(targetForm));
        }
        List<String> branchNodes = route.getBranchNodeIds();
        if (branchNodes.isEmpty()) {
            return true;
        }
        for (String bn : branchNodes) {
            if (!comp.isUnlocked(bn)) {
                return false;
            }
        }
        return true;
    }

    /** 发点等级里程碑默认值（route JSON 未配置 level_milestones 时回退）。 */
    private static final int[] LEVEL_MILESTONES = {5, 10, 15, 20, 30, 40, 45};

    /** 灵能宝珠转职代价：需 ≥ 该点数才能转职，且转职倒退该数量个里程碑档。 */
    public static final int JOB_CHANGE_COST = 3;

    /** 仅关联玩家已经处于的起点形态；换路线必须使用正常转职流程。 */
    public static void selectRoute(ServerPlayerEntity player, String routeId) {
        EvolutionComponent comp = get(player);
        EvolutionRoute route = EvolutionRegistry.INSTANCE.getRoute(routeId);
        IForm currentForm = RegPlayerFormComponent.PLAYER_FORM.get(player).nowForm;
        if (route == null || !route.enabled || route.startForm == null || comp.isOnSscaRoute()
                || comp.isJobChanging() || currentForm == null || !route.startForm.equals(currentForm.getFormID())) {
            return;
        }
        comp.setRoute(route.routeId);
        if (route.getBaseNodeId() != null) comp.unlock(route.getBaseNodeId());
        checkAndMigrate(player);
        sync(player);
    }

    /** 该形态 id 是否为某条「已开放」进化路线的起点形态（可在开局选形态界面进入）。 */
    private static boolean isStartFormAllowed(Identifier formId) {
        EvolutionRoute route = EvolutionRegistry.INSTANCE.getRouteByStartForm(formId);
        return route != null && route.enabled;
    }

    /**
     * 游戏开局直接走 SSCA 进化路线：玩家在 StartBook 界面选定一个 SSCA 形态后调用。
     *
     * <p>仅允许尚未启用 mod（{@code ORIGINAL_BEFORE_ENABLE}）的玩家进入，与本体「翻开幻形者之书」对称。
     * 流程：设置进化路线并解锁初始节点 → 触发启用 mod 语义 → 带黑屏淡入淡出动画变身到目标形态，
     * 动画期间定身（STUN），完成时播放升级音效。</p>
     *
     * @param formIdStr 目标 SSCA 起点形态 ID 字符串
     */
    public static void startSscaRoute(ServerPlayerEntity player, String formIdStr) {
        if (OrcafisIncubation.active(player) || !RegPlayerForms.ORIGINAL_BEFORE_ENABLE.isPlayerForm(player)
                || get(player).isOnSscaRoute() || get(player).isJobChanging()
                || RegPlayerFormComponent.PLAYER_FORM.get(player).transformTargetForm != null) {
            return;
        }
        Identifier formId = Identifier.tryParse(formIdStr);
        if (formId == null || !isStartFormAllowed(formId)) {
            return;
        }
        IForm targetForm = RegPlayerForms.getPlayerForm(formId);
        if (targetForm == null || !FormUtils.isFormCanUse(player, targetForm)) {
            return;
        }
        EvolutionRoute route = EvolutionRegistry.INSTANCE.getRouteByStartForm(formId);
        // 设置进化路线并解锁初始节点（独立于变身动画）
        EvolutionComponent comp = get(player);
        comp.setRoute(route.routeId);
        comp.setRouteStartForm(route.startForm.toString());
        if (route.getBaseNodeId() != null) {
            comp.unlock(route.getBaseNodeId());
        }
        comp.markMigrated();
        sync(player);
        if (!beginTransformation(player, targetForm)) {
            comp.reset();
            sync(player);
        }
    }

    public static boolean canIncubate(ServerPlayerEntity player) {
        IForm baby = RegPlayerForms.getPlayerForm(FormIdentifiers.ORCAFIS_BABY);
        return isStartFormAllowed(FormIdentifiers.ORCAFIS_BABY) && baby != null && FormUtils.isFormCanUse(player, baby);
    }

    public static boolean hatchGuardedOrcafis(ServerPlayerEntity player) {
        if (!OrcafisIncubation.hatching(player) || !OrcafisIncubation.allowedForm(player) || !canIncubate(player))
            return false;
        return beginTransformation(player, RegPlayerForms.getPlayerForm(FormIdentifiers.ORCAFIS_BABY));
    }

    public static void completeGuardedHatch(ServerPlayerEntity player) {
        if (!OrcafisIncubation.hatching(player) || !OrcafisBabyForm.is(player)) return;
        EvolutionRoute route = EvolutionRegistry.INSTANCE.getRouteByStartForm(FormIdentifiers.ORCAFIS_BABY);
        if (route == null) return;
        // Keep existing experience. Rebuild points and talents only after SSC installs the calf form.
        switchRoute(get(player), route);
        sync(player);
    }

    private static boolean beginTransformation(ServerPlayerEntity player, IForm targetForm) {
        boolean unbound = RegPlayerForms.ORIGINAL_BEFORE_ENABLE.isPlayerForm(player);
        var server = player.getServer();
        var playerId = player.getUuid();
        boolean accepted = TransformManager.startTransform(player, targetForm, data -> {
            ServerPlayerEntity online = server == null ? null : server.getPlayerManager().getPlayer(playerId);
            if (online != null) online.getWorld().playSound(null, online.getX(), online.getY(), online.getZ(),
                    SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 1.0F, 1.0F);
        });
        if (!accepted) return false;
        if (unbound) ShapeShifterCurseFabric.ON_ENABLE_MOD.trigger(player);
        // An immediate transformation has no animation to immobilize the player for.
        if (RegPlayerFormComponent.PLAYER_FORM.get(player).transformTargetForm != null) {
            int fxDuration = StaticParams.TRANSFORM_FX_DURATION_IN + StaticParams.TRANSFORM_FX_DURATION_OUT;
            player.addStatusEffect(new StatusEffectInstance(SscAddon.STUN, fxDuration, 0, false, false, false));
        }
        return true;
    }

    /** 分支元数据只接受当前路线已解锁的分支。 */
    public static void selectBranch(ServerPlayerEntity player, String branchId) {
        EvolutionComponent comp = get(player);
        EvolutionRoute route = currentRoute(player);
        if (route == null || route.branchChoiceLevel > 0 || comp.isJobChanging()) return;
        EvolutionRoute.Branch branch = route.branches.get(branchId);
        if (branch == null || branch.requiresNodes.stream().anyMatch(id -> !comp.isUnlocked(id))) return;
        if (route.nodes.stream().anyMatch(node -> branchId.equals(node.branch) && !comp.isUnlocked(node.id))) return;
        comp.setBranch(branchId);
        sync(player);
    }

    /**
     * 请求解锁一个天赋节点：校验节点合法、未解锁、非自动节点、前置满足（AND）、点数足够，
     * 创造模式只免除点数与分支等级要求，不改经验与已发放的里程碑。
     */
    public static boolean tryUnlock(ServerPlayerEntity player, String nodeId) {
        return tryUnlock(player, nodeId, true);
    }

    private static boolean tryUnlock(ServerPlayerEntity player, String nodeId, boolean synchronize) {
        if (nodeId == null || nodeId.isEmpty()) {
            return false;
        }
        EvolutionComponent comp = get(player);
        if (!comp.isOnSscaRoute() || comp.isJobChanging()) {
            return false;
        }
        EvolutionRoute route = currentRoute(player);
        EvolutionNode node = (route == null) ? null : route.getNode(nodeId);
        boolean creative = player.isCreative();
        if (node == null || node.cost < 0 || node.autoUnlock || route.isUnlocked(comp, node)
                || !route.canChoose(comp, node, creative)) {
            return false;
        }
        if (!EvolutionSelection.prerequisitesMet(comp, route.purchasePrerequisites(node), Set.of())) {
            return false;
        }
        if (!comp.spendPoints(node.pointCost(creative))) {
            return false;
        }
        comp.unlock(nodeId);
        if (route.isBranchChoice(node)) comp.setBranch(node.branch, creative);
        if (synchronize) sync(player);
        return true;
    }

    /** 前置语义：节点无前置，或前置中【全部】已解锁才满足（AND）。 */
    private static boolean prereqsMet(EvolutionComponent comp, EvolutionNode node) {
        return EvolutionSelection.prerequisitesMet(comp, node, Set.of());
    }

    /**
     * 服务端每 tick 调用：当前形态为某路线起点形态时自动进入该路线并解锁初始节点；
     * 按 route 的经验等级里程碑发放点数，到达 route 的自动分支等级时解锁满足前置的分支节点；
     * 离开起点形态则重置进度。仅对已走 SSCA 路线的玩家生效。
     */
    public static void tickPlayer(ServerPlayerEntity player) {
        // The egg component commits the new route after the form changes, including on reload.
        if (OrcafisIncubation.hatching(player)) return;
        EvolutionComponent comp = get(player);
        EvolutionTalents.reconcilePowers(player, comp);
        // 仅处理已移除的两个旧起点。缺失的数据包路线仍然保留进度。
        if (RegPlayerForms.ORIGINAL_BEFORE_ENABLE.isPlayerForm(player)) {
            if (FormIdMigration.removedEvolution(comp.getRouteStartForm())) {
                int refund = Math.min(comp.getExp(), EvolutionComponent.MAX_INVESTED_XP);
                if (comp.isJobChanging()) cancelJobChange(player);
                comp.reset();
                if (refund > 0) player.addExperience(refund);
                sync(player);
                return;
            }
            if (comp.isJobChanging() && FormIdMigration.removedEvolution(comp.getJobChangeForm())) {
                // 旧存档可能恰好在转职动画切换形态后、事务结算前保存。
                EvolutionRoute previous = EvolutionRegistry.INSTANCE.getRoute(comp.getRoute());
                if (previous != null && previous.startForm != null) {
                    IForm original = RegPlayerForms.getPlayerForm(previous.startForm);
                    if (original != null) FormUtils._setForm(player, original);
                }
                cancelJobChange(player);
                return;
            }
        }
        // 转职（灵能宝珠）变身演出期间豁免：避免 nowForm 已切新形态但 route 未切时被下方「离开起点形态即重置」误清空。
        if (comp.isJobChanging()) {
            tickJobChange(player);
            return;
        }
        IForm nowForm = RegPlayerFormComponent.PLAYER_FORM.get(player).nowForm;
        Identifier nowFormId = (nowForm == null) ? null : nowForm.getFormID();

        // 成为「某进化路线的起点形态」即自动进入该 SSCA 路线并解锁初始节点
        //（覆盖开局之书 / 指令等所有途径）；放在 isOnSscaRoute 早退之前以便首次自动设路线。
        EvolutionRoute enterRoute = EvolutionRegistry.INSTANCE.getRouteByStartForm(nowFormId);
        if (enterRoute != null && (!comp.isOnSscaRoute() || enterRoute.routeId.equals(comp.getRoute()))) {
            boolean autoChanged = false;
            if (!comp.isOnSscaRoute()) {
                comp.setRoute(enterRoute.routeId);
                autoChanged = true;
            }
            String baseId = enterRoute.getBaseNodeId();
            if (baseId != null && !comp.isUnlocked(baseId)) {
                comp.unlock(baseId);
                autoChanged = true;
            }
            if (!comp.hasStarted()) {
                comp.markStarted();
                autoChanged = true;
            }
            if (autoChanged) {
                sync(player);
            }
        }

        if (!comp.isOnSscaRoute()) {
            return;
        }

        EvolutionRoute route = EvolutionRegistry.INSTANCE.getRoute(comp.getRoute());
        if (!comp.hasStarted() && !comp.getRouteStartForm().isEmpty() && nowFormId != null
                && !nowFormId.toString().equals(comp.getRouteStartForm())
                && (route == null || !nowFormId.equals(route.startForm))
                && RegPlayerFormComponent.PLAYER_FORM.get(player).transformTargetForm == null) {
            // Initial entry was interrupted before reaching its form. Do not strand the book.
            comp.reset();
            sync(player);
            return;
        }
        // Only a real form change can reset progress, never a missing or edited route.
        String rememberedForm = comp.getRouteStartForm();
        if (rememberedForm.isEmpty() && route != null && route.startForm != null
                && route.startForm.equals(nowFormId)) {
            comp.setRouteStartForm(route.startForm.toString());
            rememberedForm = comp.getRouteStartForm();
        }
        if (comp.hasStarted() && nowFormId != null && !rememberedForm.isEmpty()
                && !rememberedForm.equals(nowFormId.toString())) {
            comp.reset();
            sync(player);
            return;
        }
        if (route == null || route.startForm == null) return;
        boolean onOwnStartForm = route != null && route.startForm != null
                && route.startForm.equals(nowFormId);

        // 离开自己路线的起点形态（变成其它形态）→ 重置进度。
        // 用 started 标志避免变身动画期间（route 已设但尚未变成起点形态）误重置。
        if (!onOwnStartForm) return; // A changed start_form requires an explicit migration.

        checkAndMigrate(player);

        // 性能优化：XP 里程碑 / 自动分支解锁检查降频到每 20t（XP 变化低频，升级解锁最多晚 1s，肉眼不可察）。
        // 上方「自动进入路线 / 离开起点形态重置」保持每 tick 即时响应变身，不受此节流影响。
        if (player.age % 20 != 0) {
            return;
        }
        if (applyLevelRewards(comp, route)) sync(player);
    }

    public static boolean investExperience(ServerPlayerEntity player, String expectedRoute, int expectedExp, int amount) {
        EvolutionComponent comp = get(player);
        EvolutionRoute route = currentRoute(player);
        if (route == null || !route.routeId.equals(expectedRoute) || comp.isJobChanging()
                || !comp.hasStarted() || amount <= 0) return false;
        checkAndMigrate(player);
        if (comp.getExp() != expectedExp || amount > EvolutionExperience.available(player, comp)
                || !EvolutionExperience.spend(player, amount)) return false;
        comp.addExp(amount);
        applyLevelRewards(comp, route);
        sync(player);
        return true;
    }

    private static boolean applyLevelRewards(EvolutionComponent comp, EvolutionRoute route) {
        int level = comp.getEvoLevel();
        boolean changed = grantMilestonePoints(comp, route, level);
        int autoBranchLevel = (route != null) ? route.autoBranchLevel : 50;
        boolean unlocked;
        do {
            unlocked = false;
            for (EvolutionNode node : route.nodes) {
                if (node.autoUnlock && (node.branch.isEmpty() || autoBranchLevel > 0 && level >= autoBranchLevel)
                        && !comp.isUnlocked(node.id) && prereqsMet(comp, node)) {
                    comp.unlock(node.id);
                    changed = unlocked = true;
                }
            }
        } while (unlocked);
        return changed;
    }

    /** 管理指令：把目标玩家进化路线设为全解锁。 */
    public static void unlockAll(ServerPlayerEntity player) {
        get(player).setUnlockAll(true);
        sync(player);
    }

    /** 管理指令：重置目标玩家全部进化数据。 */
    public static boolean reset(ServerPlayerEntity player) {
        EvolutionComponent comp = get(player);
        // SSC owns the animation callback. Never clear its payment while it can still change form.
        if (comp.isJobAnimationActive() || RegPlayerFormComponent.PLAYER_FORM.get(player).transformTargetForm != null)
            return false;
        if (comp.isJobChanging()) cancelJobChange(player);
        comp.reset();
        sync(player);
        return true;
    }

    /** 按当前进化等级发放未发过的里程碑升级点，返回是否有变化。 */
    private static boolean grantMilestonePoints(EvolutionComponent comp, EvolutionRoute route, int evoLevel) {
        int[] milestones = route != null ? route.getLevelMilestones() : LEVEL_MILESTONES;
        boolean changed = false;
        for (int milestone : milestones) {
            if (evoLevel >= milestone && !comp.hasGrantedLevel(milestone)) {
                // Old saves could have both free endpoints and a non-binding branch preference.
                if (route != null && milestone == route.branchChoiceLevel) comp.clearLegacyBranches(route);
                comp.markGrantedLevel(milestone);
                comp.addPoints(1);
                changed = true;
            }
        }
        return changed;
    }

    private static EvolutionRoute currentRoute(ServerPlayerEntity player) {
        EvolutionComponent comp = get(player);
        EvolutionRoute route = EvolutionRegistry.INSTANCE.getRoute(comp.getRoute());
        IForm form = RegPlayerFormComponent.PLAYER_FORM.get(player).nowForm;
        return route != null && form != null && form.getFormID().equals(route.startForm) ? route : null;
    }

    public static int tryUnlockBatch(ServerPlayerEntity player, Collection<String> requested) {
        EvolutionComponent comp = get(player);
        if (comp.isJobChanging()) return 0;
        int unlocked = 0;
        try {
            for (String id : EvolutionSelection.resolve(currentRoute(player), comp, requested, player.isCreative())) {
                if (tryUnlock(player, id, false)) unlocked++;
            }
            return unlocked;
        } finally {
            // Preserve the successfully applied state even if a later validation fails unexpectedly.
            if (unlocked > 0) sync(player);
        }
    }

    /**
     * 灵能宝珠转职：从当前进化起点形态转职到另一个进化起点形态。
     * 校验：当前形态与路线一致，目标路线开放，已获得的里程碑点数（含已使用）≥ {@link #JOB_CHANGE_COST}。
     * 通过则置转职标志并带动画变身，变身完成回调里倒退里程碑、扣点、切换到新路线。
     */
    public static void startJobChange(ServerPlayerEntity player, String targetFormIdStr) {
        startJobChange(player, targetFormIdStr, ItemStack.EMPTY);
    }

    /** Only the egg's server-side use may substitute the egg for the orb. */
    public static void hatchOrcafis(ServerPlayerEntity player, ItemStack egg) {
        if (egg.isOf(RegAddonItems.ORCAFIS_EGG) && player.isTouchingWater()) {
            startJobChange(player, FormIdentifiers.ORCAFIS_BABY.toString(), egg);
        }
    }

    private static void startJobChange(ServerPlayerEntity player, String targetFormIdStr, ItemStack egg) {
        IForm nowForm = RegPlayerFormComponent.PLAYER_FORM.get(player).nowForm;
        Identifier nowFormId = (nowForm == null) ? null : nowForm.getFormID();
        EvolutionRoute curRoute = EvolutionRegistry.INSTANCE.getRouteByStartForm(nowFormId);
        if (curRoute == null) {
            return; // 当前不是进化起点形态（道具侧已拦，双保险）
        }
        Identifier targetFormId = Identifier.tryParse(targetFormIdStr);
        if (targetFormId == null || targetFormId.equals(nowFormId)) {
            return; // 不能转职到当前形态自身
        }
        EvolutionRoute targetRoute = EvolutionRegistry.INSTANCE.getRouteByStartForm(targetFormId);
        if (targetRoute == null || !targetRoute.enabled) {
            player.sendMessage(Text.translatable("message.ssc_addon.job_change.fail.invalid_target").formatted(Formatting.RED), true);
            return;
        }
        EvolutionComponent comp = get(player);
        if (comp.isJobChanging() || !curRoute.routeId.equals(comp.getRoute())
                || RegPlayerFormComponent.PLAYER_FORM.get(player).transformTargetForm != null) {
            return; // 正在转职中，忽略重复请求
        }
        checkAndMigrate(player);
        // 门槛按「总进化点数（已用 + 未用）」判定，即已获得的里程碑点数总量
        if (comp.getGrantedLevelCount() < JOB_CHANGE_COST) {
            player.sendMessage(Text.translatable("message.ssc_addon.job_change.fail.not_enough_points", JOB_CHANGE_COST).formatted(Formatting.RED), true);
            player.getWorld().playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.BLOCK_FIRE_EXTINGUISH, SoundCategory.PLAYERS, 1.0F, 1.0F);
            return;
        }
        IForm targetForm = RegPlayerForms.getPlayerForm(targetFormId);
        if (targetForm == null || !FormUtils.isFormCanUse(player, targetForm)) {
            return;
        }
        ItemStack payment = ItemStack.EMPTY;
        if (!player.getAbilities().creativeMode) payment = egg.isEmpty() ? takeOnePsionicOrb(player) : egg.split(1);
        if (!player.getAbilities().creativeMode && payment.isEmpty()) return;
        int[] milestones = curRoute.getOrdinaryMilestones();
        int crossed = 0;
        for (int milestone : milestones) if (comp.getEvoLevel() >= milestone) crossed++;
        int remaining = Math.max(0, crossed - JOB_CHANGE_COST);
        int targetLevel = remaining == 0 ? 0 : milestones[remaining - 1];
        comp.beginJobChange(targetRoute.routeId, targetRoute.startForm.toString(), targetLevel, payment);
        sync(player);
        resumeJobChange(player);
    }

    private static void tickJobChange(ServerPlayerEntity player) {
        EvolutionComponent comp = get(player);
        if (comp.isJobAnimationActive()) {
            IForm requested = RegPlayerFormComponent.PLAYER_FORM.get(player).transformTargetForm;
            EvolutionRoute target = EvolutionRegistry.INSTANCE.getRoute(comp.getJobChangeRoute());
            if (requested != null && !comp.getJobChangeForm().isEmpty()
                    && !requested.getFormID().toString().equals(comp.getJobChangeForm())) {
                cancelJobChange(player);
                return;
            }
            if (!matchesJobTarget(comp, target)) {
                handleUnavailableJobTarget(player);
                return;
            }
            if (requested != null && !requested.getFormID().equals(target.startForm)) {
                cancelJobChange(player);
                return;
            }
            if (comp.tickJobAnimation()) return;
        }
        resumeJobChange(player);
    }

    /** 重载后已到目标形态则结算；仍在旧起点则恢复演出，不再次扣宝珠。 */
    private static void resumeJobChange(ServerPlayerEntity player) {
        EvolutionComponent comp = get(player);
        EvolutionRoute target = EvolutionRegistry.INSTANCE.getRoute(comp.getJobChangeRoute());
        IForm current = RegPlayerFormComponent.PLAYER_FORM.get(player).nowForm;
        if (!matchesJobTarget(comp, target)) {
            handleUnavailableJobTarget(player);
            return;
        }
        if (current == null) {
            cancelJobChange(player);
            return;
        }
        if (target.startForm.equals(current.getFormID())) {
            completeJobChange(player, comp.getJobChangeId());
            return;
        }
        EvolutionRoute source = currentRoute(player);
        IForm targetForm = RegPlayerForms.getPlayerForm(target.startForm);
        if (source == null || targetForm == null) {
            cancelJobChange(player);
            return;
        }
        int duration = StaticParams.TRANSFORM_FX_DURATION_IN + StaticParams.TRANSFORM_FX_DURATION_OUT;
        String transaction = comp.getJobChangeId();
        var server = player.getServer();
        var playerId = player.getUuid();
        // 按 UUID 找当前在线实体，事务 id 防止旧连接回调结算下一次转职。
        comp.startJobAnimation(duration + 20);
        boolean accepted = TransformManager.startTransform(player, targetForm, data -> {
            if (server == null) return;
            ServerPlayerEntity online = server.getPlayerManager().getPlayer(playerId);
            if (online != null) completeJobChange(online, transaction);
        });
        if (!accepted) {
            cancelJobChange(player);
        } else if (comp.isJobChanging()) {
            player.addStatusEffect(new StatusEffectInstance(SscAddon.STUN, duration, 0, false, false, false));
        }
    }

    private static boolean matchesJobTarget(EvolutionComponent comp, EvolutionRoute target) {
        return target != null && target.startForm != null && (comp.getJobChangeForm().isEmpty()
                || comp.getJobChangeForm().equals(target.startForm.toString()));
    }

    private static void handleUnavailableJobTarget(ServerPlayerEntity player) {
        EvolutionComponent comp = get(player);
        IForm current = RegPlayerFormComponent.PLAYER_FORM.get(player).nowForm;
        if (current != null && current.getFormID().toString().equals(comp.getJobChangeForm())) {
            // Already crossed the animation midpoint: preserve the paid transaction until the route
            // returns, or an administrator explicitly resets it. Never erase the old progression.
            TransformSessionCleanup.cancelExpected(player,
                    Identifier.tryParse(comp.getJobChangeForm()));
            if (comp.isJobAnimationActive()) {
                comp.stopJobAnimation();
                sync(player);
                player.sendMessage(Text.translatable("message.ssc_addon.job_change.route_unavailable"), false);
            }
        } else cancelJobChange(player);
    }

    /** 唯一结算入口：事务 id 和实际形态都一致才可扣等级并切换技能树。 */
    private static void completeJobChange(ServerPlayerEntity player, String transaction) {
        EvolutionComponent comp = get(player);
        if (!comp.isJobChanging() || !comp.getJobChangeId().equals(transaction)) return;
        EvolutionRoute targetRoute = EvolutionRegistry.INSTANCE.getRoute(comp.getJobChangeRoute());
        IForm current = RegPlayerFormComponent.PLAYER_FORM.get(player).nowForm;
        if (!matchesJobTarget(comp, targetRoute) || current == null || !current.getFormID().equals(targetRoute.startForm)) return;
        comp.setExp(EvolutionComponent.levelToTotalExp(comp.getJobChangeLevel()) * 2);
        switchRoute(comp, targetRoute);
        comp.clearJobChange();
        sync(player);
        player.sendMessage(Text.translatable("message.ssc_addon.job_change.success").formatted(Formatting.GREEN, Formatting.BOLD), false);
        player.getWorld().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 1.0F, 1.0F);
    }

    private static void switchRoute(EvolutionComponent comp, EvolutionRoute targetRoute) {
        comp.setRoute(targetRoute.routeId);
        comp.setRouteStartForm(targetRoute.startForm.toString());
        comp.setBranch("");
        comp.clearUnlockedNodes();
        if (targetRoute.getBaseNodeId() != null) {
            comp.unlock(targetRoute.getBaseNodeId());
        }
        // 按当前进化等级，用新路线里程碑重发点
        comp.clearGrantedLevels();
        comp.setPoints(0);
        grantMilestonePoints(comp, targetRoute, comp.getEvoLevel());
        comp.markStarted();
        comp.markMigrated();
    }

    private static void cancelJobChange(ServerPlayerEntity player) {
        EvolutionComponent comp = get(player);
        ItemStack refund = comp.getJobChangePayment();
        TransformSessionCleanup.cancelExpected(player,
                Identifier.tryParse(comp.getJobChangeForm()));
        comp.clearJobChange();
        sync(player);
        if (!refund.isEmpty()) player.getInventory().offerOrDrop(refund);
    }

    /**
     * 在累计新经验前核对旧存档，兼容曾被旧版误标 migrated 的低等级数据。
     * 只补足里程碑证明的等级，不修改已有点数或节点，也不降低有效的新机制经验。
     */
    public static void checkAndMigrate(ServerPlayerEntity player) {
        EvolutionComponent comp = get(player);
        if (comp.hasMigrated() || !comp.isOnSscaRoute() || comp.isJobChanging()) {
            return;
        }
        EvolutionRoute route = EvolutionRegistry.INSTANCE.getRoute(comp.getRoute());
        if (route == null) return;
        int[] milestones = route.getOrdinaryMilestones();
        // 按玩家当前拥有的进化点数总量（= 已发里程碑数，含已使用过的）反推进化等级；
        // 例：已获得 5 个点（无论花没花）→ 定到第 5 个里程碑（30 级）。points / 已解锁节点保持不变。
        int totalPoints = comp.getGrantedLevelCount();
        int level;
        if (totalPoints <= 0) {
            level = 0;
        } else if (totalPoints >= milestones.length) {
            level = EvolutionComponent.EVO_LEVEL_CAP;
        } else {
            level = milestones[totalPoints - 1];
        }
        // 已有里程碑证明至少达到过对应等级；少量新经验不能让旧数据跳过迁移。
        int floor = totalPoints <= 0 ? 0 : milestones[Math.min(totalPoints, milestones.length) - 1];
        boolean restored = totalPoints > 0 && (comp.getExp() == 0 || comp.getEvoLevel() < floor);
        if (restored) comp.setExp(Math.max(comp.getExp(), EvolutionComponent.levelToTotalExp(level) * 2));
        comp.markMigrated();
        sync(player);
        if (restored) player.sendMessage(Text.translatable("message.ssc_addon.evolution.migrated", comp.getEvoLevel()).formatted(Formatting.GOLD), false);
    }

    /** 保存实际扣下的宝珠及其 NBT，转职被拒绝时可原样退还。 */
    private static ItemStack takeOnePsionicOrb(ServerPlayerEntity player) {
        if (player.getMainHandStack().isOf(SscAddon.PSIONIC_ORB)) {
            return player.getMainHandStack().split(1);
        }
        if (player.getOffHandStack().isOf(SscAddon.PSIONIC_ORB)) {
            return player.getOffHandStack().split(1);
        }
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack s = player.getInventory().getStack(i);
            if (s.isOf(SscAddon.PSIONIC_ORB)) {
                return s.split(1);
            }
        }
        return ItemStack.EMPTY;
    }
}
