package net.jackcooper.shapeShifterCurseAddon.spell;

import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.jackcooper.shapeShifterCurseAddon.spell.config.SpellConfig;
import net.jackcooper.shapeShifterCurseAddon.spell.spells.FrostSpikeSpell;
import net.minecraft.resource.Resource;
import net.minecraft.resource.ResourceManager;
import net.minecraft.util.Identifier;
import net.minecraft.util.JsonHelper;

import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import net.jackcooper.shapeShifterCurseAddon.balance.BalanceIntegration;
import net.jackcooper.shapeShifterCurseAddon.network.JsonSnapshotSync;
import net.jackcooper.shapeShifterCurseAddon.network.JsonSnapshotWire;
import net.jackcooper.shapeShifterCurseAddon.network.SscAddonNetworking;
import net.jackcooper.shapeShifterCurseAddon.spell.spells.BeepSheepSpell;
import net.jackcooper.shapeShifterCurseAddon.spell.spells.BanishmentSpell;
import net.jackcooper.shapeShifterCurseAddon.spell.spells.CalamityPactSpell;
import net.jackcooper.shapeShifterCurseAddon.spell.spells.CompanionResonanceSpell;
import net.jackcooper.shapeShifterCurseAddon.spell.spells.CorruptMistSpell;
import net.jackcooper.shapeShifterCurseAddon.spell.spells.CurseCircleSpell;
import net.jackcooper.shapeShifterCurseAddon.spell.spells.CurseMarkSpell;
import net.jackcooper.shapeShifterCurseAddon.spell.spells.DeathFinaleSpell;
import net.jackcooper.shapeShifterCurseAddon.spell.spells.DomainSpell;
import net.jackcooper.shapeShifterCurseAddon.spell.spells.DreadWhisperSpell;
import net.jackcooper.shapeShifterCurseAddon.spell.spells.ExplosionSpell;
import net.jackcooper.shapeShifterCurseAddon.spell.spells.FalseWitchcraftSpell;
import net.jackcooper.shapeShifterCurseAddon.spell.spells.FinalitySpell;
import net.jackcooper.shapeShifterCurseAddon.spell.spells.FireBoltSpell;
import net.jackcooper.shapeShifterCurseAddon.spell.spells.FlameNovaSpell;
import net.jackcooper.shapeShifterCurseAddon.spell.spells.FrostArmorSpell;
import net.jackcooper.shapeShifterCurseAddon.spell.spells.FrostNovaSpell;
import net.jackcooper.shapeShifterCurseAddon.spell.spells.FrostWallSpell;
import net.jackcooper.shapeShifterCurseAddon.spell.spells.IceBarrageSpell;
import net.jackcooper.shapeShifterCurseAddon.spell.spells.LightEaterSpell;
import net.jackcooper.shapeShifterCurseAddon.spell.spells.LunarMendSpell;
import net.jackcooper.shapeShifterCurseAddon.spell.spells.LunarPhaseSpell;
import net.jackcooper.shapeShifterCurseAddon.spell.spells.LunarVeilSpell;
import net.jackcooper.shapeShifterCurseAddon.spell.spells.MeteorSpell;
import net.jackcooper.shapeShifterCurseAddon.spell.spells.MoonlightArrowSpell;
import net.jackcooper.shapeShifterCurseAddon.spell.spells.PocketSpaceSpell;
import net.jackcooper.shapeShifterCurseAddon.spell.spells.ReturningMoonSpell;
import net.jackcooper.shapeShifterCurseAddon.spell.spells.SpaceBlinkSpell;
import net.jackcooper.shapeShifterCurseAddon.spell.spells.SpaceRecallSpell;
import net.jackcooper.shapeShifterCurseAddon.spell.spells.SpaceStrideSpell;
import net.jackcooper.shapeShifterCurseAddon.spell.spells.SummonLunarSpiritSpell;
import net.jackcooper.shapeShifterCurseAddon.spell.spells.SummonStoneGolemSpell;
import net.jackcooper.shapeShifterCurseAddon.spell.spells.TaotieSovereignSpell;
import net.jackcooper.shapeShifterCurseAddon.spell.spells.VoidDevourSpell;
import net.jackcooper.shapeShifterCurseAddon.spell.spells.VoidErosionSpell;
import net.jackcooper.shapeShifterCurseAddon.spell.spells.WrathMarkSpell;
import net.minecraft.server.network.ServerPlayerEntity;

/**
 * 魔法注册表（jackcooper）：id → {@link Spell}。仿 Iron's Spellbooks 的注册架构——
 * <b>Java 侧只注册行为类（单例），数值由 JSON 数据包注入</b>（{@code data/ssc_addon/ssca_spells/<path>.json}）。
 *
 * <p>加载链路：</p>
 * <ol>
 *   <li>{@code SscAddon.onInitialize} 调 {@link #init()} 注册所有内置行为类（此时数值为 fallback）；</li>
 *   <li>服务端 datapack reload（{@link #reload}）扫描 JSON 并逐法术注入配置；</li>
 *   <li>多人环境：客机加入时服务端 S2C 推送原始 JSON（{@link #getRawJson()}），
 *       客户端 {@link #applyClientSync} 重建镜像——客机自己的 resources 里没有服务器的数据包。</li>
 * </ol>
 *
 * <p>所有已注册法术先完整解析成候选表；缺文件或无效耗能使本次重载失败。
 * 全局重载成功后才提交，客户端也先校验整张表再替换镜像。</p>
 *
 * <p>用 {@link LinkedHashMap} 保持注册顺序（供 REI/JEI 或书内展示按序）。</p>
 */
public final class SpellRegistry implements SimpleSynchronousResourceReloadListener {
	private static final Map<Identifier, Spell> SPELLS = new LinkedHashMap<>();
	// 卷轴只存本模组的路径。索引仅由注册填充，避免渲染每个面时重新构造并校验标识。
	private static final Map<String, Identifier> LOCAL_IDS = new HashMap<>();
	/** 原始 JSON 文本镜像（id path → json），供 S2C 同步给客机。 */
	private volatile Map<String, String> rawJson = Map.of();
    private volatile Map<String, SpellConfig> serverConfigs = Map.of();
    private volatile Map<String, SpellConfig> clientConfigs = Map.of();
    private Map<String, String> pendingRaw;
    private Map<String, SpellConfig> pendingConfigs;

    public SpellConfig configFor(String path, SpellConfig fallback) {
        var configs = BalanceIntegration.isClientThread()
                ? clientConfigs : serverConfigs;
        return configs.getOrDefault(path, fallback);
    }
    public synchronized void commitPending() {
        if (pendingConfigs == null) return;
        rawJson = pendingRaw;
        serverConfigs = pendingConfigs;
        discardPending();
    }
    public synchronized void discardPending() { pendingConfigs = null; pendingRaw = null; }
    public synchronized void clearServer() { discardPending(); serverConfigs = Map.of(); rawJson = Map.of(); }
    public void clearClient() { clientConfigs = Map.of(); }
    public void sendTo(ServerPlayerEntity player) {
        sendTo(player, false);
    }
    public void sendTo(ServerPlayerEntity player, boolean force) {
        JsonSnapshotSync.send(player,
                SscAddonNetworking.PACKET_SPELL_CONFIG_SYNC, getRawJson(), force);
    }

	public static final SpellRegistry INSTANCE = new SpellRegistry();
	private static final Identifier LISTENER_ID = new Identifier("ssc_addon", "spell_configs");
	private static final String DIR = "ssca_spells";
	private static final String LEGACY_DIR = "spells";

	private SpellRegistry() {
	}

	// ---- 行为类注册（mod 初始化期，一次性）----

	public static void register(Spell spell) {
		Identifier id = spell.getId();
		SPELLS.put(id, spell);
		if ("ssc_addon".equals(id.getNamespace())) {
			LOCAL_IDS.put(id.getPath(), id);
		}
	}

	public static Spell get(Identifier id) {
		return id == null ? null : SPELLS.get(id);
	}

	/** 按 path 取魔法（命名空间恒 {@code ssc_addon}）。 */
	public static Spell get(String path) {
		if (path == null || path.isEmpty()) {
			return null;
		}
		Identifier id = LOCAL_IDS.get(path);
		return SPELLS.get(id != null ? id : new Identifier("ssc_addon", path));
	}

	public static Collection<Spell> all() {
		return SPELLS.values();
	}

	/** 注册所有内置魔法行为类（数值等待 JSON 注入）。
	 *  按系别聚簇注册（与 {@link FormationElement} 枚举序一致：火→冰→月辉→诅咒→召唤→虚无→空间），
	 *  创造页「法术」页内同系卷轴紧挨展示；LinkedHashMap 保序（见类注释）。 */
	public static void init() {
		// —— 火系（对立冰）——
		register(new FireBoltSpell());       // 火球术
		register(new FlameNovaSpell());     // 烈焰新星
		register(new MeteorSpell());        // 陨火术
		register(new TaotieSovereignSpell());
		register(new ExplosionSpell());      // 爆裂魔法（红色单级）
		// —— 冰系（对立火）——
		register(new FrostSpikeSpell());                                                        // 冰锥
		register(new IceBarrageSpell());    // 冰锥齐射
		register(new FrostNovaSpell());     // 冰霜新星
		register(new FrostArmorSpell());    // 霜甲术
		register(new FrostWallSpell());
		// —— 月辉系（对立诅咒）——
		register(new MoonlightArrowSpell());  // 月光箭
		register(new LunarMendSpell());       // 月华治愈
		register(new LunarVeilSpell());       // 月幕
		register(new LunarPhaseSpell());      // 月相（按住描边锁定，松手百分比换血）
		register(new ReturningMoonSpell());
		// —— 诅咒系（对立月辉）——
		register(new CurseMarkSpell());       // 诅咒标记
		register(new DreadWhisperSpell());    // 恐惧低语
		register(new CorruptMistSpell());     // 腐蚀之雾
		register(new WrathMarkSpell());
		register(new CurseCircleSpell());
		// —— 召唤系（对立虚无）——
		register(new SummonLunarSpiritSpell()); // 召唤月灵
		register(new CompanionResonanceSpell()); // 伙伴共鸣
		register(new BeepSheepSpell());        // 羊了个羊（鸡蛋式咩弹，命中变羊）
		register(new CalamityPactSpell());
		register(new SummonStoneGolemSpell());
		// —— 虚无系（对立召唤）——
		register(new VoidDevourSpell());      // 虚空吞噬
		register(new VoidErosionSpell());     // 虚空侵蚀
		register(new FalseWitchcraftSpell());
		register(new LightEaterSpell());
		register(new DeathFinaleSpell());
		// —— 空间系 ——
		register(new SpaceBlinkSpell());      // 空间跳跃
		register(new SpaceStrideSpell());     // 空间漫步
		register(new SpaceRecallSpell());     // 空间归途
		register(new PocketSpaceSpell());     // 随身空间
		register(new BanishmentSpell());
		register(new DomainSpell());
		register(new FinalitySpell());
	}

	// ---- datapack reload（服务端 / 单人；客机走 applyClientSync 镜像）----

	@Override
	public Identifier getFabricId() {
		return LISTENER_ID;
	}

    private record SpellResource(Identifier id, Resource resource, int rank) {}

    // Spell Engine 会把所有命名空间的 spells/*.json 当作自己的法术。内置配置只放在专用目录。
    // 旧数据包仍可覆盖内置值。按包优先级选定文件，同包先查旧目录、再由新目录覆盖。
    private static Map<String, SpellResource> selectResources(ResourceManager manager) {
        Map<String, Integer> packOrder = new HashMap<>();
        manager.streamResourcePacks().forEachOrdered(pack -> packOrder.put(pack.getName(), packOrder.size()));
        Map<String, SpellResource> selected = new LinkedHashMap<>();
        for (String directory : new String[]{LEGACY_DIR, DIR}) {
            var files = manager.findResources(directory,
                    id -> id.getNamespace().equals("ssc_addon") && id.getPath().endsWith(".json"));
            for (var entry : files.entrySet()) {
                Identifier id = entry.getKey();
                String path = id.getPath();
                String name = path.substring(path.lastIndexOf('/') + 1, path.length() - 5);
                if (name.startsWith("_") || !LOCAL_IDS.containsKey(name)) continue;
                Resource resource = entry.getValue();
                int rank = packOrder.getOrDefault(resource.getResourcePackName(), -1);
                SpellResource previous = selected.get(name);
                if (previous != null && previous.rank() > rank) continue;
                if (previous != null && previous.rank() == rank && previous.id().getPath().startsWith(directory + "/")) {
                    throw new IllegalArgumentException("Duplicate spell config in " + resource.getResourcePackName()
                            + ": " + previous.id() + " and " + id);
                }
                selected.put(name, new SpellResource(id, resource, rank));
            }
        }
        return selected;
    }

    @Override
    public synchronized void reload(ResourceManager manager) {
        discardPending();
        Map<String, String> loaded = new LinkedHashMap<>();
        Map<String, SpellConfig> configs = new LinkedHashMap<>();
        for (var entry : selectResources(manager).entrySet()) {
            String name = entry.getKey();
            SpellResource file = entry.getValue();
            try (var input = file.resource().getInputStream()) {
                String json = new String(input.readAllBytes(), StandardCharsets.UTF_8);
                configs.put(name, parseConfig(json, name));
                loaded.put(name, json);
            } catch (Exception invalid) {
                throw new IllegalArgumentException("Invalid spell resource " + file.id() + " in "
                        + file.resource().getResourcePackName(), invalid);
            }
        }
        for (Spell spell : SPELLS.values()) {
            if (!configs.containsKey(spell.getId().getPath()))
                throw new IllegalArgumentException("Missing spell config: " + spell.getId());
        }
        JsonSnapshotWire.encode(loaded);
        pendingRaw = Map.copyOf(loaded);
        pendingConfigs = Map.copyOf(configs);
    }

	/** 解析并注入配置（服务端 reload 与客机 S2C 镜像共用，保证两端解析一致）。 */
    private static SpellConfig parseConfig(String json, String path) {
        SpellConfig config = SpellConfig.fromJson(JsonHelper.deserialize(json));
        if (!config.manaCostConfigured) throw new IllegalArgumentException("Missing/invalid mana_cost: " + path);
        return config;
    }

	/** 客户端收到 S2C 同步后重建配置镜像（多人环境下客户端无 datapack 数据）。 */
    public void applyClientSync(Map<String, String> raw) {
        Map<String, SpellConfig> configs = new LinkedHashMap<>();
        for (var entry : raw.entrySet()) {
            if (get(entry.getKey()) == null) throw new IllegalArgumentException("Unknown server spell " + entry.getKey());
            configs.put(entry.getKey(), parseConfig(entry.getValue(), entry.getKey()));
        }
        for (Identifier id : SPELLS.keySet()) {
            if (!configs.containsKey(id.getPath()))
                throw new IllegalArgumentException("Missing server spell " + id);
        }
        clientConfigs = Map.copyOf(configs);
    }

	/** 各法术的原始 JSON 文本（用于 S2C 同步转发）。 */
	public Map<String, String> getRawJson() {
		synchronized (this) {
			return Collections.unmodifiableMap(new LinkedHashMap<>(rawJson));
		}
	}

	/** 配置注入桥：{@link Spell} 基类的包级注入方法由此接口转 public 调用。 */
	public interface SpellConfigInjector {
		void ssc_addon$applyConfig(SpellConfig config);
	}
}

