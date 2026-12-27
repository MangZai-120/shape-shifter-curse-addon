# 用数据包调整进化路线

本文面向 Minecraft 1.20.1 Fabric、SSCA 8.2.0-dev.91 的整合包作者和开发者。要了解怎样加点，请先看[玩家路线表](../sp_forms/overview.md)。

## 第一次改动只移动一个节点

1. 从与游戏匹配的 SSCA 包取出 `data/ssc_addon/ssca_evolution/routes/bat.json`，在测试数据包中保留相同路径和完整文件。用同一资源路径覆盖现有路线。另一个命名空间下的同名文件会产生重复路线 ID。
2. 找到 `bat_takeoff`。先只把 `row` 改成当前列未占用的位置。不要改已有节点 ID、消耗或前置。保存为 UTF-8，放入测试存档并启用数据包。
3. 执行原版 `/reload`，检查服务端日志。重新打开幻形者之书，在进化蝙蝠页确认节点位置与连线，再用第二个客户端检查。`/ssc_addon reload` 处理的是模组配置。
4. 在生存模式下投入经验并解锁，检查对应能力。存档重进后核对已解锁节点。若只想恢复原布局，撤下覆盖包后再次重载。

以下是原文件中的单个节点，复制时仍须保留外围的 `nodes` 数组和路线其他字段。

    {
      "id": "bat_takeoff",
      "icon": "minecraft:rabbit_foot",
      "col": 1,
      "row": 0,
      "prereqs": [
        "bat_base"
      ],
      "cost": 1,
      "grants_powers": [
        "shape-shifter-curse:form_bat_3_jump_high",
        "shape-shifter-curse:form_bat_3_jump_boost"
      ]
    }

前置 `bat_base` 已解锁后，这个节点花费 1 点，授予 SSC 的两项跳跃能力。若只是移动它，玩家旧进度仍以 `bat_takeoff` 识别。

## 内置实例

**10 条启用路线**中，8 条可以选择终阶，树妖有两个预览节点，幼年蛇鲸龙没有终阶分支。`example.json` 是关闭的示例，不能照搬其中的旧自动分支逻辑来实现手动二选一。

| 路线与文件名 | 起点形态 | 节点数 | 普通里程碑 | 终阶 |
| --- | --- | --- | --- | --- |
| 进化胡狼 · `anubis_wolf` | `ssc_addon:anubis_wolf_upgrade` | 11 | 5, 10, 15, 20, 25, 30, 40, 45 | 50 级二选一 |
| 进化美西螈 · `axolotl` | `ssc_addon:axolotl_upgrade` | 9 | 5, 10, 15, 20, 30, 40 | 50 级二选一 |
| 进化蝙蝠 · `bat` | `ssc_addon:bat_upgrade` | 11 | 5, 10, 15, 20, 25, 30, 40, 45 | 50 级二选一 |
| 树妖 · `bough` | `ssc_addon:bough` | 11 | 5, 10, 15, 20, 25, 30, 40, 45 | 预览 |
| 进化使魔 · `familiar_fox` | `ssc_addon:familiar_fox_upgrade` | 10 | 5, 10, 15, 20, 30, 40, 45 | 50 级二选一 |
| 进化豹猫 · `ocelot` | `ssc_addon:ocelot_upgrade` | 11 | 5, 10, 15, 20, 25, 30, 40, 45 | 50 级二选一 |
| 幼年蛇鲸龙 · `orcafis_baby` | `ssc_addon:orcafis_baby` | 10 | 5, 10, 15, 20, 25, 30, 35, 40, 50 | 无分支 |
| 进化梅花鹿 · `sika_deer` | `ssc_addon:sika_deer_upgrade` | 11 | 5, 10, 15, 20, 25, 30, 40, 45 | 50 级二选一 |
| 进化雪狐 · `snow_fox` | `ssc_addon:snow_fox_upgrade` | 11 | 5, 10, 15, 20, 25, 30, 40, 45 | 50 级二选一 |
| 进化蜘蛛 · `spider` | `ssc_addon:spider_upgrade` | 11 | 5, 10, 15, 20, 25, 30, 40, 45 | 50 级二选一 |

## 路线和节点字段

服务端的 `EvolutionRegistry` 扫描 `data/<namespace>/ssca_evolution/routes/*.json`。路线 ID 取文件名去掉后缀的部分，以下划线开头的文件会跳过。加载时仍解析关闭的路线。不同文件不能共用路线 ID 或同一个规范化后的起点形态。

| 字段 | 规则与常见错误 |
| --- | --- |
| `enabled`、`display_name` | 默认启用。显示名使用翻译键。选择页还要求 `start_form` 指向已注册形态。 |
| `start_form`、`base_node` | 前者为完整形态 ID。后者为本路线内的起始节点，须免费、自动解锁、无前置、无分支。未写时从自动主干节点寻找。 |
| `level_milestones` | 1～50 内严格递增的整数。省略或为空时使用 5、10、15、20、30、40、45。两点原版经验计入一点进化经验。 |
| `nodes` | 每条路线 1～256 个节点。`id` 非空、长度不超过 256，路线内唯一。`prereqs` 指向本路线节点，不允许循环。 |
| `cost`、`auto_unlock` | 默认花费 1 点。费用为非负整数，自动节点必须显式写 `"cost": 0`。 |
| `col`、`row`、`icon` | 坐标为 −1024～1024 的整数，默认 0。图标是物品 ID。坐标合法仍可能互相遮挡。 |
| `name`、`desc` | 默认键为 `evolution.ssc_addon.<route>.node.<id>.name` 和对应的 `.desc`。新内容同时补中文与英文。 |
| `require_full_path` | 购买时检查全部前置链，梅花鹿路线采用这一项。 |
| `require_full_branch_path` | 仅终阶选择检查完整前置链。进化蝙蝠、豹猫、胡狼、蜘蛛可作参考。 |

### 手动选择终阶

- `branch_choice_level` 必须晚于最后一个普通里程碑且不超过 50。分支等级由系统追加为发点等级。不要再把 50 同时写入普通里程碑。
- 在 `branches` 下至少配置两个分支。每个分支对应一个手动、花费 1 点、`branch` 与分支键相符的节点，不能重复。
- 每个分支填写一个有效的 `sp_form` 或 `preview_only: true`，两者互斥。`requires_nodes` 内的 ID 必须存在。预览节点不能购买。旧的 `auto_branch_level` 用于另一套自动逻辑。
- 下例摘自梅花鹿的 `branches`。玩家要点亮相应节点，再按[进化道具规则](../items/evolution_items.md)完成变形。

    {
      "moon_ring": {
        "sp_form": "ssc_addon:sika_deer_mistveil",
        "requires_nodes": [
          "sika_deer_kick"
        ]
      },
      "evolution_stone": {
        "sp_form": "ssc_addon:sika_deer_crownwood",
        "requires_nodes": [
          "sika_deer_kick"
        ]
      }
    }

## 能力什么时候生效

`grants_powers` 可引用现有 Apoli 能力。`EvolutionTalents` 按实际解锁状态核对来源，缺少能力时检查日志中的 `Missing power`、路线和节点。也可以在已挂载的能力中添加天赋条件，例如树妖缠身使用的条件片段。

    {
      "type": "ssc_addon:has_talent",
      "talent_id": "bough_bind"
    }

### 加一条新路线时还要处理什么

1. 在形态注册和资源层提供新形态、模型、动作、翻译及能力。只写路线文件不会创建这些内容。
2. 选用稳定的路线 ID 和节点 ID。选择页由 `EvolutionFormSelectionScreen` 读取客户端路线，将已注册且启用的起点加入目录。自定义插画和树布局另核对 `EvolutionArtwork` 与 `EvolutionTreePlan`。
3. 实际进化还要核对 `SpUpgradeItem` 与 `EvolutionStoneItem` 的形态映射。分支写对了，如果道具找不到目标，使用时仍无法进化。
4. 服务端重新加载后，核对客户端能收到路线。使用新玩家、已投入经验的旧玩家和第二位观察者，分别检查起点选择、前置不足、正常扣点、分支互斥、转职、死亡与重连。不要只用创造全解锁测试费用。

### 排查顺序

先查服务端第一条路由报错，再看客户端目录，最后排查能力本身。重复文件名、无效起点、未知前置和费用错误会让配置加载失败。修改存档正在使用的 ID 前先设计迁移并备份，在副本里验证存储与重载。管理操作见[进化指令](../commands/commands.md)。
