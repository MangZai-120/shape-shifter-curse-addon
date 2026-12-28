# 契灵 · SP 使魔红狐

![](../assets/forms/contract_mark.png){ width="30" height="30" } **按标记颜色决定是追击还是引导**

黄标后先靠近。橙标等 3 秒再按一次升级到红标。红标目标已经受重伤时用魂跃追击，想回满魔力则继续等 3 秒，再按烙印引导 2 秒。两种收尾的奖励条件不同。

[实机操作](../tutorials/mancianima/index.html) · [形态总览](overview.md) · [灵界之主](sp_familiar_fox.md) · [MC 百科](https://www.mcmod.cn/item/947197.html)

Mancianima · `ssc_addon:familiar_fox_mancianima`

默认主技能 **契灵烙印**，副技能 **魂跃**。用[进化忆石](skills.md#familiar-fox-mancianima)学习移行换位、落日，脱战后在书里装配。下文按初始槽位说明，换招后以实际配装为准。

## 怎么获得 { #unlock }

SSC 的使魔红狐永久形态（`shape-shifter-curse:familiar_fox_3`）可在任意时间长按使用[进化石](../items/evolution_items.md) 1.6 秒。从[进化使魔](upgrade_familiar_fox.md)出发时，先点满主干，在进化 50 级选定契灵，再按相同条件使用道具。

8.1.1 正式版和 8.2.0-dev.39 公开测试版均有此形态。数值采用 8.2.0-dev.92 默认配置。

## 实战要点 { #play }

保持在目标 24 格内，拉得太远会退回黄标。红标保留 15 秒。准星压在生物上会显示绿色轮廓，稍微移开准星就能看清标记颜色。

普通魂跃冷却 3.5 秒，红标追击另计 10 秒。追击按目标已损生命的一半计算，默认上限为玩家 37 点、其他生物 74 点，再结算实际伤害修正。必须由追击击杀才能刷新技能、补满抗伤和魔力。

敲钟前确认村庄内的商人、守卫和撤离路线。离开区域会暂停袭击，回来能继续。离线或超过一个游戏日会终止，成功完成后才开始一天冷却。

## 操作与时机

| 招式教程 | 触发条件与结果 |
| --- | --- |
| ![](../assets/forms/contract_mark.png){ width="24" height="24" } [三段契灵烙印](../tutorials/mancianima/index.html#contract_mark) | 瞄准目标按主技能键，阶段就绪后再次按键升红，再按一次开始伤害引导。首次标记消耗15魔力。24格内标记转为橙色，等待3秒可升红。再等3秒可启动2秒引导，成功结算伤害后回满魔力。每阶段需要重新按键。红标可维持15秒，超过24格会退回黄标。默认首次标记冷却5秒，伤害引导成功再追加15秒。永久三阶段使魔可使用进化石获得契灵。 |
| ![](../assets/forms/soul_teleport.png){ width="24" height="24" } [魂跃的两种模式](../tutorials/mancianima/index.html#soul_teleport) | 直线模式按副技能键。平台模式按住预览、松开确认。默认消耗5魔力，最远8格，普通冷却3.5秒。平台模式会显示只有自己能看到的紫色落点。 |
| ![](../assets/forms/soul_teleport.png){ width="24" height="24" } [红标追击与击杀奖励](../tutorials/mancianima/index.html#red_execution) | 瞄准自己的有效红标目标，按副技能键。消耗20魔力，经过1秒引导后绕到目标后方，按目标已损失生命的50%计算伤害。追击实际击杀时，刷新主、副技能与联动冷却，并补满抗伤和魔力。对非玩家目标的伤害计算上限默认74，对玩家为37，最终掉血还受伤害修正影响。联动有独立10秒冷却。普通传送仍按3.5秒冷却。仅给目标上标记或普通击杀不等于完成这次追击奖励。 |
| ![](../assets/forms/contract_mark.png){ width="24" height="24" } [村民汲取](../tutorials/mancianima/index.html#contract_drain) | 主手空着，按住潜行键对村民或流浪商人按使用键。默认间隔3秒，每次恢复15魔力与3点饱食，并对非玩家目标造成6点基础伤害。白名单保护仍生效。它与普通交易、使魔原有汲取机制分别结算。 |
| ![](../assets/forms/contract_mark.png){ width="24" height="24" } [向唤魔者交换图腾](../tutorials/mancianima/index.html#contract_evoker) | 手持下界之星，对唤魔者按使用键。消耗1个下界之星，获得2个不死图腾。背包装不下时奖励会掉落。该交互属于形态能力。 |
| ![](../assets/forms/summon_vex.png){ width="24" height="24" } [敲钟袭击](../tutorials/mancianima/index.html#bell_raid) | 在附近有村民或商人的区域敲钟。经过10秒准备后，劫掠军进场，附近铁傀儡会追击契灵。清除标记名单中的商人后，掉落2个绿宝石块和1个不死图腾。成功完成后才计入1个MC天冷却。离开区域会暂停，返回可继续，一日超时或离线会结束这次会话。 |

## 资源、被动与法术联动

| 分项教程 | 触发条件与结果 |
| --- | --- |
| ![](../assets/forms/play_dead.png){ width="24" height="24" } [抗伤层数与恢复](../tutorials/mancianima/index.html#contract_guard) | 默认有两层抗伤，每层挡一次生物攻击，随后保护 4 刻。15 秒没有受到伤害后，每 15 秒恢复一层。环境伤害会重置等待时间，自己攻击不影响恢复。 |
| ![](../assets/forms/contract_mark.png){ width="24" height="24" } [红标攻防修正](../tutorials/mancianima/index.html#contract_duel) | 契灵对自己的红标目标伤害乘1.25。该目标对契灵的伤害乘0.75。这项修正随有效红标存在。它不会让所有敌人对你造成的伤害都降低。 |
| ![](../assets/forms/contract_mark.png){ width="24" height="24" } [追踪投射物法术](../tutorials/mancianima/index.html#homing) | 准星附近有可见敌人时，施放投射物类书内法术。在法术射程内、准星周围15度范围中选择可见合法目标，优先靠近准星中心者。额外支付10点原生魔力，使投射物追踪目标。锁到目标却魔力不足时拒绝起手。没有合法目标时正常直射，不扣追踪费。普通箭矢不因此获得追踪。投射物达到最大飞行距离后仍会消失。 |
| ![](../assets/forms/contract_mark.png){ width="24" height="24" } [魔力与劫掠者回馈](../tutorials/mancianima/index.html#mancianima_mana) | 契灵使用原生魔力驱动烙印、魂跃与追踪。附近10格每有一位劫掠者，每3秒额外回复1魔力，单次最多5点。自然恢复、附近劫掠者的回馈，以及技能完成后的回满是不同来源。 |
| ![](../assets/forms/wind_claws.png){ width="24" height="24" } [徒手与持械近战](../tutorials/mancianima/index.html#contract_melee) | 徒手使用固定绕甲伤害，默认对玩家基础2点，对非玩家生物基础4点。持械攻击伤害乘0.8。 |
| ![](../assets/forms/contract_mark.png){ width="24" height="24" } [普通远程武器削弱](../tutorials/mancianima/index.html#contract_projectiles) | 弓、弩和三叉戟类持久投射物，初速与伤害参数分别乘0.8。它们与上一项追踪法术是不同系统。箭矢实际掉血还受速度、护甲等因素影响，不能把伤害参数降低20%直接当作每次最终掉血都只降低20%。 |
| ![](../assets/forms/contract_mark.png){ width="24" height="24" } [扩展状态免疫](../tutorials/mancianima/index.html#contract_immunity) | 在原版使魔已有免疫之外，契灵还免疫缓慢、虚弱、挖掘疲劳等状态，以及部分附属状态。免疫某种状态也不等于免疫对应来源造成的一切直接伤害。 |
| ![](../assets/forms/contract_mark.png){ width="24" height="24" } [32格灵视与准星描边](../tutorials/mancianima/index.html#contract_sight) | 附近32格的生物带专属轮廓。准星目标显示绿色，移开准星后可看清黄、橙、红烙印颜色。 |
| ![](../assets/forms/contract_mark.png){ width="24" height="24" } [生物中立与阵营保护](../tutorials/mancianima/index.html#contract_neutral) | 靠近普通怪物，再攻击它。另尝试近战攻击劫掠者。普通怪物默认不主动锁定契灵，被成功攻击、激怒后可以反击。近战无法伤害劫掠阵营生物。坚守者和铁傀儡不受这项默认中立限制。中立不等于免伤，也不表示所有技能都会自动保护同阵营目标。白名单仍需正确设置。 |
| ![](../assets/forms/contract_mark.png){ width="24" height="24" } [村民与商人关系](../tutorials/mancianima/index.html#raider_relations) | 靠近村民、流浪商人，并尝试普通交易。村民和商人会退避，并受到移动速度修正。普通交易被拒绝。退避使用真实寻路。击杀掠夺和潜行汲取是另外两项交互。 |
| ![](../assets/forms/contract_mark.png){ width="24" height="24" } [村民掠夺](../tutorials/mancianima/index.html#contract_loot) | 击杀有交易内容的村民或流浪商人，查看实际掉落。从其交易列表抽取最多两份售卖物品。没有可用交易时掉落基础食物。另有30%概率额外掉落1至3个绿宝石。交易列表和职业会影响可掠夺的物品。 |
| ![](../assets/forms/fire_ring.png){ width="24" height="24" } [使魔施法亲和](../tutorials/mancianima/index.html#familiar_affinity) | 书内法术基础费用乘 0.85。实际崩解增量还要计算装备、熟练度和取整。原生魔力消耗单独结算。 |

## 可学招式

| 招式 | 触发条件与结果 |
| --- | --- |
| ![](../assets/forms/mancianima_swap.png){ width="24" height="24" } [移行换位](skills.md#familiar-fox-mancianima) | 花 10 魔力与 16 格内的目标互换位置，双方各自的朝向保留。玩家和友方也可选，落点危险会取消。冷却 5 秒。 |
| ![](../assets/forms/mancianima_sunset.png){ width="24" height="24" } [落日](skills.md#familiar-fox-mancianima) | 花 20 魔力让 32 格内的玩家失明或怪物失去仇恨，最长 10 秒。从目标背后 120° 范围命中时追加 200% 法术伤害。冷却 20 秒。 |

## 装备与限制

不能装备护腿和靴子。 [装备速查](../items/trinkets.md) · 绑定脚环。

## 信标天赋 { #perks }

下表列出这个形态下有单独说明的 SSC 天赋。购买前置和消耗看信标页，学会天赋不会替你点亮进化节点。

| 天赋 | 形态效果 |
| --- | --- |
| 偏折式防护 | 未举盾且魔力大于5时，受到的投射物伤害减少50%，每次消耗5魔力。保留契灵原有抗伤优先级，被抗伤完全挡下时不额外扣魔。 |
| 奉还式护盾 | 潜行举盾成功格挡投射物时，若魔力至少5，消耗5魔力并向攻击者发射一枚小火球。被契灵抗伤提前取消的伤害不算成功盾挡。 |
| 反射式汲取1 | 每次对敌方造成大于0.1的实际扣血时回复2魔力，逐次触发，无额外冷却。完全被盾牌、黄心或护盾抵消时不返魔。单纯施加烙印不返魔。 |
| 反射式汲取2 | 替换反射式汲取Ⅰ，每次对敌方造成大于0.1的实际扣血时回复4魔力。保留相同伤害判定和无额外冷却规则，不与Ⅰ叠加。 |
| 魔力值增幅1 | 角色魔力上限增加25。无其它加成时，契灵魔力上限由100提高到125。初次变身时当前魔力为 50。烙印与魂跃费用不变。 |
| 魔力值增幅2 | 替换魔力值增幅Ⅰ，角色魔力上限增加50，无其它加成时契灵魔力上限为150。烙印与魂跃保留原固定费用，斩杀仍按实际魔力上限回满。 |
| 半透法力场1 | 允许速度、急迫和隐身生效，统一为Ⅰ级，保留正常持续时间。契灵其余状态免疫不变，不新增药效缩时。 |
| 半透法力场2 | 替换半透法力场Ⅰ，再允许力量、水下呼吸和夜视，共六种Buff。统一为Ⅰ级，保留正常持续时间。契灵其余状态免疫不变。 |
| 魔药符纸化 | 背包内拿起纸，右键闪烁的西瓜片、发酵蛛眼或蜘蛛眼，消耗5魔力合成强力治疗、伤害或剧毒符纸。契灵可以右键发射原符纸，每种符纸冷却1秒。 |
