# 形态技能、换招与记忆道具

[实机换招演示](../tutorials/progression/index.html#skills) · 学习引魂灯并装入副槽

要学新招，先变成对应形态。16 个形态共用 14 组学习记录，共有 **30 个额外招式**。8.1.1、8.2.0-dev.39 和当前开发版均包含这些招式。下列数值按 dev.92 默认配置。

1. 查下表，找出自己的记忆道具。手持使用，打开「领悟形态技能」，选未学招式，点「确认学习」。生存模式每招消耗一枚，创造模式免费。
2. 选主技能槽或副技能槽，再选已学招式。以后可从幻形者之书的「形态技能」再次换招，不用重复学习。死亡重生保留学习记录和配装。
3. 到控制设置确认绑定。默认可以使用 SSC 主动技能 1、2 或技能栏。启用了独立形态键时先看该形态的绑定。按键会随实际槽位改变。

## 先查形态与道具 { #find }

| 当前形态 | 记忆道具 | 可学招式 |
| --- | --- | --- |
| [寒霜之灵](sp_snow_fox.md) | [进化忆石](#snow-fox) | 霜衣、寒息、回雪、衔霜 |
| [金沙岚](sp_golden_sandstorm.md) | [进化忆石](#golden-sandstorm) | 陷沙、沙行 |
| [契灵](sp_familiar_fox_mancianima.md) | [进化忆石](#familiar-fox-mancianima) | 移行换位、落日 |
| [寄生果蝠](sp_bat_parasitic_fruit.md) | [进化忆石](#bat-parasitic-fruit) | 灵果炮台、缠怨藤 |
| [荧光幼灵](sp_fluorescent.md) / [阿澪](sp_aling.md) | [进化忆石](#fluorescent) | 折光珠、跳光 |
| [朔望](sp_ocelot_nova.md) | [进化忆石](#ocelot-nova) | 借命、同命 |
| [跳蛛](sp_salticidae.md) | [进化忆石](#salticidae) | 踏跃、毒牙连掷 |
| [灵界之主](sp_familiar_fox.md) / [红](sp_familiar_fox_red.md) | [月髓忆环](#familiar-fox) | 引魂灯、护主狐火 |
| [深渊霸主](sp_axolotl.md) | [月髓忆环](#axolotl) | 护潮、退潮 |
| [冥裁者](sp_anubis_wolf.md) | [月髓忆环](#anubis-wolf) | 魂落、冥断 |
| [吸血蝙蝠](sp_bat_desmodus.md) | [月髓忆环](#bat-desmodus) | 猎坠、血蚀弹 |
| [风灵](sp_ocelot_wind_spirit.md) | [月髓忆环](#ocelot-wind-spirit) | 龙卷风、风墙 |
| [月织蛛](sp_moon_weaver.md) | [月髓忆环](#moon-weaver) | 牵月丝、月幕 |
| [寒棘狐](sp_frostspine.md) | [月髓忆环](#frostspine) | 猎印、悬棘 |

红与灵界之主共享一组，阿澪与荧光幼灵共享一组。水晶之音、堕落之灵、月光魅影、食梦魔可以调整初始招式的主副顺序。它们目前没有额外记忆招式。进化加点、信标天赋也各用自己的解锁方式。

## 为什么换不了招 { #locks }

- 造成或受到伤害后，默认要等 10 秒。最后伤到你的生物若仍活着且在 10 格内，走远后再试。假死、凝棘或持续施法等进行中也会锁住配装。
- 护主狐火还有剩余时先用尽，再把它卸下。寒棘狐的凝棘固定在副槽，长按主槽仍可凝聚冰锥。
- 寒霜之灵分别保存近战和远程配装。切换模式后看清对应的两个槽位。该形态在交战或技能锁定期间也不能学习新招。

## 合成记忆道具 { #craft }

先备好对应的[进化石或月髓十字环](../items/evolution_items.md)。进化石做[进化忆石](https://www.mcmod.cn/item/1065808.html)，十字环做[月髓忆环](https://www.mcmod.cn/item/1065809.html)。

- 在工作台正中放进化物品，上下左右各放 1 片[忆形残片](https://www.mcmod.cn/item/1065807.html)，四角留空。远古城市普通宝箱和末地城、末地船的宝藏箱各有 50% 概率出现一片。
- 或者把进化物品、[蛇鲸龙心与蛇鲸龙脊柱](../entities/orcafis.md)各一件无序合成。背包的 2 × 2 合成栏也能完成。

## 进化忆石 { #stone }

### 寒霜之灵 { #snow-fox }

[寒霜之灵](sp_snow_fox.md) · [实机操作](../tutorials/frost-spirit/index.html)

| 招式 | 用法与消耗 |
| --- | --- |
| ![](../assets/forms/snow_mantle.png){ width="24" height="24" } 近战 · 霜衣 | 花 25 霜寒获得 8 点冰甲，每秒融化 1 点。再次按键震碎冰甲，对 3 格内的敌人造成相当于余量的魔法伤害。结束后冷却 12 秒。 |
| ![](../assets/forms/snow_breath.png){ width="24" height="24" } 近战 · 寒息 | 按住朝前喷吐，最远 4 格，最长 2 秒。每半秒耗 5 霜寒。命中附加 2 秒霜降，连续命中 1 秒造成 6 点魔法伤害并转为 3 秒霜凝。冷却 6 秒。 |
| ![](../assets/forms/snow_recall.png){ width="24" height="24" } 远程 · 回雪 | 花 20 霜寒掷出冰刃，飞到 16 格或撞墙后悬停。再按、等 4 秒或切近战可召回。去回各 4 点物理伤害，两次都中附加 3 秒霜凝。冷却 8 秒。 |
| ![](../assets/forms/snow_siphon.png){ width="24" height="24" } 远程 · 衔霜 | 收回 16 格内目标身上由你施加的霜降或霜凝，分别补 20 或 30 霜寒，优先霜降。若都没有，先施加 4 秒霜降，1 秒后可回收。冷却 12 秒。 |

### 金沙岚 { #golden-sandstorm }

[金沙岚](sp_golden_sandstorm.md) · [实机操作](../tutorials/golden-sandstorm/index.html)

| 招式 | 用法与消耗 |
| --- | --- |
| ![](../assets/forms/quicksand.png){ width="24" height="24" } [陷沙](../tutorials/golden-sandstorm/index.html#quicksand) | 随身展开半径 5 格的沙圈，持续 8 秒。目标减速 30% 并被困 1.5 秒，每层烙印让定身提前半秒。沙圈结束后冷却 14 秒。 |
| ![](../assets/forms/sand_stride.png){ width="24" height="24" } [沙行](../tutorials/golden-sandstorm/index.html#sand_stride) | 化沙 5 秒，穿过敌人时造成 6 至 12 点伤害。再按现身，向上穿刺 2 格，对半径 1 格内的敌人造成 6 点物理伤害。现身后冷却 12 秒。 |

### 契灵 { #familiar-fox-mancianima }

[契灵](sp_familiar_fox_mancianima.md) · [实机操作](../tutorials/mancianima/index.html)

| 招式 | 用法与消耗 |
| --- | --- |
| ![](../assets/forms/mancianima_swap.png){ width="24" height="24" } 移行换位 | 花 10 魔力与 16 格内的目标互换位置，双方各自的朝向保留。玩家和友方也可选，落点危险会取消。冷却 5 秒。 |
| ![](../assets/forms/mancianima_sunset.png){ width="24" height="24" } 落日 | 花 20 魔力让 32 格内的玩家失明或怪物失去仇恨，最长 10 秒。从目标背后 120° 范围命中时追加 200% 法术伤害。冷却 20 秒。 |

### 寄生果蝠 { #bat-parasitic-fruit }

[寄生果蝠](sp_bat_parasitic_fruit.md) · [实机操作](../tutorials/parasitic-fruit/index.html)

| 招式 | 用法与消耗 |
| --- | --- |
| ![](../assets/forms/fruit_turret.png){ width="24" height="24" } [灵果炮台](../tutorials/parasitic-fruit/index.html#fruit_turret) | 按住选型，左键花 2 颗种子栽种。5 秒后长成，存续 30 秒，最多 3 株，新种的替换最早一株。冷却 3 秒。 |
| ![](../assets/forms/grudge_vine.png){ width="24" height="24" } [缠怨藤](../tutorials/parasitic-fruit/index.html#grudge_vine) | 投出藤种缠住敌人 5 秒，藤蔓累计受 2 点伤害松开。可预埋 2 处，各留 30 秒。每次花 2 点种子量，冷却 8 秒。 |

### 荧光幼灵 / 阿澪 { #fluorescent }

[荧光幼灵](sp_fluorescent.md) / [阿澪](sp_aling.md) · [实机操作](../tutorials/fluorescent/index.html)

| 招式 | 用法与消耗 |
| --- | --- |
| ![](../assets/forms/prism_pearl.png){ width="24" height="24" } [折光珠](../tutorials/fluorescent/index.html#prism_pearl) | 按住预览，松开放珠，再按定向，第三次按键发射。独立发射基础伤害 16，射程 24 格。珠子保留 20 秒，发射后冷却 8 秒，超时冷却 4 秒。 |
| ![](../assets/forms/ricochet_light.png){ width="24" height="24" } [跳光](../tutorials/fluorescent/index.html#ricochet_light) | 按住预览，松手射出可穿透的光束，射程总计 32 格。每发 10 点基础伤害，撞墙反弹一次，反弹后再次击中同一目标伤害减半。阿澪可多反弹一次。冷却 3 秒。 |

### 朔望 { #ocelot-nova }

[朔望](sp_ocelot_nova.md) · [实机操作](../tutorials/nova/index.html)

| 招式 | 用法与消耗 |
| --- | --- |
| ![](../assets/forms/nova_lend_life.png){ width="24" height="24" } [借命](../tutorials/nova/index.html#nova_lend_life) | 保护 24 格内可见的另一名玩家 30 秒，距离超过 32 格时解除。救人消耗自己 1 命，冷却 20 秒。未触发时冷却 5 秒。 |
| ![](../assets/forms/nova_shared_life.png){ width="24" height="24" } [同命](../tutorials/nova/index.html#nova_shared_life) | 在 16 格内地面展开半径 6 格的月光圈，持续 8 秒。只保护自己和明确列入白名单的玩家，每人一次，每次消耗你 1 命。结束后冷却 24 秒。 |

### 跳蛛 { #salticidae }

[跳蛛](sp_salticidae.md) · [实机操作](../tutorials/salticidae/index.html)

| 招式 | 用法与消耗 |
| --- | --- |
| ![](../assets/forms/stomp_leap.png){ width="24" height="24" } [踏跃](../tutorials/salticidae/index.html#stomp_leap) | 跃起 6 格。自然踩头造成 6 点伤害并再次弹起，再按下砸则踩头造成 12 点。下砸落地时 2 格内造成 12 点，外至 4 格造成 8 点。结束后冷却 10 秒。 |
| ![](../assets/forms/fang_volley.png){ width="24" height="24" } [毒牙连掷](../tutorials/salticidae/index.html#fang_volley) | 扇形连续掷出 5 枚毒牙，平投约 8 格。每枚造成 5 点物理伤害，命中后附加中毒 I 5 秒。同一目标保留原版受击免疫。末发掷出后冷却 8 秒。 |

## 月髓忆环 { #cross }

### 灵界之主 / 红 { #familiar-fox }

[灵界之主](sp_familiar_fox.md) / [红](sp_familiar_fox_red.md) · [实机操作](../tutorials/spirit-realm-lord/index.html)

| 招式 | 用法与消耗 |
| --- | --- |
| ![](../assets/forms/soul_lantern.png){ width="24" height="24" } [引魂灯](../tutorials/spirit-realm-lord/index.html#soul_lantern) | 找一块 16 格内的地面，花 12 魔力放灯。它能吸引 12 格内的战斗生物，持续 15 秒，可被净化。灯灭后冷却 12 秒。 |
| ![](../assets/forms/guardian_foxfire.png){ width="24" height="24" } [护主狐火](../tutorials/spirit-realm-lord/index.html#guardian_foxfire) | 花 18 魔力召出三枚狐火。对准 30° 内的目标，点按逐发射击或按住连射，每发追踪并造成 4 点法术伤害。耗尽后冷却 8 秒。 |

### 深渊霸主 { #axolotl }

[深渊霸主](sp_axolotl.md) · [实机操作](../tutorials/abyssal-overlord/index.html)

| 招式 | 用法与消耗 |
| --- | --- |
| ![](../assets/forms/tide_guard.png){ width="24" height="24" } [护潮](../tutorials/abyssal-overlord/index.html#tide_guard) | 举盾最长 5 秒，每秒花 5 点湿润度，每挡一次再花 8 点。挡住穿过正面的直击，隔盾范围伤害减少 80%。收盾后冷却 8 秒。 |
| ![](../assets/forms/ebb_tide.png){ width="24" height="24" } [退潮](../tutorials/abyssal-overlord/index.html#ebb_tide) | 花 45 点湿润度掀起环形波浪，造成 6 点伤害，击退约 4 格并施加 2 秒缓慢 II。浪散后冷却 10 秒。 |

### 冥裁者 { #anubis-wolf }

[冥裁者](sp_anubis_wolf.md) · [实机操作](../tutorials/netherjudge/index.html)

| 招式 | 用法与消耗 |
| --- | --- |
| ![](../assets/forms/soul_fall.png){ width="24" height="24" } [魂落](../tutorials/netherjudge/index.html#soul_fall) | 按住瞄准地面，松手压制 5 秒。目标减速 20%，无法新开技能或法术，已开始的施放可完成。满魂时扩大范围并增加 30% 易伤。冷却 18 秒。 |
| ![](../assets/forms/nether_sever.png){ width="24" height="24" } [冥断](../tutorials/netherjudge/index.html#nether_sever) | 锁定后 0.8 秒闪现。生命和吸收总和不超过 8 点的玩家、15 点的其他生物可选。满魂时门槛升到 14 和 20，并封住本次图腾免死。冷却 10 秒。 |

### 吸血蝙蝠 { #bat-desmodus }

[吸血蝙蝠](sp_bat_desmodus.md) · [实机操作](../tutorials/desmodus/index.html)

| 招式 | 用法与消耗 |
| --- | --- |
| ![](../assets/forms/bat_dive.png){ width="24" height="24" } [猎坠](../tutorials/desmodus/index.html#bat_dive) | 突进 8 格，附身 3 秒。每秒扫出一道 4 点伤害的血刃，每命中一个目标补 5 血渴。再按可脱离，脱离或扑空后冷却 10 秒。 |
| ![](../assets/forms/blood_orb.png){ width="24" height="24" } [血蚀弹](../tutorials/desmodus/index.html#blood_orb) | 花 50 血渴，蓄力 1.25 秒抛出血球。爆炸半径 4 格，伤害 14 点，遮蔽视野 2.5 秒。强控打断会退费，投出后冷却 12 秒。 |

### 风灵 { #ocelot-wind-spirit }

[风灵](sp_ocelot_wind_spirit.md) · [实机操作](../tutorials/wind-spirit/index.html)

| 招式 | 用法与消耗 |
| --- | --- |
| ![](../assets/forms/wind_tornado.png){ width="24" height="24" } [龙卷风](../tutorials/wind-spirit/index.html#wind_tornado) | 贴地卷走敌人，3 秒前进 12 格。每名目标只受一次伤害，玩家 4 点，其他生物 6 点。再按可提前消散，结束后冷却 8 秒。 |
| ![](../assets/forms/wind_wall.png){ width="24" height="24" } [风墙](../tutorials/wind-spirit/index.html#wind_wall) | 瞄准 16 格内地面，展开半径 5 格的环墙 6 秒。圈内自己加速 20%，敌人减速 20%。敌方攻击性飞行物撞到墙面会被反弹。结束后冷却 12 秒。 |

### 月织蛛 { #moon-weaver }

[月织蛛](sp_moon_weaver.md) · [实机操作](../tutorials/moon-weaver/index.html)

| 招式 | 用法与消耗 |
| --- | --- |
| ![](../assets/forms/moon_snare.png){ width="24" height="24" } [牵月丝](../tutorials/moon-weaver/index.html#moon_snare) | 按住技能键，左键依次选两端。碰线造成 4 点伤害，向第一端拉最多 8 格。每根花 12 法力，保留 30 秒。两次充能各需 8 秒恢复。 |
| ![](../assets/forms/moon_curtain.png){ width="24" height="24" } [月幕](../tutorials/moon-weaver/index.html#moon_curtain) | 按住选点，点按激活或收起。展开 8 秒，接触减速 60%，离开后再持续 5 秒。每处花 20 法力，可预埋 30 秒。两次充能各需 8 秒恢复。 |

### 寒棘狐 { #frostspine }

[寒棘狐](sp_frostspine.md) · [实机操作](../tutorials/frostspine/index.html)

| 招式 | 用法与消耗 |
| --- | --- |
| ![](../assets/forms/frost_hunt_mark.png){ width="24" height="24" } [猎印](../tutorials/frostspine/index.html#frost_hunt_mark) | 给 32 格内的敌人留下 6 秒猎印。手动发射的冰刺、凝棘与悬棘会追向猎物，碰墙仍会碎。标记成功后冷却 12 秒。 |
| ![](../assets/forms/suspended_thorn.png){ width="24" height="24" } [悬棘](../tutorials/frostspine/index.html#suspended_thorn) | 把最旧的一根冰锥悬在 6 格内，再按发射，基础伤害 10。仍有余锥时冷却 1 秒，否则 6 秒。最长等待 10 秒，未射出的冰锥可保留余寿回收。 |

[返回形态总览](overview.md)
