# 寒霜之灵 · SP 雪狐

![](../assets/forms/snow_mode_melee.png){ width="30" height="30" } **用近战换位，用远程封路**

先用冰风暴把敌人聚到一处，再切近战追击。切换模式有 5 秒冷却，切换回能另算 15 秒。下一次切换前，先留够一次雪刺冲刺的消耗。

[实机操作](../tutorials/frost-spirit/index.html) · [形态总览](overview.md) · [寒棘狐](sp_frostspine.md) · [MC 百科](https://www.mcmod.cn/item/922714.html)

Frost Spirit · `ssc_addon:snow_fox_frost_spirit`

近战的主、副槽依次为 **瞬移攻击、雪刺冲刺**，远程为 **冰风暴、法术冰球**。用[进化忆石](skills.md#snow-fox)学习霜衣、寒息、回雪、衔霜，脱战后在书里装配。下文按初始槽位说明，换招后以实际配装为准。

## 怎么获得 { #unlock }

SSC 的雪狐永久形态（`shape-shifter-curse:snow_fox_3`）可在任意时间长按使用[进化石](../items/evolution_items.md) 1.6 秒。从[进化雪狐](upgrade_snow_fox.md)出发时，先点满主干，在进化 50 级选定寒霜之灵，再按相同条件使用道具。

8.1.1 正式版和 8.2.0-dev.39 公开测试版均有此形态。数值采用 8.2.0-dev.92 默认配置。

## 实战要点 { #play }

近战移速增加 10%，远程降低 10%。普通环境下以 20 生命的人形为基准，变身后剩 12，寒冷区域为 16，炎热区域或下界为 8。反相温度计会对调冷热影响。

霜寒至少 20 且一次伤害大于 0.5 点时，护盾会消耗 20 霜寒抵消一半伤害。冰风暴中心 6 格的吸力更强，外侧到 10 格仍有较弱牵引。不要在风暴边缘把护盾所需的资源全部花光。

## 操作与时机

| 招式教程 | 触发条件与结果 |
| --- | --- |
| ![](../assets/forms/snow_mode_melee.png){ width="24" height="24" } [近战与远程模式](../tutorials/frost-spirit/index.html#snow_mode) | 按住潜行键再按主技能键切换模式。近战模式移速乘1.1，远程模式乘0.9。切换冷却5秒。 |
| ![](../assets/forms/snow_teleport.png){ width="24" height="24" } [瞬移攻击](../tutorials/frost-spirit/index.html#snow_teleport) | 近战模式按主技能键，附近需要有敌对目标。消耗30霜寒，攻击10格内最多3个目标，每10刻换一个，结束后返回原处。结束后冷却20秒。基础物理伤害6。目标有霜凝时本次攻击额外增加3点基础伤害。无目标且霜寒足够时消耗20，失败冷却12秒。 |
| ![](../assets/forms/snow_dash.png){ width="24" height="24" } [雪刺冲刺](../tutorials/frost-spirit/index.html#snow_dash) | 近战模式朝目标按副技能键。消耗15霜寒，沿路造成8点基础物理伤害，附加3秒霜凝。结束后冷却6秒。默认冲刺路程8格、速度每刻1.5格。结束后的惯性可能继续移动。 |
| ![](../assets/forms/snow_storm.png){ width="24" height="24" } [冰风暴](../tutorials/frost-spirit/index.html#snow_storm) | 远程模式瞄准区域，点按主技能键。消耗30霜寒，自动蓄力1.5秒。风暴持续10秒，每秒对3.5格内目标结算2点基础物理伤害。最远释放30格，6格内强牵引、10格内弱牵引。结束后冷却30秒。无需持续按住技能键。 |
| ![](../assets/forms/snow_ball.png){ width="24" height="24" } [法术冰球](../tutorials/frost-spirit/index.html#snow_ball) | 远程模式瞄准敌人按副技能键。消耗15霜寒，冷却5秒。命中施加4秒霜降，不直接扣血。冰球无重力，默认每刻0.75格，最远50格、最长存在5秒。 |

## 资源、被动与法术联动

| 分项教程 | 触发条件与结果 |
| --- | --- |
| ![](../assets/forms/snow_ball.png){ width="24" height="24" } [霜寒与自然恢复](../tutorials/frost-spirit/index.html#frost_resource) | 霜寒上限100。普通环境每秒恢复3，寒冷环境每秒恢复5。受伤或相关技能消耗后暂停恢复5秒。切换获得60霜寒属于另一条15秒冷却，不能当作自然恢复。 |
| ![](../assets/forms/snow_ball.png){ width="24" height="24" } [霜寒护盾](../tutorials/frost-spirit/index.html#frost_shield) | 在霜寒不足20和至少20时，分别承受同样伤害。符合条件且大于0.5的伤害会消耗20霜寒，将本次伤害乘0.5。 |
| ![](../assets/forms/snow_ball.png){ width="24" height="24" } [位移技能期间免伤](../tutorials/frost-spirit/index.html#snow_skill_guard) | 冲刺和瞬移攻击活动期间默认100%免伤。技能结束后恢复正常受伤。 |
| ![](../assets/forms/snow_ball.png){ width="24" height="24" } [霜凝与霜降](../tutorials/frost-spirit/index.html#snow_statuses) | 霜凝持续3秒，移速减35%、攻速减40%，相关物理与魔法伤害增加35%。霜降持续4秒，移速减30%。 |
| ![](../assets/forms/snow_ball.png){ width="24" height="24" } [基础生命上限](../tutorials/frost-spirit/index.html#snow_health) | 自身最大生命修正为减8。本人形20，寒霜之灵12。 |
| ![](../assets/forms/snow_mode_ranged.png){ width="24" height="24" } [冷热环境变化](../tutorials/frost-spirit/index.html#snow_temperature) | 寒冷环境生命上限加4、移速加15%。高温环境或下界生命上限减4、移速减15%。 |
| ![](../assets/forms/snow_ball.png){ width="24" height="24" } [冰面防滑](../tutorials/frost-spirit/index.html#snow_no_slip) | 冰标签方块的滑度降低0.38，减少松开按键后的余滑。 |
| ![](../assets/forms/snow_ball.png){ width="24" height="24" } [对非玩家生物的伤害加成](../tutorials/frost-spirit/index.html#snow_npc_damage) | 寒霜之灵对敌方非玩家生物造成的伤害默认乘1.5。目标按白名单规则判定。 |
| ![](../assets/forms/snow_ball.png){ width="24" height="24" } [冰系伤害亲和](../tutorials/frost-spirit/index.html#ice_affinity) | 书内冰系法术伤害默认乘1.15。 |
| ![](../assets/forms/snow_dash.png){ width="24" height="24" } [冰系连携准备](../tutorials/frost-spirit/index.html#frost_ready) | 原生技能有效命中后，3秒内接冰系法术。下一次冰系法术的崩解增长乘0.85。重复命中只刷新时限，不叠加层数。正式起手时消费准备，打断不退还。 |

## 可学招式

| 招式 | 触发条件与结果 |
| --- | --- |
| ![](../assets/forms/snow_mantle.png){ width="24" height="24" } [霜衣](skills.md#snow-fox) | 花 25 霜寒获得 8 点冰甲，每秒融化 1 点。再次按键震碎冰甲，对 3 格内的敌人造成相当于余量的魔法伤害。结束后冷却 12 秒。 |
| ![](../assets/forms/snow_breath.png){ width="24" height="24" } [寒息](skills.md#snow-fox) | 按住朝前喷吐，最远 4 格，最长 2 秒。每半秒耗 5 霜寒。命中附加 2 秒霜降，连续命中 1 秒造成 6 点魔法伤害并转为 3 秒霜凝。冷却 6 秒。 |
| ![](../assets/forms/snow_recall.png){ width="24" height="24" } [回雪](skills.md#snow-fox) | 花 20 霜寒掷出冰刃，飞到 16 格或撞墙后悬停。再按、等 4 秒或切近战可召回。去回各 4 点物理伤害，两次都中附加 3 秒霜凝。冷却 8 秒。 |
| ![](../assets/forms/snow_siphon.png){ width="24" height="24" } [衔霜](skills.md#snow-fox) | 收回 16 格内目标身上由你施加的霜降或霜凝，分别补 20 或 30 霜寒，优先霜降。若都没有，先施加 4 秒霜降，1 秒后可回收。冷却 12 秒。 |

## 装备与限制

不能装备护腿和靴子。 [装备速查](../items/trinkets.md) · 暴风雪储罐、霜之护符。

## 信标天赋 { #perks }

**冰霜俯冲**　在空中按 SSC 主动能力 3，消耗2饥饿值垂直俯冲，熄灭火焰并获得10秒霜爪（临时冰霜行者效果）。俯冲期间免疫摔落伤害。下降超过4格后落地，对4格范围内的敌人造成6点基础伤害并施加5秒缓慢Ⅲ。冷却8秒。
