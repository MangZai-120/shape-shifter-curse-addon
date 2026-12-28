# Frostspine · Snow Fox SP

![](../../assets/forms/frost_spikes.png){ width="30" height="30" } **Your spikes are ammunition and armor**

Five orbiting spikes prevent a fifth of incoming melee damage. Keep some in reserve when pressured and charge a full volley from safety. Check the line of fire first. Even a forged spike shatters on a wall.

[Gameplay guide](../../tutorials/frostspine/index.html?lang=en_us) · [All forms](overview.md) · [Frost Spirit](sp_snow_fox.md) · [MCMod](https://www.mcmod.cn/item/984314.html)

寒棘狐 · `ssc_addon:snow_fox_frostspine`

Default primary **Ice Spike**, secondary **Thorn Forge**. Use the [Moonmarrow Memory Ring](skills.md#frostspine) to learn Hunt Mark and Suspended Thorn. Equip moves in the book out of combat. Controls below assume the default layout.

## How to unlock { #unlock }

As the SSC permanent Snow Fox form (`shape-shifter-curse:snow_fox_3`), hold Use with the [Moon Essence Cross](../items/evolution_items.md) for 1.6 seconds on a cursed moon night. Starting from [Evolved Snow Fox](upgrade_snow_fox.md), finish every core node and select Frostspine at evolution level 50 before using the item under the same conditions.

**Put the cross away after evolving.** Using it at the wrong time with the correct branch consumes it. Using it again as Frostspine on a cursed moon night causes a lethal explosion.

This form is present in both the 8.1.1 release and public 8.2.0-dev.39 build. Values use 8.2.0-dev.92 defaults.

## In practice { #play }

Grow one spike every 1.2 seconds. Each lasts 60 seconds, and charging at capacity replaces the oldest. Forging cuts movement to a tenth and stops new spikes from forming. A fully forged impact can freeze a radius of up to 4 blocks.

The collar restores a spike immediately on an ordinary hit. It reduces base shot damage from 8 to 6.4 and lengthens the growth interval from 1.2 to 2.1 seconds. Forged hits keep their damage. Look for the collar in igloo and dungeon chests.

## Controls and timing

| Move guide | Trigger and result |
| --- | --- |
| ![](../../assets/forms/frost_spikes.png){ width="24" height="24" } [Growing Ice Thorns](../../tutorials/frostspine/index.html?lang=en_us#thorn_grow) | Hold the primary slot key for over 0.25s with any loadout. Release to stop. Grow one orbiting thorn every 1.2 seconds, up to 5. Continued growth replaces the oldest thorn. Each lasts 60 seconds and fans out behind the body. The displayed 0.2-second cooldown belongs to firing. Growth still takes 1.2 seconds per thorn. No Perks or Frostspine Collar are used. |
| ![](../../assets/forms/frost_spikes.png){ width="24" height="24" } [Firing and Freezing Liquids](../../tutorials/frostspine/index.html?lang=en_us#thorn_fire) | Equip Ice Spike and tap its slot key with orbiting thorns ready. Fire the oldest thorn first, with a 0.2-second interval. Normal thorns deal 8 base damage at an initial speed of 16 blocks per second. They fall after 16 blocks and expire at 128 blocks or 5 seconds. Shattering freezes water, turns source lava into obsidian and flowing lava into cobblestone within 1.5 blocks. |
| ![](../../assets/forms/frost_forge.png){ width="24" height="24" } [Frost Forge](../../tutorials/frostspine/index.html?lang=en_us#frost_forge) | Frost Forge always occupies the secondary slot. Prepare thorns, hold secondary, then release. Consume one thorn per second, up to level 5. Base damage is 8 × (1 + consumed count), reaching 48. Each level adds 50% flight speed. |

## Resources, passives and spells

| Guide | Trigger and result |
| --- | --- |
| ![](../../assets/forms/frost_spikes.png){ width="24" height="24" } [Thorn Armor](../../tutorials/frostspine/index.html?lang=en_us#thorn_armor) | Each thorn reduces melee damage by 4%, up to 20%. A 5-point melee hit loses 5 health without thorns and 4 with five. Firing, consuming or shattering thorns lowers protection with their remaining count. This reduction applies to melee damage. |
| ![](../../assets/forms/frost_spikes.png){ width="24" height="24" } [Retaliation and Thorn Burst](../../tutorials/frostspine/index.html?lang=en_us#thorn_retaliation) | Take three melee hits from the same enemy, at least 0.5 seconds apart. The first two apply Slowness I. Three layers trigger a burst for 2 base retaliation damage and 1 second of Frost Freeze, then reset. Layers expire after 2.5 seconds without renewal. Whitelist protection applies, and non-player damage bonuses can increase actual retaliation damage. |
| ![](../../assets/forms/frost_spikes.png){ width="24" height="24" } [Thorn Catalysis](../../tutorials/frostspine/index.html?lang=en_us#thorn_catalysis) | Start an ice spell with orbiting thorns. Each thorn spends 18 seconds of remaining life and reduces this spell’s disintegration growth by 5%, up to 25% with five. A nearly expired thorn still gives its full discount, then shatters and freezes liquids. Payment occurs on formal cast start and is not refunded by interruption. |
| ![](../../assets/forms/frost_spikes.png){ width="24" height="24" } [Cold Metabolism](../../tutorials/frostspine/index.html?lang=en_us#cold_healing) | Restore 1 health every 3 seconds when biome temperature is below 0.2 or while standing on powder snow. This regeneration pauses during the primary skill’s firing cooldown. |
| ![](../../assets/forms/snow_dash.png){ width="24" height="24" } [Snow Stride](../../tutorials/frostspine/index.html?lang=en_us#snow_stride) | Movement speed increases by 15% on ice, snow or powder snow. Snow blocks avoid ice coasting as a confounding factor. |
| ![](../../assets/forms/frost_spikes.png){ width="24" height="24" } [Damage to Non-player Creatures](../../tutorials/frostspine/index.html?lang=en_us#frostspine_npc_damage) | Damage to hostile non-player creatures is multiplied by 1.5 by default. Whitelist rules remain active. Normal attacks isolate this multiplier. |
| ![](../../assets/forms/frost_spikes.png){ width="24" height="24" } [Ice Damage Affinity](../../tutorials/frostspine/index.html?lang=en_us#frostspine_affinity) | Ice spell damage is multiplied by 1.15, separately from the 1.5 non-player damage multiplier. Spell level and targets match. |

## Learnable moves

| Move | Trigger and result |
| --- | --- |
| ![](../../assets/forms/frost_hunt_mark.png){ width="24" height="24" } [Hunt Mark](../../tutorials/frostspine/index.html?lang=en_us#frost_hunt_mark) | Equip out of combat and tap while aiming at an enemy within 32 blocks. For 6s, your Ice Spike, Frost Forge and Suspended Thorn shots track the target for up to 3s each. A successful mark starts a 12s cooldown. Marking costs no thorns. Fire manually. Sharp turns can evade a shot and walls stop it. Shots already in flight keep tracking after the mark expires. |
| ![](../../assets/forms/suspended_thorn.png){ width="24" height="24" } [Suspended Thorn](../../tutorials/frostspine/index.html?lang=en_us#suspended_thorn) | Hold primary to form thorns. Tap to place one up to 6 blocks ahead, stopping before walls. Tap again to shoot from the anchor toward your marked prey or crosshair. Deals 10 base damage (15 against mobs by default) with no drop for 40 blocks. Walls block the shot. Cooldown 1s with orbiting thorns, 6s without. Restoring a thorn shortens the cooldown. Uses the oldest thorn. The bar beside Suspended Thorn counts down the shorter of 10s or the remaining thorn lifetime. Detached thorns grant no armor or spell discount. Unfired thorns return without refreshing their lifetime, or fade if full or expired. Cooldown 1s. |

## Equipment and restrictions

Cannot wear leggings or boots. [Equipment guide](../items/trinkets.md) · Bottled Snowfall, Frost Spine Collar.

## Beacon perk { #perks }

**Frost Dive** While airborne, press active skill key 3 to spend 2 hunger and dive vertically, extinguishing fire and gaining Frost Claw (temporary Frost Walker) for 10s. You take no fall damage while diving. Landing after descending more than 4 blocks deals 6 base damage and applies Slowness III for 5s to enemies within 4 blocks. Cooldown. 8s.
