<h1 align="center">幻形者诅咒附属模组<br><sub>Shape Shifter Curse Addon</sub></h1>

<p align="center">SSCA · Minecraft Java 1.20.1 · Fabric</p>

<p align="center">
  <a href="https://modrinth.com/mod/shape-shifter-curse-addon/versions"><img height="44" src="https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/available/modrinth_vector.svg" alt="在 Modrinth 下载 / Download on Modrinth"></a>
  <a href="https://www.curseforge.com/minecraft/mc-mods/shape-shifter-curse-addon"><img height="44" src="https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/available/curseforge_vector.svg" alt="在 CurseForge 下载 / Download on CurseForge"></a>
</p>

<p align="center">
  <a href="https://github.com/MangZai-120/shape-shifter-curse-addon/releases">GitHub Releases</a> · <a href="https://github.com/MangZai-120/shape-shifter-curse-addon/actions">开发构建 / Dev builds</a> · <a href="https://shape-shifter-curse-addon.readthedocs.io/zh-cn/latest/">Wiki</a> · <a href="https://www.mcmod.cn/class/24327.html">MC百科</a> · <a href="https://github.com/users/MangZai-120/projects/2">开发计划 / Roadmap</a>
</p>

> **AI 使用说明 / AI disclosure**
>
> 本模组包含 AI 生成的内容。<br>
> This mod includes AI-generated content.

**SSCA** 为《[幻形者诅咒（SSC）](https://modrinth.com/mod/shape-shifter-curse)》添加形态、进化分支、技能和原创故事。你可以用月织蛛的丝搭桥穿过峡谷，也可以在法术研究台前组合符文，为下一场战斗准备卷轴。

**SSCA** adds forms, evolution paths, abilities and original stories to *Shape Shifter Curse*. Cross a ravine on a Moon Weaver’s silk bridge, or combine runes at the Spell Research Table to prepare scrolls for your next fight.

**本模组免费。请勿向声称出售此模组的第三方付费。**<br>
**This mod is free. Please do not pay third parties for access.**

<p align="center"><img src="images/readme/parasitic-fruit-bat.webp" width="720" alt="林间的寄生果蝠 / Parasitic Fruit Bat in a sunlit woodland"></p>

## 安装与首次游玩 / Getting started

1. **选择版本 / Choose a release**<br>
    在[版本列表](https://modrinth.com/mod/shape-shifter-curse-addon/versions)中选择对应的 Minecraft 版本和加载器，查看所需的 SSC 版本及其他依赖。1.20.1 Fabric 测试版有时需要配套的 SSC 开发版。多人游戏请在客户端和服务器安装匹配的版本。

    Check the Minecraft version, loader and SSC requirements for your release. Some Fabric 1.20.1 betas require a matching SSC development build. In multiplayer, use matching versions on the client and server.

2. **安装模组 / Install the mods**<br>
    将 SSC、SSCA 和依赖模组的 JAR 放入实例的 `mods` 文件夹。GitHub Releases 提供发行包，Actions 提供 SSC 与 SSCA 的开发构建。下载时请选择可运行的 JAR，源码压缩包无法作为模组加载。

    Place the SSC, SSCA and dependency JARs in your instance’s `mods` folder. GitHub Releases hosts packaged releases, and Actions provides development builds of both mods. Choose the playable JAR when downloading from GitHub.

3. **开始游玩 / In game**<br>
    先翻阅 SSC 的形态指南书，在游戏设置中开启粒子显示，以便看清技能与法术效果。技能和形态说明以中文为准。[中文 Wiki 与视频教程](https://shape-shifter-curse-addon.readthedocs.io/zh-cn/latest/) · [MC百科](https://www.mcmod.cn/class/24327.html)

    Start with SSC’s *Book of Shape Shifter*. Enable particles so you can see skill and spell effects. The Wiki and MC百科 have detailed Chinese guides. Where translations differ, refer to the Chinese skill and form descriptions.

<details>
<summary>Minecraft 1.20.1 Forge 兼容安装 / Forge compatibility</summary>

Forge 实例需要 Sinytra Connector、对应的 SSC 信雅兼容版，以及 [Forgified Fabric API 的 1.20.1 Forge 版本](https://modrinth.com/mod/forgified-fabric-api/versions?g=1.20.1)。Connector Extras 是单独的兼容扩展。如果启动日志同时提示缺少 `fabric-api-base`、`fabric-resource-loader-v0` 和 `fabric-rendering-v1`，请先检查实例的 `mods` 目录里是否装好了 Forgified Fabric API。

Install Sinytra Connector, the corresponding Connector-compatible SSC build and Forgified Fabric API for Forge 1.20.1. Connector Extras is a separate compatibility extension. If the log lists all three Fabric modules above as missing, check your instance’s `mods` folder for Forgified Fabric API.

</details>

**Minecraft 1.21.1** 由 wuhenqiubai 维护，请参阅 [1.21.1 移植分支](https://github.com/wuhenqiubai/shape-shifter-curse-addon/tree/ver/1.21.1)的下载与安装说明。<br>
For Minecraft 1.21.1, use wuhenqiubai’s port and follow the instructions in that branch.

## 形态与进化 / Forms and evolution

寒霜之灵能用冰霜控制敌人，寄生果蝠可以支援队友，月织蛛则能搭路、结网捕敌。积累进化经验后，可以在天赋树中投入点数。月髓十字环和进化石各有对应的进化路线，使用前请查看当前形态的指引。

Freeze enemies as a Frost Spirit, support your allies as a Parasitic Fruit Bat, or trap prey in a Moon Weaver’s webs. Spend evolution points in your form’s talent tree as you progress. The Moon Essence Cross and the Evolution Stone serve different paths, and your form’s guide explains which to use.

<p align="center"><img src="images/readme/axolotl-evolution.webp" width="580" alt="进化美西螈的天赋树 / The evolved axolotl’s branching talent tree"></p>

[寒霜之灵 / Frost Spirit](https://shape-shifter-curse-addon.readthedocs.io/zh-cn/latest/tutorials/frost-spirit/index.html) · [寄生果蝠 / Parasitic Fruit Bat](https://shape-shifter-curse-addon.readthedocs.io/zh-cn/latest/tutorials/parasitic-fruit/index.html) · [月织蛛 / Moon Weaver](https://shape-shifter-curse-addon.readthedocs.io/zh-cn/latest/tutorials/moon-weaver/index.html)

## 法术与符文 / Spells and runes

在法术研究台上组合符文，研究和升级卷轴，再到法术整备台修复或回收卷轴。形态也会影响施法。月织蛛的投射物法术落地时可以留下蛛网，直接命中时则有机会裹住目标。

Combine runes at the Spell Research Table to research or upgrade scrolls. The Spell Preparation Table lets you repair or salvage them. Your form can change what happens on impact. A Moon Weaver’s projectile spell can leave webbing on the ground or cocoon an enemy on a direct hit.

<p align="center"><img src="images/readme/spell-research.webp" width="560" alt="法术研究台上的卷轴解析 / Scroll analysis at the Spell Research Table"></p>

[法术研究台视频教程 / Spell Research Table video tutorial](https://shape-shifter-curse-addon.readthedocs.io/zh-cn/latest/tutorials/spell-research/index.html)

## 常见问题 / FAQ

<details>
<summary>这个模组和Xu233的模组能不能共用？<br>Can I use SSCA alongside the SSC Xu Addon?</summary>

可以共用，因为Xu233的模组写的很标准，完全可以和这个模组共用。

Yes. Xu233’s addon follows the conventions of the base mod, and the two addons can be used together.

</details>

<details>
<summary>这个模组的各个形态感觉没有比原版的形态强啊，而且玩法也差不多啊，感觉没什么意义了。<br>Why do some forms feel familiar, with power levels close to SSC’s?</summary>

这个附属的目标是在不破坏原模组的游玩体验下去添加一些属于我自己的想法，所以我不希望扩展形态的玩法比原ssc的形态差很多，我希望玩家们能更容易的去上手游玩，就和玩先前的形态一样。

I wanted to add my own ideas while keeping what I enjoy about SSC. If you already know how to play a form, that experience should help you get to grips with its new abilities.

</details>

<details>
<summary>这个模组的故事感觉有点鸡汤啊，感觉不太适合放在游戏里啊。<br>Why include personal, sometimes sentimental stories?</summary>

这个模组的故事内容是我个人的创作，虽然可能有些鸡汤，但我觉得它们能为这个模组增添一些独特的氛围和情感色彩，虽然可能不适合每个人的口味，但我希望它能为喜欢这种风格的玩家提供一些有趣的故事体验，并且让喜欢剧情的玩家能更好的沉浸在这个模组的世界观里。

I wrote the stories to give this world its own mood. I know the tone won’t be for everyone, and I hope players who enjoy the lore find something in it that stays with them.

</details>

<details>
<summary>这个模组还会继续更新么？<br>Will the mod keep receiving updates?</summary>

会的兄弟，会的。只是在我上学期间这个模组的更新频率会变得比寒暑假慢一些。

Yes! I work on it around school, so updates usually come more slowly during the term than during the holidays.

</details>

<details>
<summary>这个模组会不会收费啊？<br>Will any gameplay content cost money?</summary>

不会的兄弟，这个模组是完全免费的，我也不希望它被任何人商业使用或垄断。但或许我会开个赞助，让愿意用资金支持我的玩家有个途径来支持我，但这完全是自愿的，模组本体和所有内容都将永远免费提供给所有人。

No. The mod and all its gameplay content will always be free. I don’t want anyone to sell it or control access to it. Players who want to support development can donate voluntarily.

</details>

<details>
<summary>这个模组会不会有和原版不一样的特殊形态啊？<br>Will there be special forms unique to SSCA?</summary>

会的兄弟，但这个短期内可能做不出来，因为我的精力现在全用到了ssca和另一个饰品桥模组上了，但这个模组未来大概率会出几个专属于ssca的彩蛋形态，里面可能会有其它游戏的内容，也可能会有一些原创的内容，敬请期待吧。

I’d like to add some Easter egg forms, with room for original ideas and references to other games. My time is currently split between SSCA and another accessory compatibility mod, so these may take a while.

</details>

<details>
<summary>这个模组和Xu233的模组有什么区别啊？<br>How does SSCA differ from the SSC Xu Addon?</summary>

这个模组和Xu233的模组是两个独立的模组，虽然这两个模组都是ssc的扩展，但是玩法和注重点完全不一样。这个模组的重点是添加一些新的形态和技能，提供更多样化的游玩体验，同时也加入了一些原创的故事内容；而Xu233的模组则更注重于优化原版的形态和技能，提升游戏的平衡性和可玩性，同时也加入了一些新的机制和功能。

They are independent addons for SSC. This project focuses on new forms, skills and original stories. Xu233’s addon focuses more on refining existing forms, skills and balance while adding some mechanics of its own.

</details>

<details>
<summary>我可以把它用在我的服务器内么？<br>May I use SSCA on my server?</summary>

可以的兄弟，我很欢迎，你只要不要靠它来盈利就行。

Yes, you’re welcome to use it on your server as long as you don’t use the mod for profit.

</details>

## 开发与致谢 / Development and credits

更新计划见 [Roadmap](https://github.com/users/MangZai-120/projects/2)。反馈问题时，请附上 Minecraft、加载器、SSC 和 SSCA 版本、复现步骤及相关日志。<br>
The roadmap lists planned updates. When reporting a bug, include your Minecraft, loader, SSC and SSCA versions, the steps to reproduce it and any relevant log. [提交问题 / Report an issue](https://github.com/MangZai-120/shape-shifter-curse-addon/issues)

| 贡献者 / Contributor | 贡献 / Contribution |
| --- | --- |
| Onixary | 创作了《幻形者诅咒》，并提供源代码和开发帮助。没有他的工作，就没有这个附属。<br>Created Shape Shifter Curse and shared the source code and development help that made this addon possible. |
| wuhenqiubai | 修复问题、优化代码，并开发了 1.21.1 移植版。<br>Fixed bugs, improved the code and developed the 1.21.1 port. |
| xu233333 | 协助修复问题和完善模组。<br>Helped fix bugs and improve the mod. |
| 尼古莉娜 | 绘制魔法材质。<br>Drew the magic textures. |
| 屰月 | 制作 Boss 模型和动画。<br>Created the boss models and animations. |
| 天玥星 | 绘制大部分法术图标。<br>Drew most of the spell icons. |

感谢每一位游玩、推荐、参与测试、反馈问题和提出建议的玩家。玩法截图均来自游戏，林间的形态截图使用了 Complementary Reimagined 与 Euphoria Patches。<br>
Thank you to everyone who plays, recommends the mod, tests builds, reports bugs or suggests improvements. The gameplay images were captured in game. The woodland portrait uses Complementary Reimagined with Euphoria Patches.

## 许可协议 / License

从 `main` 的 `8.2.0-dev.69` 起，SSCA 自有代码采用 [AGPLNC 1.0](LICENSE)。既有授权继续有效。故事、美术、音频和[第三方内容](THIRD-PARTY-NOTICES.md)各自适用原有许可。代码的商用许可不涵盖整包素材。

Starting with `8.2.0-dev.69` on `main`, [AGPLNC 1.0](LICENSE) covers SSCA's own code. Earlier grants remain in effect. Stories, art, audio and [third-party material](THIRD-PARTY-NOTICES.md) keep their separate terms. Permission to use the code commercially does not extend to all bundled assets.

分发时请提供匹配该版本的完整源码。GitHub Actions 的 SSCA 下载包内含 `*-source.zip` 和 SSC 依赖记录。运营修改版网络服务时，须向远程用户免费提供实际运行版本的源码。<br>
Provide matching source with distributions. The SSCA download from GitHub Actions includes `*-source.zip` and the SSC dependency record. Operators of modified network services must offer remote users free access to the running version's source.

解压源码后进入项目目录，使用 JDK 17 和 `ssc-dependency.json` 记录的 SSC 构建。在 Windows 下运行 `gradlew.bat build "-Pssc_jar_path=<SSC JAR 的绝对路径>"`，其他系统请使用 `sh gradlew`。<br>
Extract the source archive and enter the project directory. With JDK 17 and the SSC build identified in `ssc-dependency.json`, run `sh gradlew build "-Pssc_jar_path=/absolute/path/to/ssc.jar"`. Use `gradlew.bat` on Windows.

若使用移除 Origins 后的 SSC 快照构建，另传 `"-Pssc_legacy_jar_path=<移除前的 SSC 1.10.4 JAR 绝对路径>"`。对应提交见 `ssc-compile-dependency.json`。该文件只用于编译。游戏中安装一份 SSC 和一份 SSCA，切换到新能力系统前请备份存档。<br>
When building against an SSC snapshot without Origins, also pass `"-Pssc_legacy_jar_path=/absolute/path/to/pre-620-ssc-1.10.4.jar"`. The compile-only dependency is identified in `ssc-compile-dependency.json`. Install just one SSC JAR alongside SSCA and back up saves before switching to the new power system.

- **源代码 / Source code** — [AGPLNC 1.0](https://github.com/MangZai-120/AGPLNC/blob/v1.0/LICENSE) · `LicenseRef-AGPLNC-1.0`
- **故事内容 / Stories** — [CC BY-NC-ND 4.0](https://creativecommons.org/licenses/by-nc-nd/4.0/)<br>
  涵盖 `story/`、游戏内书籍和 Codex 叙事文本。可署名转载，禁止商用。请保留原文。允许保持原意的翻译，以及字体和字号调整。<br>
  Covers `story/`, in-game books and Codex narrative text. You may share the original text with attribution for non-commercial purposes. Translations that preserve the original meaning and changes to font or font size are permitted.
- **基于 SSC 的模型 / SSC-based model assets** — [CC BY-NC 4.0](https://creativecommons.org/licenses/by-nc/4.0/)<br>
  可使用和再创作，须署名并附来源链接，限非商业用途。<br>
  You may use and adapt these models for non-commercial purposes with credit and a source link.
- **SSCA 自制模型与美术资产 / Original SSCA models and art** — [CC BY-NC-SA 4.0](https://creativecommons.org/licenses/by-nc-sa/4.0/)<br>
  包括贴图、图标、动画等，如月灵模型。可署名使用和再创作，限非商业用途。衍生作品须以相同协议分享。<br>
  Includes textures, icons and animations, such as the Lunar Spirit model. You may use and adapt them for non-commercial purposes with attribution. Share adaptations under the same license.

<details>
<summary>基于 SSC 的模型示例 / SSC-based model examples · CC BY-NC 4.0</summary>

![模型示例 1 / Model example 1](images/model_asset_showcase_1.png)

![模型示例 2 / Model example 2](images/model_asset_showcase_3.png)

![模型示例 3 / Model example 3](images/model_asset_showcase_2.png)

</details>

## 赞助 / Support

开发占用了我不少业余时间。如果你愿意支持我继续更新，可以通过 [Patreon](https://www.patreon.com/cw/JackCooper120) 或 [爱发电](https://ifdian.net/a/jackcooper120) 赞助。赞助完全自愿，所有玩家获得的游戏内容都一样。谢谢你们！

I develop SSCA in my spare time. If you’d like to support that work, you can find me on Patreon and Afdian. Donations are voluntary. Everyone gets the same gameplay content. Thank you!

**赞助名单 / Sponsors**（更新于 2026-12-02，排名不分先后 / updated 2026-12-02, in no particular order）

- **爱发电 / Afdian**　爱发电用户_f0ed4、爱发电用户_Ug4s、无痕秋白、吽运挡头、梦幻万千 虚无司命
- **Patreon**　截至 2026-11-15 暂无赞助者。 / No sponsors as of 2026-11-15.
