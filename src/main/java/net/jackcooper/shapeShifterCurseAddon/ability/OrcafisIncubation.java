package net.jackcooper.shapeShifterCurseAddon.ability;

import dev.onyxstudios.cca.api.v3.component.ComponentKey;
import dev.onyxstudios.cca.api.v3.component.ComponentRegistry;
import dev.onyxstudios.cca.api.v3.component.sync.AutoSyncedComponent;
import dev.onyxstudios.cca.api.v3.component.tick.ClientTickingComponent;
import dev.onyxstudios.cca.api.v3.component.tick.ServerTickingComponent;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.jackcooper.shapeShifterCurseAddon.config.SSCAddonConfig;
import net.jackcooper.shapeShifterCurseAddon.entity.OrcafisEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.OrcafisFamily;
import net.jackcooper.shapeShifterCurseAddon.entity.OrcafisNest;
import net.jackcooper.shapeShifterCurseAddon.entity.OrcafisPartEntity;
import net.jackcooper.shapeShifterCurseAddon.event.PlayerSessionCleanup;
import net.jackcooper.shapeShifterCurseAddon.evolution.EvolutionManager;
import net.jackcooper.shapeShifterCurseAddon.forms.OrcafisBabyForm;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.onixary.shapeShifterCurseFabric.player_form.NormalForm;
import net.onixary.shapeShifterCurseFabric.player_form.RegPlayerForms;
import net.onixary.shapeShifterCurseFabric.player_form.utils.RegPlayerFormComponent;

/** The shell encloses the original form until a successful hatch starts the calf route. */
public final class OrcafisIncubation implements AutoSyncedComponent, ServerTickingComponent, ClientTickingComponent {
    public static final ComponentKey<OrcafisIncubation> KEY = ComponentRegistry.getOrCreate(
            new Identifier("ssc_addon", "orcafis_incubation"), OrcafisIncubation.class);
    public static final int STAGE_TICKS = 400, HATCH = 3 * STAGE_TICKS, SHELL = 4;
    public static final int BLACKOUT = 32;
    private static final int BLIND_TICKS = 60, DROP_TICKS = 30;
    private static final EntityDimensions HELD = EntityDimensions.changing(.25f, .25f);
    private static final EntityDimensions[] SHAPES = {
            EntityDimensions.changing(1.125f, 1.125f),
            EntityDimensions.changing(1.75f, 1.75f),
            EntityDimensions.changing(2f, 2f)
    };
    private final PlayerEntity owner;
    private UUID parent;
    private UUID weakenedBy;
    private long weakenedUntil;
    private int guardianId, missingTicks;
    private boolean held, inJaws;
    private int safeLandingUntil;
    private int progress, shell, outside, noise, cooldown;
    private int transition, receivedAt, lastSize = -1;
    private boolean swallowing, warm, listening, blocked;
    private Vec3d last;
    private Vec3d laidAt;
    private double peakY = Double.NEGATIVE_INFINITY;
    private float roll, previousRoll;
    private float shellYaw, previousShellYaw, gripYaw;
    private boolean inGrip;

    public OrcafisIncubation(PlayerEntity owner) { this.owner = owner; }

    public static boolean active(PlayerEntity p) {
        OrcafisIncubation egg = KEY.getNullable(p);
        return egg != null && egg.parent != null;
    }

    public int stage() { return Math.min(2, progress / STAGE_TICKS); }
    public EntityDimensions dimensions() { return held ? HELD : SHAPES[stage()]; }
    public int progress() { return progress; }
    public int shell() { return shell; }
    public boolean warm() { return warm; }
    public boolean listening() { return listening; }
    public boolean blocked() { return blocked; }
    public boolean swallowing() { return swallowing; }
    public boolean held() { return held; }
    public Vec3d laidAt() { return laidAt; }
    public boolean inJaws() { return inJaws; }
    public boolean belongsTo(OrcafisEntity mother) { return mother.getUuid().equals(parent); }
    public boolean heldBy(OrcafisEntity mother) { return held && belongsTo(mother); }
    private OrcafisEntity carrier() {
        if (!(owner.getVehicle() instanceof OrcafisPartEntity part)) return null;
        OrcafisEntity mother = part.owner();
        return mother != null && belongsTo(mother) ? mother : null;
    }
    public boolean carried() { return carrier() != null; }
    public boolean pursued() {
        return owner.getWorld().getEntityById(guardianId) instanceof OrcafisEntity mother
                && belongsTo(mother) && mother.retrieving(owner);
    }
    public OrcafisEntity guardian() {
        if (!held) return carrier();
        return owner.getWorld().getEntityById(guardianId) instanceof OrcafisEntity mother && heldBy(mother)
                ? mother : null;
    }
    public boolean locked() { return held || transition > 0 || progress == HATCH || carried(); }
    public float roll(float delta) { return MathHelper.lerp(delta, previousRoll, roll); }
    public float shellYaw(float delta) { return MathHelper.lerpAngleDegrees(delta, previousShellYaw, shellYaw); }
    public float growth(float delta) {
        float elapsed = MathHelper.clamp(owner.age - receivedAt + delta, 0, 10);
        float ticks = progress + (locked() || blocked ? 0 : warm ? elapsed : -2 * elapsed);
        return MathHelper.clamp(ticks / HATCH, 0, 1);
    }
    public float transitionLeft(float delta) {
        return Math.max(0, transition - Math.max(0, owner.age - receivedAt + delta));
    }

    public static boolean hatching(ServerPlayerEntity p) {
        OrcafisIncubation state = KEY.getNullable(p);
        return state != null && state.parent != null && state.progress == HATCH;
    }

    private static boolean human(ServerPlayerEntity p) {
        return RegPlayerForms.ORIGINAL_BEFORE_ENABLE.isPlayerForm(p) || RegPlayerForms.ORIGINAL_SHIFTER.isPlayerForm(p);
    }

    public static boolean allowedForm(ServerPlayerEntity p) {
        var form = RegPlayerFormComponent.PLAYER_FORM.get(p);
        if (form.nowForm == null || form.transformTargetForm != null || EvolutionManager.get(p).isJobChanging()
                || OrcafisBabyForm.is(p)) return false;
        return !SSCAddonConfig.server().orcafisHumanOnly || human(p);
    }

    public static boolean eligible(ServerPlayerEntity p) {
        return p.isAlive() && !p.isCreative() && !p.isSpectator() && !active(p) && allowedForm(p)
                && EvolutionManager.canIncubate(p);
    }

    public static float limitDamage(ServerPlayerEntity p, DamageSource source, float damage) {
        if (damage < p.getHealth() - 1 || !(source.getAttacker() instanceof OrcafisEntity mother)
                || !mother.isAlive() || mother.nest() == null || !mother.family.canHunt(p)
                || !mother.nest().canCapture(p) || !eligible(p)) return damage;
        KEY.get(p).weaken(mother);
        return Math.max(0, p.getHealth() - 1);
    }

    private void weaken(OrcafisEntity mother) {
        weakenedBy = mother.getUuid();
        weakenedUntil = owner.getWorld().getTime() + 200;
    }

    public boolean weakened(OrcafisEntity mother) {
        // A natural regeneration tick during the walk must not restart the fight.
        return owner.getHealth() <= 1 || mother.getUuid().equals(weakenedBy) && owner.getWorld().getTime() < weakenedUntil;
    }

    public static void register() {
        PlayerSessionCleanup.register((handler, server) -> {
            // Vanilla otherwise saves an empty RootVehicle for the non-persistent head part.
            ServerPlayerEntity player = handler.player;
            if (player.getVehicle() instanceof OrcafisPartEntity part) {
                OrcafisEntity mother = part.owner();
                if (mother != null && mother.nest() != null && mother.retrieving(player)) mother.nest().cancelRetrieval();
            }
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((victim, source) -> {
            if (victim instanceof OrcafisEntity mother && mother.nest() != null) mother.nest().releaseAll();
        });
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((victim, source, amount) -> {
            if (source.getAttacker() instanceof PlayerEntity attacker && active(attacker)) return false;
            if (!(victim instanceof ServerPlayerEntity p) || !active(p)
                    || source.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY)) return true;
            KEY.get(p).damageShell(p, source, amount);
            return false;
        });
    }

    public void seize(OrcafisEntity mother) {
        ServerPlayerEntity p = (ServerPlayerEntity)owner;
        parent = mother.getUuid();
        weakenedBy = null;
        guardianId = mother.getId();
        held = inJaws = true;
        missingTicks = 0;
        shell = SHELL;
        progress = outside = noise = cooldown = 0;
        warm = swallowing = listening = blocked = false;
        transition = 0;
        last = null;
        p.stopUsingItem();
        p.closeHandledScreen();
        p.stopRiding();
        p.removeAllPassengers();
        p.extinguish();
        p.setFrozenTicks(0);
        p.fallDistance = 0;
        p.setVelocity(Vec3d.ZERO);
        p.velocityModified = true;
        resize();
        KEY.sync(p);
    }

    public void gulp() {
        inJaws = false;
        blind();
        KEY.sync(owner);
    }

    private void blind() {
        owner.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, BLIND_TICKS, 0, true, false, true));
    }

    public void lay() {
        swallowing = true;
        transition = BLACKOUT;
        KEY.sync(owner);
    }

    private void clearBlindness(ServerPlayerEntity p) {
        StatusEffectInstance blind = p.getStatusEffect(StatusEffects.BLINDNESS);
        if (blind != null && blind.isAmbient() && blind.getDuration() <= BLIND_TICKS && !blind.shouldShowParticles())
            p.removeStatusEffect(StatusEffects.BLINDNESS);
    }

    public void release(OrcafisNest nest) {
        ServerPlayerEntity p = (ServerPlayerEntity)owner;
        Vec3d ground = nest == null ? null : nest.releaseSpot(p);
        if (ground != null) move(p, ground);
        clear(p);
        p.timeUntilRegen = Math.max(40, p.timeUntilRegen);
        p.sendMessage(Text.translatable("message.ssc_addon.egg.rescued"), true);
    }

    public void dropped() {
        // A passenger can still report onGround from before it was lifted. Protect only this short fall.
        safeLandingUntil = owner.age + DROP_TICKS;
        last = null;
        peakY = Double.NEGATIVE_INFINITY;
    }

    private void damageShell(ServerPlayerEntity p, DamageSource source, float amount) {
        if (locked() || cooldown > 0 || amount <= 0 || source.getAttacker() instanceof MobEntity) return;
        if (p.age < safeLandingUntil && source.isIn(DamageTypeTags.IS_FALL)) {
            safeLandingUntil = 0;
            return;
        }
        if (!warm && source.isIn(DamageTypeTags.IS_FALL)) shell = 0;
        else shell -= Math.max(1, MathHelper.ceil(amount));
        if (shell <= 0) {
            breakShell(p);
        } else {
            cooldown = 10;
            feedback(p, SoundEvents.ENTITY_TURTLE_EGG_CRACK, .88f);
            KEY.sync(p);
        }
    }

    private static void feedback(ServerPlayerEntity p, SoundEvent sound, float pitch) {
        ServerWorld w = p.getServerWorld();
        w.playSound(null, p.getBlockPos(), sound, SoundCategory.PLAYERS, .95f, pitch);
        w.spawnParticles(ParticleTypes.CLOUD, p.getX(), p.getBodyY(.5), p.getZ(), 12, .46, .36, .46, .03);
    }

    private void breakShell(ServerPlayerEntity p) {
        feedback(p, SoundEvents.ENTITY_TURTLE_EGG_BREAK, 1);
        clear(p);
        p.timeUntilRegen = Math.max(p.timeUntilRegen, 30);
        p.sendMessage(Text.translatable("message.ssc_addon.egg.free"), false);
    }

    private void clear(ServerPlayerEntity p) {
        if (carried()) p.stopRiding();
        // A forced game mode can cancel a restored egg before its first component tick.
        if (lastSize == -1) lastSize = held ? -2 : stage();
        if (held) clearBlindness(p);
        held = inJaws = false;
        safeLandingUntil = 0;
        guardianId = missingTicks = 0;
        parent = null;
        peakY = Double.NEGATIVE_INFINITY;
        last = null;
        transition = progress = outside = noise = 0;
        warm = swallowing = listening = blocked = false;
        p.fallDistance = 0;
        resize();
        KEY.sync(p);
    }

    private void resize() {
        int next = parent == null ? -1 : held ? -2 : stage();
        if (lastSize == next) return;
        // A bat or axolotl keeps its form while incubating. Only replace its SSC size during the shell.
        if (owner instanceof ServerPlayerEntity p && !human(p)) {
            var form = RegPlayerFormComponent.PLAYER_FORM.get(p).nowForm;
            if (next >= 0 && lastSize < 0) NormalForm.RESET_SCALE_FUNC.accept(p);
            if (next == -1 && lastSize >= 0 && form != null) form.applyScale(p);
        }
        lastSize = next;
        owner.calculateDimensions();
    }

    private static void move(ServerPlayerEntity p, Vec3d pos) {
        p.networkHandler.requestTeleport(pos.x, pos.y, pos.z, p.getYaw(), p.getPitch());
        p.setVelocity(Vec3d.ZERO);
        p.velocityModified = true;
        p.fallDistance = 0;
    }

    private void tickLaying(ServerPlayerEntity p, OrcafisNest nest) {
        if (transition == BLACKOUT / 2 && held) {
            Vec3d bed = nest.bed(p);
            if (bed == null) { release(nest); return; }
            held = inJaws = false;
            warm = true;
            clearBlindness(p);
            // Reorient once under the blackout. The player can look around as soon as the egg appears.
            Vec3d toward = nest.guardian().getPos().subtract(bed);
            p.setYaw((float)Math.toDegrees(Math.atan2(-toward.x, toward.z)));
            p.setPitch((float)-Math.toDegrees(Math.atan2(toward.y + 1.7, toward.horizontalLength())));
            p.setHealth(Math.max(p.getHealth(), Math.min(6, p.getMaxHealth())));
            p.sendMessage(Text.translatable("message.ssc_addon.egg.enter"), false);
            move(p, bed);
            resize();
            KEY.sync(p);
            feedback(p, SoundEvents.ENTITY_TURTLE_EGG_CRACK, .74f);
        }
        transition--;
        p.fallDistance = 0;
        if (transition == 0) {
            swallowing = false;
            last = p.getPos();
            noise = 0;
            KEY.sync(p);
        }
    }

    @Override public void serverTick() {
        if (parent == null || !(owner instanceof ServerPlayerEntity p)) return;
        if (!p.isAlive() || p.isCreative() || p.isSpectator()) { clear(p); return; }
        // TransformManager may still be fading from human to calf. Keep the shell and
        // its targeting immunity until SSC has actually installed the new form.
        if (progress == HATCH) {
            if (OrcafisBabyForm.is(p)) {
                EvolutionManager.completeGuardedHatch(p);
                OrcafisFamily.hatch(p, parent);
                feedback(p, SoundEvents.ENTITY_TURTLE_EGG_HATCH, 1.12f);
                clear(p);
            } else if (RegPlayerFormComponent.PLAYER_FORM.get(p).transformTargetForm == null) {
                breakShell(p);
            }
            return;
        }
        OrcafisNest nest = null;
        if (p.getServerWorld().getEntity(parent) instanceof OrcafisEntity mother && mother.isAlive()) nest = mother.nest();
        if (!allowedForm(p)) {
            if (held) release(nest);
            else breakShell(p);
            return;
        }
        resize();
        if (cooldown > 0) cooldown--;
        p.setAir(p.getMaxAir());
        p.setSprinting(false);
        if (nest != null && guardianId != nest.guardian().getId()) {
            guardianId = nest.guardian().getId();
            KEY.sync(p);
        }
        if (carried() && nest != null && nest.guardian().retrieving(p) && !nest.guardian().isDowned()
                && !nest.guardian().isAiDisabled()) {
            nest.brood();
            last = null;
            noise = 0;
            p.fallDistance = 0;
            return;
        }
        if (p.hasVehicle()) p.stopRiding();
        if (held) {
            if (nest == null) {
                if (++missingTicks >= 20) release(null);
                return;
            }
            missingTicks = 0;
            nest.remember(p);
            p.fallDistance = 0;
            if (!inJaws) {
                Vec3d anchor = nest.guardian().getPos().add(0, 1.4, 0);
                if (p.squaredDistanceTo(anchor) > 2.25) move(p, anchor);
                if (p.age % 30 == 0 || !p.hasStatusEffect(StatusEffects.BLINDNESS)) blind();
            }
            if (transition > 0) {
                if (nest.laying()) {
                    tickLaying(p, nest);
                } else {
                    // Danger during the fade cancels the delivery until the next safe return.
                    swallowing = false;
                    transition = 0;
                    KEY.sync(p);
                }
            }
            return;
        }
        if (transition > 0 && nest != null) {
            nest.brood();
            tickLaying(p, nest);
            return;
        }
        transition = 0;
        swallowing = false;
        boolean oldWarm = warm, oldListen = listening, oldBlocked = blocked;
        warm = nest != null && nest.inRange(p.getPos());
        listening = warm && nest.listening();
        blocked = false;
        int oldStage = stage();
        Vec3d current = p.getPos();
        // Some forms suppress fall damage before the damage event. An escaped shell still cracks on landing.
        if (warm || p.age < safeLandingUntil || human(p) || p.isTouchingWater() || p.isInLava() || p.isClimbing()) {
            peakY = Double.NEGATIVE_INFINITY;
        } else if (p.isOnGround()) {
            if (peakY - current.y > 3) { breakShell(p); return; }
            peakY = current.y;
        } else {
            peakY = Math.max(peakY, current.y);
        }
        if (warm) {
            nest.brood();
            outside = 0;
            // Do not count server corrections or an idle egg bobbing vertically in water as noise.
            boolean moving = last != null && current.subtract(last).horizontalLengthSquared() > .000225;
            noise = listening && moving ? noise + 1 : 0;
            if (noise >= 4) {
                noise = 0;
                nest.retrieve(p);
            }
            progress++;
            boolean hatch = progress >= HATCH;
            if (oldStage != stage() || hatch) {
                EntityDimensions shape = hatch ? OrcafisBabyForm.STANDING : dimensions();
                if (!p.getWorld().isSpaceEmpty(p, shape.getBoxAt(current))) {
                    progress--;
                    blocked = true;
                } else if (hatch) {
                    if (EvolutionManager.hatchGuardedOrcafis(p)) KEY.sync(p);
                    else breakShell(p);
                    return;
                } else {
                    feedback(p, SoundEvents.ENTITY_TURTLE_EGG_CRACK, 1 + stage() * .16f);
                }
            }
        } else {
            noise = 0;
            progress = Math.max(0, progress - 2);
            if (++outside >= 160 && progress == 0) { breakShell(p); return; }
        }
        last = current;
        resize();
        if (p.age % 10 == 0 || oldWarm != warm || oldListen != listening || oldBlocked != blocked || stage() != oldStage)
            KEY.sync(p);
    }

    public Vec3d travel(Vec3d input) {
        if (locked()) {
            owner.setVelocity(Vec3d.ZERO);
            return Vec3d.ZERO;
        }
        double factor = .76 - .09 * stage();
        return input.multiply(factor, 1, factor);
    }

    @Override public void clientTick() {
        resize();
        if (parent == null || held) {
            inGrip = false;
            previousShellYaw = shellYaw = owner.bodyYaw;
            return;
        }
        previousRoll = roll;
        previousShellYaw = shellYaw;
        OrcafisEntity mother = carrier();
        if (mother != null) {
            // Preserve the angle at which the jaws closed, including the last roll of the shell.
            if (!inGrip) gripYaw = shellYaw - mother.bodyYaw;
            inGrip = true;
            shellYaw = mother.bodyYaw + gripYaw;
            return;
        }
        if (inGrip) {
            inGrip = false;
            return;
        }
        double step = Math.hypot(owner.getX() - owner.prevX, owner.getZ() - owner.prevZ);
        if (step > .001 && step < 1 && !locked()) {
            shellYaw = MathHelper.stepUnwrappedAngleTowards(shellYaw, owner.bodyYaw, 12);
            // The authored rolling rates halve with each stage, and again when sneaking.
            float limit = MathHelper.PI / (20 << stage());
            roll += Math.min((float)(2 * step / dimensions().width), owner.isSneaking() ? limit * .5f : limit);
        }
    }

    @Override public void writeToNbt(NbtCompound tag) {
        if (parent == null) return;
        tag.putUuid("Guardian", parent);
        tag.putInt("GuardianId", guardianId);
        if (held) {
            tag.putBoolean("Held", true);
            tag.putBoolean("InJaws", inJaws);
        }
        tag.putInt("Growth", progress);
        tag.putInt("Shell", shell);
        tag.putInt("Outside", outside);
        int landing = carried() ? DROP_TICKS : safeLandingUntil - owner.age;
        if (landing > 0) tag.putInt("DropProtection", landing);
        tag.putInt("Carry", transition);
        tag.putBoolean("Swallowed", swallowing);
        // An observer can receive the egg state before vanilla finishes moving the remote
        // player out of the mother. Send the landing point with that same state change.
        if (swallowing && !held && transition > 0) tag.putLong("LaidAt", owner.getBlockPos().asLong());
        tag.putBoolean("Warm", warm);
        tag.putBoolean("Listening", listening);
        tag.putBoolean("Blocked", blocked);
    }

    @Override public void readFromNbt(NbtCompound tag) {
        parent = tag.containsUuid("Guardian") ? tag.getUuid("Guardian") : null;
        held = parent != null && tag.getBoolean("Held");
        inJaws = held && tag.getBoolean("InJaws");
        guardianId = tag.getInt("GuardianId");
        progress = MathHelper.clamp(tag.getInt("Growth"), 0, HATCH);
        shell = MathHelper.clamp(tag.getInt("Shell"), 1, SHELL);
        outside = MathHelper.clamp(tag.getInt("Outside"), 0, STAGE_TICKS * 2);
        safeLandingUntil = owner.age + MathHelper.clamp(tag.getInt("DropProtection"), 0, DROP_TICKS);
        // Older saves also used Carry for a remote retrieval. Only the original laying fade survives a reload.
        transition = tag.getBoolean("Swallowed") ? MathHelper.clamp(tag.getInt("Carry"), 0, BLACKOUT) : 0;
        swallowing = transition > 0;
        laidAt = swallowing && !held && transition > 0 && tag.contains("LaidAt")
                ? Vec3d.ofBottomCenter(BlockPos.fromLong(tag.getLong("LaidAt"))) : null;
        warm = tag.getBoolean("Warm");
        listening = tag.getBoolean("Listening");
        blocked = tag.getBoolean("Blocked");
        receivedAt = owner.age;
        last = null;
        noise = 0;
    }
}
