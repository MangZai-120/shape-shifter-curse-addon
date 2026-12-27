# Aling · Story form

![](../../assets/forms/fluorescent_laser.png){ width="30" height="30" } **Choose between a tether and a blast**

Aling has three shots without equipment. Press once to unfold the arrays, then tap for each shot. Remove the pendant when you want the ordinary tidal orb to keep enemies together.

[Gameplay guide](../../tutorials/aling/index.html?lang=en_us) · [All forms](overview.md) · [MCMod](https://www.mcmod.cn/item/984308.html)

阿澪 · `ssc_addon:axolotl_aling`

Default primary **Innate Three-Shot Laser**, secondary **Damaging Tidal Orb**. Use the [Evolution Memory Stone](skills.md#fluorescent) to learn Prism Pearl and Ricochet Light. Equip moves in the book out of combat. Controls below assume the default layout.

## How to unlock { #unlock }

First become a [Fluorescent Axolotl](sp_fluorescent.md) and collect the seven [Azure Harbor Chronicle books](../lore/azure_harbor.md) for the hidden Fluorescent Axolotl advancement.

Stay in that form and sleep continuously for 100 ticks (5 seconds) on a cursed moon night. Waking early breaks the sequence. On success you wake as Aling with no expiry timer.

Use the Moon Essence Cross at any time to return without consuming it. Repeat the sleep sequence to become Aling again.

This form is present in both the 8.1.1 release and public 8.2.0-dev.39 build. Values use 8.2.0-dev.91 defaults.

## In practice { #play }

Each shot reaches 28.8 blocks and deals 20 base physical damage once per target. Repeated collision checks on the same target do not multiply that shot. Firing all three gives an 18-second cooldown.

The ordinary tidal orb flies for 9.6 seconds and binds for 10.2. It attempts 4 base physical damage per second, normally 6 to hostile non-players. With the pendant, the orb explodes and slows instead.

On dry ground Aling loses 3 moisture every 27 ticks, compared with every 20 for a Fluorescent Axolotl. Vegetation can reduce the drain to 1 per interval. The extra 2 maximum health combines with changes from moisture thresholds.

## Controls and timing

| Move guide | Trigger and result |
| --- | --- |
| ![](../../assets/forms/fluorescent_laser.png){ width="24" height="24" } [Innate Three-Shot Laser](../../tutorials/aling/index.html?lang=en_us#aling_laser) | Press the primary key to deploy three arrays, then press again for each shot, up to three. Aling naturally uses this mode without a Sea Crystal Pendant. Each shot has a 0.4-second interval, 28.8-block default range and 20 base physical damage. Each shot adds 6 seconds of cooldown, totaling 18 for all three, starting when the skill ends. The arrays close after 5 seconds without another shot. NPC damage bonuses and target armor also apply. No accessory is equipped. |
| ![](../../assets/forms/tidal_wave.png){ width="24" height="24" } [Damaging Tidal Orb](../../tutorials/aling/index.html?lang=en_us#aling_tide) | Press the secondary key for a 1.25-second charge, then press again to slow the orb and capture nearby targets. Captured targets crossing the 6-block boundary are pulled back, with an 8-block hard limit. Aling tethers for 10.2 seconds and deals 4 base damage each second. Maximum flight time is 9.6 seconds. The orb costs no moisture. Its default 8-second cooldown starts after it disappears. Accessory variants are excluded. |

## Resources, passives and spells

| Guide | Trigger and result |
| --- | --- |
| ![](../../assets/forms/play_dead.png){ width="24" height="24" } [Protective mucus](../../tutorials/aling/index.html?lang=en_us#mucus_dodge) | An enemy physical attack hits you. Have a chance to avoid that physical hit completely. Works on melee and ranged physical hits. The chance is not permanent invulnerability. |
| ![](../../assets/forms/water_dash_upgrade_axolotl.png){ width="24" height="24" } [Fall protection](../../tutorials/aling/index.html?lang=en_us#fall_immunity) | Land after a fall. Take no falling damage. Lava, the void and enemies at your landing point remain dangerous. |
| ![](../../assets/forms/fluorescent_laser.png){ width="24" height="24" } [Moisture Drain and Dehydration](../../tutorials/aling/index.html?lang=en_us#aling_moisture) | Without the relevant Perk, Aling drains 3 moisture every 27 ticks (1.35 seconds). Ordinary Fluorescent drains it every 20 ticks (1 second). Dehydration still deals 2 damage per second. Maximum health settles before filming so each 2-point dehydration hit is clear. Water and rain prevent this land drain. |
| ![](../../assets/forms/water_burst.png){ width="24" height="24" } [Moisture Extinguish](../../tutorials/aling/index.html?lang=en_us#fire_extinguish) | Catch fire while retaining at least 10 moisture. Automatically spend 10 moisture to extinguish yourself. Leave the fire block first to avoid reigniting. Insufficient moisture prevents automatic extinguishing. |
| ![](../../assets/forms/play_dead.png){ width="24" height="24" } [Extra Maximum Health](../../tutorials/aling/index.html?lang=en_us#aling_health) | Aling gains 2 extra maximum health on top of the inherited axolotl mechanics. Inherited moisture rules still affect total maximum health. The bonus adds 2 to the current cap. |
| ![](../../assets/forms/fluorescent_laser.png){ width="24" height="24" } [Damage Against Non-Player Creatures](../../tutorials/aling/index.html?lang=en_us#aling_npc_damage) | Aling multiplies its own damage against enemy non-player creatures by 1.5 by default. Whitelist protection still applies. |
| ![](../../assets/forms/fluorescent_laser.png){ width="24" height="24" } [Projectile catalysis](../../tutorials/aling/index.html?lang=en_us#projectile_boost) | When available, pay 10 extra moisture for a projectile spell. Speed and maximum range rise by 50% and disintegration gain by 5%. With less moisture, cast normally. |
| ![](../../assets/forms/summon_wolves.png){ width="24" height="24" } [Summoning affinity](../../tutorials/aling/index.html?lang=en_us#summon_affinity) | Summoning effects gain one level, up to 5. A level 2 cast can now summon two lunar spirits at the original scroll level. |
| ![](../../assets/forms/tidal_wave.png){ width="24" height="24" } [Lunar-spirit symbiosis](../../tutorials/aling/index.html?lang=en_us#symbiosis) | While a spellbook is equipped and you are not casting, each living lunar spirit you own removes 1 extra disintegration every 2 seconds. Up to three count. |

## Learnable moves

| Move | Trigger and result |
| --- | --- |
| ![](../../assets/forms/prism_pearl.png){ width="24" height="24" } [Prism Pearl](../../tutorials/aling/index.html?lang=en_us#prism_pearl) | Hold the primary key to preview the pearl and guide line. Release to place it up to 8 blocks ahead. Aim and tap again to lock its direction. Aiming at empty space selects a point 32 blocks ahead. Tap a third time to fire and consume it. Your Sigil Laser and Ricochet Light turn within 0.75 blocks of the center, using their remaining range. Sigil Laser still pierces walls. Triple shots prioritize an aimed pearl. Aling retains a straight half-damage branch. Tidal orbs pass unchanged. Lasts 20s from placement. Wait for laser charging or firing to finish before firing the pearl. Its independent shot stops at walls, never splits and deals 16 damage to players or 24 to mobs over 24 blocks. Cooldown 8s on use or 4s on expiry. |
| ![](../../assets/forms/ricochet_light.png){ width="24" height="24" } [Ricochet Light](../../tutorials/aling/index.html?lang=en_us#ricochet_light) | Hold the secondary key to preview the path, adjust your aim, then release to fire. Only you see the guide lines. Others see the placed pearl and the fired rays. Pierces foes for 10 base damage or 15 against mobs. Bounces once off solid surfaces, twice as Aling. Each target can take one extra hit at half damage after a wall bounce. Total range 32 blocks. Cooldown 3s. Bounce before or after refraction. Aling’s straight half-damage branch inherits remaining range and bounces and cannot split again. Neither skill costs moisture. |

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
