# 道具与形态物品

[配方与加工](recipes.md) · [饰品](trinkets.md) · [能量与药剂](energy.md) · [形态摆件](#figurines)

## 法术研究台

遇到「陌生法术」时，先用一张空白法阵纸解析。能研究的卷轴留在左槽，右槽另出一张图纸。若是[红色卷轴](../spells/guide.md#red-scrolls)，直接从右侧取回已鉴定的卷轴。维护卷轴、安装增强法阵和升级魔法书时，换到法术整备台。

[研究台实机教程](../tutorials/spell-research/index.html) · [从第一张卷轴到五阶研究](../spells/guide.md)

## 水矛

![](../assets/reference/item/water_spear.png){ width="30" } [水矛](https://www.mcmod.cn/item/920987.html)由深渊霸主现场制作。主手留空，副手拿普通箭，确认背包没有水矛、没有举起护潮水盾。对空按使用键，消耗 1 支箭和 15 点湿润度。对着方块或实体时，交互可能先被处理。

- 初始耐久 60，在深渊霸主物品栏中每秒损失 1 点。放入容器可保存。消失后等 3.5 秒才能再做。
- 主手攻击伤害加 8，投掷直击 10 点。直接目标受到 5 秒缓慢 II，周围其他目标受到 4 点伤害。投出后撞到实体或方块即消失。
- [进化美西螈](../sp_forms/upgrade_axolotl.md)也有水矛技能，蓄力、湿润消耗和冷却按该路线计算。

## 友军标记

![](../assets/reference/item/friend_marker.png){ width="30" } [友军标记](https://www.mcmod.cn/item/925142.html)手持按使用键投出，命中玩家或其他活体后加入**投掷者**的个人名单。生存模式每次投掷消耗 1 个。用 `/ssc_addon my_whitelist` 检查结果。

## 消除友军标记

![](../assets/reference/item/clear_friend_marker.png){ width="30" } [消除友军标记](https://www.mcmod.cn/item/925143.html)投中后将目标移出你的名单。只加入一只生物也会改变空名单保护规则。多人合作前，先让每位施法者查看[自己的白名单](../commands/commands.md#whitelist)。

## 物品栏里的技能

| 道具 | 使用者与操作 |
| --- | --- |
| ![](../assets/reference/item/allay_heal_wand.png){ width="30" } [治疗术](https://www.mcmod.cn/item/925140.html) | 水晶之音对准 20 格内无遮挡、可接受友方增益的目标按使用键。消耗 12 点能量，回复 8 点生命，冷却 2.5 秒。 |
| ![](../assets/reference/item/allay_jukebox.png){ width="30" } [悦灵唱片机](https://www.mcmod.cn/item/925141.html) | 水晶之音放入唱片充能，潜行使用启动，再按使用键切换。20 格内为自己和友方提供 10% 移速与急迫 I，或每 3 秒回复 1 点生命并提供抗性提升 I 和伤害吸收 I。 |
| ![](../assets/reference/item/potion_bag.png){ width="30" } [药水包](https://www.mcmod.cn/item/987009.html) | 红的药水包。潜行使用打开 9 格，直接使用只读取最左快捷槽。快捷槽空了要手动补，右边的药水不会自动顶上。 |

普通药水在包里每格最多 8 瓶，无限药水每格 1 瓶，试管和月尘药剂按各自限制处理。饮用型要按住喝完。普通投掷药水通过包使用时有 5 秒投掷冷却，无限投掷药水按空瓶的充能时间恢复。离开红形态前先整理包内物品。

## 能量系统方块

[能量汲取器](https://www.mcmod.cn/item/987015.html) → [能量储罐](https://www.mcmod.cn/item/987011.html) → [能量装瓶器](https://www.mcmod.cn/item/987012.html) → [药品存储箱](https://www.mcmod.cn/item/987014.html)。也可以接入[能量转变器](https://www.mcmod.cn/item/987013.html)。[创造能量储罐](https://www.mcmod.cn/item/987020.html)供测试。装瓶、自动化与各形态的回复量见[能量系统](energy.md)。

### 试管装药水 { #potion-test-tubes }

![](../assets/reference/item/test_tube.png){ width="30" } [空试管](https://www.mcmod.cn/item/1040542.html)与可分装饮用药水按三管一瓶合成，得到三份[试管装药水](https://www.mcmod.cn/item/1040543.html)。每管保留药效等级，时长约为原瓶的三分之一。

### 月尘药水 { #moon-dust-potions }

| 类型 | 使用 | 降低的崩解度 |
| --- | --- | --- |
| ![](../assets/reference/item/moon_dust_vial.png){ width="30" } [月尘试管](https://www.mcmod.cn/item/1040545.html) | 0.8 s | 20 |
| [月尘瓶装药水](https://www.mcmod.cn/item/1040544.html) | 2 s | 60 |
| [月尘支援药水](https://www.mcmod.cn/item/1040546.html) | 投掷 | 直接命中最多 35，随距离衰减 |

药剂降低当前[崩解度](../spells/collapse.md)。其他药水的[用法与充能](energy.md)见下列分类。

- [通用能量药水](https://www.mcmod.cn/item/987019.html) · [喷溅](https://www.mcmod.cn/item/997744.html) · [滞留](https://www.mcmod.cn/item/997743.html)
- [无限压缩能量药水](https://www.mcmod.cn/item/958826.html) · [喷溅](https://www.mcmod.cn/item/958825.html) · [滞留](https://www.mcmod.cn/item/958827.html)
- [凋零药水](https://www.mcmod.cn/item/987018.html) · [喷溅](https://www.mcmod.cn/item/988617.html) · [滞留](https://www.mcmod.cn/item/988618.html)

## 蛛网膜与唱片

[蛛网膜](https://www.mcmod.cn/item/987017.html)能贴在地面、墙与天花板。易受影响的目标踩上网面时水平移动减慢并受到 5 秒[蜘网缠身](../effects/debuffs.md#蜘网缠身)。网面会被踩坏，遇水冲毁，也会燃烧。未触发的网在 60～90 秒后消失。

[音乐唱片](https://www.mcmod.cn/item/987016.html)可放进唱片机播放 *Shape Shifter’s Dream*，时长 145 秒，使用 AI 生成的音乐。

## 幻形手办盲盒与形态摆件 { #figurines }

![](../assets/reference/item/figurine_blind_box.png){ width="30" } [幻形手办盲盒](https://www.mcmod.cn/item/1065806.html)在箱子、运输矿车和运输船生成战利品时有 25% 概率额外出现，开局奖励箱除外。重新打开同一箱子不会再抽一次。箱内没有多余空间时，注意检查旁边的掉落物。

长按使用键 1.6 秒拆盒，可用 Esc 或空格跳过动画。主线 8.2.0-dev.91 的[形态摆件](https://www.mcmod.cn/item/1065776.html)共有 **62 款可抽**，包括 SSC 的 33 款和 SSCA 的 29 款，等概率且允许重复。挖下后保留款式。旧存档中启用诅咒前的人形仍可读取，但已退出抽取池。

创造模式的刷怪蛋见[生物与召唤物](../entities/overview.md)。另见[使魔复生](../entities/familiar.md)、[蛇鲸龙诱饵](../entities/orcafis.md)和[脑果收纳](../sp_forms/bough.md#brain-fruit)。

## 树妖的尾部武器

[树妖](../sp_forms/bough.md)进入伏地姿态后可用尾尖持武器。腰带和主手都有适用物品时，优先使用腰带上的武器与附魔。下表是尾击额外伤害，实际扣血还受攻击方式和目标防御影响。

| 武器 | 额外伤害 | 修理材料 |
| --- | --- | --- |
| ![](../assets/reference/item/copper_tail_blade.png){ width="30" } [铜尾矛](https://www.mcmod.cn/item/1065789.html) | +4 | 铜锭 |
| ![](../assets/reference/item/golden_tail_blade.png){ width="30" } [金尾矛](https://www.mcmod.cn/item/1065790.html) | +3 | 金锭 |
| ![](../assets/reference/item/iron_tail_blade.png){ width="30" } [铁尾矛](https://www.mcmod.cn/item/1065791.html) | +5 | 铁锭 |
| ![](../assets/reference/item/diamond_tail_blade.png){ width="30" } [钻石尾矛](https://www.mcmod.cn/item/1065792.html) | +6 | 钻石 |
| ![](../assets/reference/item/netherite_tail_blade.png){ width="30" } [下界合金尾矛](https://www.mcmod.cn/item/1065793.html) | +7 | 下界合金锭 |
| ![](../assets/reference/item/meteor_hammer.png){ width="30" } [流星尾锤](https://www.mcmod.cn/item/1065794.html) | +13 | 铁锭 |

流星尾锤横劈时只计算一半护甲，蓄满砸地后命中可减速 90%，持续 2 秒。下界合金尾矛需要用钻石尾矛[锻造升级](recipes.md#smith)。
