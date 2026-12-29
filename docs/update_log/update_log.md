# 版本与玩法变化

先在模组列表核对 **SSCA 的完整版本号**。以下对照适用于 Minecraft 1.20.1 Fabric。移植版、带 `1.9.2` 标记的兼容包和其他加载器见[安装指南](../getting_started/installation.md)。

## 同一个世界，为什么看到的内容不一样

| 版本 | 能看到的玩法 |
| --- | --- |
| [8.1.1 正式版](https://modrinth.com/mod/shape-shifter-curse-addon/version/s7V3Aipj) | 四条起点路线，37 个法术。死亡是一切的终点默认基础伤害为 5000 点。 |
| [8.2.0-dev.39 公开测试版](https://modrinth.com/mod/shape-shifter-curse-addon/version/4iHrgeh9) | 新增进化蝙蝠、进化豹猫、进化胡狼、进化蜘蛛与[幼年蛇鲸龙](../sp_forms/orcafis_baby.md)，还有守巢个体和蛇鲸龙蛋。上述红色法术的基础伤害改为 100 点。 |
| 8.2.0-dev.40 起 | 永久阶段梅花鹿可以用[月髓十字环或进化石](../items/evolution_items.md)分别进化为雾踪鹿或森冠鹿。 |
| 8.2.0-dev.45 起 | 加入[进化梅花鹿](../sp_forms/upgrade_sika_deer.md)加点路线。与永久阶段梅花鹿的直接进化分开判断。 |
| 8.2.0-dev.84 至 .88 | 本指南介绍的[树妖信标天赋](../sp_forms/bough.md)、鹿与幼年蛇鲸龙[新饰品](../items/trinkets.md)、[蛇鲸龙大床](../entities/orcafis.md)均已可查。这一阶段已更新[状态图标](../effects/buffs.md)。 |
| 8.2.0-dev.89 | [故事书库](../lore/index.md)新增第 38 册 [MR-A-007](../lore/familiar_research.md#book-38)，中英文书页重新分页。幻形者之书可打开全部 [32 个形态](../sp_forms/overview.md#versions)的网页教程。 |
| 8.2.0-dev.90 · 开发版 | [蛇鲸龙巢穴与家庭](../entities/orcafis_nest.md)加入认亲、捕鱼与陪猎、共享食篮、濒死救援和复仇。 |
| 8.2.0-dev.91 · 开发版 | [辨认双亲](../entities/orcafis_nest.md#parents)更容易，开启白名单时自动保护在世父母。捕鱼需要可用水域，背包满时保留剩余的鱼。换家后原子女仍能取回旧食篮里的物品。 |
| 8.2.0-dev.92 · 开发版 | [新巢靠海](../entities/orcafis_nest.md#where)。幼龙可以[跟着妈妈回巢](../entities/orcafis_nest.md#return-home)，也不再受墙内窒息伤害。父母的[渔获](../entities/orcafis_nest.md#catch)只含生鱼，排除河豚。食篮改用独立贴图，同游狩猎换了图标。 |
| [8.2.0-dev.94 公开测试版](https://modrinth.com/mod/shape-shifter-curse-addon/version/77eGKE5O) | 包含上述蛇鲸龙家庭玩法。改进[回巢](../entities/orcafis_nest.md#return-home)时的镜头与跟随，修正受到车万女仆攻击时的反击目标。 |
| 8.2.0-dev.95 · 开发版 | 同窝幼龙可以[搬动食篮](../entities/orcafis_nest.md#move-basket)。父龙在巢心 24 格内找不到自家食篮时，货物掉在巢心附近。 |
| 8.2.0-dev.96～.97 · 开发版 | [母龙会追赶滚动的蛋](../entities/orcafis_nest.md#retrieval)，低头叼起并送回巢。追蛋时巢内其他蛋可继续孵化。 |
| 8.2.0-dev.98～.100 · 开发版 | 幼龙在 dev.98 自带凿岩，dev.99 单独加点。dev.100 将[凿岩并入锯齿](../sp_forms/orcafis_baby.md#rockbreaker)，取消 45 级额外点数。 |

表中数字按默认配置。法术结算还受施法方式、卷轴状态和其他倍率影响，详见[法术等级表](../spells/levels.md)。已有存档升级前先备份。联机时一起更新本体、附属与前置。

## 8.1 系列

**2026-12-16 · 8.1.1**　修正树妖挖掘动画。

**2026-12-16 · 8.1.0**　[发布文件](https://modrinth.com/mod/shape-shifter-curse-addon/version/HfDO30do) · [更新记录](https://www.mcmod.cn/class/version/24327.html?jump=54188)

- 加入[树妖](../sp_forms/bough.md)和[进化雪狐](../sp_forms/upgrade_snow_fox.md)。玩家手动投入原版经验，具备终阶分支的路线在 50 级选择方向。
- 16 个形态共有 [30 个可学招式](../sp_forms/skills.md)。形态标识、存档同步、配色和配方也有调整。
- 加入[使魔驯服与复生](../entities/familiar.md)、[蛇鲸龙与龙鳞装备](../entities/orcafis.md)、形态摆件和《不死泉》前三章。
- [法术目录](../spells/catalog.md)增加 11 项，卷轴交易扩充，上一法术和下一法术可分别绑定按键。

## 8.0.0

[2026-11-16 发布](https://modrinth.com/mod/shape-shifter-curse-addon/version/KWtJteVj)，对应 SSC 1.10.0。

- 加入荧光幼灵、阿澪、风灵、朔望、寒棘狐、食梦魔、月织蛛和跳蛛，开放[进化使魔与进化美西螈](../sp_forms/overview.md)。
- 初版月尘魔法共有七系 26 个法术，配有研究台、整备台、魔法书、随存档生成的符文、[崩解度](../spells/collapse.md)、施法成长和[双系反应](../spells/anomalies.md)。
- 加入定形锚与解锚符、能量装置、试管分装和月尘药水，支持联机补发平衡配置。

## 早期记录

[MC 百科的模组主页](https://www.mcmod.cn/class/24327.html)和[历史版本页](https://www.mcmod.cn/class/version/24327.html)收录了 7.0.0、6.1.1、6.1.0、6.0.1、6.0.0、5.2.0 和 5.1.0 等旧版记录。代码见[项目仓库](https://github.com/MangZai-120/shape-shifter-curse-addon.git)。

| 日期 | 旧版 |
| --- | --- |
| 2026-02-24 | 1.4.0 |
| 2026-02-16 | 1.3.2 |
| 2026-02-13 | 1.3.1 |
| 2026-02-09 | 1.3.0 |
| 2026-02-05 | 1.3.0 Beta |
| 2026-02-03 | 1.3.0 Alpha |
| 2026-02-01 | 1.2.0.1 |
| 2026-01-30 | 1.2.0、1.2.0 Beta0.3 |
| 2026-01-23 | 1.1.3.5 |
