# 水晶之音 · SP 悦灵

![](../assets/forms/purify.png){ width="30" height="30" } **先看队友血线，再决定是否清场**

队友正在吃增益时，别把净化当成群体解控。先确认名单，再看附近红色和橙色轮廓的数量。只有一人受伤时，优先用治疗术留住群疗所需的能量。

[实机操作](../tutorials/crystal-sound/index.html) · [形态总览](overview.md) · [堕落之灵](sp_fallen_allay.md) · [MC 百科](https://www.mcmod.cn/item/925139.html)

Crystal Sound · `ssc_addon:allay_crystal_sound`

默认主技能 **群体净化**，副技能 **群体治疗**。可以在书中调整顺序，目前没有可用记忆道具学习的额外招式。

## 怎么获得 { #unlock }

SSC 的悦灵特殊形态（`shape-shifter-curse:allay_sp`）可在任意时间长按使用[进化石](../items/evolution_items.md) 1.6 秒。

8.1.1 正式版和 8.2.0-dev.39 公开测试版均有此形态。数值采用 8.2.0-dev.92 默认配置。

## 实战要点 { #play }

群体净化也会清掉自己的有益状态。它会打断大多数蓄力，却不能打断另一名悦灵正在蓄力的净化。净化后再给敌方生物添加的虚弱和缓慢仍会保留。

水晶能量上限 200，群疗要求至少 100，成功后清空。便携信标开启时会阻止自动回复。急救前先关信标，用远程命中补能，或拉开距离给群疗留出 3 秒安全时间。

法术造成真实生命损失时，附近受伤的白名单玩家可以平分治疗。满血玩家、宠物和召唤物不分走份额。开荒时还要留意自身生命上限较低，飞行挖掘也更慢。

## 操作与时机

| 招式教程 | 触发条件与结果 |
| --- | --- |
| ![](../assets/forms/purify.png){ width="24" height="24" } [群体净化](../tutorials/crystal-sound/index.html#purify) | 按主技能键，自动蓄力1.5秒。先清除自身与20格内未受白名单保护目标已有的全部增益、减益，再对敌方NPC施加虚弱II、缓慢I 15秒。成功冷却20秒。同时打断法术、群疗等主动蓄力，其他悦灵的净化蓄力除外。受到伤害进入4秒失败冷却。再次按键可取消。NPC后加减益保留，玩家持续净化规则不变。 |
| ![](../assets/forms/group_heal.png){ width="24" height="24" } [群体治疗](../tutorials/crystal-sound/index.html#group_heal) | 至少100能量时按副技能键，蓄力3秒。成功后消耗全部能量，治疗20格内符合增益白名单规则的目标，回复其最大生命的75%。冷却15秒。附加抗性提升I 10秒，以及按最大生命50%折算的黄心，持续30秒。黄心按4生命一档取整，20生命玩家实际获得12点，10生命水晶之音获得4点。 |
| ![](../assets/forms/group_heal.png){ width="24" height="24" } [图腾守护](../tutorials/crystal-sound/index.html#allay_totem) | 手持不死图腾按使用键激活，再放回自己的背包。20格内符合增益规则的友方或自身受到致命伤害时，消耗这个激活图腾代为免死。每次激活间隔20秒，同时只能持有一个激活图腾。离开持有者背包便失活。 |
| ![](../assets/forms/group_heal.png){ width="24" height="24" } [便携信标](../tutorials/crystal-sound/index.html#portable_beacon) | 手持信标按使用键开关。激活后保留在自己背包内。给自己和20格内符合增益规则的单位急迫II，每3秒消耗1能量。开启时暂停能量自动回复。信标离开自身背包也会关闭。已施加的急迫可保留到该次效果自然到期。 |
| ![](../assets/forms/group_heal.png){ width="24" height="24" } [治疗术（形态工具）](../tutorials/crystal-sound/index.html#allay_wand) | 选择快捷栏第一格的治疗术，对准20格内友方按使用键。每次消耗12能量，治疗目标8点生命，冷却2.5秒。需无遮挡并符合增益白名单规则。变身后会自动获得这件工具。使用后能量恢复暂停3.5秒。 |
| ![](../assets/forms/group_heal.png){ width="24" height="24" } [专属唱片机（形态工具）](../tutorials/crystal-sound/index.html#allay_portable_music) | 背包光标拿起唱片，对快捷栏第二格的唱片机右键充能。潜行键加使用键开关，普通使用键切换模式。每张唱片消耗后增加300充能，上限600。开启时每秒消耗1。20格内符合规则的单位获得移速加10%与急迫I，或每3秒回复1生命并持续获得抗性I与4点黄心。默认开启加速模式，切换模式冷却1秒。专属唱片机使用独立的充能。 |

## 资源、被动与法术联动

| 分项教程 | 触发条件与结果 |
| --- | --- |
| ![](../assets/forms/group_heal.png){ width="24" height="24" } [独行祝福与打断反馈](../tutorials/crystal-sound/index.html#solo_blessing) | 范围内没有其他可治疗玩家时完成群疗。自身仍获得75%最大生命治疗与黄心，另有力量II、抗性提升II各20秒，投射物伤害增加30%持续20秒。有其他符合规则的玩家，即使满血，也不触发独行祝福。群疗被伤害打断时只获得抗性提升I和速度I各10秒，失败冷却3秒。未完成的群疗不会扣光能量。 |
| ![](../assets/forms/group_heal.png){ width="24" height="24" } [水晶能量](../tutorials/crystal-sound/index.html#allay_energy) | 能量上限200，符合恢复条件时每8刻回复3点。净化、群疗完成及应急食品等会设置恢复暂停。便携信标开启或书内法术蓄力时也不会自动回复。 |
| ![](../assets/forms/group_heal.png){ width="24" height="24" } [应急食品](../tutorials/crystal-sound/index.html#allay_emergency) | 饱食度耗尽且至少有50能量时等待自动触发。消耗50能量，恢复1点饱食度。按每秒检查。触发后暂停能量恢复3.5秒。 |
| ![](../assets/forms/group_heal.png){ width="24" height="24" } [水晶护佑](../tutorials/crystal-sound/index.html#allay_guard) | 常规单次伤害上限为自身最大生命的25%。本配置最大生命10，因此该次伤害最多2.5。虚空与直接杀死类伤害不受这一上限保护。 |
| ![](../assets/forms/fluorescent_laser.png){ width="24" height="24" } [远程命中回复](../tutorials/crystal-sound/index.html#allay_ranged) | 远程命中每3.5秒可恢复最大能量的8%，并回复1点生命。200能量上限时回复16。 |
| ![](../assets/forms/group_heal.png){ width="24" height="24" } [生命感知](../tutorials/crystal-sound/index.html#allay_sight) | 大于80%为绿色。大于40%且不超过80%为橙色。不超过40%为红色。颜色表示当前生命比例。 |
| ![](../assets/forms/group_heal.png){ width="24" height="24" } [高级武器近战惩罚](../tutorials/crystal-sound/index.html#allay_melee) | 主手武器采掘等级大于1时，近战伤害乘0.5。铁、钻石等符合条件武器受到这一惩罚。饮食与装备限制仍保留，缩放食物不再额外豁免。创造飞行下的采掘减速与其他乘区分别计算。 |
| ![](../assets/forms/group_heal.png){ width="24" height="24" } [交易优惠](../tutorials/crystal-sound/index.html#allay_trade) | 对村民按使用键，打开实际交易界面。交互时获得短暂的村庄英雄II，用于本次交易优惠。交易后效果很快消失。 |
| ![](../assets/forms/group_heal.png){ width="24" height="24" } [伤害治疗联动](../tutorials/crystal-sound/index.html#allay_relay) | 用书内法术使敌人实际掉血，附近需有受伤友方玩家。敌人实际扣血的25%，平均治疗自身16格内受伤的白名单玩家，包含自己。每名玩家每次至少0.25生命，且不超过生命上限。满血玩家不占份额，宠物和召唤物不参与。实际产生治疗后，整次施法追加一次已付崩解的15%。自伤、友伤、吸收和过量伤害不计。 |
| ![](../assets/forms/group_heal.png){ width="24" height="24" } [召唤亲和](../tutorials/crystal-sound/index.html#crystal_summon_affinity) | 召唤系效果等级加1，上限5级。二级召唤月灵可以从 1 只变为 2 只。亲和后的效果等级与费用等级按各自规则结算，不把额外月灵当成饰品效果。 |
| ![](../assets/forms/group_heal.png){ width="24" height="24" } [月辉冷却亲和](../tutorials/crystal-sound/index.html#lunar_cooldown) | 月辉系法术冷却乘0.9。只治疗自己。与原生净化、群疗及图腾激活的冷却分别计算。 |

## 装备与限制

不能装备护腿和靴子。 [装备速查](../items/trinkets.md) · 治疗术、悦灵唱片机。
