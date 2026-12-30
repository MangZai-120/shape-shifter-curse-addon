package net.jackcooper.shapeShifterCurseAddon.util;

import net.jackcooper.shapeShifterCurseAddon.entity.BrainFruitEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.OrcafisEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.OrcafisFamily;
import net.jackcooper.shapeShifterCurseAddon.entity.OrcafisFamily.Parents;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.Angerable;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.jackcooper.shapeShifterCurseAddon.ability.AllaySPGroupHeal;
import net.jackcooper.shapeShifterCurseAddon.ability.NightmareSpookManager;
import net.jackcooper.shapeShifterCurseAddon.config.SSCAddonConfig;
import net.jackcooper.shapeShifterCurseAddon.spell.banishment.Banishment;

import java.util.Set;
import java.util.UUID;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 白名单工具类 - 统一判断技能是否应跳过某目标
 * <p>
 * 服务端总开关 SSCAddonServerConfig#whitelistEnabled（默认 true）：
 * - 开启：保留原白名单行为（玩家/驯服宠物/恕魔友方豁免；白名单非空时仅保护白名单）
 * - 关闭：攻击性技能 isProtected → 永远 false；强化类 isBuffTarget → 跳过敌对/Monster/未驯服的 Angerable（蜂/野生狼/北极熊/铁傀儡/末影人/僵尸猪灵等）
 */
public class WhitelistUtils {
    private static final Logger LOGGER = LoggerFactory.getLogger("ssc_addon/whitelist");

    /** 自定义模式标志 tag：保留给 GUI 显示；实际判定统一遵循“名单空/非空”规则。 */
    public static final String CUSTOM_MODE_TAG = "ssc_allay_wl_mode:custom";

    /** 生物白名单 tag 前缀。约定由"友军标记"物品写入玩家自身的 command tags：
     *  形如 {@code ssc_allay_wl_mob:<UUID>}。仅在自定义模式下生效。 */
    public static final String WHITELIST_MOB_TAG_PREFIX = "ssc_allay_wl_mob:";

    private WhitelistUtils() {
        throw new UnsupportedOperationException("Utility class");
    }

    /** 是否处于自定义模式。仅供 GUI 显示，不再影响战斗/治疗判定语义。 */
    public static boolean isCustomMode(ServerPlayerEntity player) {
        return player.getCommandTags().contains(CUSTOM_MODE_TAG);
    }

    /** 设置模式，返回是否真的发生了变化。 */
    public static boolean setCustomMode(ServerPlayerEntity player, boolean custom) {
        if (custom) return player.addCommandTag(CUSTOM_MODE_TAG);
        return player.getCommandTags().remove(CUSTOM_MODE_TAG);
    }

    // Fixed parents never count as manually marked mobs. Otherwise a child's empty whitelist
    // would silently stop protecting the other players it protects by default.
    public static Parents fixedParents(ServerPlayerEntity owner) {
        return SSCAddonConfig.server().whitelistEnabled ? OrcafisFamily.parentsOf(owner) : Parents.NONE;
    }

    private static boolean parent(UUID owner, LivingEntity target) {
        return target instanceof OrcafisEntity adult && adult.family.isParentOf(owner);
    }

    public static List<UUID> getWhitelistedMobUuids(ServerPlayerEntity player) {
        List<UUID> result = new ArrayList<>();
        for (String tag : player.getCommandTags()) {
            if (tag.startsWith(WHITELIST_MOB_TAG_PREFIX)) {
                String body = tag.substring(WHITELIST_MOB_TAG_PREFIX.length());
                // 支持扩展格式 <UUID>:<typeNs>:<typePath>，取第一段作为 UUID
                String uuidPart = body.contains(":") ? body.substring(0, body.indexOf(':')) : body;
                try {
                    result.add(UUID.fromString(uuidPart));
                } catch (IllegalArgumentException ignored) {
                    LOGGER.debug("Ignoring invalid whitelist UUID " + uuidPart, ignored);
                }
            }
        }
        result.sort(Comparator.comparing(UUID::toString));
        Parents parents = fixedParents(player);
        if (parents != Parents.NONE) {
            result.removeIf(parents::includes);
            if (parents.father() != null) result.add(0, parents.father());
            if (parents.mother() != null) result.add(0, parents.mother());
        }
        return result;
    }

    /** 读取生物白名单条目附加的 typeId 字符串（"ns:path" 形式），不存在则返回 null。 */
    public static String getMobTypeId(ServerPlayerEntity player, UUID mobUuid) {
        String prefix = WHITELIST_MOB_TAG_PREFIX + mobUuid.toString() + ":";
        for (String tag : player.getCommandTags()) {
            if (tag.startsWith(prefix)) {
                return tag.substring(prefix.length()); // ns:path
            }
        }
        return null;
    }

    /** 移除某个生物白名单条目（不论有无 typeId 后缀），返回是否真的发生了变化。 */
    public static boolean removeMobFromWhitelist(ServerPlayerEntity player, UUID mobUuid) {
        if (fixedParents(player).includes(mobUuid)) return false;
        String base = WHITELIST_MOB_TAG_PREFIX + mobUuid.toString();
        String prefix = base + ":";
        Set<String> tags = player.getCommandTags();
        boolean removed = tags.remove(base);
        // 同时移除带 typeId 后缀的形式
        Iterator<String> it = tags.iterator();
        while (it.hasNext()) {
            if (it.next().startsWith(prefix)) {
                it.remove();
                removed = true;
            }
        }
        return removed;
    }

    /** 判断某生物 UUID 是否在玩家的生物白名单内（兼容带 typeId 后缀的格式）。 */
    public static boolean isMobWhitelisted(ServerPlayerEntity player, UUID mobUuid) {
        return fixedParents(player).includes(mobUuid) || markedMob(player, mobUuid);
    }

    private static boolean markedMob(ServerPlayerEntity player, UUID mobUuid) {
        String base = WHITELIST_MOB_TAG_PREFIX + mobUuid.toString();
        String prefix = base + ":";
        for (String tag : player.getCommandTags()) {
            if (tag.equals(base) || tag.startsWith(prefix)) return true;
        }
        return false;
    }

    /**
     * 攻击性技能保护判定。返回 true 表示 attacker 的技能应跳过 target。
     */
    public static boolean isProtected(ServerPlayerEntity attacker, LivingEntity target) {
        if (target == attacker || target instanceof BrainFruitEntity fruit && attacker.getUuid().equals(fruit.owner())) return true;

        if (!SSCAddonConfig.server().whitelistEnabled) {
            return NightmareSpookManager.isIllusion(target);
        }

        return isProtectedByOwner(attacker, target);
    }

    /** Empty lists do not make every player friendly for placed traps. */
    public static boolean explicitFriend(ServerPlayerEntity owner, LivingEntity target) {
        return target == owner || ownedBy(owner, target)
                || parent(owner.getUuid(), target) && SSCAddonConfig.server().whitelistEnabled
                || owner.getCommandTags().contains(AllaySPGroupHeal.WHITELIST_TAG_PREFIX + target.getUuidAsString())
                || markedMob(owner, target.getUuid());
    }

    public static boolean ownedBy(ServerPlayerEntity owner, LivingEntity target) {
        if (target instanceof TameableEntity pet && owner.getUuid().equals(pet.getOwnerUuid())) return true;
        Set<String> tags = target.getCommandTags();
        if (tags.isEmpty()) return false;
        for (String tag : tags) {
            if (owner.getUuidAsString().equals(extractOwnerUuid(tag))) return true;
        }
        return false;
    }

    /** The familiar's combat orders always use its owner's friendly list. */
    public static boolean isProtectedByOwner(ServerPlayerEntity attacker, LivingEntity target) {
        if (NightmareSpookManager.isIllusion(target)) return true;
        if (parent(attacker.getUuid(), target) && SSCAddonConfig.server().whitelistEnabled) return true;
        if (target == attacker || target instanceof BrainFruitEntity fruit && attacker.getUuid().equals(fruit.owner())) return true;
        Set<String> tags = attacker.getCommandTags();
        // 默认白名单语义：名单空 → 保护玩家/宠物/召唤物；名单非空 → 仅名单内对象受保护。
        // 注意：生物白名单可能只写入 WHITELIST_MOB_TAG_PREFIX，因此必须一起计入“非空”。
        boolean whitelistEmpty = !hasAnyWhitelistEntry(tags);

        if (!whitelistEmpty && markedMob(attacker, target.getUuid())) {
            return true;
        }

        if (target instanceof BrainFruitEntity fruit && fruit.owner() != null) {
            return whitelistEmpty || tags.contains(AllaySPGroupHeal.WHITELIST_TAG_PREFIX + fruit.owner());
        }

        if (whitelistEmpty) {
            if (target instanceof PlayerEntity) return true;
            if (target instanceof TameableEntity tameable && tameable.getOwnerUuid() != null) {
                if (attacker.getServerWorld().getPlayerByUuid(tameable.getOwnerUuid()) != null) return true;
            }
            return hasOwnerTag(target);
        } else {
            if (tags.contains(AllaySPGroupHeal.WHITELIST_TAG_PREFIX + target.getUuidAsString())) return true;
            if (target instanceof TameableEntity tameable && tameable.getOwnerUuid() != null) {
                if (tags.contains(AllaySPGroupHeal.WHITELIST_TAG_PREFIX + tameable.getOwnerUuid().toString()))
                    return true;
            }
            for (String tag : target.getCommandTags()) {
                String ownerUuid = extractOwnerUuid(tag);
                if (ownerUuid != null
                        && tags.contains(AllaySPGroupHeal.WHITELIST_TAG_PREFIX + ownerUuid)) {
                    return true;
                }
            }
            return false;
        }
    }

    /**
     * 通过 ownerUuid 查找玩家后调用 isProtected。
     * 主人离线/跨维度时采用保守策略：保护玩家、已驯服宠物以及带 owner tag 的实体，
     * 避免持续实体（如冰风暴）在主人离线后误伤受保护目标。
     */
    public static boolean isProtected(UUID ownerUuid, ServerWorld world, LivingEntity target) {
        if (ownerUuid == null) return false;
        if (parent(ownerUuid, target) && SSCAddonConfig.server().whitelistEnabled) return true;
        // 跨维度查找：使用 server.getPlayerManager 而非 world.getPlayerByUuid
        // 关服瞬间或客户端世界，getServer() 可能返回 null —— 防御性判空，避免 NPE
        var server = world.getServer();
        ServerPlayerEntity owner = (server == null) ? null : server.getPlayerManager().getPlayer(ownerUuid);
        if (owner != null) {
            return isProtected(owner, target);
        }
        // 主人离线：保守保护玩家、已驯实体、带 owner tag 的生物
        if (!SSCAddonConfig.server().whitelistEnabled) return false;
        if (target instanceof PlayerEntity || target instanceof BrainFruitEntity fruit && fruit.owner() != null ||
            target instanceof TameableEntity tameable && tameable.getOwnerUuid() != null)
            return true;
        return hasOwnerTag(target);
    }

    /**
     * 强化/治疗类技能的目标判定。返回 true 表示 target 应该接收 buff。
     */
    public static boolean isBuffTarget(ServerPlayerEntity caster, LivingEntity target) {
        if (NightmareSpookManager.isIllusion(target)) return false;
        if (target == caster) return true;
        if (Banishment.separated(caster, target)) return false;
        if (target instanceof BrainFruitEntity fruit && caster.getUuid().equals(fruit.owner())) return true;

        if (!SSCAddonConfig.server().whitelistEnabled) {
            return !isHostileOrMonster(target);
        }

        if (parent(caster.getUuid(), target)) return true;
        Set<String> tags = caster.getCommandTags();
        // 与攻击保护判定保持一致：名单空时按默认友方集合；名单非空时仅名单内对象吃 buff。
        boolean whitelistEmpty = !hasAnyWhitelistEntry(tags);

        if (!whitelistEmpty && markedMob(caster, target.getUuid())) {
            return true;
        }

        if (target instanceof BrainFruitEntity fruit && fruit.owner() != null) {
            return whitelistEmpty || tags.contains(AllaySPGroupHeal.WHITELIST_TAG_PREFIX + fruit.owner());
        }

        if (whitelistEmpty) {
            if (target instanceof PlayerEntity) return true;
            if (target instanceof TameableEntity tameable && tameable.getOwnerUuid() != null) {
                if (caster.getServerWorld().getPlayerByUuid(tameable.getOwnerUuid()) != null) return true;
            }
            return hasOwnerTag(target);
        } else {
            if (tags.contains(AllaySPGroupHeal.WHITELIST_TAG_PREFIX + target.getUuidAsString())) return true;
            if (target instanceof TameableEntity tameable && tameable.getOwnerUuid() != null) {
                if (tags.contains(AllaySPGroupHeal.WHITELIST_TAG_PREFIX + tameable.getOwnerUuid().toString()))
                    return true;
            }
            for (String tag : target.getCommandTags()) {
                String ownerUuid = extractOwnerUuid(tag);
                if (ownerUuid != null
                        && tags.contains(AllaySPGroupHeal.WHITELIST_TAG_PREFIX + ownerUuid)) {
                    return true;
                }
            }
            return false;
        }
    }

    private static boolean hasOwnerTag(LivingEntity entity) {
        return hasEitherPrefix(entity.getCommandTags(), "owner:", "ssc_owner:");
    }

    /** 玩家白名单 tag 与生物白名单 tag 任一存在，都视为名单非空。 */
    private static boolean hasAnyWhitelistEntry(Set<String> tags) {
        return hasEitherPrefix(tags, AllaySPGroupHeal.WHITELIST_TAG_PREFIX, WHITELIST_MOB_TAG_PREFIX);
    }

    private static boolean hasEitherPrefix(Set<String> tags, String first, String second) {
        if (tags.isEmpty()) return false;
        for (String tag : tags) {
            if (tag.startsWith(first) || tag.startsWith(second)) return true;
        }
        return false;
    }

    /**
     * 抽取 owner tag 中的 UUID 字符串。兼容 owner: 与 ssc_owner: 两种前缀。
     */
    private static String extractOwnerUuid(String tag) {
        if (tag.startsWith("ssc_owner:")) return tag.substring("ssc_owner:".length());
        if (tag.startsWith("owner:")) return tag.substring("owner:".length());
        return null;
    }

    private static boolean isHostileOrMonster(LivingEntity entity) {
        if (entity instanceof HostileEntity || entity instanceof Monster) return true;
        // 中立但受击会激怒的生物（蜂、野生狼、北极熊、铁傀儡、僵尸猪灵、末影人等）
        // 已驯服的 Angerable（如驯服狼）视为友好可治疗
        if (entity instanceof Angerable) {
            return !(entity instanceof TameableEntity tame) || tame.getOwnerUuid() == null;
        }
        return false;
    }
}
