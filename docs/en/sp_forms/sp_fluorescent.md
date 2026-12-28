# Fluorescent Axolotl · Axolotl SP

![](../../assets/forms/fluorescent_laser.png){ width="30" height="30" } **Keep targets in the beam**

Let the tidal orb reach the middle of the group, then press the secondary slot again to slow and tether. The ordinary beam needs time on target. Set up before charging and lead a running target so the array can catch up.

[Gameplay guide](../../tutorials/fluorescent/index.html?lang=en_us) · [All forms](overview.md) · [Abyssal Overlord](sp_axolotl.md) · [MCMod](https://www.mcmod.cn/item/987010.html)

荧光幼灵 · `ssc_addon:axolotl_fluorescent`

Default primary **Sigil Laser**, secondary **Tidal Wave**. Use the [Evolution Memory Stone](skills.md#fluorescent) to learn Prism Pearl and Ricochet Light. Equip moves in the book out of combat. Controls below assume the default layout.

## How to unlock { #unlock }

As the SSC permanent Axolotl form (`shape-shifter-curse:axolotl_3`), hold Use with the [Evolution Stone](../items/evolution_items.md) for 1.6 seconds at any time. Starting from [Upgrade Axolotl](upgrade_axolotl.md), finish every core node and select Fluorescent Axolotl at evolution level 50 before using the item under the same conditions.

This form is present in both the 8.1.1 release and public 8.2.0-dev.39 build. Values use 8.2.0-dev.92 defaults.

## Becoming Aling { #aling }

Collect the seven Azure Harbor books and earn the Fluorescent Axolotl advancement. Sleep for five uninterrupted seconds on a cursed moon night. See [Aling’s unlock, attacks and free return](sp_aling.md).

## In practice { #play }

The tidal orb charges for 25 ticks at half movement speed. Its ordinary flight lasts 8 seconds at 4 blocks a second. The tether reaches 6 blocks and lasts 8.5 seconds. The 8-second cooldown begins when the orb disappears.

The pendant replaces the beam with three smaller arrays. Each shot reaches 24 blocks with a 0.75-block hit radius and deals 15 base physical damage once per target. Wait at least 0.4 seconds between shots. Each adds 6 seconds of cooldown. The arrays close after 5 seconds without another shot.

Dry land drains 3 moisture every 20 ticks. At zero, dehydration deals 2 damage per second. The tidal orb is free, but projectile spells, automatic extinguishing and drying all draw on the same reserve.

## Controls and timing

| Move guide | Trigger and result |
| --- | --- |
| ![](../../assets/forms/fluorescent_laser.png){ width="24" height="24" } [Magic-circle laser](../../tutorials/fluorescent/index.html?lang=en_us#fluorescent_laser) | Press the primary key to open the circle and charge. The normal beam reaches 48 blocks from the circle and deals 40 base magic damage every half second, for 240 over 3 seconds of continuous hits. Aim within 60° of the beam. The circle accelerates toward your crosshair and slows as it lines up. Damage follows the beam. With a Sea Crystal Pendant, each shot of the three-shot variant deals 15 base physical damage. |
| ![](../../assets/forms/tidal_wave.png){ width="24" height="24" } [Tidal fluctuation](../../tutorials/fluorescent/index.html?lang=en_us#tidal_wave) | Press the secondary key to charge. Press again while the orb flies. Launch a tidal orb, then slow it to pull in nearby enemies. |

## Resources, passives and spells

| Guide | Trigger and result |
| --- | --- |
| ![](../../assets/forms/play_dead.png){ width="24" height="24" } [Protective mucus](../../tutorials/fluorescent/index.html?lang=en_us#mucus_dodge) | An enemy physical attack hits you. Have a chance to avoid that physical hit completely. Works on melee and ranged physical hits. The chance is not permanent invulnerability. |
| ![](../../assets/forms/water_dash_upgrade_axolotl.png){ width="24" height="24" } [Fall protection](../../tutorials/fluorescent/index.html?lang=en_us#fall_immunity) | Land after a fall. Take no falling damage. Lava, the void and enemies at your landing point remain dangerous. |
| ![](../../assets/forms/fluorescent_laser.png){ width="24" height="24" } [Land Moisture and Dehydration](../../tutorials/fluorescent/index.html?lang=en_us#fluorescent_moisture) | Without the relevant Perk, land drains 3 moisture per second by default. At zero moisture, dehydration deals 2 damage per second. Water and rain prevent this land drain. |
| ![](../../assets/forms/water_burst.png){ width="24" height="24" } [Moisture Extinguish](../../tutorials/fluorescent/index.html?lang=en_us#fire_extinguish) | Catch fire while retaining at least 10 moisture. Automatically spend 10 moisture to extinguish yourself. Leave the fire block first to avoid reigniting. Insufficient moisture prevents automatic extinguishing. |
| ![](../../assets/forms/play_dead.png){ width="24" height="24" } [Extra Maximum Health](../../tutorials/fluorescent/index.html?lang=en_us#fluorescent_health) | Fluorescent gains 2 extra maximum health on top of the inherited axolotl mechanics. Inherited moisture rules still affect total maximum health. The bonus adds 2 to the current cap. |
| ![](../../assets/forms/fluorescent_laser.png){ width="24" height="24" } [Damage Against Non-Player Creatures](../../tutorials/fluorescent/index.html?lang=en_us#fluorescent_npc_damage) | Fluorescent multiplies its own damage against enemy non-player creatures by 1.5 by default. Whitelist protection still applies. |
| ![](../../assets/forms/fluorescent_laser.png){ width="24" height="24" } [Projectile catalysis](../../tutorials/fluorescent/index.html?lang=en_us#projectile_boost) | When available, pay 10 extra moisture for a projectile spell. Speed and maximum range rise by 50% and disintegration gain by 5%. With less moisture, cast normally. |
| ![](../../assets/forms/summon_wolves.png){ width="24" height="24" } [Summoning affinity](../../tutorials/fluorescent/index.html?lang=en_us#summon_affinity) | Summoning effects gain one level, up to 5. A level 2 cast can now summon two lunar spirits at the original scroll level. |
| ![](../../assets/forms/tidal_wave.png){ width="24" height="24" } [Lunar-spirit symbiosis](../../tutorials/fluorescent/index.html?lang=en_us#symbiosis) | While a spellbook is equipped and you are not casting, each living lunar spirit you own removes 1 extra disintegration every 2 seconds. Up to three count. |

## Learnable moves

| Move | Trigger and result |
| --- | --- |
| ![](../../assets/forms/prism_pearl.png){ width="24" height="24" } [Prism Pearl](../../tutorials/fluorescent/index.html?lang=en_us#prism_pearl) | Hold the primary key to preview the pearl and guide line. Release to place it up to 8 blocks ahead. Aim and tap again to lock its direction. Aiming at empty space selects a point 32 blocks ahead. Tap a third time to fire and consume it. Your Sigil Laser and Ricochet Light turn within 0.75 blocks of the center, using their remaining range. Sigil Laser still pierces walls. Triple shots prioritize an aimed pearl. Aling retains a straight half-damage branch. Tidal orbs pass unchanged. Lasts 20s from placement. Wait for laser charging or firing to finish before firing the pearl. Its independent shot stops at walls, never splits and deals 16 damage to players or 24 to mobs over 24 blocks. Cooldown 8s on use or 4s on expiry. |
| ![](../../assets/forms/ricochet_light.png){ width="24" height="24" } [Ricochet Light](../../tutorials/fluorescent/index.html?lang=en_us#ricochet_light) | Hold the secondary key to preview the path, adjust your aim, then release to fire. Only you see the guide lines. Others see the placed pearl and the fired rays. Pierces foes for 10 base damage or 15 against mobs. Bounces once off solid surfaces, twice as Aling. Each target can take one extra hit at half damage after a wall bounce. Total range 32 blocks. Cooldown 3s. Bounce before or after refraction. Aling’s straight half-damage branch inherits remaining range and bounces and cannot split again. Neither skill costs moisture. |

## Equipment and restrictions

Cannot wear helmets. [Equipment guide](../items/trinkets.md) · Axolotl Humidifier, Sea Crystal Pendant.

## Beacon perks { #perks }

These SSC perks have form-specific effects. Check the beacon page for costs and prerequisites. A perk purchase does not unlock an evolution node.

| Perk | Effect in this form |
| --- | --- |
| Vegetation Gait | Walking on ordinary ground is 30% slower, reduced to 15% on vegetation. Passive dry-ground moisture loss falls from 3 to 1 per interval. 20 ticks for Fluorescent, 27 ticks for Aling. |
| Dryness Tolerance | Permanently adds 6 maximum health regardless of moisture, while retaining the original moisture-based health tiers. Without other modifiers. 34 health at full moisture, 28 at 150 moisture, and 18 when depleted. |
| Moisture Return I | A normal critical hit dealing more than 7 actual damage to an enemy restores 15 moisture. Laser hits additionally restore 10 moisture, and tidal hits or sustained tethers restore 3. Each skill restores at most once per second, regardless of targets. Hitting with Ricochet Light or firing Prism Pearl directly at an enemy restores 5 moisture, at most once per second across both skills. |
| Moisture Return II | Replaces Moisture Return I. Qualifying critical hits restore 30 moisture below 150, otherwise 15. Retains laser restoration of up to 10 per second and tidal restoration of up to 3 per second. The two ranks do not stack. Hitting with Ricochet Light or firing Prism Pearl directly at an enemy restores 5 moisture, at most once per second across both skills. |
| Water Propulsion Efficiency | Land sprint-jump propulsion costs 1 moisture instead of 3, with unchanged propulsion speed. |
| Wave Riding Efficiency | Sprinting on land costs 1 moisture every 30 ticks instead of every 14. Vegetation Gait separately reduces passive dry-ground loss. |
| Water Magic Efficiency | Wave attacks cost 6 moisture instead of 10. Normal laser charging is shortened by 2 seconds (7 to 5 by default). Three-shot primary skill damage increases by 25%, including Aling's innate three-shot mode. Tidal orb flight speed increases by 25%. Prism Pearl reaches 30 blocks when fired independently and Ricochet Light reaches 40. |
| Tidal Pull | Hold SSC active skill 3 to prepay 5 moisture (requires at least 20) and mark a creature within 20 blocks. Release to pull and launch it upward with 5 seconds of Slow Falling. Base cooldown. 1 second. |
