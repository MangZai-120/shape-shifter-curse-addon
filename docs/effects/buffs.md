# 增益、准备与瞬时效果

想确认自己是否还在蓄力，先打开物品栏。**右上角没有图标时，背包侧栏仍可能显示状态。** 即时效果则在命中或饮用时结算。下列图片使用 8.2.0-dev.92 的原图，注册名可用于区分同名药剂。

[减益与控制](debuffs.md) · [能量与药剂](../items/energy.md) · [崩解度](../spells/collapse.md)

## 生存、回复与护盾

<span id="装死"></span>

### 假死

![](../assets/reference/mob_effect/playing_dead.png){ width="36" } [背包侧栏](https://www.mcmod.cn/item/922797.html) · `ssc_addon:playing_dead`

[深渊霸主](../sp_forms/sp_axolotl.md)的「装死」让你暂时伏下，限制移动和操作。默认每 0.5 秒恢复 2.5 点生命。带活性珊瑚项链时，完整 6 秒最多约回 10 点，并把吸收生命逐步补到 40 点，已有黄心计入上限。

### 净化

![](../assets/reference/mob_effect/purified.png){ width="36" } [背包侧栏](https://www.mcmod.cn/item/925146.html) · `ssc_addon:purified`

水晶之音的群体净化会给目标短暂加上净化标记，部分技能会被中断。月华治愈另外按净化次数处理负面效果。

### 幽雾化形

![](../assets/reference/mob_effect/mist_form.png){ width="36" } [右上角与背包](https://www.mcmod.cn/item/987032.html) · `ssc_addon:mist_form`

吸血蝙蝠化雾，暂时不能攻击或使用物品。默认约 4.5 秒，虚空伤害仍然危险，净化可使化雾提前结束。

### 凝聚爆破蓄力

![](../assets/reference/mob_effect/mist_charging.png){ width="36" } [背包侧栏](https://www.mcmod.cn/item/1038989.html) · `ssc_addon:mist_charging`

化雾满 1 秒后再次发动技能可开始蓄力。约 1 秒后在周围 4 格内爆破，基础伤害 12 点并击退敌人。蓄力结束或取消时移除。

### 生命恢复

![](../assets/reference/mob_effect/bat_regen.png){ width="36" } [右上角与背包](https://www.mcmod.cn/item/1038985.html) · `ssc_addon:bat_regen`

寄生果蝠的友方果实按战斗状态与血量一次回复 2 或 4 点。随后图标停留 3 秒，单独添加该标记不会持续回血。

### 伤害吸收

![](../assets/reference/mob_effect/bat_absorption.png){ width="36" } [右上角与背包](https://www.mcmod.cn/item/1038987.html) · `ssc_addon:bat_absorption`

交战时，果实可给生命比例 50%～80% 的目标 I 级吸收，低于 50% 时给 II 级。每级 2 点，默认 15 秒，腐殖之戒将持续时间乘以 0.7。到期只扣除此来源的剩余额度。

### 霜甲

![](../assets/reference/mob_effect/frost_armor.png){ width="36" } [右上角与背包](https://www.mcmod.cn/item/1038988.html) · `ssc_addon:frost_armor`

霜甲术提供吸收生命，默认持续 20 秒。一级到五级的基础吸收量分别为 8、12、16、20、24 点。

## 隐身与进攻准备

<span id="隐身准备"></span>

### 隐身预备

![](../assets/reference/mob_effect/pre_invisibility.png){ width="36" } [右上角与背包](https://www.mcmod.cn/item/922799.html) · `ssc_addon:pre_invisibility`

[月光魅影](../sp_forms/sp_wild_cat.md)发动隐身时先预备 1 秒，移速减半。死亡或遭净化会打断。旧称「隐身准备」。

### 真实隐身

![](../assets/reference/mob_effect/true_invisibility.png){ width="36" } [右上角与背包](https://www.mcmod.cn/item/922798.html) · `ssc_addon:true_invisibility`

隐身主技能默认持续 5 秒，移速提高 25%。模型和盔甲隐藏，手持物品与粒子仍可能暴露位置。最初 5 刻后，攻击、挖掘、开始使用物品等操作可破隐。

### 弱点识破

![](../assets/reference/mob_effect/guaranteed_crit.png){ width="36" } [右上角与背包](https://www.mcmod.cn/item/922801.html) · `ssc_addon:guaranteed_crit`

再次按技能键主动破隐，可获得 5 秒弱点识破与速度 II。标记另加 25% 移速，影响非疾跑普通近战暴击。法术不享受这项必暴。

### 苍蓝火环

![](../assets/reference/mob_effect/blue_fire_ring.png){ width="36" } [右上角与背包](https://www.mcmod.cn/item/922800.html) · `ssc_addon:blue_fire_ring`

[灵界之主](../sp_forms/sp_familiar_fox.md)和[红](../sp_forms/sp_familiar_fox_red.md)开启火环后的标记。耗能、伤害与击杀回复由形态技能管理。

## 药剂的瞬时效果

### 能量漏溢

![](../assets/reference/mob_effect/universal_energy.png){ width="36" } [瞬时结算](https://www.mcmod.cn/item/1038991.html) · `ssc_addon:universal_energy`

通用能量药水的喷溅与滞留版本通过此效果回能，实际恢复取决于命中强度和形态资源。

### 崩解舒缓 · 支援药水 { #relief-bottle }

![](../assets/reference/mob_effect/moon_dust_relief.png){ width="36" } 瞬时结算 · `ssc_addon:moon_dust_relief`

月尘支援药水的直接命中最多降低 35 点当前崩解度，离落点越远效果越弱。不会提高安全阈值。

### 崩解舒缓 · 试管 { #relief-tube }

![](../assets/reference/mob_effect/moon_dust_tube_relief.png){ width="36" } 瞬时结算 · `ssc_addon:moon_dust_tube_relief`

月尘试管每剂默认减 20 点崩解度，相当于 60 点整瓶剂量的三分之一。与支援药水同名，图标和注册名分别保留。

## 同游狩猎 { #orca-hunting }

![](../assets/reference/orca_hunting.png){ width="28" } **dev.90 加入，dev.92 更换图标。** [幼年蛇鲸龙](../sp_forms/orcafis_baby.md#family-guide)累计获得第 5 个进化点后，可[跟随母亲或接手照料的父亲破浪](../entities/orcafis_nest.md#hunting)。成功后 **10 分钟内水下游速提高 15%**。空手撕咬接触水的非玩家目标时，基础伤害由 4 提至 6，学会锯齿后由 7 提至 9。离开幼龙形态会清除效果。

`ssc_addon:orca_hunting`
