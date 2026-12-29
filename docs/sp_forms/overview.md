# 形态总览与进化路线

**先看现在的形态。** 还没启用诅咒，就从书中挑一个[进化起点](#starts)。已有 SSC 永久形态或特殊形态，直接查[进化道具表](#branches)。只想换技能，去看[招式与配装](skills.md)。

本页按 Minecraft 1.20.1 Fabric、SSC 1.10.4 和 SSCA 8.2.0-dev.92 的默认规则说明。这里的 32 个形态包含 10 个成长起点、20 个道具分支和 2 个剧情形态。变羊等临时法术效果单独收录在[法术图谱](../spells/catalog.md)。

## 我装的版本有哪些形态 { #versions }

| 版本 | 形态 | 起点 | 选择时留意 |
| --- | --- | --- | --- |
| 8.1.1 正式版 | 24 | 4 | 进化使魔、美西螈、雪狐和树妖可开局选择。 |
| 8.2.0-dev.39 公开测试版 | 29 | 9 | 新增蝙蝠、豹猫、胡狼、蜘蛛和幼年蛇鲸龙五个起点。 |
| 8.2.0-dev.88 | 32 | 10 | 已有进化梅花鹿、雾踪鹿、森冠鹿，以及树妖和幼年蛇鲸龙的独立信标天赋。 |
| 8.2.0-dev.89 | 32 | 10 | 补齐树妖和进化雪狐的教学。幻形者之书从这一版起可打开全部 32 个形态的网页教程。 |
| 8.2.0-dev.90 | 32 | 10 | [蛇鲸龙家庭](../entities/orcafis_nest.md)在原有幼龙路线上增加巢穴互动。 |
| 8.2.0-dev.91 | 32 | 10 | 幼龙的在世父母自动列入[固定白名单](../entities/orcafis_nest.md#parents)。失去母亲后，回巢鸣叫可请父亲继续照料。 |
| 8.2.0-dev.92 | 32 | 10 | 幼龙可请母亲[带自己回巢](../entities/orcafis_nest.md#return-home)，免疫卡进方块时的窒息伤害。新巢靠海，父母的渔获只含生鱼，排除河豚。 |
| 8.2.0-dev.94 公开测试版 | 32 | 10 | 包含上述幼龙的家庭玩法。 |
| 8.2.0-dev.100 开发版 | 32 | 10 | 幼龙的[锯齿](orcafis_baby.md#rockbreaker)同时解锁凿岩。5 级可选，整条路线仍需 9 点。 |

梅花鹿的两条直接进化从 dev.40 起加入，独立起点从 dev.45 起加入。服务器还需要安装提供梅花鹿的 SSC。某个起点没有出现在书里时，先核对版本，再检查服务器是否开启了这条路线。

## 从书里选起点 { #starts }

诅咒尚未启用时，打开幻形者之书，选择「进入 SSCA 进化路线」。用左右箭头翻页，点「选择此形态」。直接选幼年蛇鲸龙不需要蛋。

| 书中顺序 | 第一件值得学会的事 | 主干点数 |
| --- | --- | --- |
| ![](../assets/forms/fire_spark.png){ width="30" height="30" } [进化使魔](upgrade_familiar_fox.md) | 把前期魔力分给自保和输出 | 7 · [加点顺序](upgrade_familiar_fox.md#nodes) |
| ![](../assets/forms/water_dash_upgrade_axolotl.png){ width="30" height="30" } [进化美西螈](upgrade_axolotl.md) | 水陆交替使用冲刺 | 6 · [加点顺序](upgrade_axolotl.md#nodes) |
| ![](../assets/forms/node-ground_rebound.png){ width="30" height="30" } [进化雪狐](upgrade_snow_fox.md) | 利用落差，给雪球留出通道 | 8 · [加点顺序](upgrade_snow_fox.md#nodes) |
| ![](../assets/forms/node-bough.png){ width="30" height="30" } [树妖](bough.md) | 先安置脑果，再练尾击 | 8 · [加点顺序](bough.md#nodes) |
| ![](../assets/forms/bat_echo.png){ width="30" height="30" } [进化蝙蝠](upgrade_bat.md) | 先听回声，再从洞顶俯掠 | 8 · [加点顺序](upgrade_bat.md#nodes) |
| ![](../assets/forms/ocelot_return.png){ width="30" height="30" } [进化豹猫](upgrade_ocelot.md) | 把敌人引到自己和归林印之间 | 8 · [加点顺序](upgrade_ocelot.md#nodes) |
| ![](../assets/forms/anubis_wolf_brand.png){ width="30" height="30" } [进化胡狼](upgrade_anubis_wolf.md) | 烙魂起手，收魂续航 | 8 · [加点顺序](upgrade_anubis_wolf.md#nodes) |
| ![](../assets/forms/spider_shot.png){ width="30" height="30" } [进化蜘蛛](upgrade_spider.md) | 用主技能搭梯，用副技能铺桥 | 8 · [加点顺序](upgrade_spider.md#nodes) |
| ![](../assets/forms/sika_deer_scan.png){ width="30" height="30" } [进化梅花鹿](upgrade_sika_deer.md) | 先保住勇气，再决定架角还是反击 | 8 · [加点顺序](upgrade_sika_deer.md#nodes) |
| ![](../assets/forms/orca_rush.png){ width="30" height="30" } [幼年蛇鲸龙](orcafis_baby.md) | 稳住深度，把同伴带到安全岸边 | 9 · [加点顺序](orcafis_baby.md#nodes) |

## 经验怎么投入 { #xp }

在「进化加点」中填写原版**经验点数**并点「+」，也可点「最多」。树妖先选「投入经验」。每 2 点原版经验换 1 点进化经验，零头可以累计。下表按从零起步计算，玩家当前经验等级不会直接变成进化等级。

| 进化等级 | 累计投入 | 进化等级 | 累计投入 |
| --- | --- | --- | --- |
| 5 | 110 | 30 | 2790 |
| 10 | 320 | 35 | 4090 |
| 15 | 630 | 40 | 5840 |
| 20 | 1100 | 45 | 8040 |
| 25 | 1820 | 50 | 10690 |

每个主干节点花 1 点，分叉汇合处需要点亮所有前置。上表中的等级只用来查投入量，是否发点取决于路线。

| 路线 | 获得主干点数的等级 |
| --- | --- |
| 进化美西螈 | 5、10、15、20、30、40 |
| 进化使魔 | 5、10、15、20、30、40、45 |
| 进化雪狐、树妖、进化蝙蝠、豹猫、胡狼、蜘蛛和梅花鹿 | 5、10、15、20、25、30、40、45 |
| 幼年蛇鲸龙 | 5、10、15、20、25、30、35、40、50 |

**50 级的最后一点有三种用法。** 八条有终阶的路线先学完主干，再选一个分支，另一边锁定。树妖的两个终阶暂时只能预览，点数保留。幼年蛇鲸龙用第九点学习顺潮，继续保持幼年形态。

## 最终分支与进化道具 { #branches }

SSC 永久形态可直接使用对应物品。走独立起点时，先完成 50 级选择，再手持匹配物品长按使用 1.6 秒。**月髓十字环**限定诅咒之月夜，**进化石**不限制时间。详见[合成与来源](../items/evolution_items.md)。

| SSC 前置 | SSCA 起点 | 月髓十字环 | 进化石 |
| --- | --- | --- | --- |
| 使魔红狐永久形态 | [进化使魔](upgrade_familiar_fox.md) | [灵界之主](sp_familiar_fox.md) | [契灵](sp_familiar_fox_mancianima.md) |
| 美西螈永久形态 | [进化美西螈](upgrade_axolotl.md) | [深渊霸主](sp_axolotl.md) | [荧光幼灵](sp_fluorescent.md) |
| 雪狐永久形态 | [进化雪狐](upgrade_snow_fox.md) | [寒棘狐](sp_frostspine.md) | [寒霜之灵](sp_snow_fox.md) |
| 蝙蝠永久形态 | [进化蝙蝠](upgrade_bat.md) | [吸血蝙蝠](sp_bat_desmodus.md) | [寄生果蝠](sp_bat_parasitic_fruit.md) |
| 豹猫永久形态 | [进化豹猫](upgrade_ocelot.md) | [风灵](sp_ocelot_wind_spirit.md) | [朔望](sp_ocelot_nova.md) |
| 胡狼永久形态 | [进化胡狼](upgrade_anubis_wolf.md) | [冥裁者](sp_anubis_wolf.md) | [金沙岚](sp_golden_sandstorm.md) |
| 蜘蛛永久形态 | [进化蜘蛛](upgrade_spider.md) | [月织蛛](sp_moon_weaver.md) | [跳蛛](sp_salticidae.md) |
| 梅花鹿永久形态 | [进化梅花鹿](upgrade_sika_deer.md) | [雾踪鹿](sp_mistveil.md) | [森冠鹿](sp_crownwood.md) |
| 悦灵特殊形态 | 无独立起点 | [堕落之灵](sp_fallen_allay.md) | [水晶之音](sp_allay.md) |
| 野猫特殊形态 | 无独立起点 | [食梦魔](sp_nightmare.md) | [月光魅影](sp_wild_cat.md) |

**十字环有使用风险。** 独立起点未选分支或分支不匹配，匹配检查会在消耗前挡下使用。符合分支却在白天或普通夜晚使用，生存模式会消耗十字环。诅咒之月夜用在不匹配的普通形态上，可受 10 点伤害并获得 20 秒缓慢 II、虚弱 II 和挖掘疲劳 II。已经是十字环终阶时再次使用，会触发强度 6 的致命爆炸。

## 红与阿澪的剧情入口 { #stories }

- [红](sp_familiar_fox_red.md)有 5% 概率触发的限时途径，默认持续 10 分钟。想长期使用，收齐月痕相关的 10 本书，再用[灵界之主](sp_familiar_fox.md)完成剧情睡眠。
- [阿澪](sp_aling.md)需要蔚蓝港系列 7 本书，前置形态是[荧光幼灵](sp_fluorescent.md)。
- 两条剧情都要求在诅咒之月夜连续睡满 5 秒。剧情变身后可随时使用十字环免费还原。

## 改换进化起点 { #change }

仍处在某条路线的起点，累计获得至少 3 个进化点后，长按使用[灵能宝珠](../items/evolution_items.md)选择另一个起点。已用 2 点、剩余 1 点也符合门槛。生存模式消耗一颗。转为幼年蛇鲸龙时，可用[蛇鲸龙蛋](../entities/orcafis.md#egg)替代宝珠。连续按住使用键 60 刻（约 3 秒），全程接触水，不能骑乘或载人。

转职会从原路线已经跨过的普通里程碑退回三个，再按保留等级计算新路线的点数。例如，进化雪狐在 30 级跨过 6 个普通里程碑，退回三个后保留 15 级，转入进化使魔可得 3 点。原版诅咒路线或已经变成终阶的角色不能这样换起点。

## 联机时谁会被技能命中 { #allies }

使用 [/ssc_addon my_whitelist](../commands/commands.md) 检查名单。默认开启保护时，空名单覆盖玩家、主人在同世界的驯服宠物和有可识别主人标记的生物。手动添加玩家或生物后，保护对象就按名单、名单中玩家的宠物与召唤物重新判断。自己的脑果仍有保护。

**认亲后仍显示默认模式？** 从 dev.91 起，服务器开启白名单时，在世父母会出现在「生物」页并显示「固定」。他们不占手动名额，也不会让空名单切换到自定义保护。

多数范围技能跳过受保护单位，治疗则检查友方资格。朔望的同命只救自己和明确列入名单的玩家，[爆裂魔法](../spells/catalog.md)等另有结算规则。服务器关闭白名单后，进攻与辅助的筛选也会改变。

[形态技能与换招](skills.md) · [数据包调整进化路线](../dev/evolution_data_driven.md) · [MC 百科进化教程](https://www.mcmod.cn/post/6557.html)
