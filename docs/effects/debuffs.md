# 减益、控制与异常

先看还能否移动，再看状态来源。**霜落只减速，霜冻还影响攻速和承伤，冰封则来自寒霜异常。** 部分标记只出现在背包侧栏。同一种控制由不同技能施加时，右上角的显示方式可能不同。本页图标与 8.2.0-dev.92 主线一致。

[增益与瞬时效果](buffs.md) · [全部元素反应](../spells/anomalies.md) · [崩解度惩罚](../spells/collapse.md)

## 限制移动与操作

### 定身

![](../assets/reference/mob_effect/rooted.png){ width="36" } [背包显示，右上角取决于来源](https://www.mcmod.cn/item/1038984.html) · `ssc_addon:rooted`

森冠鹿「盘根」可限制目标移动和跳跃。[荧光幼灵](../sp_forms/sp_fluorescent.md)在法阵激光期间也会给自己加定身，转向另由技能限制。

### 树根缠身

![](../assets/reference/mob_effect/bough_binding_roots.png){ width="36" } 背包侧栏 · `ssc_addon:bough_binding_roots`

直立树妖学会缠身后，伤害命中且目标脚底到碰撞面不足 3 格时，减速 35%，持续 5 秒。脚下空出整整 3 格即可避开这次判定。

### 陷沙定身

![](../assets/reference/mob_effect/sand_bound.png){ width="36" } 背包侧栏 · `ssc_addon:sand_bound`

金沙岚陷沙区先减速 30%。无烙印时累计停留 40 刻后禁移禁跳 1.5 秒，每层烙印让等待缩短 10 刻。离开超过 20 刻重算，每片区域对同一目标只定身一次。

### 缠怨藤

![](../assets/reference/mob_effect/grudge_vine.png){ width="36" } 背包侧栏 · `ssc_addon:grudge_vine`

寄生果蝠的藤蔓抓住 3 格内无遮挡目标，迫使下坐骑并停止使用物品，最长 5 秒。生物的有效攻击累计 2 点伤害可打断束缚，火焰、饥饿与摔落等不计。

### 震慑

![](../assets/reference/mob_effect/stun.png){ width="36" } [背包显示，右上角取决于来源](https://www.mcmod.cn/item/922803.html) · `ssc_addon:stun`

震慑冲刺在 1 秒后检查周围 5 格，默认限制玩家 5 秒、符合条件的非玩家生物 10 秒。移动、攻击、交互和技能受限，重力和击退仍生效。跳杀和变形也会短暂使用这一标记。

### 蜘网缠身

![](../assets/reference/mob_effect/spider_web_bound.png){ width="36" } [右上角与背包](https://www.mcmod.cn/item/987035.html) · `ssc_addon:spider_web_bound`

月织蛛的蛛网膜与蛛网弹可使目标减速 50%，持续 5 秒并刷新短暂的挖掘疲劳 I 和虚弱 I。先离开网面，牛奶无法解除蛛网本身的限制。

### 月幕迟滞

![](../assets/reference/mob_effect/moon_curtain.png){ width="36" } 右上角与背包 · `ssc_addon:moon_curtain`

敌人接触月织蛛展开的丝幕会减速 60%，持续 5 秒，继续接触会刷新。月辉系的月幕法术保护友方，作用相反。

### 潮汐减速

![](../assets/reference/mob_effect/tidal_slow.png){ width="36" } [右上角与背包](https://www.mcmod.cn/item/987034.html) · `ssc_addon:tidal_slow`

潮汐球捕获目标后可施加 1.5 秒减速。基础降低 15%，每级再降 10 个百分点，海晶荧光坠强化的爆破可到 35%。

### 变羊

![](../assets/reference/mob_effect/sheep_form.png){ width="36" } [右上角与背包](https://www.mcmod.cn/item/1038990.html) · `ssc_addon:sheep_form`

羊了个羊造成的临时形态，期间无法攻击或正常放置、破坏方块。首领及最大生命超过 50 点的生物免疫。

## 感觉、灼烧与侵蚀

### 血蚀

![](../assets/reference/mob_effect/blood_splash.png){ width="36" } 背包侧栏 · `ssc_addon:blood_splash`

血蚀弹在爆心 4 格内有效击伤无遮挡的敌方玩家后，幸存者看到 2.5 秒血迹。普通生物通常改受失明。完全抵消的命中不会触发。

### 失聪

![](../assets/reference/mob_effect/deafen.png){ width="36" } [右上角与背包](https://www.mcmod.cn/item/987033.html) · `ssc_addon:deafen`

吸血蝙蝠的声波暂时压低玩家听觉，默认 3 秒。非玩家目标改受失明。

### 狐火灼烧

![](../assets/reference/mob_effect/fox_fire_burn.png){ width="36" } [右上角与背包](https://www.mcmod.cn/item/922802.html) · `ssc_addon:fox_fire_burn`

狐火或苍蓝火环点燃目标后，每 20 刻尝试造成 1 点伤害。可追溯施法者的击杀会参与[击杀赋能](../sp_forms/sp_familiar_fox.md)。

### 沙盲

![](../assets/reference/mob_effect/sand_blind.png){ width="36" } [右上角与背包](https://www.mcmod.cn/item/942558.html) · `ssc_addon:sand_blind`

金沙岚的凋零金沙施加失明和 20% 减速。受影响的生物警戒范围缩至 5 格。

### 侵蚀烙印 I

![](../assets/reference/mob_effect/erosion_brand_marker_1.png){ width="36" } [右上角与背包](https://www.mcmod.cn/item/942559.html) · `ssc_addon:erosion_brand_marker_1`

[金沙岚](../sp_forms/sp_golden_sandstorm.md)叠加的第一层标记。陷沙定身等待时间降至 30 刻。

### 侵蚀烙印 II

![](../assets/reference/mob_effect/erosion_brand_marker_2.png){ width="36" } [右上角与背包](https://www.mcmod.cn/item/942560.html) · `ssc_addon:erosion_brand_marker_2`

第二层替换第一层图标，陷沙等待时间降至 20 刻。

### 侵蚀烙印 III

![](../assets/reference/mob_effect/erosion_brand_marker_3.png){ width="36" } [右上角与背包](https://www.mcmod.cn/item/942561.html) · `ssc_addon:erosion_brand_marker_3`

第三层只显示一枚 III 级图标，陷沙等待时间降至 10 刻。

### 中毒

![](../assets/reference/mob_effect/bat_poison.png){ width="36" } [右上角与背包](https://www.mcmod.cn/item/1038986.html) · `ssc_addon:bat_poison`

寄生果蝠专属中毒每次尝试造成 1 点魔法伤害，I～V 级间隔 25、12、6、3、1 刻，生命不高于 1 点时停止。感染另行计时。

#### 感染

[寄生果蝠](../sp_forms/sp_bat_parasitic_fruit.md)的孢子弹命中后，4 格内符合条件的敌人可感染 10 秒，饱食回血受抑，输出降低 15%。每半秒检查附近 1.5 格内的易感目标，传播剩余时间。单独清除中毒无法解除感染。

## 寒霜与咒术

<span id="霜降"></span>

### 霜落

![](../assets/reference/mob_effect/frost_fall.png){ width="36" } [右上角与背包](https://www.mcmod.cn/item/922805.html) · `ssc_addon:frost_fall`

寒霜之灵的霜落只降低 30% 移速。旧称「霜降」。

<span id="霜凝"></span>

### 霜冻

![](../assets/reference/mob_effect/frost_freeze.png){ width="36" } [右上角与背包](https://www.mcmod.cn/item/922804.html) · `ssc_addon:frost_freeze`

旧称「霜凝」。移速降低 35%，攻击速度降低 40%，近战、箭、三叉戟、投掷、魔法、间接魔法、音爆与通用伤害提高 35%。摔落、溺水和燃烧不计。

### 冰封

![](../assets/reference/mob_effect/frozen.png){ width="36" } [右上角与背包](https://www.mcmod.cn/item/1038982.html) · `ssc_addon:frozen`

寒霜异常满条触发 5 秒冰封。有效受击可提前破冰，留下冰裂缓速。

### 冰裂缓速

![](../assets/reference/mob_effect/frozen_recovery.png){ width="36" } [右上角与背包](https://www.mcmod.cn/item/1038983.html) · `ssc_addon:frozen_recovery`

提前破冰后的 3 秒内减速 25%。与束界、烈霜同时存在时取最强减速。

### 霜碎

![](../assets/reference/mob_effect/frost_shatter.png){ width="36" } [右上角与背包](https://www.mcmod.cn/item/1017632.html) · `ssc_addon:frost_shatter`

冰霜新星削减目标一半护甲，重复命中刷新时间。与霜冻的增伤分开判断。

### 画地为牢

![](../assets/reference/mob_effect/curse_circle.png){ width="36" } 右上角与背包 · `ssc_addon:curse_circle`

咒圈半径 3 格，0.5 秒预警内离开可解咒。生效后水平越界即受一次伤害，击退或瞬移也算。留在原地、原地跳跃或被净化可避免触发。

### 诅咒标记

![](../assets/reference/mob_effect/curse_mark.png){ width="36" } [右上角与背包](https://www.mcmod.cn/item/1017633.html) · `ssc_addon:curse_mark`

被标记者受到更多伤害，造成的伤害降低。等级改变幅度与时长，可用月华治愈尝试净化。

## 元素异常与反应标记

### 月蚀

![](../assets/reference/mob_effect/anomaly_lunar_eclipse.png){ width="36" } [右上角与背包](https://www.mcmod.cn/item/1038995.html) · `ssc_addon:anomaly_lunar_eclipse`

治疗量降低，I 级减少 50%，II 级及以上减少 75%。

### 衰咒

![](../assets/reference/mob_effect/anomaly_curse_weakness.png){ width="36" } [右上角与背包](https://www.mcmod.cn/item/1038996.html) · `ssc_addon:anomaly_curse_weakness`

造成的伤害降低，I～III 级分别减少 20%、30%、35%。

### 灵印

![](../assets/reference/mob_effect/anomaly_summon_mark.png){ width="36" } [右上角与背包](https://www.mcmod.cn/item/1038997.html) · `ssc_addon:anomaly_summon_mark`

受到的召唤伤害提高，基础 I 级增加 25%，默认持续 8 秒。

### 虚蚀

![](../assets/reference/mob_effect/anomaly_void_erosion.png){ width="36" } [右上角与背包](https://www.mcmod.cn/item/1038998.html) · `ssc_addon:anomaly_void_erosion`

承受更多法术伤害，基础 I 级提高 15%，默认持续 6 秒。

### 束界

![](../assets/reference/mob_effect/anomaly_space_bind.png){ width="36" } [右上角与背包](https://www.mcmod.cn/item/1038999.html) · `ssc_addon:anomaly_space_bind`

移速降低 30%，限制空间跳跃、空间归途与口袋空间传送。

### 烈霜

![](../assets/reference/mob_effect/anomaly_frost_slow.png){ width="36" } [右上角与背包](https://www.mcmod.cn/item/1039000.html) · `ssc_addon:anomaly_frost_slow`

烈焰与寒霜反应后，幸存的目标减速 50%，持续 5 秒。

### 冰锁

![](../assets/reference/mob_effect/anomaly_no_sprint.png){ width="36" } [右上角与背包](https://www.mcmod.cn/item/1039001.html) · `ssc_addon:anomaly_no_sprint`

寒霜与空间联动时，5 秒内无法疾跑。

### 炎灵

![](../assets/reference/mob_effect/anomaly_flame_spirit.png){ width="36" } [右上角与背包](https://www.mcmod.cn/item/1039002.html) · `ssc_addon:anomaly_flame_spirit`

6 秒内最多 3 次有效召唤命中各附加 2 点火焰反应伤害。

### 霜猎

![](../assets/reference/mob_effect/anomaly_frost_hunt.png){ width="36" } [右上角与背包](https://www.mcmod.cn/item/1039003.html) · `ssc_addon:anomaly_frost_hunt`

6 秒内下一次有效召唤命中附加 6 点魔法反应伤害。

### 灵月

![](../assets/reference/mob_effect/anomaly_spirit_moon.png){ width="36" } [右上角与背包](https://www.mcmod.cn/item/1039004.html) · `ssc_addon:anomaly_spirit_moon`

6 秒内召唤命中可为召唤者每次恢复最多 1 点生命，合计最多 4 点实际治疗。

### 厄灵

![](../assets/reference/mob_effect/anomaly_summon_weakness.png){ width="36" } [右上角与背包](https://www.mcmod.cn/item/1039005.html) · `ssc_addon:anomaly_summon_weakness`

6 秒内对召唤物造成的伤害降低 50%。

### 炎域

![](../assets/reference/mob_effect/anomaly_fire_zone.png){ width="36" } [右上角与背包](https://www.mcmod.cn/item/1039006.html) · `ssc_addon:anomaly_fire_zone`

烈焰与空间生成半径 3 格的伤害区域，持续 5 秒。尽快离开地面标记。

## 旧存档保留项

### 魔力失调

![](../assets/reference/mob_effect/disorder.png){ width="36" } [仅保留注册](https://www.mcmod.cn/item/1038992.html) · `ssc_addon:disorder`

旧版崩解标记。现行系统直接根据当前崩解度与安全阈值判定惩罚。

### 散解崩除

![](../assets/reference/mob_effect/disintegration.png){ width="36" } [仅保留注册](https://www.mcmod.cn/item/1038993.html) · `ssc_addon:disintegration`

兼容旧数据保留。当前角色即使出现反胃或减速，也不会因此获得此标记。

### 身体崩解

![](../assets/reference/mob_effect/breakdown.png){ width="36" } [仅保留注册](https://www.mcmod.cn/item/1038994.html) · `ssc_addon:breakdown`

旧版高负荷标记。当前的持续扣血由崩解度档位控制。
