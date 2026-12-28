# 指令与白名单

只想让队友免受自己的范围攻击，输入 `/ssc_addon my_whitelist` 即可。要读故事可直接打开[中英文书库](../lore/index.md)，游戏内领取原书才需要管理员权限。

下表从 `/ssc_addon` 后开始写。尖括号表示必填内容，方括号表示可省略的参数。实际输入时去掉括号，用 Tab 补全。示例均按 Fabric 1.20.1 主线编写。

## 普通玩家

| 子命令 | 可以做什么 |
| --- | --- |
| `my_whitelist` | 打开个人白名单，查看已加入的玩家和生物。找不到离线队友时可手动输入其 UUID。 |
| `palette export` | 将当前形态配色导出为可复制的分享码。 |
| `palette apply <分享码>` | 将整段分享码用于自己的形态。想撤销时，可先导出原配色。 |
| `debug form` | 查看当前形态信息。报告变形问题时可附上结果。 |
| `debug mana` | 查看当前能量资源，排查技能条件。 |
| `debug anim` | 切换本机动画调试日志，记录问题后再执行一次关闭。 |

### 白名单怎么判定 { #whitelist }

从 dev.91 起，打开白名单时，[蛇鲸龙父母](../entities/orcafis_nest.md#parents)会作为固定项出现。它们不占手动名额，只有固定项时仍按空名单保护。

1. 查看自己的列表。服务器或单机房主启用白名单机制时，受它约束的攻击在**空名单**下默认避开其他玩家、符合条件的已驯服动物、有主召唤物和有主脑果。
2. 用界面添加队友，或把[友军标记](../items/tools.md#友军标记)投向目标。**手动加入第一个对象就会改变规则**，哪怕只加入一只生物。此后看实际名单，也会检查宠物、召唤物等的主人。
3. 例如只加入了甲，乙不会因同属玩家而自动获得保护。让每名施法者都检查自己的名单。用[消除友军标记](../items/tools.md#消除友军标记)命中目标或从界面中移除，删掉最后一个手动添加的对象，恢复空名单判定。

旧的 `whitelist add/remove/list/clear` 已移除。治疗与增益另有目标条件，陷阱可只认明确友军，月相有单独规则。这个列表也不改变服务器的 PvP 设置。

## 管理员与启用作弊的单人世界

以下子命令要求权限等级 2。需要读手中物品、获取书籍或操作玩家界面的指令，请用玩家身份执行。先在存档副本试验会改动进度的操作。

### 法术、资源与卷轴

| 子命令 | 效果与边界 |
| --- | --- |
| `give_unanalyzed_scroll <法术路径> [等级]` | 给予自己一张随本存档生成的未解析卷轴。默认 1 级，参数范围 1～5，法术必须有该等级。路径见[等级表](../spells/levels.md)。 |
| `moon_dust_spellbook exp addon <正整数> [equipped]` | 给手里的魔法书增加经验，优先主手，其次副手。末尾写 `equipped` 时只查已装备的书。满级后经验计入玩家施法成长。 |
| `moon_dust_spellbook cd reset [玩家]` | 清理共享法术冷却、装备书内卷轴显示及施法间隔。省略目标时作用于自己。 |
| `reset_spell_cd [玩家]` | 上一条的简写。控制台须指定玩家。 |
| `set_mana <玩家> <非负整数>` | 写入该玩家已有的霜寒值、悦灵魔力、雾血、胡狼灵魂能量及 SSC 魔力，各自受上限限制。崩解度和书内数据保持不变。 |

试做一张二级火球术卷轴，研究后再测试施法冷却。

    /ssc_addon give_unanalyzed_scroll fire_bolt 2
    /ssc_addon reset_spell_cd @s

### 形态与进度

| 子命令 | 用途 |
| --- | --- |
| `skill <形态> <技能> [玩家]` | 尝试执行下表中的技能，默认目标为自己。执行时依然可能因条件不足失败。 |
| `block <玩家> <形态> <技能>` | 写入指定技能的禁用记录。只在相应技能检查该记录时生效，建议用 `list_blocks` 和实际技能操作分别确认。 |
| `unblock <玩家> <形态> <技能>` | 解除一条禁用记录。 |
| `list_blocks <玩家>` | 查看禁用列表。 |
| `evolution unlock_all [玩家]` | 启用进化全解锁，适合在测试存档验证技能。 |
| `evolution reset [玩家]` | 重置进化数据。正在播放转职或变形动画时先等动画结束。 |
| `mark_owner <实体>` | 由玩家执行，为选中的活体设置 `ssc_owner:` 归属标记，替换旧的同类标记。可用于追踪狐火灼烧的归属。此操作不会驯服生物。 |
| `resistance get [玩家]` | 查看契灵的共鸣抗性。 |
| `resistance set <非负整数> [玩家]` 或 `resistance add <整数> [玩家]` | 设置或增减共鸣抗性。 |
| `mancianima_assault status [玩家]` | 查看契灵敲钟袭击的每日状态。把 `status` 换成 `reset` 或 `lock` 可重置或锁定。 |

以下是 `skill` 能识别的组合。Tab 补全还会列出其他形态和被动名称，选中它们不一定能执行。雪狐参数沿用旧名称，按下表找动作，主副键的实际位置以自己的技能配装为准。

| 形态 | 可调用技能 |
| --- | --- |
| `snow_fox` | `melee_primary` 冲刺，`melee_secondary` 瞬移攻击，`ranged_primary` 法术冰球，`ranged_secondary` 冰霜风暴。 |
| `anubis_wolf` | `summon_wolves`、`death_domain` |
| `allay` | `jukebox_charge` 更新已开启且有电量的唱片机，`group_heal` 尝试结算已进入释放阶段的群疗。它们只处理一次当前状态。即使收到指令反馈，也不会凭空补充电量或跳过群疗蓄力。 |

**核对雪狐技能时请留意命令与实战的差异。** `/ssc_addon skill snow_fox ranged_primary` 走专用的调试逻辑，消耗 10 点霜寒，以每刻 3 格的初速发射冰球。正常按键消耗 15 点，默认初速每刻 0.75 格。需要验证实际手感和冷却时，请切换到远程模式，用[寒霜之灵](../sp_forms/sp_snow_fox.md)当前配装的技能键施放。

### 书籍与配置

| 子命令 | 用途 |
| --- | --- |
| `list_books [语言]` | 列出当前可用的书号、标题与作者。 |
| `get_book <书号> [语言]` | 领取指定编号的书。语言可写 `zh_cn` 或 `en_us`，省略时使用配置值。 |
| `reload_books` | 重新读取故事书库并显示数量。 |
| `reload` | 通知模组配置发生变化。更新数据包请使用原版的 `/reload`。 |

## 故事集 ID { #books }

例如 `/ssc_addon get_book 35 zh_cn` 取得《不死泉》第一章。第 38 册自 8.2.0-dev.89 加入，早期版本请先用 `/ssc_addon list_books zh_cn` 查看目录。

| 编号 | 作品 |
| --- | --- |
| 1～9 | [月痕 · 灵界之主](../lore/story_collection.md) |
| 10～12 | [古老歌谣、隐晦箴言、月之环](../lore/moon_ring_poems.md) |
| 13～17 | [FF-E-013](../lore/familiar_research.md)、[丛林的幽灵](../lore/jungle_ghost.md)、[千年纪](../lore/millennium_war.md)、[消失的驼铃](../lore/vanishing_camel_bells.md)、[契灵研究记录](../lore/mancianima_research.md) |
| 18～26 | [索雷斯东路](../lore/soreth_east_road.md) |
| 27～33 | [蔚蓝港编年史之荧光幼灵](../lore/azure_harbor.md) |
| 34 | [纺月](../lore/spinning_the_moon.md) |
| 35～37 | [不死泉](../lore/spring_of_immortality.md) |
| 38 | [MR-A-007](../lore/familiar_research.md#book-38) |

## 物品获取

原版 `/give` 使用完整物品 ID。下面两行分别给予月髓十字环和进化石，生存玩法见[进化用品](../items/evolution_items.md)。

    /give @s ssc_addon:sp_upgrade_thing 1
    /give @s ssc_addon:evolution_stone 1

[MC 百科指令页](https://www.mcmod.cn/item/922952.html) · [书号索引](https://www.mcmod.cn/item/923280.html)
