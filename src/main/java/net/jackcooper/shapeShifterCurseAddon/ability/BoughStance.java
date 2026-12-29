package net.jackcooper.shapeShifterCurseAddon.ability;

import net.jackcooper.shapeShifterCurseAddon.evolution.BoughTree;
import net.jackcooper.shapeShifterCurseAddon.evolution.EvolutionTalents;
import com.google.common.collect.MapMaker;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.jackcooper.shapeShifterCurseAddon.util.AbilityUseGuard;
import net.jackcooper.shapeShifterCurseAddon.forms.BoughForm;
import net.jackcooper.shapeShifterCurseAddon.forms.OrcafisBabyForm;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ShearsItem;
import net.minecraft.item.ToolItem;
import net.minecraft.registry.tag.ItemTags;
import net.jackcooper.shapeShifterCurseAddon.item.BoughTailWeaponItem;
import net.minecraft.entity.boss.dragon.EnderDragonPart;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.registry.RegistryKey;
import net.minecraft.world.World;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.MathHelper;
import net.jackcooper.shapeShifterCurseAddon.mixin.entity.BoughProjectileAccessor;
import net.jackcooper.shapeShifterCurseAddon.util.WhitelistUtils;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.TypeFilter;
import net.onixary.shapeShifterCurseFabric.player_form.utils.FormUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;

public final class BoughStance {
    public static final String POUNCE_COOLDOWN = "ssc_addon:bough_pounce";
    public static final String RISE_COOLDOWN = "ssc_addon:bough_rising_stride";
    public static final Identifier TOGGLE = new Identifier("ssc_addon", "bough_toggle");
    public static final Identifier STANCE_CHANGED = new Identifier("ssc_addon", "bough_stance_changed");
    public static final Identifier POUNCE_STEP = new Identifier("ssc_addon", "bough_pounce_step");
    public static final Identifier MISS = new Identifier("ssc_addon", "bough_tail_miss");
    public static final Identifier ANIMATE = new Identifier("ssc_addon", "bough_tail_attack");
    public static final Identifier ANIMATED_TRAIL = new Identifier("ssc_addon", "bough_animated_trail");
    public static final Identifier BLOCK_WORK = new Identifier("ssc_addon", "bough_block_work");
    public static final Identifier PARRY = new Identifier("ssc_addon", "bough_parry");
    public static final Identifier PARRY_HIT = new Identifier("ssc_addon", "bough_parry_hit");

    public static final Identifier HAND_SWING = new Identifier("ssc_addon", "bough_hand_swing");
    public static final int HAND_1 = 8, HAND_2 = 9, HAND_3 = 10;
    public static final int HAMMER_LEFT = 11, HAMMER_RIGHT = 12, HAMMER_SLAM = 13;
    public static final int POUNCE = 14;
    public static final int HAMMER_RECOVERY = 30, HAMMER_CONTACT = 12, SLAM_CONTACT = 14;

    public static boolean hammerSlash(int attack) {
        return attack == HAMMER_LEFT || attack == HAMMER_RIGHT;
    }

    private static final int RAPID_CLICK_GAP = 2;
    private static final int RAPID_HAND_ANIMATION_TICKS = 14;

    public static final int TAIL_BLOCK_FRONT = 4;
    public static final int TAIL_BLOCK_RIGHT = 5;
    public static final int TAIL_BLOCK_LEFT = 6;
    public static final int TAIL_BLOCK_BACK = 7;
    private static final int BLOCK_INTERVAL_TICKS = 6;
    private static final double WARNING_RANGE = 36;
    private static final TypeFilter<Entity, ProjectileEntity> PROJECTILES = TypeFilter.instanceOf(ProjectileEntity.class);

    public static final int CHARGE_TICKS = 30;
    // Earlier contact does not shorten the interval between attacks.
    public static final int TAIL_RECOVERY_TICKS = 20;
    private static final int POST_ATTACK_BLOCK_DELAY = 10;

    // Respawn reuses the numeric entity ID. Pending swings belong to this player's lifetime.
    private static final Map<PlayerEntity, CombatState> states = new MapMaker().weakKeys().makeMap();
    private static final class CombatState {
        final BoughStanceMovement movement = new BoughStanceMovement();
        int lastSwing = -1;
        int nextAttack;
        int nextHammerSwing;
        long nextBlock;
        Vec3d guardPos, previousGuardPos;
        Vec3d lastSearchStep;
        float lastSearchYaw;
        BoughProjectileParry parry;
        BoughParryRibbon ribbon;
        long lastCutTick = Long.MIN_VALUE;
        IntOpenHashSet seen, entered;
        boolean secondSlash;
        int lastHandClick = -100, quickIntervals, nextRapidAnimation;
        boolean secondHand;
        int pendingAttack, originalTarget;
        int impactStroke;
        float sweepPitch;
        long impactTick;
        RegistryKey<World> attackWorld;
        Entity impactTarget;
        float impactDamage;
        boolean impactLanded, hitEnemy;
        boolean refreshedThrust;
        ItemStack sword;
        boolean accessoryBlade;
        float swordCharge;
        List<? extends Entity> directTargets;
        boolean swordSwept;
    }

    private BoughStance() {}

    public static boolean isFeral(PlayerEntity player) {
        return BoughForm.isProne(player);
    }

    public static boolean mouthTool(ItemStack stack) {
        return !stack.isEmpty() && !BoughWeapons.isTailCompatible(stack)
                && (stack.getItem() instanceof ToolItem || stack.getItem() instanceof ShearsItem || stack.isIn(ItemTags.TOOLS));
    }

    public static void sendBlockWork(ServerPlayerEntity player) {
        if (!isFeral(player)) return;
        sendToObservers(player, true);
    }

    private static void sendToObservers(ServerPlayerEntity player, boolean includeMiner) {
        // Observers may receive the equipment change first, especially for the last block.
        PacketByteBuf out = PacketByteBufs.create();
        out.writeVarInt(player.getId());
        out.writeVarInt(Item.getRawId(player.getMainHandStack().getItem()));
        for (ServerPlayerEntity viewer : PlayerLookup.tracking(player)) {
            if (viewer != player && ServerPlayNetworking.canSend(viewer, BLOCK_WORK)) {
                ServerPlayNetworking.send(viewer, BLOCK_WORK, out);
            }
        }
        if (includeMiner && ServerPlayNetworking.canSend(player, BLOCK_WORK)) ServerPlayNetworking.send(player, BLOCK_WORK, out);
    }

    public static boolean hasTailAttack(PlayerEntity player) {
        return isFeral(player) && (player.getMainHandStack().isEmpty() || BoughWeapons.isTailCompatible(player.getMainHandStack())
                || !BoughTailWeaponItem.equipped(player).isEmpty());
    }

    public static boolean isBough(PlayerEntity player) {
        var form = FormUtils.getPlayerForm(player);
        return form != null && BoughForm.ID.equals(form.getFormID());
    }

    public interface GuardWorld {
        Guards ssca$boughGuards();
    }

    public static final class Guards {
        final List<ServerPlayerEntity> players = new ArrayList<>();
        final List<ProjectileEntity> nearby = new ArrayList<>();
        final List<ProjectileEntity> launches = new ArrayList<>();
        final List<ServerPlayerEntity> swinging = new ArrayList<>();
        final RibbonTriangle ribbonTriangle = new RibbonTriangle();
        final IntOpenHashSet reserved = new IntOpenHashSet();
        int loadedProjectiles;
    }

    public static void updateDefender(ServerWorld world, ServerPlayerEntity player, boolean prone) {
        Guards guards = ((GuardWorld)world).ssca$boughGuards();
        var defenders = guards.players;
        if (!prone) {
            // Respawn can reuse an entity ID. Remove only the old instance.
            defenders.removeIf(candidate -> candidate == player);
            guards.swinging.remove(player);
            CombatState state = states.get(player);
            if (state != null) {
                state.movement.clear(player);
                if (state.parry != null && state.parry.reachable) guards.reserved.remove(state.parry.targetId);
                state.parry = null;
                state.ribbon = null;
                state.guardPos = state.previousGuardPos = null;
                state.refreshedThrust = false;
                state.pendingAttack = 0;
                state.sword = null;
                if (state.seen != null) state.seen.clear();
            }
            return;
        }
        for (var defender : defenders) if (defender == player) return;
        CombatState state = state(player);
        state.guardPos = state.previousGuardPos = player.getPos();
        // Rebuild only on entry. The original world roster order resolves simultaneous, equal-distance hits.
        defenders.clear();
        for (var candidate : world.getPlayers()) {
            if (candidate == player || isFeral(candidate)) defenders.add(candidate);
        }
    }

    public static void register() {
        ServerTickEvents.START_WORLD_TICK.register(BoughStance::tickParries);
        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (entity instanceof ServerPlayerEntity player && isFeral(player)) updateDefender(world, player, true);
            else if (entity instanceof ProjectileEntity shot) {
                Guards guards = ((GuardWorld)world).ssca$boughGuards();
                guards.loadedProjectiles++;
                // A fast spear can cover the whole search area between two ordinary scans.
                if (!guards.players.isEmpty() && shot.age == 0 && BoughProjectileParry.fastLaunch(shot))
                    guards.launches.add(shot);
            }
        });
        ServerEntityEvents.ENTITY_UNLOAD.register((entity, world) -> {
            if (entity instanceof ServerPlayerEntity player) updateDefender(world, player, false);
            else if (entity instanceof ProjectileEntity) {
                Guards guards = ((GuardWorld)world).ssca$boughGuards();
                if (--guards.loadedProjectiles == 0) {
                    for (var defender : guards.players) {
                        CombatState state = states.get(defender);
                        if (state != null && state.parry != null && !state.parry.reachable) state.parry = null;
                    }
                }
            }
        });
        ServerPlayerEvents.COPY_FROM.register(BoughWoodFood::copyOnRespawn);
        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
            // Instant breaks have neither a held mining state nor vanilla crack updates.
            if (!(player instanceof ServerPlayerEntity miner)) return;
            if (OrcafisBabySkills.STATE.get(miner).miningArea) return;
            boolean bough = isFeral(miner) && mouthTool(miner.getMainHandStack());
            if (!bough && !OrcafisBabyForm.is(miner)) return;
            if (miner.isCreative() || state.calcBlockBreakingDelta(miner, world, pos) >= 1f)
                sendToObservers(miner, bough);
        });
        ServerPlayNetworking.registerGlobalReceiver(TOGGLE, (server, player, handler, buf, sender) ->
                server.execute(() -> {
                    if (!canAct(player) || !isBough(player)) return;
                    BoughForm.setProne(player, !isFeral(player));
                }));
        ServerPlayNetworking.registerGlobalReceiver(HAND_SWING, (server, player, handler, buf, sender) ->
                server.execute(() -> handSwing(player)));
        ServerPlayNetworking.registerGlobalReceiver(MISS, (server, player, handler, buf, sender) ->
                server.execute(() -> beginAttack(player, -1)));
        ServerTickEvents.END_WORLD_TICK.register(world -> {
            for (ServerPlayerEntity player : world.getPlayers()) {
                BoughFire.tick(player);
                CombatState state = states.get(player);
                if (state != null) state.movement.tick(player);
                if (state != null && state.guardPos != null) {
                    state.previousGuardPos = state.guardPos;
                    state.guardPos = player.getPos();
                }
                if (state == null || state.pendingAttack == 0) continue;
                if (!world.getRegistryKey().equals(state.attackWorld) || !canAct(player) || player.isSleeping()
                        || !isFeral(player) || !sameTailWeapon(player, state)) {
                    state.pendingAttack = 0;
                    state.sword = null;
                    continue;
                }
                if (world.getTime() < state.impactTick) continue;
                int attack = state.pendingAttack;
                state.pendingAttack = 0;
                state.impactStroke = attack;
                try {
                    BoughTailStrike.resolve(player, attack, state.originalTarget, state.sweepPitch);
                } finally {
                    state.impactStroke = 0;
                    state.sword = null;
                }
            }
        });
    }

    public static void stanceChanged(PlayerEntity player, boolean prone) {
        CombatState state = states.computeIfAbsent(player, ignored -> new CombatState());
        state.refreshedThrust = prone;
        state.nextAttack = 0;
        state.pendingAttack = 0;
        state.sword = null;
        state.secondSlash = state.secondHand = false;
        state.lastHandClick = -100;
        state.quickIntervals = state.nextRapidAnimation = 0;
        if (player instanceof ServerPlayerEntity serverPlayer) {
            state.movement.change(serverPlayer, prone);
            if (ServerPlayNetworking.canSend(serverPlayer, STANCE_CHANGED)) {
                var buf = PacketByteBufs.create();
                buf.writeBoolean(prone);
                ServerPlayNetworking.send(serverPlayer, STANCE_CHANGED, buf);
            }
        }
    }

    public static boolean hammerMounted(PlayerEntity player) {
        return BoughTailWeaponItem.isHammer(BoughTailWeaponItem.mounted(player));
    }

    public static int startRecovery(PlayerEntity player, boolean hammer) {
        int ready = player.age + (hammer ? HAMMER_RECOVERY : TAIL_RECOVERY_TICKS);
        if (hammer) states.computeIfAbsent(player, ignored -> new CombatState()).nextHammerSwing = ready;
        return ready;
    }

    public static boolean hammerRecovering(PlayerEntity player) {
        CombatState state = states.get(player);
        return state != null && player.age < state.nextHammerSwing && hammerMounted(player);
    }

    public static float chargeTicks(PlayerEntity player) {
        return hammerMounted(player) ? CHARGE_TICKS / 0.8f : CHARGE_TICKS;
    }

    public static boolean thrustReady(PlayerEntity player) {
        CombatState state = states.get(player);
        return state != null && state.refreshedThrust && hasTailAttack(player) && !hammerMounted(player);
    }

    public static void consumeThrust(PlayerEntity player) {
        CombatState state = states.get(player);
        if (state != null) state.refreshedThrust = false;
    }

    private static boolean sameTailWeapon(PlayerEntity player, CombatState state) {
        ItemStack belt = BoughTailWeaponItem.equipped(player);
        if (state.accessoryBlade) return !belt.isEmpty() && belt == state.sword;
        if (!belt.isEmpty()) return false;
        return state.sword == null ? player.getMainHandStack().isEmpty()
                : !state.sword.isEmpty() && state.sword == player.getMainHandStack();
    }

    private static CombatState state(ServerPlayerEntity player) {
        return states.computeIfAbsent(player, ignored -> new CombatState());
    }

    private static boolean canAct(ServerPlayerEntity player) {
        return player.isAlive() && !player.isSpectator() && !player.isUsingItem()
                && !AbilityUseGuard.blocked(player);
    }

    public static boolean isLocked(ServerPlayerEntity player) {
        CombatState state = state(player);
        return !canAct(player) || state.pendingAttack != 0 || state.lastSwing == player.age || player.age < state.nextAttack
                || state.parry != null && state.parry.reachable || state.lastCutTick == player.getWorld().getTime();
    }

    public static float impactDamage(PlayerEntity player, Entity target) {
        if (!(player instanceof ServerPlayerEntity serverPlayer)) return 0;
        CombatState state = states.get(serverPlayer);
        return state == null || state.impactTarget != target ? 0 : state.impactDamage;
    }

    public static void confirmImpact(ServerPlayerEntity player, Entity target) {
        CombatState state = states.get(player);
        if (state != null && state.impactTarget == target) state.impactLanded = true;
    }

    static boolean recordFirstEnemyHit(ServerPlayerEntity player) {
        CombatState state = state(player);
        if (state.hitEnemy) return false;
        state.hitEnemy = true;
        return true;
    }

    /** Only during the vanilla attack invoked at a belt blade's contact frame. */
    public static ItemStack contactAccessory(PlayerEntity player) {
        CombatState state = states.get(player);
        return state != null && state.impactTarget != null && state.accessoryBlade ? state.sword : null;
    }

    public static boolean piercingHammerContact(PlayerEntity player) {
        CombatState state = states.get(player);
        return state != null && state.impactTarget != null && hammerSlash(state.impactStroke);
    }

    public static float swordContactCharge(PlayerEntity player, float ordinaryCharge) {
        var state = states.get(player);
        return state != null && state.impactTarget != null && state.sword != null ? state.swordCharge : ordinaryCharge;
    }

    public static List<LivingEntity> swordSweepTargets(PlayerEntity player, List<LivingEntity> nearby) {
        var state = states.get(player);
        if (state == null || state.directTargets == null) return nearby;
        // The tail resolves every direct contact itself. Apply vanilla sword collateral only once per stroke.
        if (state.swordSwept || state.impactStroke == HAMMER_SLAM) return List.of();
        state.swordSwept = true;
        return nearby.stream().filter(target -> !state.directTargets.contains(target)
                && BoughTailStrike.canHitIndirectly(player, target)).toList();
    }

    static boolean hitAtContact(ServerPlayerEntity player, Entity target, float damage, List<? extends Entity> directTargets) {
        CombatState state = state(player);
        if (!sameTailWeapon(player, state)) return false;
        state.impactTarget = target;
        state.directTargets = state.sword != null ? directTargets : null;
        state.impactDamage = damage;
        state.impactLanded = false;
        try {
            player.attack(target);
            // Vanilla runs postHit for living targets and redirects dragon parts to their owner.
            if (state.impactLanded && state.sword != null && state.sword.getItem() instanceof BoughTailWeaponItem
                    && !(target instanceof LivingEntity)
                    && !(target instanceof EnderDragonPart) && !state.sword.isEmpty()) {
                BoughTailWeaponItem.wearOnHit(state.sword, player);
            }
            return state.impactLanded;
        } finally {
            state.impactTarget = null;
            state.directTargets = null;
            state.impactDamage = 0;
        }
    }

    public static void beginAttack(ServerPlayerEntity player, int targetId) {
        if (!hasTailAttack(player) || player.isSleeping() || isLocked(player) || hammerRecovering(player)) return;
        CombatState state = state(player);
        state.lastSwing = player.age;
        ((GuardWorld) player.getServerWorld()).ssca$boughGuards().swinging.remove(player);
        state.ribbon = null;
        // Only an unreachable warning swing can still be pending when an attack is accepted.
        state.parry = null;
        if (state.seen != null) state.seen.clear();
        long now = player.getWorld().getTime();
        ItemStack belt = BoughTailWeaponItem.equipped(player);
        state.accessoryBlade = !belt.isEmpty();
        ItemStack weapon = state.accessoryBlade ? belt : player.getMainHandStack();
        boolean hammer = BoughTailWeaponItem.isHammer(weapon);
        state.nextAttack = startRecovery(player, hammer);
        state.nextBlock = now + (state.nextAttack - player.age) + POST_ATTACK_BLOCK_DELAY;
        state.sword = weapon.isEmpty() ? null : weapon;
        state.swordCharge = player.getAttackCooldownProgress(0.5f);
        state.swordSwept = false;
        state.hitEnemy = false;
        int attack = hammer ? HAMMER_SLAM : 3;
        if (player.getAttackCooldownProgress(0) < 1f) {
            attack = hammer ? (state.secondSlash ? HAMMER_RIGHT : HAMMER_LEFT) : (state.secondSlash ? 2 : 1);
            state.secondSlash = !state.secondSlash;
            state.sweepPitch = BoughTailStrike.sweepPitch(player.getPitch());
        }
        state.refreshedThrust = false;
        state.pendingAttack = attack;
        state.originalTarget = targetId;
        state.attackWorld = player.getWorld().getRegistryKey();
        int windup = switch (attack) {
            case HAMMER_SLAM -> SLAM_CONTACT;
            case HAMMER_LEFT, HAMMER_RIGHT -> HAMMER_CONTACT;
            case 3 -> Math.round(BoughTailStrike.THRUST_CONTACT * 20f);
            default -> Math.round(BoughTailStrike.SLASH_CONTACT * 20f);
        };
        state.impactTick = now + windup;
        player.resetLastAttackedTicks();
        sendAnimation(player, attack);
    }

    public static boolean hasHandAttack(PlayerEntity player) {
        if (!player.getMainHandStack().isEmpty()) return false;
        return BoughForm.isStanding(player);
    }

    private static void handSwing(ServerPlayerEntity player) {
        if (!hasHandAttack(player) || !canAct(player) || player.isSleeping()) return;
        CombatState state = state(player);
        int gap = player.age - state.lastHandClick;
        if (gap <= 0) return;
        state.lastHandClick = player.age;
        state.quickIntervals = gap <= RAPID_CLICK_GAP ? Math.min(2, state.quickIntervals + 1) : 0;
        if (state.quickIntervals == 2) {
            if (player.age >= state.nextRapidAnimation) {
                sendAnimation(player, HAND_3);
                state.nextRapidAnimation = player.age + RAPID_HAND_ANIMATION_TICKS;
            }
        } else {
            sendAnimation(player, state.secondHand ? HAND_2 : HAND_1);
            state.secondHand = !state.secondHand;
            state.nextRapidAnimation = 0;
        }
    }

    static void sendAnimation(ServerPlayerEntity player, int attack) {
        PacketByteBuf out = PacketByteBufs.create();
        out.writeVarInt(player.getId());
        // Older clients read the ordinary stroke and pitch. Current clients also read the hammer variant.
        int stroke = switch (attack) {
            case HAMMER_LEFT -> 1;
            case HAMMER_RIGHT -> 2;
            case HAMMER_SLAM -> 3;
            default -> attack;
        };
        out.writeByte(stroke);
        if (stroke == 1 || stroke == 2) out.writeFloat(state(player).sweepPitch);
        if (stroke != attack) out.writeByte(attack);
        for (ServerPlayerEntity viewer : PlayerLookup.tracking(player)) {
            sendAnimation(viewer, out, attack);
        }
        sendAnimation(player, out, attack);
    }

    private static void sendAnimation(ServerPlayerEntity viewer, PacketByteBuf packet, int attack) {
        Identifier channel = (attack <= 3 || hammerSlash(attack)) && ServerPlayNetworking.canSend(viewer, ANIMATED_TRAIL) ? ANIMATED_TRAIL : ANIMATE;
        ServerPlayNetworking.send(viewer, channel, packet);
    }

    private static void tickParries(ServerWorld world) {
        Guards guards = ((GuardWorld) world).ssca$boughGuards();
        long now = world.getTime() + 1;
        for (int i = guards.swinging.size() - 1; i >= 0; i--) {
            ServerPlayerEntity player = guards.swinging.get(i);
            CombatState state = state(player);
            if (state.ribbon.end(BoughParryRibbon.SEGMENTS) <= now || !canDefend(player)) {
                guards.swinging.remove(i);
                state.ribbon = null;
            }
        }
        if (guards.players.isEmpty() || guards.loadedProjectiles == 0 && guards.reserved.isEmpty()) {
            guards.launches.clear();
            return;
        }
        // START_WORLD_TICK precedes the vanilla game-time increment and projectile motion.
        for (int i = 0; i < guards.players.size(); i++) {
            ServerPlayerEntity player = guards.players.get(i);
            CombatState state = state(player);
            BoughProjectileParry swing = state.parry;
            if (swing != null) {
                Vec3d step = guardMovement(player, state);
                if (swing.needsUpdate(player, step, now)
                        && world.getEntityById(swing.targetId) instanceof ProjectileEntity shot
                        && BoughProjectileParry.flying(shot) && (swing.reachable || !guards.reserved.contains(swing.targetId))) {
                    BoughProjectileParry next = swing.update(player, shot, step, now);
                    if (next != null) {
                        if (next.reachable) guards.reserved.add(next.targetId);
                        else if (swing.reachable) guards.reserved.remove(swing.targetId);
                        state.parry = swing = next;
                        announceParry(player, next, now, state.ribbon);
                    }
                }
                if (now < swing.cutTick) continue;
                if (swing.reachable) guards.reserved.remove(swing.targetId);
                state.parry = null;
                if (swing.reachable) state.lastCutTick = now;
                if (swing.reachable && now == swing.cutTick && canDefend(player)) resolveParry(world, player, swing, step, now);
                continue;
            }
            boolean scan = (now + player.getId()) % BoughProjectileParry.SCAN_INTERVAL == 0;
            if (now < state.nextBlock || state.pendingAttack != 0 || (!scan && guards.launches.isEmpty()) || !canDefend(player)) continue;
            findParry(world, guards, player, state, now, scan);
        }
        guards.launches.clear();
    }

    private static boolean canDefend(ServerPlayerEntity player) {
        return player.isAlive() && !player.isSpectator() && !player.isSleeping() && isFeral(player)
                && EvolutionTalents.isActive(player, BoughTree.PARRY);
    }

    private static Vec3d guardMovement(ServerPlayerEntity player, CombatState state) {
        Vec3d pos = player.getPos();
        // Movement packets can arrive between END_WORLD_TICK and this scan. Use the most recent
        // complete displacement even on the first arrow after an idle period.
        Vec3d movement = state.guardPos == null ? Vec3d.ZERO
                : pos.equals(state.guardPos) ? pos.subtract(state.previousGuardPos) : pos.subtract(state.guardPos);
        // A teleport is not a velocity to extrapolate through the windup.
        return movement.lengthSquared() > 2.25 ? Vec3d.ZERO : movement;
    }

    private static void findParry(ServerWorld world, Guards guards, ServerPlayerEntity player, CombatState state, long now, boolean scan) {
        Vec3d movement = guardMovement(player, state);
        if (state.seen != null && state.lastSearchStep != null && (state.lastSearchStep.squaredDistanceTo(movement) > .06 * .06
                || Math.abs(MathHelper.wrapDegrees(player.bodyYaw - state.lastSearchYaw)) > 15)) state.seen.clear();
        state.lastSearchStep = movement;
        state.lastSearchYaw = player.bodyYaw;
        var searchBox = player.getBoundingBox().expand(WARNING_RANGE);
        if (scan) world.collectEntitiesByType(PROJECTILES, searchBox, BoughProjectileParry::flying, guards.nearby);
        for (ProjectileEntity shot : guards.launches) {
            if ((!scan || !searchBox.intersects(shot.getBoundingBox())) && shot.squaredDistanceTo(player) <= 64 * 64
                    && BoughProjectileParry.flying(shot)) guards.nearby.add(shot);
        }
        BoughProjectileParry best = null;
        for (int i = 0; i < guards.nearby.size(); i++) {
            ProjectileEntity shot = guards.nearby.get(i);
            if (!BoughProjectileParry.inWarningRange(player, shot, movement)) continue;
            if (state.seen == null) {
                state.seen = new IntOpenHashSet(4);
                state.entered = new IntOpenHashSet(4);
            }
            int id = shot.getId();
            if (scan) state.entered.add(id);
            if (state.seen.contains(id) || guards.reserved.contains(id)) continue;
            BoughProjectileParry candidate = BoughProjectileParry.onEntry(player, shot, movement, now);
            if (candidate != null && candidate.precedes(best) && !friendly(player, shot)) best = candidate;
        }
        guards.nearby.clear();
        if (scan && state.seen != null) {
            state.seen.clear();
            IntOpenHashSet old = state.seen;
            state.seen = state.entered;
            state.entered = old;
        }
        if (best == null) return;
        if (best.reachable) guards.reserved.add(best.targetId);
        state.parry = best;
        state.nextBlock = now + BLOCK_INTERVAL_TICKS;
        announceParry(player, best, now, null);
    }

    private static void announceParry(ServerPlayerEntity player, BoughProjectileParry best, long now, BoughParryRibbon previous) {
        CombatState state = state(player);
        if (state.ribbon == null) ((GuardWorld) player.getServerWorld()).ssca$boughGuards().swinging.add(player);
        state.ribbon = new BoughParryRibbon(new BoughParryStroke(best.anchor, best.direction), best.anchor, best.yaw,
                best.worldContact, best.startTick + BoughParryStroke.PACKET_CONTACT_OFFSET, now, previous);
        PacketByteBuf out = PacketByteBufs.create();
        out.writeVarInt(player.getId());
        out.writeByte(best.direction);
        out.writeDouble(best.startTick);
        out.writeFloat(best.yaw);
        out.writeDouble(best.anchor.x);
        out.writeDouble(best.anchor.y);
        out.writeDouble(best.anchor.z);
        out.writeVarInt(best.targetId);
        out.writeDouble(now);
        out.writeDouble(best.worldContact.x);
        out.writeDouble(best.worldContact.y);
        out.writeDouble(best.worldContact.z);
        out.writeBoolean(previous != null);
        sendParry(player, PARRY, out, 0);
    }

    /** Called just before the projectile's own movement, including fast shots entering from outside the warning range. */
    public static boolean cutCrossingProjectile(ServerWorld world, Guards guards, ProjectileEntity shot) {
        if (guards.swinging.isEmpty() || !BoughProjectileParry.airborne(shot)) return false;
        long tick = world.getTime();
        Vec3d velocity = BoughProjectileParry.flightStep(shot);
        ServerPlayerEntity defender = null;
        BoughParryRibbon.Hit first = null;
        for (ServerPlayerEntity player : guards.swinging) {
            CombatState state = state(player);
            var hit = state.ribbon.intersect(shot.getBoundingBox(), velocity, tick, guards.ribbonTriangle);
            if (hit == null || first != null && first.fraction() <= hit.fraction() || friendly(player, shot)) continue;
            Vec3d center = shot.getPos().add(velocity.multiply(hit.fraction()));
            if (BoughProjectileParry.unobstructed(world, player, shot, hit.point(), center)) {
                first = hit;
                defender = player;
            }
        }
        if (first == null) return false;
        var parry = state(defender).parry;
        int direction = parry != null && parry.targetId == shot.getId() ? parry.direction : 0;
        cutProjectile(defender, shot, shot.getPos().add(velocity.multiply(first.fraction())), first.point(),
                velocity, tick + first.fraction(), direction);
        return true;
    }

    private static void resolveParry(ServerWorld world, ServerPlayerEntity player, BoughProjectileParry swing, Vec3d step, long now) {
        if (!(world.getEntityById(swing.targetId) instanceof ProjectileEntity shot)
                || !BoughProjectileParry.flying(shot) || friendly(player, shot)) return;
        Vec3d velocity = BoughProjectileParry.flightStep(shot);
        double t = swing.cutFraction(player, shot, velocity, step);
        if (t < 0) return;
        Vec3d center = shot.getPos().add(velocity.multiply(t));
        Vec3d contact = swing.bladeContact(center);
        if (BoughProjectileParry.unobstructed(world, player, shot, contact, center))
            cutProjectile(player, shot, center, contact, velocity, now + t, swing.direction);
    }

    private static void cutProjectile(ServerPlayerEntity player, ProjectileEntity projectile, Vec3d center, Vec3d contact,
                                      Vec3d velocity, double contactTime, int direction) {
        projectile.setPosition(center);
        BoughAttunement.parried(player, projectile, (long) contactTime);
        projectile.discard();
        PacketByteBuf out = PacketByteBufs.create();
        out.writeVarInt(player.getId());
        out.writeDouble(contact.x);
        out.writeDouble(contact.y);
        out.writeDouble(contact.z);
        out.writeVarInt(projectile.getId());
        out.writeDouble(contactTime);
        out.writeDouble(velocity.x);
        out.writeDouble(velocity.y);
        out.writeDouble(velocity.z);
        sendParry(player, PARRY_HIT, out, direction);
    }

    private static boolean friendly(ServerPlayerEntity player, ProjectileEntity projectile) {
        var ownerId = ((BoughProjectileAccessor) projectile).ssca$getShooterUuid();
        if (ownerId == null && projectile.getOwner() != null) ownerId = projectile.getOwner().getUuid();
        return ownerId != null && (player.getUuid().equals(ownerId)
                || AllaySPGroupHeal.isInWhitelist(player.getCommandTags(), ownerId)
                || WhitelistUtils.isMobWhitelisted(player, ownerId));
    }

    private static void sendParry(ServerPlayerEntity player, Identifier channel, PacketByteBuf out, int confirmedDirection) {
        PacketByteBuf legacy = null;
        if (confirmedDirection != 0) {
            legacy = PacketByteBufs.create();
            legacy.writeVarInt(player.getId());
            legacy.writeByte(confirmedDirection);
        }
        for (ServerPlayerEntity viewer : PlayerLookup.tracking(player)) {
            sendParryTo(viewer, channel, out, legacy);
        }
        sendParryTo(player, channel, out, legacy);
    }

    private static void sendParryTo(ServerPlayerEntity viewer, Identifier channel, PacketByteBuf out, PacketByteBuf legacy) {
        if (ServerPlayNetworking.canSend(viewer, channel)) ServerPlayNetworking.send(viewer, channel, out);
        else if (legacy != null && !ServerPlayNetworking.canSend(viewer, PARRY) && ServerPlayNetworking.canSend(viewer, ANIMATE)) {
            ServerPlayNetworking.send(viewer, ANIMATE, legacy);
        }
    }
}
