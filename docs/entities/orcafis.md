# 蛇鲸龙、守巢个体与龙鳞装备

[寻找巢穴、逃脱与孵化](orcafis_nest.md) · [家庭玩法](orcafis_nest.md#family)

**版本提示**　dev.90 加入[父龙和食篮](orcafis_nest.md#basket)。dev.91 更新了[双亲的外观与固定白名单](orcafis_nest.md#parents)。dev.92 起，幼龙可以[跟着妈妈回巢](orcafis_nest.md#return-home)。父龙不掉蛋，打算用蛋变身的玩家应找普通成年龙或母龙。 开发版另有[搬动食篮](orcafis_nest.md#move-basket)、[母龙追蛋](orcafis_nest.md#retrieval)和[幼龙凿岩](../sp_forms/orcafis_baby.md#rockbreaker)。

- **想打首领、做装备**，带诱饵到深海边。诱饵引来的普通蛇鲸龙不会吞下玩家。
- **想变成幼年蛇鲸龙**，从玩家击杀的普通成年龙或母龙身上取蛋，或寻找守巢个体。蛋和巢穴路线见下文，这两条路线在 dev.39 和 dev.94 中均可使用。
- **已经是幼龙**，查[幼年蛇鲸龙技能](../sp_forms/orcafis_baby.md)、[专属饰品](../items/trinkets.md)和[大床](#bed)。

## 把蛇鲸龙引到海边

[蛇鲸龙](https://www.mcmod.cn/item/1059338.html)的普通成年个体和母龙有 300 点生命，父龙有 345 点。三者均有 12 点护甲和 6 点韧性。贴身时尤其要防撕咬。陆上留意甩尾、土石和砸落，水中注意冲刺、水柱、浪墙和吸入口中的拉力。放诱饵前先选好能撤退的方向。

![](../assets/reference/item/orcafis_bait.png){ width="30" } [蛇鲸龙诱饵](https://www.mcmod.cn/item/1065774.html)用两条生鱼、一个海带和一个墨囊无序合成。对海平面的静水使用，留在同一维度、诱饵 128 格内。一般先等 1 秒，听到吼声说明成功。生存模式下放置或重试的玩家会成为目标。

| 诱饵没动静 | 解决办法 |
| --- | --- |
| 海边太浅 | 换到海洋群系，或找一条连续水面能连到 16 格外海洋的位置。 |
| 附近已有蛇鲸龙 | 128 格内会优先选最近的空闲普通成年龙。守巢母龙不计入附近数量。父龙会被计入，但不会被诱饵引走。附近个体都忙时，等战斗结束再试。 |
| 附近没有个体 | 需要玩家看不到的连续水域，至少 15 × 15 格、深 8 格。让同伴也背向深水，空手使用诱饵重试，必要时拆下换地点。 |

## 蛇鲸龙蛋 { #egg }

![](../assets/reference/item/orcafis_egg.png){ width="30" } 蛇鲸龙蛋是给玩家变形用的。玩家击杀普通成年龙或母龙时，默认掉落 1 枚，每格 1 枚，抢夺不会增加数量。父龙没有这项掉落。创造模式的[蛇鲸龙刷怪蛋](https://www.mcmod.cn/item/1065799.html)则生成生物。

1. 先下坐骑并让乘客离开。手持蛋连续按住使用键 **60 刻（约 3 秒）**，全程接触水，不能骑乘或载人。中断时保留蛋。
2. 尚未启用诅咒时，可直接开始幼年蛇鲸龙路线。已经在其他 SSCA 起点形态时，要累计获得至少 3 个进化点，花掉的点数也计入。
3. 转职时蛋代替[灵能宝珠](../items/evolution_items.md#灵能宝珠)。按原路线退回 3 个普通里程碑，再按保留等级重算点数。已成为幼龙或终阶形态时不能直接再次使用。

## 遇到守巢蛇鲸龙

从 dev.92 起，在新生成的区块里，去[海面附近的沉船或滨海洞穴](orcafis_nest.md#where)找守巢母龙。她、父龙和普通成年龙共用注册名 `ssc_addon:orcafis`。**只有守巢母龙会吞下符合条件的玩家。** 默认人形玩家在巢心 24 格内被她打到濒死时，她可能留你 1 点生命并尝试吞下你，随后回巢，等安全时产卵。

| 目标 | 行动时机 |
| --- | --- |
| 同伴救援 | 趁母龙尚未产卵，击败她以救出被吞下的玩家。 |
| 主动孵化 | 变成蛋后留在巢内靠近母龙的开阔处，正常约 60 秒孵化。dev.96 起，平时要同时在巢心和母龙各 24 格内。 |
| 保留原形态 | 趁母龙打鼾时往外滚。离开照料范围后，摔破蛋壳，或等孵化进度退到零并连续离开至少 8 秒。见[照料范围与追蛋](orcafis_nest.md#retrieval)。 |

## 幼龙怎样睡觉 { #bed }

![](../assets/reference/item/orcafis_bed.png){ width="30" } dev.84 已有蛇鲸龙大床。用三张床横排一行，颜色可以不同。放置点是床尾中央，左右各留 1 格、前方留 2 格，九格都要能放置。只有幼龙能用这张床。

对任意一格按使用键即可尝试睡觉。确认床没有人占用，并留出足够大的起床位置。拆掉一格会同时移除整床。口袋空间不能睡觉。在下界、末地等不允许正常用床的维度使用有爆炸风险。

## 掉落与用途

| 掉落 | 数量 | 用途 |
| --- | --- | --- |
| ![](../assets/reference/item/orcafis_heart.png){ width="30" } [蛇鲸龙心](https://www.mcmod.cn/item/1065800.html) + ![](../assets/reference/item/orcafis_spine.png){ width="30" } [蛇鲸龙脊柱](https://www.mcmod.cn/item/1065801.html) | 各 1 | 配进化石或月髓十字环，无序合成[换招用品](../sp_forms/skills.md)。 |
| ![](../assets/reference/item/orcafis_head.png){ width="30" } [蛇鲸龙母龙头](https://www.mcmod.cn/item/1065775.html) | 1 | 普通成年龙与母龙掉落。立放或挂墙，通电时约每半秒开合龙嘴。旧版「蛇鲸龙头」沿用此物品。 |
| 蛇鲸龙父龙头 | 1 | 仅父龙掉落。外形较大、颜色较深，也能通电。两种头颅都不会显示幼龙专属的母亲斑纹。 |
| ![](../assets/reference/item/orcafis_meat.png){ width="30" } [蛇鲸龙肉](https://www.mcmod.cn/item/1065802.html) | 3–6 | 生肉回复 6 点饥饿、3 点饱和。用熔炉、烟熏炉或营火制作![](../assets/reference/item/cooked_orcafis_meat.png){ width="30" } [熟蛇鲸龙肉](https://www.mcmod.cn/item/1065803.html)，两项均为 12 点。 |
| ![](../assets/reference/item/orcafis_scale.png){ width="30" } [蛇鲸龙龙鳞](https://www.mcmod.cn/item/1065804.html) | 1–3 | 锻造、铁砧修理及幼龙饰品。 |

## 蛇鲸龙鳞套 { #armor }

![龙鳞套的正面、斜侧面与背面](../assets/gameplay/orcafis.png)

![](../assets/reference/item/orcafis_scale_upgrade_smithing_template.png){ width="30" } [蛇鲸龙鳞升级模板](https://www.mcmod.cn/item/1065805.html)在埋藏的宝藏中有 50% 概率出现。每件依次放入模板、对应下界合金盔甲和 1 片龙鳞，保留附魔和自定义名称。整套需要 4 个模板，默认没有复制配方。

| [部件](https://www.mcmod.cn/item/1066029.html) | 护甲 | 耐久 | 每片鳞最多修复 |
| --- | --- | --- | --- |
| ![](../assets/reference/item/orcafis_scale_helmet.png){ width="30" } [蛇鲸龙鳞头盔](https://www.mcmod.cn/item/1066025.html) | 3 | 500 | 125 |
| ![](../assets/reference/item/orcafis_scale_chestplate.png){ width="30" } [蛇鲸龙鳞胸甲](https://www.mcmod.cn/item/1066026.html) | 8 | 750 | 187 |
| ![](../assets/reference/item/orcafis_scale_leggings.png){ width="30" } [蛇鲸龙鳞护腿](https://www.mcmod.cn/item/1066027.html) | 6 | 680 | 170 |
| ![](../assets/reference/item/orcafis_scale_boots.png){ width="30" } [蛇鲸龙鳞靴子](https://www.mcmod.cn/item/1066028.html) | 3 | 600 | 150 |

穿齐四件共 20 点护甲、12 点韧性，持续刷新水下呼吸，水下挖掘恢复陆地速度，没入水中游泳时加速 20%。脱下一件就会失去套装的游速和挖掘加成，水下呼吸也不再续期。
