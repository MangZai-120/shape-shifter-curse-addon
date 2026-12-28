# 寒棘狐 · SP 雪狐

![](../assets/forms/frost_spikes.png){ width="30" height="30" } **把背上的冰锥当作弹药和护甲**

背满 5 根时能挡掉两成近战伤害。被近身就留几根自保，安全拉开后再用凝棘蓄满。释放前看清视线，强化冰锥撞墙也会碎。

[实机操作](../tutorials/frostspine/index.html) · [形态总览](overview.md) · [寒霜之灵](sp_snow_fox.md) · [MC 百科](https://www.mcmod.cn/item/984314.html)

Frostspine · `ssc_addon:snow_fox_frostspine`

默认主技能 **冰刺**，副技能 **凝棘**。用[月髓忆环](skills.md#frostspine)学习猎印、悬棘，脱战后在书里装配。下文按初始槽位说明，换招后以实际配装为准。

## 怎么获得 { #unlock }

SSC 的雪狐永久形态（`shape-shifter-curse:snow_fox_3`）可在诅咒之月的夜晚长按使用[月髓十字环](../items/evolution_items.md) 1.6 秒。从[进化雪狐](upgrade_snow_fox.md)出发时，先点满主干，在进化 50 级选定寒棘狐，再按相同条件使用道具。

**保管好十字环。** 选对分支却用错时机会消耗它。已经变成寒棘狐后，在诅咒之月夜再次使用会触发致命爆炸。

8.1.1 正式版和 8.2.0-dev.39 公开测试版均有此形态。数值采用 8.2.0-dev.92 默认配置。

## 实战要点 { #play }

凝聚时每 1.2 秒补一根，每根能保留 60 秒。满仓继续蓄会替换最旧的一根。凝棘期间移速只剩一成，不能同时补锥。最高级强化冰锥的结冰范围可达 4 格。

寒棘项圈让普通冰刺命中后立即补回一根，代价是单发基础伤害从 8 降至 6.4，凝聚间隔从 1.2 秒升至 2.1 秒。凝棘强化攻击不受这项减伤影响。可在雪屋和地牢宝箱寻找项圈。

## 操作与时机

| 招式教程 | 触发条件与结果 |
| --- | --- |
| ![](../assets/forms/frost_spikes.png){ width="24" height="24" } [凝聚冰锥](../tutorials/frostspine/index.html#thorn_grow) | 任意配装下长按主要技能键超过0.25秒，松开停止凝聚。每1.2秒凝聚1根环绕冰锥，最多5根。满额继续凝聚会替换最旧一根。每根寿命60秒，按背部扇形排布。 |
| ![](../assets/forms/frost_spikes.png){ width="24" height="24" } [发射与碎裂结冰](../tutorials/frostspine/index.html#thorn_fire) | 装备冰刺，准备环绕冰锥后点按冰刺所在槽的技能键。按最旧优先发射，间隔0.2秒。普通冰锥基础伤害8，初速每秒16格。16格后自然下坠，最远128格或5秒。碎裂半径1.5格内，水变冰、熔岩源变黑曜石、流动熔岩变圆石。 |
| ![](../assets/forms/frost_forge.png){ width="24" height="24" } [凝棘](../tutorials/frostspine/index.html#frost_forge) | 凝棘固定在副槽。准备环绕冰锥后长按副键，松开发射。每秒消耗1根冰锥，最多5级。基础伤害为8×(1+消耗数)，满蓄力48。每级飞行速度增加50%。 |

## 资源、被动与法术联动

| 分项教程 | 触发条件与结果 |
| --- | --- |
| ![](../assets/forms/frost_spikes.png){ width="24" height="24" } [寒棘护体](../tutorials/frostspine/index.html#thorn_armor) | 每根冰锥减少4%近战伤害，上限20%。发射、消耗或碎裂冰锥后，保护会随剩余数量减少。不抵消所有伤害类型。 |
| ![](../assets/forms/frost_spikes.png){ width="24" height="24" } [反刺与棘爆](../tutorials/frostspine/index.html#thorn_retaliation) | 让同一敌人连续三次近战命中，间隔至少0.5秒。前两次附加缓慢I。叠满3层触发棘爆，造成2点基础反伤并施加1秒霜凝，然后清零。超过2.5秒未续层会清零。同一攻击者0.5秒内不会重复叠层。按白名单保护友方，非玩家伤害加成可能提高实际反伤。 |
| ![](../assets/forms/frost_spikes.png){ width="24" height="24" } [冰锥催化](../tutorials/frostspine/index.html#thorn_catalysis) | 带着环绕冰锥，起手施放冰系法术。每根消耗18秒剩余寿命，本次崩解增长减少5%。5根合计减少25%。寿命不足18秒也提供完整减耗，随后碎裂结冰。正式起手支付，中断不返还。 |
| ![](../assets/forms/frost_spikes.png){ width="24" height="24" } [霜寒代谢](../tutorials/frostspine/index.html#cold_healing) | 群系温度低于0.2，或站在细雪上时，每3秒恢复1点生命。主要技能的发射冷却中暂停这一恢复。 |
| ![](../assets/forms/snow_dash.png){ width="24" height="24" } [冰雪疾行](../tutorials/frostspine/index.html#snow_stride) | 站在冰、雪或细雪上时，移动速度增加15%。 |
| ![](../assets/forms/frost_spikes.png){ width="24" height="24" } [对非玩家生物的伤害加成](../tutorials/frostspine/index.html#frostspine_npc_damage) | 对敌方非玩家生物造成的伤害默认乘1.5。保留白名单规则。 |
| ![](../assets/forms/frost_spikes.png){ width="24" height="24" } [冰系伤害亲和](../tutorials/frostspine/index.html#frostspine_affinity) | 冰系法术伤害默认乘1.15，与对非玩家伤害的1.5倍乘区分别结算。两边使用相同法术等级与目标。没有环绕冰锥，便不会同时触发冰锥催化减耗。 |

## 可学招式

| 招式 | 触发条件与结果 |
| --- | --- |
| ![](../assets/forms/frost_hunt_mark.png){ width="24" height="24" } [猎印](../tutorials/frostspine/index.html#frost_hunt_mark) | 脱战装入任一槽。瞄准32格内可见的敌人，点按猎印。标记持续6秒。手动发射的冰刺、凝棘和悬棘优先追向猎物，每发最多追踪3秒。成功标记后冷却12秒。标记不耗冰锥，不会自动发射。急转可躲开追踪，冰锥碰墙碎裂。印记到期不影响已经射出的冰锥。 |
| ![](../assets/forms/suspended_thorn.png){ width="24" height="24" } [悬棘](../tutorials/frostspine/index.html#suspended_thorn) | 脱战装入任一槽。长按主键备好冰锥，点按悬棘在准星前方6格布置一根，遇墙停在墙前。再按从悬点射向标记猎物或准星落点，前40格不下坠，基础伤害10点，对非玩家生物默认造成15点伤害，有环绕冰锥时冷却1秒，空仓6秒，补锥可缩短冷却。悬点与目标之间有墙时仍会被挡住。取最旧的一根。悬棘图标旁的辅助条显示可发射的剩余时间，最长10秒，冰锥寿命不足时提前结束。离身后不护体或供能。未射出时保留余寿回收，满额或寿尽则消散，冷却1秒。 |

## 装备与限制

不能装备护腿和靴子。 [装备速查](../items/trinkets.md) · 瓶装降雪、寒棘项圈。

## 信标天赋 { #perks }

**冰霜俯冲**　在空中按 SSC 主动能力 3，消耗2饥饿值垂直俯冲，熄灭火焰并获得10秒霜爪（临时冰霜行者效果）。俯冲期间免疫摔落伤害。下降超过4格后落地，对4格范围内的敌人造成6点基础伤害并施加5秒缓慢Ⅲ。冷却8秒。
