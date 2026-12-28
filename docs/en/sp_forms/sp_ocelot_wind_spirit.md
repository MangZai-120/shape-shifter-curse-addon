# Wind Spirit · Ocelot SP

![](../../assets/forms/wind_dash.png){ width="30" height="30" } **Aim the landing and budget your stamina**

Check the terrain as soon as you rise. Choose a landing spot you can stand on, then trigger the secondary slot at close range to spend its half-second boost on a hit.

[Gameplay guide](../../tutorials/wind-spirit/index.html?lang=en_us) · [All forms](overview.md) · [Nova](sp_ocelot_nova.md) · [MCMod](https://www.mcmod.cn/item/958819.html)

风灵 · `ssc_addon:ocelot_wind_spirit`

Default primary **Wind Dash**, secondary **Gale Claws**. Use the [Moonmarrow Memory Ring](skills.md#ocelot-wind-spirit) to learn Tornado and Wind Wall. Equip moves in the book out of combat. Controls below assume the default layout.

## How to unlock { #unlock }

As the SSC permanent Ocelot form (`shape-shifter-curse:ocelot_3`), hold Use with the [Moon Essence Cross](../items/evolution_items.md) for 1.6 seconds on a cursed moon night. Starting from [Evolved Ocelot](upgrade_ocelot.md), finish every core node and select Wind Spirit at evolution level 50 before using the item under the same conditions.

**Put the cross away after evolving.** Using it at the wrong time with the correct branch consumes it. Using it again as Wind Spirit on a cursed moon night causes a lethal explosion.

8.1.1 supports direct evolution from the permanent SSC form. 8.2.0-dev.39 also supports the SSCA starting route listed here. Values use 8.2.0-dev.92 defaults.

## In practice { #play }

Hold Attack for a chain and trigger the claw boost just before contact. The chain reaches maximum speed after about 3 seconds and can empty stamina in about 10. Starting from zero takes about 8 seconds to refill. Release earlier to keep the remainder.

Wind Spirit has 14 health from a human baseline of 20. Sprinting, cooked food and shields work normally. Hovering leaves you exposed to archers, so land behind cover. Enemies can still walk through a learned Wind Wall.

## Controls and timing

| Move guide | Trigger and result |
| --- | --- |
| ![](../../assets/forms/wind_dash.png){ width="24" height="24" } [Wind Dash](../../tutorials/wind-spirit/index.html?lang=en_us#wind_dash) | Press the primary key to rise. Aim and press it again while hovering. Rise about five blocks and hover for up to three seconds, then dash to the aimed landing point within sixteen blocks. Landing damage has a three-block radius. Twelve base damage, or eighteen against eligible enemy mobs. The twelve-second cooldown starts at the end. Waiting out the hover makes you descend without the active landing hit. Whitelisted targets are protected. |
| ![](../../assets/forms/wind_claws.png){ width="24" height="24" } [Gale Claws](../../tutorials/wind-spirit/index.html?lang=en_us#wind_claws) | Hold Attack. Release it to stop. Sweep in front of you with a small forward lunge. The interval ramps from about twenty ticks to seven after three seconds. Base damage is eight, with ordinary attack-charge scaling and sustained-attack decay. Claws consume stamina and last up to about ten seconds. Empty stamina takes about eight seconds to recover. Early release recovers from the remaining amount. Movement slows by up to forty-five percent. No stamina necklace or Perks are used. |
| ![](../../assets/forms/wind_claws.png){ width="24" height="24" } [Gale Empowerment](../../tutorials/wind-spirit/index.html?lang=en_us#claw_boost) | Press the secondary key immediately before a close hit. For half a second, unarmed or form-melee damage is multiplied by 1.5. Eligible enemy mobs take a further multiplier of two, for three in total. Cooldown is two seconds. Weapons do not gain this enhancement. Activate it close to the hit. Swinging does not extend the short window. |

## Resources, passives and spells

| Guide | Trigger and result |
| --- | --- |
| ![](../../assets/forms/wind_dash.png){ width="24" height="24" } [Landing Surge](../../tutorials/wind-spirit/index.html?lang=en_us#landing_surge) | Land after a significant fall without damaging a target during that airborne period. A fall of at least 1.5 blocks can release a landing surge for six damage and knockback in roughly three blocks, with a five-second internal cooldown. Unarmed, claw and projectile damage while airborne can prevent that landing surge. Whitelisted targets and targets behind walls are protected. |
| ![](../../assets/forms/wind_dash.png){ width="24" height="24" } [Wind Pressure](../../tutorials/wind-spirit/index.html?lang=en_us#wind_pressure) | A qualifying newly launched projectile is within eight blocks. Enemy projectile speed is multiplied by 0.7 once. Your own projectiles and those from protected, whitelisted owners are unaffected. Eligibility is checked during the first five ticks after launch. Old projectiles are not repeatedly slowed. |
| ![](../../assets/forms/wind_dash.png){ width="24" height="24" } [Mobile Casting](../../tutorials/wind-spirit/index.html?lang=en_us#mobile_casting) | Begin preparing a spell, then adjust your position by walking. Preparation allows thirty percent of normal walking speed, overriding the spell's usual immobilization or preparation movement restrictions. Before a protected release stage, sprinting, valid sneak-rushing or form skills interrupt the spell. During that stage those inputs are disabled while walking remains available. Locked targets or landing points still have the 1.5-times effective-range boundary. |
| ![](../../assets/forms/soul_teleport.png){ width="24" height="24" } [Space Affinity](../../tutorials/wind-spirit/index.html?lang=en_us#space_affinity) | Successfully cast a Space spell from an equipped spellbook. Space spell cooldown is multiplied by 0.9. A successful cast also refunds fifteen percent of its cost, reducing paid collapse in the current system. The refund happens on successful casting and needs no hit. Form dashes and claws are not book-cast Space spells. |
| ![](../../assets/forms/wind_dash.png){ width="24" height="24" } [Adjusted Ocelot Restrictions](../../tutorials/wind-spirit/index.html?lang=en_us#wind_traits) | Wind Spirit allows ordinary sprinting, cooked food and shields, and removes the upstream extra hunger, exhaustion, water slowdown and related restrictions. Acquisition remains text-only. Perks and accessories are skipped. |

## Learnable moves

| Move | Trigger and result |
| --- | --- |
| ![](../../assets/forms/wind_tornado.png){ width="24" height="24" } [Tornado](../../tutorials/wind-spirit/index.html?lang=en_us#wind_tornado) | With ground within 6 blocks below, press the primary key to cast and press again to disperse. Travels along the ground for 12 blocks in 3s. Pulls foes within a 3-block radius and 4-block height. Hits each once for 4 damage to players or 6 to mobs. Players feel half the pull. Withers and the Ender Dragon resist displacement. Climbs one block and disperses at high walls or deep drops. Pull increases by 50% inside your Wind Wall. Uses no claw stamina. Cooldown starts on dispersal and lasts 8s. |
| ![](../../assets/forms/wind_wall.png){ width="24" height="24" } [Wind Wall](../../tutorials/wind-spirit/index.html?lang=en_us#wind_wall) | Aim at visible ground within 16 blocks and press the secondary key. A miss costs no cooldown. Raise a ring 5 blocks in radius and 4 blocks high for 6s. Inside, you move 20% faster and enemies move 20% slower. Allies are unaffected. Speed effects do not stack. Everyone can cross the wall. Hostile projectiles bounce back only on contact with the sides. Friendly shots and attacks through the open top pass freely. Deals no damage and uses no claw stamina. The 12s cooldown starts when it fades. |

## Equipment and restrictions

Only the helmet slot accepts standard armor. [Equipment guide](../items/trinkets.md) · Wind Claw Bell.

## Beacon perks { #perks }

These SSC perks have form-specific effects. Check the beacon page for costs and prerequisites. A perk purchase does not unlock an evolution node.

| Perk | Effect in this form |
| --- | --- |
| Natural Armor I | Adds 4 armor points. |
| Natural Armor II | Replaces Natural Armor I, bringing the total bonus to 8 armor points. |
| Metabolic Adaptation I | Reduces hunger consumption by 15%, including claw, movement, mining and natural healing exhaustion, and direct skill food costs. Fractional food costs accumulate across uses. |
| Metabolic Adaptation II | Replaces Metabolic Adjustment I for a total hunger reduction of 25%. Applies to exhaustion and direct skill food costs. Fractional costs accumulate across uses. |
| Metabolic Overload | Press active skill key 3. Requires at least 8 hunger. Base cost 8, reduced by Metabolic Adjustment. Grants Absorption II and Speed I for 30s and Strength I for 15s. Cooldown. 15s. |
| Ambush | While sneaking with at least 1 hunger, native melee hits against enemies deal 6 extra base damage and spend 1 hunger on a successful hit, reduced by Metabolic Adjustment. Independent claws and Wind Dash do not trigger this effect. |
| Hungry Pounce | Successful native sneak-jump pounces restore 2 hunger. Independent claws and Wind Dash do not trigger this effect. |
