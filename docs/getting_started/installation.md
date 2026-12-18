# 安装指南

## 前置要求

以下为 **SSCA 8.1.1 正式版**的前置要求：

* **Minecraft** 1.20.1，**Java** 17 或更高
* **Fabric Loader** 0.14.21 或更高
* **Fabric API** 0.83.0 或更高，选用 1.20.1 对应文件
* **幻形者诅咒（SSC）** 推荐 1.10.1，附属声明的版本范围为 `>=1.10.0-`。
* **GeckoLib** 4.8.4 或更高，选用 Fabric 1.20.1 对应文件

## 安装步骤

1. 确保已安装 Fabric Loader 和 Fabric API
2. 下载并安装 **幻形者诅咒** 和 **GeckoLib**
3. 下载 **幻形者诅咒扩展包** 的 `.jar` 文件
4. 将 `.jar` 文件放入游戏的 `mods` 文件夹
5. 启动游戏即可

!!! warning "注意"
    下载对应 Minecraft 版本的 `.jar` 成品文件。

## 下载渠道

| 渠道 | 说明 |
| --- | --- |
| [GitHub Releases](https://github.com/MangZai-120/shape-shifter-curse-addon/releases) | 包含 Alpha/Beta 测试版本 |
| [Modrinth](https://modrinth.com/mod/shape-shifter-curse-addon) | 正式版发布 |
| [CurseForge](https://www.curseforge.com/minecraft/mc-mods/shape-shifter-curse-addon) | 正式版发布 |
| [MC百科](https://www.mcmod.cn/download/24327.html) | 可下载，但更推荐上述渠道 |

## 版本建议

[下载 Fabric 1.20.1 版 SSCA 8.1.1](https://modrinth.com/mod/shape-shifter-curse-addon/version/s7V3Aipj)。8.1 改动了形态标识和存档数据。升级前先备份存档，联机时客户端和服务器一起更新。

[MC 百科的平台列表](https://www.mcmod.cn/class/24327.html)还包括面向 SSCF 的 1.20.1 Forge 移植版，以及 1.21.1 的 Fabric 和 NeoForge 文件。按下载页选择对应的游戏版本、加载器和本体。旧整合包使用 SSC 1.9.2 时，请选标明兼容该版本的文件。Fabric 版 SSCA 8.1.1 将 Trinkets 列为可选依赖，另请核对 SSC 本体的前置。

## 兼容性

联机时，客户端与服务端都需安装 SSCA 和对应前置。佩戴饰品及魔法书时，使用与运行环境匹配的饰品后端。

## 版本号命名规则

本模组的版本号遵循 `大版本.小版本.修订版` 的格式：

| 后缀 | 含义 |
| --- | --- |
| 无后缀 | 正式版 |
| `+hotfix.X` | 紧急修复版 |
| `-beta.X` | 公开测试版 |
| `-dev.X` | 开发版 |
