# 月光魅影 · SP 野猫

![](../assets/forms/invisibility.png){ width="30" height="30" } **破隐前先选好攻击方式**

准备正面近战就主动破隐，利用接下来的必暴窗口。要扰乱一群敌人就选冲刺，1 秒后按你当时的位置结算震慑。要吟唱长法术，则等进入真实隐身后才开始。

[实机操作](../tutorials/moonlight-phantom/index.html) · [形态总览](overview.md) · [食梦魔](sp_nightmare.md) · [MC 百科](https://www.mcmod.cn/item/921026.html)

Moonlight Phantom · `ssc_addon:wild_cat_moonlight_phantom`

默认主技能 **真实隐身**，副技能 **震慑冲刺**。可以在书中调整顺序，目前没有可用记忆道具学习的额外招式。

## 怎么获得 { #unlock }

SSC 的野猫特殊形态（`shape-shifter-curse:feral_cat_sp`）可在任意时间长按使用[进化石](../items/evolution_items.md) 1.6 秒。

8.1.1 正式版和 8.2.0-dev.39 公开测试版均有此形态。数值采用 8.2.0-dev.91 默认配置。

## 实战要点 { #play }

隐身预备期间仍可能受击。主动破隐给予的暴击和速度窗口与自然到期不同。随身带墨囊可以换来一次短暂脱身，但要预留主手。

游戏时间 13000 至 23000 判为夜间，移动速度乘 1.2，伤害额外加 1，切换最多约等 1 秒。生肉的饥饿与饱和修正均加倍。以提供 3 点饥饿和 1.8 饱和的生肉为例，实际得到 6 和 7.2。

## 操作与时机

| 招式教程 | 触发条件与结果 |
| --- | --- |
| ![](../assets/forms/invisibility.png){ width="24" height="24" } [真实隐身](../tutorials/moonlight-phantom/index.html#invisibility) | 按主技能键，预备1秒后进入隐身。预备期间移速乘0.5，随后获得5秒真实隐身。隐身结束后才开始12秒冷却。真实隐身会阻止怪物继续锁定自己。攻击、挥手、使用物品或挖掘会破隐。不佩戴隐身斗篷。 |
| ![](../assets/forms/weakness_spot.png){ width="24" height="24" } [主动破隐与暴击](../tutorials/moonlight-phantom/index.html#weakness_spot) | 主技能真实隐身期间，再按主技能键。主动解除隐身，获得5秒必定暴击与速度II。普通攻击破隐不会自动给这组主动破隐增益。 |
| ![](../assets/forms/intimidating_dash.png){ width="24" height="24" } [震慑冲刺](../tutorials/moonlight-phantom/index.html#invisible_dash) | 先进入真实隐身，再按副技能键。立即破隐并向前突进，自身短暂缓慢III。1秒后震慑当前位置5格内符合条件的目标。玩家震慑5秒，敌方怪物默认10秒。主技能与冲刺共享12秒冷却窗口。其它拥有该隐身/冲刺能力的野猫及白名单目标会被跳过。 |
| ![](../assets/forms/ink_blind.png){ width="24" height="24" } [墨囊致盲](../tutorials/moonlight-phantom/index.html#ink) | 主手持墨囊，按使用键。消耗1个墨囊，致盲4.5格范围内符合条件的生物3秒，自身获得1秒短暂真实隐身。冷却4秒。墨囊隐身不享有主技能的潜影施法保护，白名单保护保留。 |

## 资源、被动与法术联动

| 分项教程 | 触发条件与结果 |
| --- | --- |
| ![](../assets/forms/invisibility.png){ width="24" height="24" } [潜影施法](../tutorials/moonlight-phantom/index.html#spell_cover) | 主技能真实隐身期间，开始施放法术。本次法术蓄力期间维持这次隐身，允许超过原有5秒时长。释放生效或被打断后结束保护。墨囊短隐身不适用，主动解除、净化、死亡与切换形态仍能结束隐身。不会因此延长法术释放后的隐身。 |
| ![](../assets/forms/weakness_spot.png){ width="24" height="24" } [猎手施法](../tutorials/moonlight-phantom/index.html#hunter_casting) | 书内各系法术的费用与冷却亲和默认均乘0.75。基础火球术费用15、冷却10秒。无其它加成时，本形态费用取整为11、冷却7.5秒。此亲和不会缩短隐身和冲刺等原生技能冷却。 |
| ![](../assets/forms/invisibility.png){ width="24" height="24" } [夜行之力](../tutorials/moonlight-phantom/index.html#night_hunter) | 夜间移速乘 1.2，伤害加 1。白天免受旧版缓慢惩罚。 |
| ![](../assets/forms/wind_claws.png){ width="24" height="24" } [野性食性](../tutorials/moonlight-phantom/index.html#raw_diet) | 生肉的食物值和饱和度修正都加倍。行走、跳跃还会受当前饥饿值影响。 |
| ![](../assets/forms/invisibility.png){ width="24" height="24" } [强化夜视](../tutorials/moonlight-phantom/index.html#cat_vision) | 夜视强度由原版猫眼的0.4提高到1.0，并采用自动启用的完整夜视。 |
| ![](../assets/forms/invisibility.png){ width="24" height="24" } [生命上限变化](../tutorials/moonlight-phantom/index.html#cat_health) | 普通人形 20 点生命时，该分支为 16，SSC 野猫特殊形态为 18。 |
| ![](../assets/forms/invisibility.png){ width="24" height="24" } [对怪物的控制强化](../tutorials/moonlight-phantom/index.html#cat_npc_control) | 敌方非白名单NPC的震慑持续时间乘2，默认从5秒变为10秒。属于有效野猫震慑期间，目标承受的伤害翻倍。该NPC强化不用于玩家，多个野猫的伤害翻倍不会重复叠加。 |

## 装备与限制

不能装备护腿和靴子。 [装备速查](../items/trinkets.md) · 保命猫尾、隐匿斗篷。
