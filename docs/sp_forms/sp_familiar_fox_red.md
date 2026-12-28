# 红 · 剧情形态

![](../assets/forms/red_fire_ring.png){ width="30" height="30" } **穿透火球与随身药水**

让敌人在一条线上靠近，前 12 格用火球穿透，近身再开火环。需要喝药时先拉开距离，药水袋的饮用动作仍需时间。

[实机操作](../tutorials/red/index.html) · [形态总览](overview.md) · [MC 百科](https://www.mcmod.cn/item/953996.html)

Red · `ssc_addon:familiar_fox_red`

默认主技能 **火环**，副技能 **狐火火球**。用[月髓忆环](skills.md#familiar-fox)学习引魂灯、护主狐火，脱战后在书里装配。下文按初始槽位说明，换招后以实际配装为准。

## 怎么获得 { #unlock }

**限时变身**　SSC 永久使魔红狐在诅咒之月夜用月髓十字环时，默认有 5% 概率先成为红。另一种机会是[灵界之主](sp_familiar_fox.md)每次诅咒之月的首次判定，默认也是 5%。两种情况都持续 12000 刻，约 10 分钟，到期回到灵界之主。

**永久剧情**　收集[《月痕：灵界之主》](../lore/story_collection.md)第一至八章和尾声，以及[《使魔研究记录 FF-E-013》](../lore/familiar_research.md)，共 10 本，解锁「月痕之力」。以灵界之主在诅咒之月夜连续睡满 100 刻（5 秒），醒来后获得没有倒计时的红。

剧情红可随时用月髓十字环还原，不消耗道具。限时红请等倒计时结束。

8.1.1 正式版和 8.2.0-dev.39 公开测试版均有此形态。数值采用 8.2.0-dev.92 默认配置。

## 实战要点 { #play }

起始魔力 100，上限 120。恢复未暂停时每半秒回 1.5。50 点触发第一层减伤，达到 96 点时合计减伤 60%。低于 10 点开始受罚，低于 5 点惩罚加重。红相对人形少 4 点生命上限。

普通火环要求 99 魔力。戴蓝火护符后需要 119，每 4 刻耗 2.7，范围缩至 3.6 格。约每 16 刻造成 8 点基础伤害，附带 3 秒狐火，结束后冷却 28 秒。普通火环的维持门槛为 16。

先把常用药水放入袋内最左栏。第九快捷栏归药水袋使用，离开形态后袋子会被收回，剩余药水掉出。临时变身快结束时，避开岩浆、虚空和队友捡取范围。

## 操作与时机

| 招式教程 | 触发条件与结果 |
| --- | --- |
| ![](../assets/forms/red_fire_ring.png){ width="24" height="24" } [普通火环](../tutorials/red/index.html#red_ring) | 至少99点魔力时按主技能键开启，再按一次关闭。灼烧周围6格的敌人。默认每0.2秒消耗1.5魔力，每0.8秒结算5点基础伤害，并附加4秒狐火。对非玩家目标另有1.5倍伤害。 |
| ![](../assets/forms/red_fire_breath.png){ width="24" height="24" } [狐火火球](../tutorials/red/index.html#red_fireball) | 瞄准敌人，按副技能键。消耗20魔力，发射狐火火球。前12格可穿透生物。之后减速飞行，碰到生物或墙壁会爆炸。直接接触的目标还会产生腰部连锁火环。默认冷却5秒。穿透、爆炸和连锁分别为8点魔法、6点物理、4点物理基础伤害，对非玩家目标另乘1.5。连锁范围2格，不再二次连锁。爆炸受到墙壁遮挡。 |
| ![](../assets/forms/fire_spark.png){ width="24" height="24" } [魔力汲取](../tutorials/red/index.html#familiar_absorb) | 按住潜行键，对生物按使用键。汲取目标，补充原生魔力与饱食度。回复量取决于当前形态、目标类型和已解锁节点。会对目标造成伤害，并进入汲取冷却。不同生物的回馈不同。 |
| ![](../assets/forms/fire_spark.png){ width="24" height="24" } [专属药水袋](../tutorials/red/index.html#red_potion_bag) | 第9快捷栏自动获得药水袋。按住潜行键再按使用键打开，普通使用快捷栏药水。将药水放到袋内最左侧快捷投放栏，可直接饮用或投掷。普通投掷间隔5秒，饮用需要37刻，约1.85秒。离开红形态后袋子被回收，剩余内容物会掉出来。 |

## 资源、被动与法术联动

| 分项教程 | 触发条件与结果 |
| --- | --- |
| ![](../assets/forms/fire_spark.png){ width="24" height="24" } [击杀赋能](../tutorials/red/index.html#kill_empower) | 用正常火环或正常副技能击杀敌人。获得一次技能赋能，下一次主技能或副技能可免费释放。两种技能择一消耗这次赋能，不能各免费释放一次。 |
| ![](../assets/forms/blue_fire_ring.png){ width="24" height="24" } [灵魂收割](../tutorials/red/index.html#familiar_reap) | 击杀时获取 10 点魔力。开着火环时还会再补 5 点魔力、恢复 3 点生命。 |
| ![](../assets/forms/fire_spark.png){ width="24" height="24" } [魔力上限与恢复](../tutorials/red/index.html#red_mana_regen) | 附属额外增加20点魔力上限。红停止消耗并等待暂停结束后，每半秒自然恢复1.5点魔力。相关技能会重置约6秒的恢复暂停。汲取和击杀回魔属于另外的补充来源。 |
| ![](../assets/forms/blue_fire_ring.png){ width="24" height="24" } [魔力护体](../tutorials/red/index.html#familiar_shield) | 保持足够高的魔力。获得持续伤害减免，降低受到的伤害。 |
| ![](../assets/forms/fire_spark.png){ width="24" height="24" } [低魔力虚弱](../tutorials/red/index.html#mana_starvation) | 魔力降低到危险区间时自动出现。攻击、移动和挖掘能力下降，极低魔力时更加脆弱。 |
| ![](../assets/forms/blue_fire_ring.png){ width="24" height="24" } [灵体状态免疫](../tutorials/red/index.html#familiar_immunity) | 在原版免疫基础上，新增缓慢、虚弱、挖掘疲劳等状态免疫。 |
| ![](../assets/forms/contract_mark.png){ width="24" height="24" } [灵视描边](../tutorials/red/index.html#familiar_spirit_sight) | 看向附近生物，也可以看向遮挡它们的墙壁。灵视范围由原版的 15 格扩大至 20 格，墙后的生物也有轮廓。 |
| ![](../assets/forms/contract_mark.png){ width="24" height="24" } [隐匿气息](../tutorials/red/index.html#familiar_hidden_aura) | 不攻击怪物，从远处慢慢走近。怪物发现你的距离减少 33%，可在更近的位置保持未被发现。已经锁定你的怪物不会因此立即放弃追击。 |
| ![](../assets/forms/fire_rocket.png){ width="24" height="24" } [魔力加速施法](../tutorials/red/index.html#familiar_acceleration) | 魔力足够时，开始施放法术。花费原生魔力缩短前置蓄力，本次崩解增长略微增加。不可打断阶段保持原速。魔力不足时按普通时长施法。 |
| ![](../assets/forms/fire_ring.png){ width="24" height="24" } [使魔施法亲和](../tutorials/red/index.html#familiar_affinity) | 书内法术基础费用乘 0.85。实际崩解增量还要计算装备、熟练度和取整。原生魔力消耗单独结算。 |
| ![](../assets/forms/red_fire_ring.png){ width="24" height="24" } [生命上限修正](../tutorials/red/index.html#red_health) | 人形基础生命为 20 时，红的最大生命为 16。这个减值以人形为参照。 |
| ![](../assets/forms/red_fire_breath.png){ width="24" height="24" } [手持药水投掷增强](../tutorials/red/index.html#red_potion_throw) | 手持投掷药水的出手速度提高50%。实际落点还受到抛物线与出手高度影响。 |
| ![](../assets/forms/fire_spark.png){ width="24" height="24" } [食物收益降低](../tutorials/red/index.html#red_food) | 红的普通食物饱食与饱和收益默认降低80%，比原版三阶段使魔的限制更严格。整点饱食结算会有取整。汲取给予的饱食度属于另一类补充，不能只依赖普通食物的恢复节奏。 |

## 可学招式

| 招式 | 触发条件与结果 |
| --- | --- |
| ![](../assets/forms/soul_lantern.png){ width="24" height="24" } [引魂灯](skills.md#familiar-fox) | 找一块 16 格内的地面，花 12 魔力放灯。它能吸引 12 格内的战斗生物，持续 15 秒，可被净化。灯灭后冷却 12 秒。 |
| ![](../assets/forms/guardian_foxfire.png){ width="24" height="24" } [护主狐火](skills.md#familiar-fox) | 花 18 魔力召出三枚狐火。对准 30° 内的目标，点按逐发射击或按住连射，每发追踪并造成 4 点法术伤害。耗尽后冷却 8 秒。 |

## 装备与限制

不能装备护腿和靴子。 [装备速查](../items/trinkets.md) · 蓝火护符、戏剧铃铛、药水包。

## 信标天赋 { #perks }

下表列出这个形态下有单独说明的 SSC 天赋。购买前置和消耗看信标页，学会天赋不会替你点亮进化节点。

| 天赋 | 形态效果 |
| --- | --- |
| 偏折式防护 | 未举盾且魔力大于5时，受到的投射物伤害降低50%，每次消耗5魔力。可与魔力至少50时的灵能护幕叠加。 |
| 奉还式护盾 | 潜行举盾成功格挡投射物时，若魔力至少5，消耗5魔力并向攻击者发射一枚小火球。 |
| 反射式汲取1 | 单次对敌方造成大于0.1点实际扣血时回复2魔力。每次符合条件的伤害均可触发，无额外冷却。完全被盾牌、黄心或护盾抵消时不返魔。 |
| 反射式汲取2 | 替换反射式汲取Ⅰ，每次对敌方造成大于0.1点实际扣血时回复4魔力。保留Ⅰ的伤害判定与无额外冷却规则，不与Ⅰ叠加。 |
| 魔力值增幅1 | 角色魔力上限增加25。无其他加成时，Red使魔的魔力上限由120提升至145。技能原有门槛保留。 |
| 魔力值增幅2 | 替换魔力值增幅Ⅰ，角色魔力上限增加50。无其他加成时，Red使魔的魔力上限为170。技能原有门槛保留。 |
| 半透法力场1 | 速度、急迫和隐身状态可以生效，统一压至Ⅰ级，保留正常持续时间。其余状态免疫保留。 |
| 半透法力场2 | 替换半透法力场Ⅰ，在Ⅰ基础上再允许力量、水下呼吸和夜视生效。六种状态统一压至Ⅰ级，保留正常持续时间，其余状态免疫保留。 |
| 魔药符纸化 | 背包内拿起纸，右键闪烁的西瓜片、发酵蛛眼或蜘蛛眼，消耗5魔力合成强力治疗、伤害或剧毒魔药符纸。Red使魔可以右键发射符纸，每种符纸冷却1秒。 |
