# 荧光幼灵 · SP 美西螈

![](../assets/forms/fluorescent_laser.png){ width="30" height="30" } **用潮汐球给光柱留出命中时间**

先让潮汐球飞到敌人中间，再点副槽减速牵引。普通激光需要持续命中，蓄力前要找好站位。目标横向跑动时，把准星放在它前方，让法阵跟上。

[实机操作](../tutorials/fluorescent/index.html) · [形态总览](overview.md) · [深渊霸主](sp_axolotl.md) · [MC 百科](https://www.mcmod.cn/item/987010.html)

Fluorescent Axolotl · `ssc_addon:axolotl_fluorescent`

默认主技能 **法阵激光**，副技能 **潮汐波动**。用[进化忆石](skills.md#fluorescent)学习折光珠、跳光，脱战后在书里装配。下文按初始槽位说明，换招后以实际配装为准。

## 怎么获得 { #unlock }

SSC 的美西螈永久形态（`shape-shifter-curse:axolotl_3`）可在任意时间长按使用[进化石](../items/evolution_items.md) 1.6 秒。从[进化美西螈](upgrade_axolotl.md)出发时，先点满主干，在进化 50 级选定荧光幼灵，再按相同条件使用道具。

8.1.1 正式版和 8.2.0-dev.39 公开测试版均有此形态。数值采用 8.2.0-dev.92 默认配置。

## 如何成为阿澪 { #aling }

集齐蔚蓝港七册并获得「荧光幼灵」后，在诅咒之月夜连续睡满 5 秒。详见[阿澪的剧情条件、连射和免费还原](sp_aling.md)。

## 实战要点 { #play }

潮汐球蓄力 25 刻，期间移速减半。普通球每秒飞行 4 格，持续 8 秒，牵引半径 6 格，束缚 8.5 秒。球消失后冷却 8 秒。

戴海晶荧光坠会切换到三座小法阵。每发射程 24 格、判定半径 0.75 格，每个目标每发只结算一次 15 点基础物理伤害。两次发射至少相隔 0.4 秒，每发累加 6 秒冷却。5 秒未续射会收阵。

陆地干燥时每 20 刻损失 3 点湿润度，耗尽后每秒受到 2 点脱水伤害。潮汐球不耗湿润度，投射物法术、自动灭火和日常干燥却会争用这条资源。

## 操作与时机

| 招式教程 | 触发条件与结果 |
| --- | --- |
| ![](../assets/forms/fluorescent_laser.png){ width="24" height="24" } [法阵激光](../tutorials/fluorescent/index.html#fluorescent_laser) | 按主技能键展开法阵并开始蓄力。普通光柱从法阵向前延伸48格，每半秒造成40点基础魔法伤害，持续命中3秒共240点。鼠标可在光柱朝向周围 60° 内自由瞄准，法阵加速追向准星，接近时减速停稳。光柱扫到目标时才会命中。佩戴海晶荧光坠后改为连射，每发15点基础物理伤害。 |
| ![](../assets/forms/tidal_wave.png){ width="24" height="24" } [潮汐波动](../tutorials/fluorescent/index.html#tidal_wave) | 按副技能键蓄力。球飞行时再按一次。蓄满发射潮汐球。再次按键让球减速，并牵引附近敌人。先看球的位置再减速，才能将敌人聚在合适地点。 |

## 资源、被动与法术联动

| 分项教程 | 触发条件与结果 |
| --- | --- |
| ![](../assets/forms/play_dead.png){ width="24" height="24" } [皮肤保护膜](../tutorials/fluorescent/index.html#mucus_dodge) | 受到敌方物理攻击时自动判定。有概率完全闪避此次物理伤害。近战和远程物理攻击都可触发。不要把概率闪避当成常驻无敌。 |
| ![](../assets/forms/water_dash_upgrade_axolotl.png){ width="24" height="24" } [坠落保护](../tutorials/fluorescent/index.html#fall_immunity) | 落地时自动生效。免疫坠落造成的伤害。不保护你免受岩浆、虚空或落点敌人的攻击。 |
| ![](../assets/forms/fluorescent_laser.png){ width="24" height="24" } [陆地湿润与脱水](../tutorials/fluorescent/index.html#fluorescent_moisture) | 未使用相关Perk时，陆地默认每秒损耗3点湿润度。湿润度为0后，每秒受到2点脱水伤害。实际湿润度和生命变化会同步显示。水下与雨中不触发这项陆地消耗。 |
| ![](../assets/forms/water_burst.png){ width="24" height="24" } [湿润灭火](../tutorials/fluorescent/index.html#fire_extinguish) | 身上着火时，保持至少 10 点湿润度。自动消耗 10 点湿润度，将自己身上的火焰熄灭。先离开火焰方块，避免刚熄灭又被点燃。湿润不足时无法自动灭火。 |
| ![](../assets/forms/play_dead.png){ width="24" height="24" } [额外生命上限](../tutorials/fluorescent/index.html#fluorescent_health) | 在原有美西螈机制之上，荧光幼灵额外获得2点生命上限。继承的湿润度机制仍会影响总生命上限。 |
| ![](../assets/forms/fluorescent_laser.png){ width="24" height="24" } [对非玩家生物的伤害加成](../tutorials/fluorescent/index.html#fluorescent_npc_damage) | 荧光幼灵自身对敌方非玩家生物的伤害默认乘以1.5。白名单保护仍有效。 |
| ![](../assets/forms/fluorescent_laser.png){ width="24" height="24" } [投射物催化](../tutorials/fluorescent/index.html#projectile_boost) | 湿润度足够时，投射物法术额外花 10 点湿润度。速度和最大射程提高 50%，本次崩解增长增加 5%。湿润度不足时按常规参数施放。 |
| ![](../assets/forms/summon_wolves.png){ width="24" height="24" } [召唤亲和](../tutorials/fluorescent/index.html#summon_affinity) | 召唤效果等级提高 1 级，最高 5 级。二级召唤月灵可由 1 只变为 2 只，卷轴等级本身保持不变。 |
| ![](../assets/forms/tidal_wave.png){ width="24" height="24" } [月灵共生](../tutorials/fluorescent/index.html#symbiosis) | 装备魔法书并停止施法时，自己每只存活的月灵每 2 秒额外降低 1 点崩解度，最多计 3 只。 |

## 可学招式

| 招式 | 触发条件与结果 |
| --- | --- |
| ![](../assets/forms/prism_pearl.png){ width="24" height="24" } [折光珠](../tutorials/fluorescent/index.html#prism_pearl) | 按住主技能键预览珠子和标线，松开在前方8格放珠，遇墙提前停下。移动准星，再按一次锁定出射方向，瞄空取前方32格。第三次点按从珠心发射，随后珠子消散。自己的法阵激光和跳光中心线经过珠心0.75格内时转向，已走过的距离计入总射程。法阵激光保留穿墙，三连发瞄珠优先。阿澪额外保留半伤直射分支。潮汐球不折射。一次只能放一颗，从放置起保留20秒。激光蓄力或照射期间不能手动发射。独立发射不分叉，基础伤害16点，对非玩家24点，射程24格。发射后冷却8秒，超时冷却4秒。 |
| ![](../assets/forms/ricochet_light.png){ width="24" height="24" } [跳光](../tutorials/fluorescent/index.html#ricochet_light) | 按住副技能键预览弹道，移动准星调整反弹和折射路线，松开时发射。只有施法者能看见标线，其他玩家能看见放好的折光珠和发射后的光束。穿过敌人，基础伤害10点，对非玩家15点。碰墙按入射角反弹一次，阿澪可反弹两次。只有撞墙后再次经过同一目标才追加半伤，整发最多命中同一目标两次。总射程32格，冷却3秒。可以先反弹再折射，或先折射再反弹。阿澪的半伤直光继承分叉时的剩余路程和反弹次数，不再分叉。两招均不扣湿润度。 |

## 装备与限制

不能装备头盔。 [装备速查](../items/trinkets.md) · 美西螈加湿器、海晶荧光坠。

## 信标天赋 { #perks }

下表列出这个形态下有单独说明的 SSC 天赋。购买前置和消耗看信标页，学会天赋不会替你点亮进化节点。

| 天赋 | 形态效果 |
| --- | --- |
| 植被步态 | 普通地面行走减速30%，植被上减为15%。干燥地面的固定湿润度流失由每次3点降为1点，荧光幼灵每20 tick一次，阿澪每27 tick一次。 |
| 干燥耐受 | 常驻增加6点最大生命，此项加成不受湿润度影响。保留原湿润度生命分档。无其他加成时，满湿最大生命34点，湿润度150时28点，湿润度耗尽时18点。 |
| 湿气返还Ⅰ | 普通暴击对敌人造成大于7点实际伤害时回复15湿润度。激光命中额外回复10点，潮汐命中或持续束缚目标时额外回复3点，各技能每秒最多一次，多目标不叠加。跳光和折光珠独立发射命中时回复5点湿润度，两招合计每秒最多一次。 |
| 湿气返还Ⅱ | 替换湿气返还Ⅰ，符合暴击条件时，湿润度低于150回复30，否则回复15。保留激光每秒最多回复10点、潮汐每秒最多回复3点的效果，不与Ⅰ重复叠加。跳光和折光珠独立发射命中时回复5点湿润度，两招合计每秒最多一次。 |
| 水流推进效率 | 陆地疾跑跳跃的水流推进耗湿由3降至1，推进速度不变。 |
| 踏浪效率 | 陆地疾跑的持续耗湿由每14 tick扣1改为每30 tick扣1。干燥地面的固定流失由植被步态另行降低。 |
| 水流魔力效率 | 踏浪攻击耗湿由10降至6。普通激光蓄力缩短2秒（默认7秒降至5秒）。三连发主技能伤害增加25%（含阿澪天生三连发）。副技能潮汐球飞行速度增加25%。折光珠独立发射射程增至30格，跳光总射程增至40格。 |
| 潮汐牵引 | 按住SSC主动SSC 主动能力 3，起手需至少20点湿润度，实际预付5点，标记视线内20格的生物。松开牵引并上抛目标，附加5秒缓降。基础冷却1秒。 |
