# Installation Guide

## Prerequisites

Requirements for the **SSCA 8.1.1 stable release**:

* **Minecraft** 1.20.1 and **Java** 17 or newer
* **Fabric Loader** 0.14.21 or newer
* **Fabric API** 0.83.0 or newer for Minecraft 1.20.1
* **Shape Shifter Curse (SSC)** 1.10.1 recommended. The addon declares `>=1.10.0-`.
* **GeckoLib** 4.8.4 or newer for Fabric 1.20.1

## Installation Steps

1. Make sure Fabric Loader and Fabric API are installed
2. Download and install **Shape Shifter Curse** and **GeckoLib**
3. Download the **Shape Shifter Curse Addon** `.jar` file
4. Drop the `.jar` into your game's `mods` folder
5. Launch the game

!!! warning "Note"
    Download the built `.jar` for your Minecraft version.

## Download Channels

| Channel | Description |
| --- | --- |
| [GitHub Releases](https://github.com/MangZai-120/shape-shifter-curse-addon/releases) | Includes Alpha/Beta test builds |
| [Modrinth](https://modrinth.com/mod/shape-shifter-curse-addon) | Stable releases |
| [CurseForge](https://www.curseforge.com/minecraft/mc-mods/shape-shifter-curse-addon) | Stable releases |
| [MCMOD](https://www.mcmod.cn/download/24327.html) | Available, but the channels above are recommended |

## Version Recommendation

[Download Fabric 1.20.1 · SSCA 8.1.1](https://modrinth.com/mod/shape-shifter-curse-addon/version/s7V3Aipj). Back up existing worlds before moving to 8.1. Form identifiers and saved data changed. Update both ends of a multiplayer installation together.

[MCMod’s platform list](https://www.mcmod.cn/class/24327.html) also covers the 1.20.1 Forge port built for SSCF and separate 1.21.1 Fabric and NeoForge builds. Match the game version, loader and base mod to the specific download. Older SSC 1.9.2 packs need a build marked for that version. Trinkets is optional for the 8.1.1 Fabric addon. Check the dependencies of your SSC build as well.

## Compatibility

Install SSCA and the corresponding dependencies on both the client and the server. Use an accessory backend that matches your environment to equip accessories and spellbooks.

## Version Numbering

Version numbers follow `MAJOR.MINOR.PATCH`:

| Suffix | Meaning |
| --- | --- |
| no suffix | Stable release |
| `+hotfix.X` | Hotfix release |
| `-beta.X` | Public beta |
| `-dev.X` | Development build |
