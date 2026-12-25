# SSCA 6.0.0 · Fabric 1.20.1

[Modrinth](https://modrinth.com/mod/shape-shifter-curse-addon/version/fRbiDPEZ) · [CurseForge](https://www.curseforge.com/minecraft/mc-mods/shape-shifter-curse-addon/files/8072935) · [历史源码 / Source revision](https://github.com/MangZai-120/shape-shifter-curse-addon/commit/c0f62c881be7d0909157a689ef6bb77d6192dd10)

原提交的版本号为 `6.0.0-beta.6`，本分支按发布包补为 `6.0.0`。 同时按发布包将 SSC 最低版本补为 1.9.0。

本分支依据发布包和 Git 历史整理。项目中有权重新许可的代码采用 [MIT + No Capture (MITNC-1.1)](LICENSE)。原有授权、第三方贡献及故事和美术资产的许可不变，详见[原许可声明](NOTICE-ORIGINAL.txt)。

This archive uses [MITNC-1.1](LICENSE) for project code eligible for relicensing. Earlier grants, third-party contributions, stories and art retain their [original terms](NOTICE-ORIGINAL.txt).

# 幻形者诅咒附属模组

> **📖 玩法指南 / Gameplay Guide**  
> **THIS MOD IS FREE FOR ALL,DON'T TRUST ANYONE WHO CLAIMS TO SELL THIS MOD.**
> 
> **本模组免费提供给所有人使用，请不要相信任何声称出售此模组的人。**
>
>Please enable particle display in the game settings, otherwise the display of skills in the game will have issues.
> 请在游戏设置中开启粒子显示，否则游戏内技能的显示会有问题。
>
>For a more accurate and detailed guide, please refer to the [MC百科](https://www.mcmod.cn/class/24327.html). ps
>更准确详细的教程请在[MC百科](https://www.mcmod.cn/class/24327.html)内查看

>The beta version of this mod may be developed based on the dev build of the original SSC mod, so please make sure you have installed the corresponding version of the original SSC mod before playing, otherwise you may encounter compatibility issues or be unable to play properly. Download from the Releases section on the right, and please confirm that the version you download matches the version of the original SSC mod you have installed.
>这个模组的beta版可能会使用SSC原版的测试版为基础进行开发，所以请在游玩前确保你已经安装了对应版本的SSC原版模组，否则可能会遇到兼容性问题或者无法正常游玩。下载地点在右侧Releases(发行作品)里，下载前请确认你下载的版本和你安装的SSC原版模组版本一致。

这是一个基于 Fabric 的附属模组项目，用于为《幻形者诅咒》模组添加更多玩法。


### Wiki：[幻形者诅咒扩展包 Wiki](https://shape-shifter-curse-addon.readthedocs.io/zh-cn/latest/)

## 临时教程
为了beta版的测试和体验，以下是一些临时的粗制教程，后续会在Wiki和MC百科内进行更详细的教程编写：

### 金沙岚技能介绍

金沙岚是胡狼三阶段使用进化石进化得到的SP变体，内部形态ID为 `my_addon:golden_sandstorm_sp`。它是四足形态，体型缩放为0.8，眼高缩放为0.6，可以潜行冲刺，但没有冲刺跳。

#### 主动技能键：凋零金沙

按下主动技能键后蓄力1秒，蓄力期间移动速度降低50%。蓄力完成后释放15格半径的金沙风暴，对范围内非白名单生物施加3秒沙盲，并给每个命中的目标叠加1层侵蚀烙印。蓄力期间如果生命值下降，会打断蓄力并进入7秒冷却；成功释放后进入26秒冷却。

#### 被动：侵蚀烙印

近战命中造成伤害后会给目标叠加侵蚀烙印。每个目标最多3层，持续10秒，每次叠层会刷新持续时间。同一目标默认每1秒最多叠加1层；装备蚀沙棱晶时变为每1.3秒最多叠加1层。目标在1/2/3层时分别显示黄色、橙色、红色发光轮廓，32格内可见。

目标达到3层后，再次攻击会触发被动爆发：造成目标当前生命值20%的自定义伤害，默认伤害上限20点，最低1点；装备枯沙指环时上限提高到26点。爆发成功后自身回复最大生命值的10%。目标随后进入绿色状态10秒，其中前5秒不能继续叠层，绿色状态结束后才会完全清除。

#### 次要技能键：引爆标记

按下次要技能键会引爆自己所有非绿色状态且仍存活的侵蚀烙印目标。没有可引爆目标时不会进入冷却；成功引爆后进入10秒冷却。

每个被引爆目标受到当前生命值20%的自定义伤害，默认上限20点，最低1点；装备枯沙指环时上限提高到26点。若目标已有3层烙印，会先触发一次被动爆发，再结算引爆伤害。引爆后目标进入绿色状态10秒，其中前5秒不能继续叠层。引爆技能的回血不是按层数计算，而是在本次技能至少引爆1个目标后，按自身已损生命值的20%回复一次。

#### 被动：反噬冲击

受到带攻击者的伤害时自动触发，冷却15秒。触发时会检测自身周围4格内的非白名单生物，给予0.5力度的水平击退和0.15的上抛，并施加凋零I 5秒。即使周围没有命中目标，也会进入冷却。

#### 专属饰品

蚀沙棱晶只能由金沙岚装备在项链槽。装备后，引爆或被动爆发会让主目标只承受60%的引爆/爆发伤害，剩余40%伤害扩散给中心5格内其它非白名单生物；同时会给中心4格内其它非白名单生物额外叠1层侵蚀烙印，若叠到3层会立即触发被动爆发。代价是烙印叠层冷却从1秒变为1.3秒。

枯沙指环只能由金沙岚装备在戒指槽。装备后，侵蚀烙印的被动爆发与引爆伤害上限提高30%，从20点提高到26点。

#### 生存与限制

金沙岚不会通过饱食度自然回血，生命恢复效果与瞬间治疗效果也不会正常治疗它。它的主要回复来源是自定义回血系统：自己施加的凋零每次造成伤害会回复1点生命值，亲手击杀敌人回复4点生命值，自己的冥狼击杀敌人回复3点生命值；没有满血时，脱战每10秒回复1点生命值，战斗中每6秒回复1点生命值。战斗状态持续8秒。

金沙岚免疫凋零、失明、沙盲、饥饿和中毒。它可食用骨头，骨头提供5点饥饿值和0.4饱和度倍率；腐肉额外提供4点饥饿值和0.6饱和度，并阻止原本负面效果。非肉类食物的饱和度被降为0。击杀掉落的生肉类食物有35%概率转化为腐肉，收获作物有35%概率转化为1个沙子。

它继承部分胡狼三阶段能力：灵魂疾行III、对亡灵生物直接伤害在原伤害不低于4点时减少3点、受到亡灵生物不低于1点的伤害时回复1点生命值、无法伤害自己的宠物、骷髅会在3格内尝试逃离。腿甲和靴子仍不可正常装备。

#### 亡灵不死

金沙岚继承原版胡狼三阶段的虚拟图腾。触发后生命值变为10点，召唤2只3级冥狼，冥狼数量上限为4，并获得40秒防火和120秒虚弱。原版配置还包含22秒凋零II，但金沙岚自身免疫凋零。该虚拟图腾冷却为9000tick，也就是450秒。

#### 白名单说明

凋零金沙、反噬冲击、蚀沙棱晶扩散伤害和扩散叠标记会跳过白名单保护目标。近战叠加侵蚀烙印本身不检查白名单；已经被叠上烙印的目标在引爆时也不会再次做白名单过滤。

## 添加模组

- 将下载后的.jar文件放入游戏的 `mods` 文件夹，并确保你下载的是.jar格式的模组文件，而不是源代码。下载请到Releases(发行作品)里去找。

## 注意事项

- 本项目是一个独立的 Fabric 模组，构建后生成的 jar 文件应放入游戏 `mods` 文件夹，与《幻形者诅咒》主模组一起运行。
- 本模组的文本内容（如技能描述、形态介绍等）默认使用中文，英文文本可能不完整或不准确，请以中文文本为准。

## 致谢名单

-  Onixary 如果不是他，那这个模组将会永不存在，感谢他提供的源代码以及帮助。 
-  wuhenqiubai 感谢他为我的模组进行bug修复、代码优化以及帮助。
-  xu233333 感谢他为我的模组进行bug修复以及帮助。
-  以及所有为这个模组提供过帮助的人们，包括但不限于游玩、推荐、提供bug反馈、测试、建议等的玩家们，感谢你游玩我的模组。

## 许可协议 / License

- **代码部分**：采用 [MIT + No Capture (MITNC-1.1)](LICENSE) 进行许可。
- **故事内容**（包括 `story/` 目录、游戏内书籍、Codex 叙事文本）：采用 [CC BY-NC-ND 4.0](https://creativecommons.org/licenses/by-nc-nd/4.0/) 进行许可。
  - 可自由转发，不得商用，不得修改内容。文本须按原样提供，但允许更改字体和字号。

- **Code**: Licensed under [MIT + No Capture (MITNC-1.1)](LICENSE).
- **Story Content** (including `story/` directory, in-game books, and Codex narrative text): Licensed under [CC BY-NC-ND 4.0](https://creativecommons.org/licenses/by-nc-nd/4.0/).
  - Free to share, no commercial use, no modifications. Text must be provided as-is, but font and font size changes are permitted.

## Q/A
- Q:这个模组和Xu233的模组能不能共用？
- A:可以共用，因为Xu233的模组写的很标准，完全可以和这个模组共用。

- Q:这个模组的各个形态感觉没有比原版的形态强啊，而且玩法也差不多啊，感觉没什么意义了。
- A:这个附属的目标是在不破坏原模组的游玩体验下去添加一些属于我自己的想法，所以我不希望扩展形态的玩法比原ssc的形态差很多，我希望玩家们能更容易的去上手游玩，就和玩先前的形态一样。

- Q:这个模组的故事感觉有点鸡汤啊，感觉不太适合放在游戏里啊。
- A:这个模组的故事内容是我个人的创作，虽然可能有些鸡汤，但我觉得它们能为这个模组增添一些独特的氛围和情感色彩，虽然可能不适合每个人的口味，但我希望它能为喜欢这种风格的玩家提供一些有趣的故事体验，并且让喜欢剧情的玩家能更好的沉浸在这个模组的世界观里。

- Q:这个模组还会继续更新么？
- A:会的兄弟，会的。只是在我上学期间这个模组的更新频率会变得比寒暑假慢一些。

- Q:这个模组会不会收费啊？
- A:不会的兄弟，这个模组是完全免费的，我也不希望它被任何人商业使用或垄断。但或许我会开个赞助，让愿意用资金支持我的玩家有个途径来支持我，但这完全是自愿的，模组本体和所有内容都将永远免费提供给所有人。

- Q:这个模组会不会有和原版不一样的特殊形态啊？
- A:会的兄弟，但这个短期内可能做不出来，因为我的精力现在全用到了ssca和另一个饰品桥模组上了，但这个模组未来大概率会出几个专属于ssca的彩蛋形态，里面可能会有其它游戏的内容，也可能会有一些原创的内容，敬请期待吧。

- Q:这个模组和Xu233的模组有什么区别啊？
- A:这个模组和Xu233的模组是两个独立的模组，虽然这两个模组都是ssc的扩展，但是玩法和注重点完全不一样。这个模组的重点是添加一些新的形态和技能，提供更多样化的游玩体验，同时也加入了一些原创的故事内容；而Xu233的模组则更注重于优化原版的形态和技能，提升游戏的平衡性和可玩性，同时也加入了一些新的机制和功能。

- Q:我可以把它用在我的服务器内么？
- A:可以的兄弟，我很欢迎，你只要不要靠它来盈利就行。

