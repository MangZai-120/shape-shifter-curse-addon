# Frost Spirit · Snow Fox SP

![](../../assets/forms/snow_mode_melee.png){ width="30" height="30" } **Reposition in melee and hold a lane at range**

Gather enemies with the storm, then switch to melee to chase. Stance swaps cool down in 5 seconds, but the frost refill has its own 15-second timer. Reserve enough frost for a dash before the next switch.

[Gameplay guide](../../tutorials/frost-spirit/index.html?lang=en_us) · [All forms](overview.md) · [Frostspine](sp_frostspine.md) · [MCMod](https://www.mcmod.cn/item/922714.html)

寒霜之灵 · `ssc_addon:snow_fox_frost_spirit`

Melee defaults to **Blink Strike** and **Frost Dash**. Ranged defaults to **Ice Storm** and **Ice Orb**. Use the [Evolution Memory Stone](skills.md#snow-fox) to learn Frost Mantle, Frost Breath, Returning Ice and Reclaim Frost. Equip moves in the book out of combat. Controls below assume the default layout.

## How to unlock { #unlock }

As the SSC permanent Snow Fox form (`shape-shifter-curse:snow_fox_3`), hold Use with the [Evolution Stone](../items/evolution_items.md) for 1.6 seconds at any time. Starting from [Evolved Snow Fox](upgrade_snow_fox.md), finish every core node and select Frost Spirit at evolution level 50 before using the item under the same conditions.

This form is present in both the 8.1.1 release and public 8.2.0-dev.39 build. Values use 8.2.0-dev.92 defaults.

## In practice { #play }

Melee raises movement speed by 10% and ranged lowers it by 10%. Starting from 20 human health, this form has 12 in neutral conditions, 16 in the cold and 8 in heat or the Nether. The inverted thermometer swaps the hot and cold effects.

At 20 or more frost, a hit over 0.5 damage consumes 20 frost to halve that hit. The storm pulls hardest inside 6 blocks and more weakly out to 10. Avoid spending your shield reserve while fighting on that outer edge.

## Controls and timing

| Move guide | Trigger and result |
| --- | --- |
| ![](../../assets/forms/snow_mode_melee.png){ width="24" height="24" } [Melee and Ranged Modes](../../tutorials/frost-spirit/index.html?lang=en_us#snow_mode) | Hold Sneak and press the primary key to switch. Melee movement speed is multiplied by 1.1. Ranged speed is multiplied by 0.9. Switching has a 5-second cooldown. |
| ![](../../assets/forms/snow_teleport.png){ width="24" height="24" } [Teleport Assault](../../tutorials/frost-spirit/index.html?lang=en_us#snow_teleport) | Press the primary key in melee mode with hostile targets nearby. Spend 30 Frost to hit up to 3 targets within 10 blocks, 10 ticks apart, then return. The 20-second cooldown starts on completion. Base physical damage is 6, plus 3 against Frost Freeze targets. A no-target attempt spends 20 Frost when available and has a 12-second failure cooldown. |
| ![](../../assets/forms/snow_dash.png){ width="24" height="24" } [Snow Spike Dash](../../tutorials/frost-spirit/index.html?lang=en_us#snow_dash) | Aim toward a hostile target and press the secondary key in melee mode. Spend 15 Frost to deal 8 base physical damage along the path and apply Frost Freeze for 3 seconds. Cooldown is 6 seconds after completion. Configured dash distance is 8 blocks at 1.5 blocks per tick. Momentum can continue after the active dash ends. |
| ![](../../assets/forms/snow_storm.png){ width="24" height="24" } [Frost Storm](../../tutorials/frost-spirit/index.html?lang=en_us#snow_storm) | Aim at an area and tap the primary key in ranged mode. Spend 30 Frost and charge automatically for 1.5 seconds. The storm lasts 10 seconds and deals 2 base physical damage each second within 3.5 blocks. Maximum cast range is 30 blocks, with strong pull within 6 and weaker pull within 10. The 30-second cooldown begins when the storm ends. |
| ![](../../assets/forms/snow_ball.png){ width="24" height="24" } [Frost Ball](../../tutorials/frost-spirit/index.html?lang=en_us#snow_ball) | Aim at a hostile target and press the secondary key in ranged mode. Spend 15 Frost with a 5-second cooldown. A hit applies Frost Fall for 4 seconds without direct health damage. The gravity-free ball travels at 0.75 blocks per tick, up to 50 blocks or 5 seconds. No Frost Amulet is equipped. |

## Resources, passives and spells

| Guide | Trigger and result |
| --- | --- |
| ![](../../assets/forms/snow_ball.png){ width="24" height="24" } [Frost and Regeneration](../../tutorials/frost-spirit/index.html?lang=en_us#frost_resource) | Maximum Frost is 100. Regenerate 3 per second normally or 5 in cold biomes. Damage or relevant skill use pauses regeneration for 5 seconds. The 60 Frost gained by switching uses its own 15-second cooldown. |
| ![](../../assets/forms/snow_ball.png){ width="24" height="24" } [Frost Shield](../../tutorials/frost-spirit/index.html?lang=en_us#frost_shield) | Take equal damage with less than 20 Frost and with at least 20. An eligible hit above 0.5 damage spends 20 Frost and multiplies that hit by 0.5. |
| ![](../../assets/forms/snow_ball.png){ width="24" height="24" } [Protection During Movement Skills](../../tutorials/frost-spirit/index.html?lang=en_us#snow_skill_guard) | Both skills provide 100% damage immunity while active by default. Equal mob attacks use the actual damage pipeline and display health lost. Normal damage resumes after the active skill ends. |
| ![](../../assets/forms/snow_ball.png){ width="24" height="24" } [Frost Freeze and Frost Fall](../../tutorials/frost-spirit/index.html?lang=en_us#snow_statuses) | Frost Freeze lasts 3 seconds. Movement -35%, attack speed -40%, and relevant physical and magic damage taken +35%. Frost Fall lasts 4 seconds. Movement -30%. The player is a hostile fixture under the existing whitelist rules. This is distinct from full freezing. |
| ![](../../assets/forms/snow_ball.png){ width="24" height="24" } [Base Maximum Health](../../tutorials/frost-spirit/index.html?lang=en_us#snow_health) | The form has a -8 maximum-health modifier. Human 20 and Frost Spirit 12 in this setup. |
| ![](../../assets/forms/snow_mode_ranged.png){ width="24" height="24" } [Temperature Changes](../../tutorials/frost-spirit/index.html?lang=en_us#snow_temperature) | Cold biomes grant +4 maximum health and +15% movement speed. Hot biomes or the Nether give -4 health and -15% speed. |
| ![](../../assets/forms/snow_ball.png){ width="24" height="24" } [Ice Traction](../../tutorials/frost-spirit/index.html?lang=en_us#snow_no_slip) | Slipperiness on ice-tagged blocks decreases by 0.38, reducing coasting after release. The forms have different movement speeds, so final position alone is insufficient. |
| ![](../../assets/forms/snow_ball.png){ width="24" height="24" } [Damage to Non-player Creatures](../../tutorials/frost-spirit/index.html?lang=en_us#snow_npc_damage) | Frost Spirit deals 1.5 times damage to hostile non-player creatures by default. Whitelist protection still applies. A normal attack isolates this multiplier. |
| ![](../../assets/forms/snow_ball.png){ width="24" height="24" } [Ice Damage Affinity](../../tutorials/frost-spirit/index.html?lang=en_us#ice_affinity) | Book-based ice spell damage is multiplied by 1.15 by default. |
| ![](../../assets/forms/snow_dash.png){ width="24" height="24" } [Ice Spell Link](../../tutorials/frost-spirit/index.html?lang=en_us#frost_ready) | Land a native skill and cast an ice spell within 3 seconds. The next ice spell’s disintegration growth is multiplied by 0.85. Further hits refresh the window without stacking. Readiness is consumed when casting formally starts. Interruption does not refund it. |

## Learnable moves

| Move | Trigger and result |
| --- | --- |
| ![](../../assets/forms/snow_mantle.png){ width="24" height="24" } [Frost Mantle](skills.md#snow-fox) | Trade 25 frost for 8 ice armor. It loses 1 point per second. Press again to shatter it, dealing its remaining value as magic damage within 3 blocks. Cooldown is 12 seconds after it ends. |
| ![](../../assets/forms/snow_breath.png){ width="24" height="24" } [Frost Breath](skills.md#snow-fox) | Hold to breathe frost up to 4 blocks for 2 seconds, spending 5 frost per half-second. Apply a 2-second chill. Stay on target for 1 second to deal 6 magic damage and make it brittle for 3 seconds. Cooldown is 6 seconds. |
| ![](../../assets/forms/snow_recall.png){ width="24" height="24" } [Returning Ice](skills.md#snow-fox) | Spend 20 frost to send a blade up to 16 blocks or to a wall. Recall it by pressing again, waiting 4 seconds or switching to melee. Each pass deals 4 physical damage. Hit both for 3 seconds of brittleness. Cooldown is 8 seconds. |
| ![](../../assets/forms/snow_siphon.png){ width="24" height="24" } [Reclaim Frost](skills.md#snow-fox) | Reclaim your chill or brittleness within 16 blocks for 20 or 30 frost, taking chill first. If neither is present, apply a 4-second chill and reclaim it after 1 second. Cooldown is 12 seconds. |

## Equipment and restrictions

Cannot wear leggings or boots. [Equipment guide](../items/trinkets.md) · Blizzard Tank, Frost Amulet.

## Beacon perk { #perks }

**Frost Dive** While airborne, press active skill key 3 to spend 2 hunger and dive vertically, extinguishing fire and gaining Frost Claw (temporary Frost Walker) for 10s. You take no fall damage while diving. Landing after descending more than 4 blocks deals 6 base damage and applies Slowness III for 5s to enemies within 4 blocks. Cooldown. 8s.
