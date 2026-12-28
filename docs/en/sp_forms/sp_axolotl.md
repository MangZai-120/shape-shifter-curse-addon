# Abyssal Overlord · Axolotl SP

![](../../assets/forms/vortex_impact.png){ width="30" height="30" } **Pull first, release at close range**

The vortex pulls from 6 blocks out, but its final hit reaches only 3. Watch for walls, ledges and knockback resistance holding enemies in the outer ring before you release.

[Gameplay guide](../../tutorials/abyssal-overlord/index.html?lang=en_us) · [All forms](overview.md) · [Fluorescent Axolotl](sp_fluorescent.md) · [MCMod](https://www.mcmod.cn/item/920745.html)

深渊霸主 · `ssc_addon:axolotl_abyssal_overlord`

Default primary **Vortex Impact**, secondary **Play Dead**. Use the [Moonmarrow Memory Ring](skills.md#axolotl) to learn Tide Guard and Ebb Tide. Equip moves in the book out of combat. Controls below assume the default layout.

## How to unlock { #unlock }

As the SSC permanent Axolotl form (`shape-shifter-curse:axolotl_3`), hold Use with the [Moon Essence Cross](../items/evolution_items.md) for 1.6 seconds on a cursed moon night. Starting from [Upgrade Axolotl](upgrade_axolotl.md), finish every core node and select Abyssal Overlord at evolution level 50 before using the item under the same conditions.

**Put the cross away after evolving.** Using it at the wrong time with the correct branch consumes it. Using it again as Abyssal Overlord on a cursed moon night causes a lethal explosion.

This form is present in both the 8.1.1 release and public 8.2.0-dev.39 build. Values use 8.2.0-dev.92 defaults.

## In practice { #play }

Charge for up to 4 seconds, gaining 2 physical damage per half-second to a maximum of 16. A full charge costs up to 20% moisture. Cooldown is 15 seconds after release. Movable enemies are launched and slowed by Slowness III for 4 seconds. Charging halves your speed and prevents knockback.

Play Dead lasts 6 seconds, cuts damage taken by 60% and drops monster aggro within 64 blocks. Without the necklace, it restores 2.5 health every half-second up to 30. The 31-second timer leaves 25 seconds after a full use. Cancel early and the remaining cooldown resets to 25 seconds.

The coral necklace shifts a full Play Dead to about 10 direct healing while gradually raising total absorption to 40 points. Remaining skill absorption lasts 30 seconds after recovery, then falls by 2 points per second. Choose whether to prioritize missing health or a buffer against the next wave.

To make a water spear, carry no existing spear, put an ordinary arrow in your off hand and use an empty main hand on air. This spends one arrow and 15 moisture. Cooldown starts for 3.5 seconds when the spear disappears. Sneak and press the secondary slot on the ground for Water Burst, even after swapping that slot.

Direct rain restores 60 air units per second. Immersion or rain multiplies book disintegration gain by 0.85. Frost spells have a 0.95 cooldown multiplier. Healing catalysis applies to effective spell healing. Play Dead and passive recovery are separate.

[Water spear handling](../items/tools.md)

## Controls and timing

| Move guide | Trigger and result |
| --- | --- |
| ![](../../assets/forms/vortex_impact.png){ width="24" height="24" } [Vortex impact](../../tutorials/abyssal-overlord/index.html?lang=en_us#vortex) | Press the primary key. Press again to release early. Build up a stronger vortex. A full charge releases automatically. |
| ![](../../assets/forms/play_dead.png){ width="24" height="24" } [Play dead](../../tutorials/abyssal-overlord/index.html?lang=en_us#play_dead) | Press the secondary key without sneaking. Press again to end. Play dead to recover health and shed monster aggression. |
| ![](../../assets/forms/water_burst.png){ width="24" height="24" } [Water burst](../../tutorials/abyssal-overlord/index.html?lang=en_us#water_burst) | On the ground, sneak and press the physical secondary slot to launch upward. Swapping moves does not change this gesture. The Fountain Belt substitutes its own action. |
| ![](../../assets/forms/water_spear.png){ width="24" height="24" } [Create a water spear](../../tutorials/abyssal-overlord/index.html?lang=en_us#spear_craft) | Leave your main hand empty, hold arrows in your offhand and press Use while aiming into the air. Aiming at a chest or villager lets you interact with it first. Turn arrows and moisture into water spears. Prepare arrows first. Throw it after crafting. |

## Resources, passives and spells

| Guide | Trigger and result |
| --- | --- |
| ![](../../assets/forms/vortex_impact.png){ width="24" height="24" } [Vortex Protection](../../tutorials/abyssal-overlord/index.html?lang=en_us#vortex_protection) | Charging halves damage taken and prevents knockback. Hostile non-players actually caught in the pull cannot hurt the caster in range. Allies are not protected by this rule and pull-immune enemies can still attack. |
| ![](../../assets/forms/water_burst.png){ width="24" height="24" } [Rain Hydration](../../tutorials/abyssal-overlord/index.html?lang=en_us#rain_wetness) | Stand outdoors where rain reaches you. Recover moisture in rain, even while on land. A roof blocks this recovery. Watch your moisture meter to confirm the refill. |
| ![](../../assets/forms/play_dead.png){ width="24" height="24" } [Rapid Metabolism](../../tutorials/abyssal-overlord/index.html?lang=en_us#natural_regen) | Restore an extra 0.75 health every 2 seconds independently of ordinary hunger-based regeneration. |
| ![](../../assets/forms/water_burst.png){ width="24" height="24" } [Moisture Extinguish](../../tutorials/abyssal-overlord/index.html?lang=en_us#fire_extinguish) | Catch fire while retaining at least 10 moisture. Automatically spend 10 moisture to extinguish yourself. Leave the fire block first to avoid reigniting. Insufficient moisture prevents automatic extinguishing. |
| ![](../../assets/forms/vortex_guide.png){ width="24" height="24" } [Moisture-catalyzed healing](../../tutorials/abyssal-overlord/index.html?lang=en_us#water_healing) | Lunar Mend can use 10 extra moisture for 50% more healing. With insufficient moisture the ordinary heal still works. |
| ![](../../assets/forms/tidal_wave.png){ width="24" height="24" } [Tidal casting](../../tutorials/abyssal-overlord/index.html?lang=en_us#tidal_cost) | Use an equipped spellbook in water or rain. Book spells cost less collapse. Frost spells also gain cooldown affinity. The water discount ends when dry. Normal casting rules still apply. |

## Learnable moves

| Move | Trigger and result |
| --- | --- |
| ![](../../assets/forms/tide_guard.png){ width="24" height="24" } [Tide Guard](../../tutorials/abyssal-overlord/index.html?lang=en_us#tide_guard) | Tap the primary key to raise or lower a 3 by 2 block shield that follows your aim for up to 5s. Stops enemy strikes and projectiles crossing the front. Area effects lose 80% damage when the line from their origin crosses the shield. A single blast costs one block. Attacks from behind, inside or without a clear origin bypass it. Raising the shield cancels Vortex Impact with its full cooldown. Attacks and item use are locked until you lower it or activate another skill. Water Magic Efficiency lowers costs to 3 per second and 5 per block. The shield drops below one block of moisture. |
| ![](../../assets/forms/ebb_tide.png){ width="24" height="24" } [Ebb Tide](../../tutorials/abyssal-overlord/index.html?lang=en_us#ebb_tide) | Tap the secondary key to send a wave out from your position on land or underwater. A 3-block-high wave expands to a 6-block radius in 1s. Each foe takes 6 damage and Slowness II for 2s once. Knockback resistance reduces the 4-block push. Withers and the Ender Dragon cannot be pushed. The wave respects walls and allies and places no water. Costs 45 moisture, or 27 with Water Magic Efficiency. The 10s cooldown starts when the wave ends. |

## Equipment and restrictions

Cannot wear helmets. [Equipment guide](../items/trinkets.md) · Axolotl Humidifier, Active Coral Necklace.

## Beacon perks { #perks }

These SSC perks have form-specific effects. Check the beacon page for costs and prerequisites. A perk purchase does not unlock an evolution node.

| Perk | Effect in this form |
| --- | --- |
| Vegetation Gait | Normal ground walking retains a 30% speed penalty. On vegetation such as grass, mycelium, podzol and moss, the penalty is reduced to 15%. |
| Dryness Tolerance | At 120 moisture or more, the moisture-based maximum health bonus stays at 6 health (3 hearts). Lower moisture retains the original health penalties. |
| Moisture Return I | A normal critical hit dealing more than 7 actual damage to an enemy restores 15 moisture. Water spear and vortex hits do not automatically trigger it. |
| Moisture Return II | Replaces Moisture Return I. Qualifying critical hits restore 30 moisture below 150 moisture, or 15 otherwise. |
| Water Propulsion Efficiency | Retains water propulsion on land sprint jumps, reducing its moisture cost from 3 to 1. |
| Wave Riding Efficiency | Reduces ongoing land sprint moisture use from 1 every 14 ticks to 1 every 30 ticks (about 1.5 seconds). |
| Water Magic Efficiency | Wave attacks cost 6 moisture instead of 10. Enhanced Water Burst costs 12 instead of 20 (8 less), retaining the secondary skill key and 3s cooldown. Vortex charge costs 40% less. A default full charge costs 36 instead of 60, with unchanged damage, charge time and cooldown. Water spear costs are unchanged. Tide Guard costs 3 moisture per second and 5 per block. Ebb Tide costs 27. |
| Tidal Pull | Hold active skill key 3 to prepay 5 moisture (requires at least 20) and mark a creature within 20 blocks along your sightline. Release to pull it toward you and launch it upward with 5s Slow Falling. Base cooldown. 1s. |
