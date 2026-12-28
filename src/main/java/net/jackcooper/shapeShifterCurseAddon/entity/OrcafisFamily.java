package net.jackcooper.shapeShifterCurseAddon.entity;

import de.dafuqs.additionalentityattributes.AdditionalEntityAttributes;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.jackcooper.shapeShifterCurseAddon.ability.OrcafisBabySkills;
import net.jackcooper.shapeShifterCurseAddon.ability.OrcafisHomeSwim;
import net.jackcooper.shapeShifterCurseAddon.ability.OrcafisIncubation;
import net.jackcooper.shapeShifterCurseAddon.entity.OrcafisDens.Calf;
import net.jackcooper.shapeShifterCurseAddon.entity.OrcafisDens.Den;
import net.jackcooper.shapeShifterCurseAddon.entity.OrcafisDens.Duty;
import net.jackcooper.shapeShifterCurseAddon.entity.OrcafisEntity.Motion;
import net.jackcooper.shapeShifterCurseAddon.entity.OrcafisFamilyMenu.Action;
import net.jackcooper.shapeShifterCurseAddon.evolution.EvolutionManager;
import net.jackcooper.shapeShifterCurseAddon.forms.OrcafisBabyForm;
import net.jackcooper.shapeShifterCurseAddon.sound.AddonSoundRange;
import net.jackcooper.shapeShifterCurseAddon.util.WhitelistUtils;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.onixary.shapeShifterCurseFabric.event.SSCEvent;

/** Server side parent behavior. Wild adults never acquire a den. */
public final class OrcafisFamily {
    private static final Identifier TOUHOU_MAID = new Identifier("touhou_little_maid", "maid");
    private static final int THREAT_TICKS = 20 * 15;
    public static final Identifier KINSHIP = new Identifier("ssc_addon", "orcafis_kinship");
    public static final StatusEffect HUNT = new StatusEffect(StatusEffectCategory.BENEFICIAL, 0x428fae) {}
            .addAttributeModifier(AdditionalEntityAttributes.WATER_SPEED, "7993bec2-4a20-467c-9384-d1b39dac030d",
                    .15, EntityAttributeModifier.Operation.MULTIPLY_TOTAL);
    private static UUID localMother;
    private final OrcafisEntity adult;
    private UUID familyId;
    private Den den;
    private LivingEntity target;
    private long wildThreatUntil;
    private OrcafisRescue rescue;
    private long lastRescueDay = -1;
    private int stuck;
    private boolean following;
    private boolean waitingForCalf;
    private double followSpeed;
    private int lastFollowTick = -2;
    private BlockPos fishingGround;
    private long nextGroundSearch;
    private int waitingForWater;

    OrcafisFamily(OrcafisEntity adult) { this.adult = adult; }

    public static void register() {
        Registry.register(Registries.STATUS_EFFECT, new Identifier("ssc_addon", "orca_hunting"), HUNT);
        OrcafisProvisions.register();
        OrcafisFamilyMenu.register();
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTicks() % 10 == 0) OrcafisDens.get(server).tick(server);
        });
        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (entity instanceof OrcafisEntity parent) parent.family.attach(world);
        });
        ServerEntityEvents.ENTITY_UNLOAD.register((entity, world) -> {
            boolean destroyed = entity.getRemovalReason() != null && entity.getRemovalReason().shouldDestroy();
            if (entity instanceof OrcafisEntity parent) {
                Den den = parent.family.den;
                if (den != null && (parent.isFather() ? den.offshore : den.motherAtSea != null)) destroyed = false;
                parent.family.detach(destroyed, world);
            }
            if (destroyed && entity instanceof LivingEntity && !(entity instanceof PlayerEntity)) {
                OrcafisDens.get(world.getServer()).gone(entity.getUuid());
            }
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> sync(handler.player));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> leaveReturnTrip(handler.player));
        SSCEvent.FORM_CHANGE_END.register((player, previous, current) -> {
            if (!(player instanceof ServerPlayerEntity p) || (previous instanceof OrcafisBabyForm) == (current instanceof OrcafisBabyForm)) return;
            Den den = OrcafisDens.get(p.server).child(p.getUuid());
            if (current instanceof OrcafisBabyForm) {
                if (den == null) return;
                den.threats.remove(p.getUuid());
                den.settle(p.getUuid());
                sync(p);
            } else {
                p.removeStatusEffect(HUNT);
                if (den != null && p.getUuid().equals(den.requester)) den.finish();
            }
        });
        UseEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (hand != Hand.MAIN_HAND || player.isSpectator()) return ActionResult.PASS;
            OrcafisEntity parent = entity instanceof OrcafisEntity boss ? boss :
                    entity instanceof OrcafisPartEntity part ? part.owner() : null;
            if (parent == null || !OrcafisBabyForm.is(player)) return ActionResult.PASS;
            if (player instanceof ServerPlayerEntity p && OrcafisFamilyMenu.near(p, parent)) {
                return parent.family.open(p) ? ActionResult.SUCCESS : ActionResult.PASS;
            }
            return world.isClient ? ActionResult.SUCCESS : ActionResult.PASS;
        });
        ServerLivingEntityEvents.ALLOW_DEATH.register((victim, source, amount) ->
                !(victim instanceof OrcafisEntity parent) || !parent.family.down(source));
        ServerLivingEntityEvents.AFTER_DEATH.register(OrcafisFamily::died);
    }

    void join(Den family) {
        familyId = family.id;
        den = family;
    }

    private void attach(ServerWorld world) {
        OrcafisDens families = OrcafisDens.get(world.getServer());
        if (adult.isFather()) {
            den = families.find(familyId);
            if (den == null) return;
            den.father = adult;
            den.offshore = false;
            den.atSea = null;
        } else if (adult.nest() != null) {
            join(families.mother(adult));
            den.mother = adult;
            den.motherAtSea = null;
        } else return;
        families.wake(den);
    }

    private void detach(boolean destroyed, ServerWorld world) {
        if (den == null) return;
        // Entity.discard can remove an adult without going through the death callbacks.
        if (destroyed && !(adult.isFather() ? den.fatherDead : den.motherDead)) {
            loseParent(world);
            den.awaitingRescue(adult.isFather(), null);
        }
        if (den.mother == adult) {
            if (den.duty == Duty.HOMEWARD) den.finish();
            den.lastMother = adult.getBlockPos();
            den.mother = null;
        }
        if (den.father == adult) {
            den.lastFather = adult.getBlockPos();
            den.father = null;
        }
        den.dirty();
        target = null;
    }

    void write(NbtCompound tag) {
        if (adult.isFather() && familyId != null) tag.putUuid("OrcafisMother", familyId);
        if (lastRescueDay >= 0) tag.putLong("LastFamilyRescue", lastRescueDay);
        if (rescue != null) tag.put("OrcafisRescue", rescue.save());
    }

    void read(NbtCompound tag) {
        if (tag.containsUuid("OrcafisMother")) familyId = tag.getUuid("OrcafisMother");
        lastRescueDay = tag.contains("LastFamilyRescue") ? tag.getLong("LastFamilyRescue") : -1;
        if (tag.contains("OrcafisRescue")) {
            rescue = new OrcafisRescue(tag.getCompound("OrcafisRescue"));
            adult.setDowned(true);
        }
    }

    public static void setLocalMother(UUID id) { localMother = id; }

    boolean isMotherTo(PlayerEntity p) {
        if (p == null) return false;
        return adult.getWorld().isClient ? adult.getUuid().equals(localMother) && OrcafisBabyForm.is(p)
                : den != null && !adult.isFather() && den.isCalf(p);
    }

    static void sync(ServerPlayerEntity p) {
        if (!ServerPlayNetworking.canSend(p, KINSHIP)) return;
        Den den = OrcafisDens.get(p.server).child(p.getUuid());
        var buf = PacketByteBufs.create();
        if (den != null) buf.writeUuid(den.id);
        ServerPlayNetworking.send(p, KINSHIP, buf);
    }

    public static boolean isChild(ServerPlayerEntity p, UUID mother) {
        Den den = OrcafisDens.get(p.server).child(p.getUuid());
        return den != null && den.id.equals(mother) && OrcafisBabyForm.is(p);
    }

    public static boolean canUseBasket(ServerPlayerEntity p, UUID mother) {
        Den den = OrcafisDens.get(p.server).find(mother);
        return den != null && OrcafisBabyForm.is(p) && (den.calves.containsKey(p.getUuid())
                || den.orphaned() && den.formerCalves.contains(p.getUuid()));
    }

    public boolean isParentOf(UUID player) {
        return den != null && den.isCalf(adult.getServer(), player);
    }

    boolean isParentOf(PlayerEntity player) {
        return den != null && den.isCalf(player);
    }

    boolean partner(OrcafisEntity other) {
        return den != null && other == (adult.isFather() ? den.mother : den.father);
    }

    /** Identity is stable even when the father is at sea or a parent is not loaded. */
    public record Parents(UUID mother, UUID father) {
        public static final Parents NONE = new Parents(null, null);
        public boolean includes(UUID id) { return id != null && (id.equals(mother) || id.equals(father)); }
    }

    public static Parents parentsOf(ServerPlayerEntity p) {
        Den family = OrcafisDens.get(p.server).child(p.getUuid());
        if (family == null || family.orphaned() || !OrcafisBabyForm.is(p)) return Parents.NONE;
        return new Parents(family.motherDead ? null : family.id, family.fatherDead ? null : family.fatherId);
    }

    public static void hatch(ServerPlayerEntity p, UUID mother) {
        OrcafisDens families = OrcafisDens.get(p.server);
        Den family = families.find(mother);
        Den previous = families.child(p.getUuid());
        if (family == null || family.motherDead || family.foes.contains(p.getUuid())
                || previous != null && !previous.orphaned()) return;
        welcome(p, family);
    }

    private static void welcome(ServerPlayerEntity p, Den family) {
        family.adopt(p);
        sync(p);
        if (family.mother != null) family.mother.playSound(OrcafisSounds.AMBIENT, 1f, 1.03f);
        tell(p, "welcome");
    }

    static void tell(ServerPlayerEntity p, String key, Object... args) {
        p.sendMessage(Text.translatable("orcafis_family.ssc_addon." + key, args), true);
    }

    private boolean accepts(ServerPlayerEntity p) {
        Den previous = den.state.child(p.getUuid());
        return !adult.isFather() && !adult.isDowned() && !den.motherDead && (previous == null || previous.orphaned())
                && !den.foes.contains(p.getUuid()) && !den.rejected.contains(p.getUuid());
    }

    private boolean brooding() { return adult.nest() != null && adult.nest().caringForEgg(); }
    private boolean busy() { return den.duty != Duty.REST || target != null || adult.attacking(); }
    private static boolean grown(ServerPlayerEntity p) { return EvolutionManager.get(p).getGrantedLevelCount() >= 5; }

    private boolean open(ServerPlayerEntity p) {
        if (den == null) return false;
        Calf child = den.calves.get(p.getUuid());
        if (child == null) {
            if (accepts(p)) OrcafisFamilyMenu.open(p, adult, Action.ADOPT);
            else if (den.rejected.contains(p.getUuid())) tell(p, "rejected");
            else return false;
        } else if (rescue != null) OrcafisFamilyMenu.open(p, adult, Action.RESCUE);
        else if (adult.isFather()) return false;
        else {
            if (!child.catchOfDay.isEmpty()) OrcafisVoyage.giveFish(p, den, child);
            OrcafisFamilyMenu.open(p, adult, grown(p), p.getUuid().equals(den.requester), busy(),
                    brooding(), child.meal >= Den.day(p.getWorld()), canReturnTogether(p));
        }
        return true;
    }

    public void choose(ServerPlayerEntity p, Action action) {
        if (den == null || !OrcafisBabyForm.is(p) || !adult.isAlive() || p.isSleeping()) return;
        if (action == Action.ADOPT) {
            if (accepts(p) && OrcafisProvisions.payFish(p, 8)) welcome(p, den);
            return;
        }
        Calf child = den.calves.get(p.getUuid());
        if (child == null) return;
        if (rescue != null) {
            if (action == Action.RESCUE) rescue.start(p);
            return;
        }
        if (adult.isFather()) return;
        if (action == Action.TOGETHER && canReturnTogether(p)) {
            waitingForCalf = false;
            den.assign(p, Duty.HOMEWARD);
            OrcafisFamilyMenu.startReturn(p, adult, den.home);
        } else if (action == Action.HOME && p.getUuid().equals(den.requester)) {
            den.finish();
            tell(p, "returning");
        } else if (action == Action.FEED && adult.getHealth() < adult.getMaxHealth() && OrcafisProvisions.payFish(p, 1)) {
            adult.heal(10);
            adult.playSound(SoundEvents.ENTITY_DOLPHIN_EAT, 1f, .72f);
        } else if (!busy() && !brooding()) {
            if (action == Action.PROTECT) den.assign(p, Duty.ESCORT);
            if (action == Action.FOOD) askForFood(p, den, child);
        }
    }

    private boolean canReturnTogether(ServerPlayerEntity child) {
        return den.duty != Duty.HOMEWARD && (den.duty == Duty.REST || child.getUuid().equals(den.requester))
                && target == null && !adult.attacking() && !brooding() && !child.hasVehicle()
                && !child.isFallFlying() && !OrcafisBabySkills.rushing(child)
                && (adult.waterAtFeet() || child.isTouchingWater() || den.duty == Duty.ESCORT)
                && !OrcafisHomeSwim.arrived(child, den.home)
                && ServerPlayNetworking.canSend(child, OrcafisFamilyMenu.HOMEWARD);
    }

    static void leaveReturnTrip(ServerPlayerEntity child) {
        Den family = OrcafisDens.get(child.server).child(child.getUuid());
        if (family != null && family.duty == Duty.HOMEWARD && child.getUuid().equals(family.requester)) {
            family.finish();
        }
    }

    private static void askForFood(ServerPlayerEntity p, Den den, Calf child) {
        if (!child.catchOfDay.isEmpty()) {
            OrcafisVoyage.giveFish(p, den, child);
            return;
        }
        if (child.meal >= Den.day(p.getWorld())) { tell(p, "tomorrow"); return; }
        if (grown(p)) {
            den.assign(p, Duty.LESSON);
            tell(p, den.motherDead ? "dad_lesson" : "lesson");
        } else {
            if (child.fishing == 0) child.fishing = 2400;
            den.assign(p, Duty.FISH);
            tell(p, "fish_time", (child.fishing + 19) / 20);
        }
    }

    /** Called by the existing SSC sound binding, not by idle or hurt sounds. */
    public static void call(Entity entity) {
        if (!(entity instanceof ServerPlayerEntity p) || !OrcafisBabyForm.is(p)) return;
        Den den = OrcafisDens.get(p.server).child(p.getUuid());
        if (den == null || p.getWorld().getRegistryKey() != den.dimension || !den.home.isWithinDistance(p.getPos(), 24)) return;
        if (den.duty == Duty.FISH && !den.returning && p.getUuid().equals(den.requester)) {
            if (den.motherDead) return;
            den.finish();
            tell(p, "returning");
            return;
        }
        if (!den.motherDead) {
            if (den.motherAtSea != null) return;
            BlockPos last = den.mother == null ? den.lastMother : den.mother.getBlockPos();
            if (last != null && (den.mother == null || !p.getServerWorld().shouldTickEntity(last))
                    && den.motherTicketUntil == 0 && (den.requester == null || p.getUuid().equals(den.requester)
                    || p.server.getPlayerManager().getPlayer(den.requester) == null)) {
                OrcafisEncounter.keepActive(p.getServerWorld(), last, den.id);
                den.motherTicketUntil = p.getWorld().getTime() + 60;
                den.state.wake(den);
            } else if (den.mother != null && !den.mother.isDowned() && den.mother.squaredDistanceTo(p) <= 24 * 24) {
                den.mother.playSound(OrcafisSounds.AMBIENT, .8f, 1.05f);
            }
            return;
        }
        if (den.fatherDead) return;
        if (den.father == null || !p.getServerWorld().shouldTickEntity(den.father.getBlockPos())) {
            OrcafisVoyage.summon(p.getServerWorld(), den, den.home);
        }
        if (den.duty != Duty.REST) return;
        if (den.father != null && den.father.isDowned()) return;
        askForFood(p, den, den.calves.get(p.getUuid()));
        if (den.cryAt == 0) {
            den.reply = true;
            den.cryAt = p.getWorld().getTime() + 28;
        }
        den.dirty();
    }

    public static void rushing(ServerPlayerEntity p) {
        Den den = OrcafisDens.get(p.server).child(p.getUuid());
        if (den == null || den.duty != Duty.LESSON || !p.getUuid().equals(den.requester) || den.lessonTicks <= 0) return;
        OrcafisEntity teacher = den.motherDead ? den.father : den.mother;
        if (teacher == null || !teacher.isAlive() || teacher.isDowned() || teacher.getWorld() != p.getWorld()
                || teacher.squaredDistanceTo(p) > 24 * 24 || teacher.family.target != null || teacher.family.brooding()) return;
        p.addStatusEffect(new StatusEffectInstance(HUNT, 12000, 0, false, false, true), teacher);
        teacher.playSound(OrcafisSounds.AMBIENT, 1f, 1.15f);
        den.calves.get(p.getUuid()).meal = Den.day(p.getWorld());
        den.finish();
        tell(p, "learned");
    }

    private static LivingEntity responsible(DamageSource source) {
        if (source.getAttacker() instanceof TameableEntity pet) {
            LivingEntity owner = pet.getOwner();
            return owner != null ? owner : pet;
        }
        return source.getAttacker() instanceof LivingEntity living ? living : null;
    }

    // Maid melee, arrows and danmaku all identify the maid as the attacker. Keep her
    // owner for kinship and kill credit, but defend against the combatant herself.
    private static LivingEntity attackingMaid(DamageSource source) {
        return source.getAttacker() instanceof TameableEntity pet
                && TOUHOU_MAID.equals(Registries.ENTITY_TYPE.getId(pet.getType())) ? pet : null;
    }

    public static void childHurt(ServerPlayerEntity p, DamageSource source) {
        LivingEntity enemy = responsible(source);
        if (enemy == null || enemy == p) return;
        Den den = OrcafisDens.get(p.server).child(p.getUuid());
        if (den == null || !OrcafisBabyForm.is(p) || p.getWorld().getRegistryKey() != den.dimension) return;
        if (den.home.isWithinDistance(p.getPos(), 64) || den.mother != null && den.mother.squaredDistanceTo(p) <= 32 * 32) {
            alarm(den, p, enemy, source);
        }
    }

    boolean blocks(DamageSource source) {
        if (den == null) return false;
        if (rescue != null && !source.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY)) return true;
        LivingEntity from = responsible(source);
        return from != null && (den.isCalf(from) || from == den.mother || from == den.father);
    }

    void hurt(DamageSource source) {
        if (den == null) {
            LivingEntity maid = attackingMaid(source);
            if (maid != null && adult.canDefendAgainst(maid)) {
                target = maid;
                wildThreatUntil = adult.getWorld().getTime() + THREAT_TICKS;
            }
            return;
        }
        LivingEntity from = responsible(source);
        if (from == null || from == adult) return;
        if (!adult.isFather() && from instanceof PlayerEntity && den.rejected.add(from.getUuid())) den.dirty();
        if (adult.isAlive()) alarm(den, adult, from, source);
    }

    private static void alarm(Den den, LivingEntity victim, LivingEntity enemy, DamageSource source) {
        if (den.isCalf(enemy) || enemy == den.mother || enemy == den.father) return;
        ServerWorld world = (ServerWorld) victim.getWorld();
        LivingEntity maid = attackingMaid(source);
        den.threats.put((maid != null ? maid : enemy).getUuid(), world.getTime() + THREAT_TICKS);
        if (victim != den.father) OrcafisVoyage.summon(world, den, victim.getBlockPos());
        if (den.father != null) den.leaveAt = Math.max(den.leaveAt, world.getTime() + OrcafisVoyage.VISIT);
    }

    private boolean down(DamageSource source) {
        if (den == null || den.calves.isEmpty() || rescue != null || source.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY)
                || lastRescueDay >= Den.day(adult.getWorld())) return false;
        lastRescueDay = Den.day(adult.getWorld());
        rescue = new OrcafisRescue(adult, source, responsible(source));
        if (!rescue.playerKill) den.awaitingRescue(adult.isFather(), rescue.killer);
        adult.setHealth(1);
        adult.setDowned(true);
        target = null;
        adult.playSound(OrcafisSounds.MOURN, 2.1f, adult.isFather() ? .86f : 1f);
        for (UUID id : den.calves.keySet()) {
            ServerPlayerEntity child = adult.getServer().getPlayerManager().getPlayer(id);
            if (child != null && OrcafisBabyForm.is(child)) {
                tell(child, adult.isFather() ? "father_down" : "mother_down", adult.getBlockX(), adult.getBlockY(), adult.getBlockZ());
            }
        }
        return true;
    }

    private void loseParent(ServerWorld world) {
        if (adult.isFather()) {
            den.fatherDead = true;
            den.offshore = false;
            den.atSea = null;
            den.arrival = 0;
        } else {
            den.motherDead = true;
            den.motherAtSea = null;
            OrcafisVoyage.summon(world, den, den.home);
        }
        if (!adult.isFather() || den.motherDead) den.finish();
        den.dirty();
    }

    private static void died(LivingEntity victim, DamageSource source) {
        if (!(victim.getWorld() instanceof ServerWorld world)) return;
        OrcafisDens state = OrcafisDens.get(world.getServer());
        if (!(victim instanceof PlayerEntity)) state.gone(victim.getUuid());
        if (source.getAttacker() instanceof OrcafisEntity parent && parent.family.den != null) {
            parent.family.den.settle(victim.getUuid());
        }
        Den den;
        if (victim instanceof ServerPlayerEntity child) {
            den = state.child(child.getUuid());
            if (den == null || !OrcafisBabyForm.is(child) || den.orphaned()) return;
            AddonSoundRange.playIncludingSource(child, OrcafisSounds.CALF_CRY, 1.5f, 1f);
            if (child.getUuid().equals(den.requester) && den.duty != Duty.FISH) den.finish();
            den.reply = false;
            den.cryAt = world.getTime() + 20;
        } else if (victim instanceof OrcafisEntity parent && parent.family.den != null) {
            den = parent.family.den;
            parent.family.loseParent(world);
            for (UUID id : den.calves.keySet()) {
                ServerPlayerEntity child = world.getServer().getPlayerManager().getPlayer(id);
                if (child == null || !OrcafisBabyForm.is(child)) continue;
                AddonSoundRange.playIncludingSource(child, OrcafisSounds.CALF_CRY, 1f, .92f);
                tell(child, parent.isFather() ? "lost_father" : "lost_mother");
            }
        } else return;
        den.dirty();
        if (den.orphaned() || source.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        if (victim instanceof OrcafisEntity parent && parent.family.rescue != null) {
            OrcafisRescue lastHit = parent.family.rescue;
            UUID killerId = lastHit.playerKill ? lastHit.killer : parent.isFather() ? den.attackedFather : den.attackedMother;
            if (killerId != null) {
                den.enemy(killerId, lastHit.playerKill, world);
                return;
            }
        }
        LivingEntity killer = victim.getPrimeAdversary();
        if (killer == null || killer == victim) killer = responsible(source);
        if (killer == null || killer == victim || !killer.isAlive() && !(killer instanceof PlayerEntity)) return;
        den.enemy(killer.getUuid(), killer instanceof PlayerEntity, world);
        if (den.foes.contains(killer.getUuid()) && den.dimension == world.getRegistryKey()
                && den.home.isWithinDistance(killer.getPos(), 64)) OrcafisVoyage.summon(world, den, den.home);
    }

    DamageSource damageSource(LivingEntity victim, DamageSource original) {
        if (!(victim instanceof PlayerEntity) || den == null || !den.playerFoes.contains(victim.getUuid())) return original;
        return new DamageSource(original.getTypeRegistryEntry(), original.getSource(), adult) {
            @Override public Text getDeathMessage(LivingEntity killed) {
                return Text.translatable("death.attack.ssc_addon.orcafis_revenge", killed.getDisplayName());
            }
        };
    }

    boolean enraged() { return den != null && !adult.isFather() && !den.foes.isEmpty(); }
    boolean restrictCombat() { return target != null || den != null && (adult.isFather() || den.duty != Duty.REST); }
    LivingEntity target() { return target; }

    public boolean canHunt(PlayerEntity player) {
        if (den == null) return !adult.isFather();
        UUID id = player.getUuid();
        if (restrictCombat() || den.isCalf(player) || den.foes.contains(id)) return false;
        if (den.threats.containsKey(id)) return true;
        if (den.calves.isEmpty()) return true;
        if (player.getVehicle() instanceof PlayerEntity mount && den.isCalf(mount)) return false;
        for (UUID child : den.calves.keySet()) {
            ServerPlayerEntity sibling = adult.getServer().getPlayerManager().getPlayer(child);
            if (sibling != null && sibling.getWorld() == adult.getWorld() && sibling.squaredDistanceTo(player) <= 64 * 64
                    && OrcafisBabyForm.is(sibling) && WhitelistUtils.explicitFriend(sibling, player)) return false;
        }
        return true;
    }

    boolean canHit(LivingEntity victim) {
        if (den == null) return victim == target && adult.getWorld().getTime() < wildThreatUntil;
        if (rescue != null || den.isCalf(victim)) return false;
        return den.foes.contains(victim.getUuid()) || den.threats.getOrDefault(victim.getUuid(), 0L) > adult.getWorld().getTime();
    }

    private LivingEntity opponent(ServerWorld world) {
        // Keep an engaged target until it leaves the outer boundary. Never use this as a chunk ticket.
        if (den.threats.isEmpty() && den.foes.isEmpty()) return null;
        boolean retain = target != null && canHit(target) && adult.canDefendAgainst(target)
                && (den.home.isWithinDistance(target.getPos(), 96) || localThreat(target));
        if (retain && (den.threats.isEmpty() || localThreat(target))) return target;
        if (adult.age % 5 != 0) return retain ? target : null;
        LivingEntity best = null;
        double distance = Double.MAX_VALUE;
        for (UUID id : den.threats.keySet()) {
            if (!(world.getEntity(id) instanceof LivingEntity enemy) || !localThreat(enemy)
                    || !adult.canDefendAgainst(enemy)) continue;
            if (!retain && den.duty == Duty.REST && adult.nest() != null && enemy instanceof ServerPlayerEntity player
                    && adult.nest().canCapture(player) && !den.foes.contains(id) && OrcafisIncubation.eligible(player)) continue;
            double score = adult.squaredDistanceTo(enemy);
            if (score < distance) { best = enemy; distance = score; }
        }
        if (best != null) return best;
        if (retain) return target;
        for (UUID id : den.foes) {
            if (world.getEntity(id) instanceof LivingEntity enemy && den.home.isWithinDistance(enemy.getPos(), 64)
                    && adult.canDefendAgainst(enemy)) return enemy;
        }
        return null;
    }

    private boolean localThreat(LivingEntity enemy) {
        if (den.threats.getOrDefault(enemy.getUuid(), 0L) <= adult.getWorld().getTime()
                || adult.squaredDistanceTo(enemy) > 96 * 96) return false;
        if (den.home.isWithinDistance(enemy.getPos(), 96)) return true;
        if (den.duty != Duty.ESCORT && den.duty != Duty.HOMEWARD) return false;
        ServerPlayerEntity escorted = adult.getServer().getPlayerManager().getPlayer(den.requester);
        return escorted != null && escorted.getWorld() == adult.getWorld() && escorted.squaredDistanceTo(enemy) <= 64*64;
    }

    boolean tick(OrcafisEncounter movement, boolean frozen) {
        if (den == null) {
            if (target != null && (!canHit(target) || !adult.canDefendAgainst(target)
                    || adult.squaredDistanceTo(target) > 96 * 96)) target = null;
            return false;
        }
        ServerWorld world = (ServerWorld) adult.getWorld();
        if (adult.seaHorizon() != 0 && (rescue != null || den.home.isWithinDistance(adult.getPos(), 20)
                || target != null && adult.squaredDistanceTo(target) <= 20 * 20)) adult.setSeaHorizon(0);
        if (!adult.isFather() && den.duty == Duty.HOMEWARD && (rescue != null || brooding() || frozen)) den.finish();
        if (rescue != null) {
            if (rescue.tick(world, adult, den)) {
                den.awaitingRescue(adult.isFather(), null);
                rescue = null;
            }
            return true;
        }
        if (brooding()) {
            // Leave the existing egg delivery, heat and retrieval states completely in charge.
            target = null;
            return false;
        }
        if (target == null && movement.threatId() != null
                && world.getEntity(movement.threatId()) instanceof LivingEntity previous) target = previous;
        target = opponent(world);
        if (target != null) {
            if (!adult.isFather() && den.duty == Duty.HOMEWARD) den.finish();
            if (!adult.isFather()) OrcafisVoyage.summon(world, den, target.getBlockPos());
            return false;
        }
        if (den.duty == Duty.REST || adult.isFather() && !den.motherDead) {
            if (!adult.isFather()) return false;
            if (!frozen) OrcafisVoyage.guard(world, adult, den, movement);
            return true;
        }
        if (!frozen) doTask(world, movement);
        return true;
    }

    private void doTask(ServerWorld world, OrcafisEncounter movement) {
        ServerPlayerEntity child = world.getServer().getPlayerManager().getPlayer(den.requester);
        boolean present = child != null && child.getWorld() == world && child.isAlive()
                && !child.isSpectator() && OrcafisBabyForm.is(child);
        Calf calf = den.calves.get(den.requester);
        if (den.duty == Duty.FISH) {
            if (!den.returning) {
                // Travel counts toward the two minutes, but a catch requires water.
                boolean sailing = sail(world, movement);
                if ((!sailing || calf.fishing <= 1) && !adult.waterAtFeet()) {
                    if (++waitingForWater < 200) return;
                    waitingForWater = 0;
                    if (present) tell(child, "no_water");
                    den.finish();
                    return;
                }
                waitingForWater = 0;
                if (calf.fishing > 1) {
                    calf.fishing--;
                    if (calf.fishing % 20 == 0) den.dirty();
                    return;
                }
                OrcafisVoyage.finishCatch(world, den, calf);
                fishingGround = null;
                nextGroundSearch = 0;
            }
            Vec3d home = Vec3d.ofBottomCenter(den.home);
            if (followHome(movement, home, 4)) {
                if (present && adult.squaredDistanceTo(child) <= 16 * 16) OrcafisVoyage.giveFish(child, den, calf);
                else if (present) tell(child, "waiting");
                adult.playSound(OrcafisSounds.AMBIENT, 1.4f, 1f);
                den.finish();
            }
            return;
        }
        if (!present) { den.finish(); return; }
        if (den.duty == Duty.HOMEWARD) {
            double gap = adult.squaredDistanceTo(child);
            if (OrcafisHomeSwim.shouldStop(child, den.home, gap)) {
                den.finish();
                return;
            }
            // Let a calf negotiate a corner before continuing. Rejoin without towing or teleporting it.
            waitingForCalf = gap > (waitingForCalf ? 9 * 9 : 12 * 12);
            if (waitingForCalf) adult.idleMotion(adult.waterAtFeet() ? Motion.SWIM : Motion.REST);
            else followHome(movement, Vec3d.ofBottomCenter(den.home), 2.5);
            return;
        }
        if (den.duty == Duty.ESCORT) {
            follow(movement, child.getPos(), 5);
            return;
        }
        // Teacher leaves a moving wake for the calf to follow with its normal rush binding.
        if (world.getTime() - den.requestAt > 1200) { den.finish(); return; }
        if (den.lessonTicks == 0) {
            if (!follow(movement, child.getPos(), adult.waterAtFeet() ? 6 : 1.5)
                    || !child.isTouchingWater() || !adult.waterAtFeet()) return;
            den.lessonTicks = 1;
            adult.playSound(OrcafisSounds.RUSH, 1.2f, 1f);
            adult.face(Vec3d.fromPolar(0, child.getYaw()), 180);
            tell(child, "rush_now");
        }
        if (den.lessonTicks < 24) {
            den.lessonTicks++;
            Vec3d ahead = adult.getPos().add(Vec3d.fromPolar(0, adult.getYaw()).multiply(6));
            if (adult.waterAtFeet()) {
                adult.idleMotion(Motion.SWIM);
                movement.swimTo(ahead);
            }
            world.spawnParticles(ParticleTypes.SPLASH, adult.getX(), adult.getY() + .5, adult.getZ(), 14, 1.2, .3, 1.2, .16);
        } else adult.idleMotion(adult.waterAtFeet() ? Motion.SWIM : Motion.REST);
    }

    boolean sail(ServerWorld world, OrcafisEncounter movement) {
        if (den.seaward != null && distanceOut() < 20) {
            follow(movement, OrcafisVoyage.channel(world, den), 1);
            return true;
        }
        if (adult.waterAtFeet() && adult.seaHorizon() == 0) adult.setSeaHorizon(OrcafisVoyage.horizon(world));
        long now = world.getTime();
        if (now >= nextGroundSearch || fishingGround != null && fishingGround.isWithinDistance(adult.getPos(), 3)) {
            fishingGround = OrcafisVoyage.outward(world, den, adult);
            nextGroundSearch = now + 40;
        }
        if (fishingGround == null) return false;
        follow(movement, Vec3d.ofBottomCenter(fishingGround), 1);
        return true;
    }

    private double distanceOut() {
        return (adult.getX() - den.home.getX() - .5) * den.seaward.getOffsetX()
                + (adult.getZ() - den.home.getZ() - .5) * den.seaward.getOffsetZ();
    }

    boolean followHome(OrcafisEncounter movement, Vec3d home, double radius) {
        double out = den != null && den.seaward != null ? distanceOut() : 0;
        // An undercut beach can have open water directly below the nest. Swim
        // out from under the shelf before trying to rise onto the beach again.
        if (den != null && den.seaward != null && out < OrcafisNest.SHALLOWS_DISTANCE
                && adult.getY() < home.y - 4 && adult.waterAtFeet() && adult.squaredDistanceTo(home) < 24 * 24) {
            follow(movement, OrcafisVoyage.channel(adult.getWorld(), den), 1);
            return false;
        }
        if (out >= 17) {
            double side = den.seaward.getOffsetX() == 0 ? adult.getX() - home.x : adult.getZ() - home.z;
            if (Math.abs(side) > 1) {
                // A parent surfacing beside the channel should merge towards shore,
                // without turning back into the other parent's fishing ground.
                Vec3d waypoint = out < OrcafisNest.SEA_EXIT_DISTANCE
                        ? Vec3d.ofCenter(den.home.offset(den.seaward, OrcafisNest.SHALLOWS_DISTANCE)
                                .withY(adult.getWorld().getSeaLevel() - 1))
                        : OrcafisVoyage.channel(adult.getWorld(), den);
                follow(movement, waypoint, .5);
                return false;
            }
        }
        return follow(movement, home, radius);
    }

    static boolean reached(double squaredDistance, double radius) {
        double stop = radius + .04;
        return squaredDistance <= stop * stop;
    }

    boolean follow(OrcafisEncounter movement, Vec3d goal, double radius) {
        return follow(movement, goal, radius, false);
    }

    boolean patrol(OrcafisEncounter movement, Vec3d point) {
        return lastFollowTick == adult.age - 1 && stuck >= 12 || follow(movement, point, 1, true);
    }

    private boolean follow(OrcafisEncounter movement, Vec3d goal, double radius, boolean patrolling) {
        if (lastFollowTick != adult.age - 1) {
            following = false;
            followSpeed = 0;
            stuck = 0;
        }
        lastFollowTick = adult.age;
        Vec3d delta = goal.subtract(adult.getPos());
        double squaredDistance = delta.lengthSquared();
        double distance = Math.sqrt(squaredDistance);
        boolean atGoal = reached(squaredDistance, radius);
        boolean wet = adult.waterAtFeet();
        boolean escort = den != null && den.duty == Duty.ESCORT && !adult.isFather();
        Motion current = adult.motion();
        if (current == Motion.BURROW_EXIT && adult.motionTick(0) < current.ticks) return false;
        boolean underground = current == Motion.BURROW || current == Motion.BURROW_ENTER;
        boolean longChase = escort && distance > 22 && delta.horizontalLengthSquared() > 100;
        if (!wet && ((underground || longChase) && distance > radius + 2.5
                || stuck >= 40 && !atGoal)) {
            adult.idleMotion(Motion.BURROW);
            if (adult.motion() == Motion.BURROW) adult.burrowTowards(goal, .56);
            stuck = 0;
            following = true;
            followSpeed = 0;
            return false;
        }
        if (!wet && underground) {
            if (current == Motion.BURROW_ENTER && adult.motionTick(0) < current.ticks) return false;
            adult.begin(Motion.BURROW_EXIT);
            return false;
        }
        // A stopped mother only starts walking again at seven blocks. Approach the child's
        // speed before reaching five instead of alternating a full step with an idle tick.
        if (atGoal || escort && !following && distance < radius + 2) {
            if (!wet && !adult.isOnGround() && delta.y < 0) {
                OrcafisHabitat.settle(adult);
                if (!adult.isOnGround()) return false;
            }
            following = false;
            followSpeed = 0;
            stuck = 0;
            adult.idleMotion(wet ? Motion.SWIM : Motion.REST);
            return true;
        }
        following = true;
        boolean homeward = den != null && den.duty == Duty.HOMEWARD && !adult.isFather();
        double maxSpeed = wet ? (homeward ? .34 : .48) : escort ? .33 : .23;
        if (patrolling) maxSpeed = wet ? .20 : .115;
        double desired = Math.min(maxSpeed, (distance - radius) * .24);
        followSpeed += (desired - followSpeed) * .35;
        double speed = Math.min(distance - radius, Math.max(.04, followSpeed));
        Vec3d before = adult.getPos();
        adult.idleMotion(wet ? Motion.SWIM : Motion.WALK);
        movement.followFamily(goal, delta, speed, wet);
        boolean moved = adult.squaredDistanceTo(before) > .0001;
        if (!wet && moved) OrcafisSounds.tick(adult, Motion.WALK, (int)adult.motionTick(0), true);
        if (!moved) stuck++;
        else stuck = 0;
        return false;
    }
}
