# 可用指令

## /ssc_addon

本模组的主要指令前缀。

### 用法

```
/ssc_addon <子命令> [参数]
```

---

## 需要 OP 2 级权限的指令

| 指令 | 说明 |
| ---- | ---- |
| `/ssc_addon set_mana <玩家> <非负整数>` | 设置目标已有的 SSC 魔力、霜寒值、悦灵魔力、雾血及胡狼灵魂能量，各自按上限截断 |
| `/ssc_addon moon_dust_spellbook exp addon <正整数> [equipped]` | 给手持书加经验。加上 `equipped` 改为已装备的书 |
| `/ssc_addon moon_dust_spellbook cd reset [玩家]` | 重置法术冷却，别名 `/ssc_addon reset_spell_cd [玩家]` |
| `/ssc_addon give_unanalyzed_scroll <法术路径> [等级]` | 获取未解析卷轴，默认 1 级。用 Tab 选择法术，例 `fire_bolt` |
| `/ssc_addon mark_owner <实体>` | 将执行者标记为所选实体的所有者，供狐火灼烧等效果判定来源 |
| `/ssc_addon skill <形态> <技能> [玩家]` | 手动触发某形态的技能。形态可选 `snow_fox` / `anubis_wolf` / `allay` / `axolotl` / `wild_cat` / `familiar_fox` / `familiar_fox_red` |
| `/ssc_addon block <玩家> <形态> <技能>` | 封禁某玩家的技能（`unblock` 解封、`list_blocks` 查看封禁列表） |
| `/ssc_addon resistance get / set <值> / add <增量> [玩家]` | 契灵"共鸣抗性"的查询 / 设置 / 增减 |
| `/ssc_addon evolution unlock_all / reset [玩家]` | SSCA 进化加点全解锁 / 重置 |
| `/ssc_addon mancianima_assault reset / lock / status [玩家]` | 契灵"敲钟袭击"每日冷却的重置 / 锁定 / 查询 |
| `/ssc_addon get_book <书籍 ID> [语言]` | 给予剧情书（语言填 `zh_cn` 或 `en_us`） |
| `/ssc_addon list_books [语言]` | 列出所有剧情书 |
| `/ssc_addon reload_books` | 重载剧情书 |
| `/ssc_addon reload` | 重载 SSCA 配置 |

---

## 无需 OP（普通玩家可用）的指令

| 指令 | 说明 |
| ---- | ---- |
| `/ssc_addon my_whitelist` | 打开自助白名单管理 GUI（只作用于自己） |
| `/ssc_addon palette export` | 导出当前形态配色为分享码 |
| `/ssc_addon palette apply <分享码>` | 应用配色分享码（只作用于自己） |
| `/ssc_addon debug form / mana / anim` | 调试当前形态 / 能量条 / 动画日志 |

!!! note "旧指令已移除"
    旧版 `/ssc_addon whitelist add/remove/list/clear` 系列指令已被移除，由 `my_whitelist` 图形界面取代。

---

## 友军标记相关

### 添加友军标记

使用 [友军标记](../items/tools.md#友军标记) 物品对目标玩家右键使用，将其加入白名单。

### 移除友军标记

使用 [消除友军标记](../items/tools.md#消除友军标记) 物品对目标玩家右键使用，将其从白名单中移除。

---

## 物品获取

可使用原版的 `/give` 指令获取本模组物品：

```
/give @p ssc_addon:sp_upgrade_thing 1      # 月髓十字环
/give @p ssc_addon:evolution_stone 1        # 进化石
```

## 故事集 ID

[MC 百科 · 故事集 ID](https://www.mcmod.cn/item/923280.html) · [指令](https://www.mcmod.cn/item/922952.html)

用 `/ssc_addon list_books zh_cn` 查目录。例如 `/ssc_addon get_book 35 zh_cn` 取得《不死泉》第一章。英文书用 `en_us`。

| ID | 故事 |
| --- | --- |
| 1～9 | [月痕：灵界之主](../lore/story_collection.md) |
| 10～12 | [古老歌谣、隐晦箴言、月之环](../lore/moon_ring_poems.md) |
| 13～17 | [FF-E-013](../lore/familiar_research.md)、[丛林的幽灵](../lore/jungle_ghost.md)、[千年纪](../lore/millennium_war.md)、[消失的驼铃](../lore/vanishing_camel_bells.md)、[契灵研究记录](../lore/mancianima_research.md) |
| 18～26 | [索雷斯东路](../lore/soreth_east_road.md) |
| 27～33 | [蔚蓝港编年史之荧光幼灵](../lore/azure_harbor.md) |
| 34 | [纺月](../lore/spinning_the_moon.md) |
| 35～37 | [不死泉](../lore/spring_of_immortality.md) |
