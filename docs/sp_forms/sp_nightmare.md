# 食梦魔 · SP 野猫

![](../assets/forms/nightmare_fear.png){ width="30" height="30" } **先让一个敌人入梦，再安排首击**

先把 10 点累计伤害打在同一名敌人身上。出现粉色描边后再施放恐惧，把下次翻倍留给重击。白名单队友的攻击也可能先用掉机会。

[实机操作](../tutorials/nightmare/index.html) · [形态总览](overview.md) · [月光魅影](sp_wild_cat.md) · [MC 百科](https://www.mcmod.cn/item/984313.html)

Nightmare · `ssc_addon:wild_cat_nightmare`

默认主技能 **恐惧**，副技能 **惊吓**。可以在书中调整顺序，目前没有可用记忆道具学习的额外招式。

## 怎么获得 { #unlock }

SSC 的野猫特殊形态（`shape-shifter-curse:feral_cat_sp`）可在诅咒之月的夜晚长按使用[月髓十字环](../items/evolution_items.md) 1.6 秒。

**保管好十字环。** 选对分支却用错时机会消耗它。已经变成食梦魔后，在诅咒之月夜再次使用会触发致命爆炸。

8.1.1 正式版和 8.2.0-dev.39 公开测试版均有此形态。数值采用 8.2.0-dev.92 默认配置。

## 实战要点 { #play }

入梦按施加者分别记录。自己看见粉色描边才可用惊吓。玩家可以选择忽略幻象，3 秒后它会自行消散。怪物直接结算伤害，因此不能用玩家的处理方法推算怪物结果。

夜间为游戏时间 13000 至 23000，移速乘 1.2，额外增加 1 点伤害，白天没有旧版缓慢惩罚。生肉的饥饿与饱和修正都提高 100%。一份原本提供 3 点饥饿和 1.8 饱和的生肉可以提供 6 和 7.2。

## 操作与时机

| 招式教程 | 触发条件与结果 |
| --- | --- |
| ![](../assets/forms/nightmare_fear.png){ width="24" height="24" } [恐惧](../tutorials/nightmare/index.html#fear) | 有自己名下的入梦目标时，按主技能键。对这些目标施加15秒恐惧、20%减速、16格粉雾与心跳。恐惧期间把入梦计时持续锁定回20秒。16格外隐藏梦魔。范围内按2秒隐匿、0.6秒现形循环，攻击会显形1.5秒。结束后强制出梦并给予20秒入梦免疫，期间不累计伤害。通常冷却20秒，无入梦目标不会进入冷却。 |
| ![](../assets/forms/nightmare_spook.png){ width="24" height="24" } [惊吓](../tutorials/nightmare/index.html#spook) | 有自己名下的入梦目标时，按副技能键。只有你和对应目标能看见幽灵苦力怕，只有目标能听到引信声。3秒内未反击，苦力怕无伤消散。目标攻击幻象会引来幽灵野猫，受到12点魔法伤害。对怪物直接造成12点魔法伤害，并把入梦重置为20秒。冷却8秒。无入梦目标不进入冷却。 |

## 资源、被动与法术联动

| 分项教程 | 触发条件与结果 |
| --- | --- |
| ![](../assets/forms/nightmare_fear.png){ width="24" height="24" } [入梦](../tutorials/nightmare/index.html#dream) | 对同一目标累计造成10点伤害。目标进入固定10秒入梦。食梦魔本人看到粉红描边，玩家目标看到粉色晕影。后续攻击不会延长这10秒，而会触发噬梦。入梦者仍然能行动。 |
| ![](../assets/forms/nightmare_fear.png){ width="24" height="24" } [梦境减益防护](../tutorials/nightmare/index.html#dream_guard) | 先让敌人入梦，再由该入梦者对自己施加减益。已被自己入梦的敌人，无法把带来源的负面状态或相应高光标记施加到食梦魔本人。方向是“入梦者→食梦魔”。食梦魔给猎物的减益仍正常生效，未入梦敌人的减益也不受这项防护影响。 |
| ![](../assets/forms/nightmare_fear.png){ width="24" height="24" } [恐惧首击与仇恨压制](../tutorials/nightmare/index.html#fear_hit) | 对已入梦目标施加恐惧，再连续攻击。本轮恐惧首次受到食梦魔或其白名单成员的伤害翻倍，之后的攻击恢复普通结算。 |
| ![](../assets/forms/nightmare_spook.png){ width="24" height="24" } [噬梦续航](../tutorials/nightmare/index.html#dream_devour) | 生命未满时，攻击已经入梦的目标，再击杀它。对已入梦目标造成伤害，按结算入口伤害的15%回复自身生命。目标死亡时额外回复4点。先入梦再吸血，触发入梦的那一下不会提前吸血。自然回血已关闭。 |
| ![](../assets/forms/nightmare_fear.png){ width="24" height="24" } [入梦施法](../tutorials/nightmare/index.html#dream_casting) | 命中时仍在自己名下入梦，法术伤害乘1.35，负面状态持续时间乘1.35并向上取整到tick，等级不变。不会增强普通近战、惊吓、药水或增益。其他食梦魔的入梦不会给自己加成。 |
| ![](../assets/forms/nightmare_fear.png){ width="24" height="24" } [虚无亲和](../tutorials/nightmare/index.html#nightmare_void) | 食梦魔的虚无系伤害另有1.15倍亲和。合法书内施法命中可返还本次成本的50%，在当前崩解系统中表现为减少已支付崩解。命中返还受每玩家1秒防重窗及同次施法总预算限制。该片使用清醒目标，单独显示虚无亲和。 |
| ![](../assets/forms/nightmare_fear.png){ width="24" height="24" } [诅咒之月共鸣](../tutorials/nightmare/index.html#cursed_moon_dream) | 在普通时段与真正的诅咒之月当夜分别累计伤害并释放恐惧。入梦阈值从10降为6，恐惧冷却从20秒缩短为14秒。铁剑在普通白天首击6点未达阈值。诅咒之月夜间还有夜行伤害收益，首击即可跨过6点阈值。 |
| ![](../assets/forms/nightmare_spook.png){ width="24" height="24" } [幻翼亲和](../tutorials/nightmare/index.html#phantom_friend) | 幻翼不会把食梦魔设为攻击目标，包括受到食梦魔攻击后的反击索敌。这项保护只影响幻翼的索敌。第三人称同时显示幻翼、形态与真实仇恨目标。 |
| ![](../assets/forms/invisibility.png){ width="24" height="24" } [夜行之力](../tutorials/nightmare/index.html#night_hunter) | 夜间移速乘 1.2，伤害加 1。白天免受旧版缓慢惩罚。 |
| ![](../assets/forms/wind_claws.png){ width="24" height="24" } [野性食性](../tutorials/nightmare/index.html#raw_diet) | 生肉的食物值和饱和度修正都加倍。行走、跳跃还会受当前饥饿值影响。 |
| ![](../assets/forms/invisibility.png){ width="24" height="24" } [强化夜视](../tutorials/nightmare/index.html#cat_vision) | 夜视强度由原版猫眼的0.4提高到1.0，并采用自动启用的完整夜视。 |
| ![](../assets/forms/invisibility.png){ width="24" height="24" } [生命上限变化](../tutorials/nightmare/index.html#cat_health) | 普通人形 20 点生命时，该分支为 16，SSC 野猫特殊形态为 18。 |

## 装备与限制

不能装备护腿和靴子。 [装备速查](../items/trinkets.md) · 保命猫尾、梦魇戒指。
