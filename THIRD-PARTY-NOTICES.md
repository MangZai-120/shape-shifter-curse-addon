# 第三方声明 / Third-party notices

SSCA 的 AGPLNC 1.0 授权仅覆盖项目自有代码。下列内容保留各自许可。
SSCA's AGPLNC 1.0 grant covers its own code. The following components
retain their respective terms. Paths below are relative to the JAR root.

## Shape Shifter Curse

[Shape Shifter Curse](https://github.com/onixary/shape-shifter-curse-fabric)
assets by onixary and contributors are used under
[CC BY-NC 4.0](https://creativecommons.org/licenses/by-nc/4.0/).
See the [upstream scope and exceptions](https://github.com/onixary/shape-shifter-curse-fabric/blob/4d3501cc17988499844d120f555acfd29bf26a07/LICENSING.md)
and SSCA's separate asset terms in LICENSE.

The Dream Spirit model, textures and spectral overlay adapt the SSC 1.10.4
Allay form. Changes include the crown, wings, palette and emissive layers.
The form uses the original SSC player animations at runtime.

The following files match SSC 1.10.3 byte for byte. Some paths differ.
The animations retain their original filenames from
`assets/shape-shifter-curse/player_animation/`.

- `assets/shape-shifter-curse/player_animation/`
  - `axolotl_2_crawling_attack_once.json`
  - `axolotl_2_crawling_jump.json`
  - `axolotl_2_crawling_tool_swing.json`
  - `axolotl_2_swimming.json`
  - `axolotl_2_swimming_idle.json`
  - `axolotl_3_crawling.json`
  - `axolotl_3_crawling_idle.json`
  - `axolotl_3_idle.json`
  - `axolotl_3_jump.json`
  - `axolotl_3_run.json`
  - `axolotl_3_rush_jump.json`
  - `axolotl_3_walk.json`
- `assets/ssc_addon/player_animation/`
  - `allay_sp_attack.json`
  - `allay_sp_fly.json`
  - `allay_sp_idle.json`
  - `allay_sp_moving.json`
  - `allay_sp_run.json`
  - `allay_sp_sneaking.json`
  - `allay_sp_sneaking_walk.json`

| SSCA texture | SSC original |
| --- | --- |
| `assets/ssc_addon/textures/entity/axolotl_shifter.png` | `assets/shape-shifter-curse/textures/form/form_axolotl_3/form_axolotl_3.png` |
| `assets/ssc_addon/textures/form_upgrade_axolotl/form_upgrade_axolotl.png` | `assets/shape-shifter-curse/textures/form/form_axolotl_3/form_axolotl_3.png` |
| `assets/ssc_addon/textures/form_upgrade_familiar_fox/form_upgrade_familiar_fox.png` | `assets/shape-shifter-curse/textures/form/form_familiar_fox_3/form_familiar_fox_3.png` |

## Audio credits

The following files identify source recordings, licenses and edits.

- `META-INF/ssca-bough-sounds.txt`
- `assets/ssc_addon/sounds/garden/garden_credits.txt`
- `assets/ssc_addon/sounds/salticidae/credits.txt`
- `assets/ssc_addon/sounds/silk/credits.txt`

## Libraries and code

Team Reborn Energy 3.0.0 includes its MIT license in
`META-INF/jars/energy-3.0.0.jar`. Other independently installed mods
retain the terms distributed with them.

The following MIT terms apply separately to code from
[Shape Shifter Curse](https://github.com/onixary/shape-shifter-curse-fabric/blob/4d3501cc17988499844d120f555acfd29bf26a07/LICENSE.txt)
and to the [EMI compilation dependency](https://github.com/emilyploszaj/emi/blob/93e0d4f33f61299255947656367bd0429baa50a6/LICENSE)
in the source distribution's `libs/` directory.

```text
The MIT License (MIT)

Copyright (c) 2025~2026 ShapeShifterCurse Development Team - onixary, XuHaoNan
Copyright (c) 2022 Emi

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in
all copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
THE SOFTWARE.
```
