# 安装与第一次进入世界

先在启动器里确认**游戏版本和加载器**。本指南的主线玩法使用 Minecraft Java 1.20.1、Fabric 和 SSCA 8.2.0-dev.92。只需要稳定版时，可选 [1.20.1 Fabric 正式版 8.1.1](https://modrinth.com/mod/shape-shifter-curse-addon/version/s7V3Aipj)，再按[版本对照](../update_log/update_log.md)识别新增内容。

## 选对文件

| 你正在用的实例 | 本体与附属怎么配 |
| --- | --- |
| 1.20.1 Fabric | 幻形者诅咒 SSC 与同代 SSCA Fabric。主线 8.2 开发包要看配套 SSC 构建。 |
| 1.20.1 Forge 原生移植 | 使用 SSCF 和文件名含 `addon-forge` 的对应移植包，按该版要求装前置。 |
| 1.20.1 Forge 信雅互联 | 使用 SSC 信雅兼容版、支持 Connector 的 SSCA Fabric 构建、Sinytra Connector 和 [Forgified Fabric API](https://modrinth.com/mod/forgified-fabric-api/versions?g=1.20.1)。 |
| 1.21.1 Fabric 或 NeoForge | 使用相应加载器的 1.21.1 移植版及 SSCU。以 8.1.1+1.21.1 为例，需要 Java 21 或以上。 |

原生 Forge 与信雅互联是两套安装方式。Fabric 环境通过 Kilt 加载其他 Forge 模组时，SSC 和 SSCA 仍按 Fabric 选。旧整合包如果锁定 SSC 1.9.2，只选明确标注兼容该本体的构建。

## 1.20.1 Fabric 安装清单

| 组件 | 检查项 |
| --- | --- |
| Java 与加载器 | Java 17 或以上、Fabric Loader 0.14.21 或以上 |
| 通用前置 | 同为 1.20.1 的 Fabric API 0.83.0 或以上、Pehkui 3.7.8 或以上、GeckoLib 4.8.4 至 4.x |
| 幻形者诅咒 SSC | 正式版 8.1.1 可配 SSC 1.10.1。主线开发构建的编译基线为 SSC 1.10.3。版本元数据的 `>=1.10.0-` 是下限，具体搭配仍看发布文件说明。 |
| 饰品与魔法书 | 普通 Fabric 实例建议配 Trinkets 3.7.2 或以上的兼容版本，检查饰品及魔法书槽位。 |
| 幻形者诅咒扩展包 SSCA | 从同一发布页选择可运行的 JAR。文件名带 `-sources` 的源码包无法作为游戏模组加载。 |

1. 备份存档和配置，尤其是从 8.0 跨到 8.1 之后的版本。建议在独立实例先开一个测试世界。
2. 关闭游戏，将本体、附属和前置放入**当前实例**的 `mods` 文件夹。移出旧版本，每个模组只留一个启用的包。联机时同步更新客户端与服务器需要的模组。
3. 启动后检查模组列表中的 `shape-shifter-curse` 与 `ssc_addon`。打开幻形者之书，先读[形态路线](../sp_forms/overview.md)，再决定是沿用 SSC 成长方式还是进入 SSCA 加点路线。
4. 在聊天框输入 `/ssc_addon my_whitelist` 检查个人名单。多人一起测试攻击前，先了解[空名单和非空名单](../commands/commands.md#whitelist)的区别。

## 遇到问题先查哪一项

| 现象 | 第一步 |
| --- | --- |
| 启动画面报缺少依赖 | 看最先出现的模组 ID、所需版本及已安装版本。Forge 信雅环境同时缺多个 Fabric API 模块时，先核对 Forgified Fabric API。 |
| 有基础形态，没有扩展内容 | 查看本次启动使用的实例和日志，核对附属加载记录。用了 8.1.1 时，部分新路线本来就不可选。 |
| 服务器提示实体协议不兼容 | 比对双方 SSC、SSCA 的具体文件。能通过协议检查也不代表两边内容完全一致。 |
| 找不到物品或菜单 | 先核对版本，再看服务器配置和额外数据包。书内施法还需[装备魔法书](../spells/guide.md)。 |

报告问题时附上 Minecraft、加载器、Java、SSC、SSCA 和相关依赖版本，说明单人或联机、复现步骤和日志里的首个错误。

[Modrinth](https://modrinth.com/mod/shape-shifter-curse-addon) · [CurseForge](https://www.curseforge.com/minecraft/mc-mods/shape-shifter-curse-addon) · [GitHub Releases](https://github.com/MangZai-120/shape-shifter-curse-addon/releases) · [开发构建](https://github.com/MangZai-120/shape-shifter-curse-addon/actions) · [MC 百科下载](https://www.mcmod.cn/download/24327.html) · [平台列表](https://www.mcmod.cn/class/24327.html)
