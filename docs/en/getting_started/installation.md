# Installation and first launch

Check the **Minecraft version and loader** in your launcher first. These gameplay pages describe Java Edition 1.20.1, Fabric and the 8.2.0-dev.91 mainline build. For a stable pack, choose [SSCA 8.1.1 for Fabric 1.20.1](https://modrinth.com/mod/shape-shifter-curse-addon/version/s7V3Aipj) and check [which features came later](../update_log/update_log.md).

## Choose a compatible pair

| Instance | Base mod and add-on |
| --- | --- |
| Fabric 1.20.1 | Match the Fabric versions of Shape Shifter Curse (SSC) and SSCA. Check the companion SSC build for development releases. |
| Native Forge 1.20.1 port | Use SSCF and its matching `addon-forge` port. Follow that port’s dependency list. |
| Forge 1.20.1 with Connector | Use a Connector-compatible SSC, a supported SSCA Fabric build, Sinytra Connector and [Forgified Fabric API](https://modrinth.com/mod/forgified-fabric-api/versions?g=1.20.1). |
| Fabric or NeoForge 1.21.1 | Select the port for your loader and its matching SSCU. For example, 8.1.1+1.21.1 requires Java 21 or newer. |

Keep the native Forge and Connector setups separate. A Fabric instance using Kilt for other Forge mods still uses Fabric SSC and SSCA. Packs pinned to SSC 1.9.2 need a release explicitly built for that base version.

## Fabric 1.20.1 checklist

| Component | Check |
| --- | --- |
| Java and loader | Java 17 or newer and Fabric Loader 0.14.21 or newer |
| Libraries | Minecraft 1.20.1 builds of Fabric API 0.83.0+, Pehkui 3.7.8+ and GeckoLib 4.8.4 or a later 4.x release |
| Shape Shifter Curse | SSC 1.10.1 is a pairing for SSCA 8.1.1. The development build targets SSC 1.10.3 at compile time. The metadata declares a lower bound of `>=1.10.0-`. Check each release’s pairing notes. |
| Accessories and spellbooks | For a typical Fabric setup, use a compatible Trinkets 3.7.2+ build and check for the accessory and spellbook slots. |
| SSCA | Download the playable JAR. A `-sources` file contains source code and cannot run as a mod. |

1. Back up your world and settings, especially when upgrading from 8.0 to 8.1 or later. Try a fresh world in a separate instance first.
2. Close the game. Place SSC, SSCA and the dependencies in the active instance’s `mods` folder. Keep one enabled copy of each. In multiplayer, update the required files on both sides.
3. Check for `shape-shifter-curse` and `ssc_addon` in the mod list. Open the Shifter book and read the [route guide](../sp_forms/overview.md) before choosing SSC progression or SSCA’s talent route.
4. Enter `/ssc_addon my_whitelist` in chat. Before testing attacks with others, check how the [first entry changes friendly targeting](../commands/commands.md#whitelist).

## Troubleshooting

| Symptom | First check |
| --- | --- |
| Missing dependency at launch | Compare the first missing mod ID and required version with the installed version. On Connector, several missing Fabric API modules often point to Forgified Fabric API. |
| Base forms appear but add-on features are absent | Verify the active instance and the add-on entry in the latest log. Some routes are unavailable in 8.1.1. |
| Entity protocol mismatch on joining | Compare the exact SSC and SSCA files on both sides. Passing the protocol check alone cannot establish identical content. |
| Missing item or menu | Check your version, server settings and data packs. Book casting also requires a [worn spellbook](../spells/guide.md). |

When asking for help, include Minecraft, loader, Java, SSC, SSCA and relevant dependency versions, whether you were online, steps to reproduce the issue and the first error in the log.

[Modrinth](https://modrinth.com/mod/shape-shifter-curse-addon) · [CurseForge](https://www.curseforge.com/minecraft/mc-mods/shape-shifter-curse-addon) · [GitHub Releases](https://github.com/MangZai-120/shape-shifter-curse-addon/releases) · [Development builds](https://github.com/MangZai-120/shape-shifter-curse-addon/actions) · [MCMod downloads](https://www.mcmod.cn/download/24327.html) · [Platforms](https://www.mcmod.cn/class/24327.html)
