# Golden Sandstorm · Anubis Wolf SP

![](../../assets/forms/wither_sand.png){ width="30" height="30" } **Time a three-brand detonation**

Apply the first brand to a group with Withering Sand. Follow up in melee against healthy targets. Detonating at three stacks triggers the passive burst first, then calculates the active hit from the remaining health.

[Gameplay guide](../../tutorials/golden-sandstorm/index.html?lang=en_us) · [All forms](overview.md) · [Netherjudge](sp_anubis_wolf.md) · [MCMod](https://www.mcmod.cn/item/942557.html)

金沙岚 · `ssc_addon:anubis_wolf_golden_sandstorm`

Default primary **Withering Sand**, secondary **Brand Detonation**. Use the [Evolution Memory Stone](skills.md#golden-sandstorm) to learn Quicksand and Sand Stride. Equip moves in the book out of combat. Controls below assume the default layout.

## How to unlock { #unlock }

As the SSC permanent Anubis Wolf form (`shape-shifter-curse:anubis_wolf_3`), hold Use with the [Evolution Stone](../items/evolution_items.md) for 1.6 seconds at any time. Starting from [Evolved Jackal](upgrade_anubis_wolf.md), finish every core node and select Golden Sandstorm at evolution level 50 before using the item under the same conditions.

8.1.1 supports direct evolution from the permanent SSC form. 8.2.0-dev.39 also supports the SSCA starting route listed here. Values use 8.2.0-dev.92 defaults.

## In practice { #play }

The active detonation deals 20% of each eligible target’s current health, bounded between 1 and 20. A successful cast heals 20% of your missing health once. A green mark lasts 10 seconds and prevents new stacks for the first 5.

Melee can leave a brand on a protected target. Detonation skips that target and leaves the mark intact. With no valid target, there is no cooldown or heal. Ordinary hunger healing and Regeneration potions cannot replace this recovery.

## Controls and timing

| Move guide | Trigger and result |
| --- | --- |
| ![](../../assets/forms/wither_sand.png){ width="24" height="24" } [Withering Sand](../../tutorials/golden-sandstorm/index.html?lang=en_us#sandstorm) | Press the primary key while not sneaking and complete the charge. Charge for one second at fifty percent slower movement. Eligible unprotected targets within fifteen blocks receive three seconds of Sand Blindness and one erosion layer. Successful release starts a twenty-six-second cooldown. Losing health during charging interrupts the cast and starts a seven-second cooldown. No Perks add layers. |
| ![](../../assets/forms/brand_detonation.png){ width="24" height="24" } [Detonate Marks](../../tutorials/golden-sandstorm/index.html?lang=en_us#brand_detonate) | Press the secondary key while not sneaking to settle existing non-green marks. Each eligible target takes twenty percent of current health, capped at twenty and floored at one. A three-layer target first takes a passive burst, then detonation is calculated from remaining health. Success has a ten-second cooldown and heals twenty percent of your missing health once. No eligible unprotected marks means no cooldown or healing.  Melee can still mark protected targets. Manual detonation skips them and preserves their existing marks. No damage-cap ring or spreading prism is equipped. |

## Resources, passives and spells

| Guide | Trigger and result |
| --- | --- |
| ![](../../assets/forms/contract_mark.png){ width="24" height="24" } [Erosion Layers and Colours](../../tutorials/golden-sandstorm/index.html?lang=en_us#erosion_mark) | Land melee hits, Withering Sand or qualifying spell hits. Up to three layers last ten seconds, with repeated hits able to refresh the duration. Under the default form-casting settings, melee, sandstorm and spell layers share a roughly two-second gate per target. Yellow, orange and red indicate one, two and three layers. The stacking interval can block the next hit from adding a layer. Whitelisting does not prevent direct melee layers. |
| ![](../../assets/forms/brand_detonation.png){ width="24" height="24" } [Full-layer Passive Burst](../../tutorials/golden-sandstorm/index.html?lang=en_us#erosion_burst) | Hit a target already carrying three layers after the shared gate allows another application. Trigger extra damage equal to twenty percent of current health, capped at twenty and floored at one, and heal ten percent of your maximum health. Layers clear and the target turns green. Green lasts ten seconds. The first five seconds block new layers, after which stacking can restart. |
| ![](../../assets/forms/wither_sand.png){ width="24" height="24" } [Dedicated Recovery and Hunger Healing](../../tutorials/golden-sandstorm/index.html?lang=en_us#sand_recovery) | Recover through resting, your own attributed Wither ticks or direct kills. Hunger-based natural healing is disabled. Resting restores one health every ten seconds outside combat or six seconds in combat. Each attributed Wither damage tick heals one. Direct player kills heal four and nether wolf kills can heal three. Combat includes recent attacks or damage and nearby combat counterparts. It does not use the old guide's fixed five-second exit rule. |
| ![](../../assets/forms/wither_sand.png){ width="24" height="24" } [Counter Burst](../../tutorials/golden-sandstorm/index.html?lang=en_us#sand_counter) | Automatically triggers on a qualifying incoming attack. Push unprotected living targets outward within four blocks, add a slight upward lift and apply Wither I for five seconds. Internal cooldown is fifteen seconds. The cooldown starts even if nothing is hit. Another hit during cooldown does not refresh the counter. Whitelisted and out-of-range targets provide controls. Its attributed Wither ticks can also trigger dedicated recovery. |
| ![](../../assets/forms/wither_sand.png){ width="24" height="24" } [Wither and Sand Adaptation](../../tutorials/golden-sandstorm/index.html?lang=en_us#sand_immunity) | Attempt to apply Wither, Blindness and Sand Blindness. Golden Sandstorm additionally blocks Wither, Blindness and Sand Blindness while retaining the inherited Regeneration immunity. Regeneration refers to the status effect. Dedicated resting, burst and kill healing still work. Unchanged undead potion reversal is not filmed again. |
| ![](../../assets/forms/wither_sand.png){ width="24" height="24" } [Fire Affinity and Wildfire Refund](../../tutorials/golden-sandstorm/index.html?lang=en_us#golden_fire_affinity) | Hit with a spellbook Fire spell, including a target already burning before impact. Fire damage is multiplied by 1.15. Hitting an already-burning target refunds twenty percent of the cast cost. A Fire kill refunds fifty percent. Per-cast budgets and duplicate-settlement windows limit refunds. Refunds reduce paid collapse. They do not make spells free or shorten form-skill cooldowns. |
| ![](../../assets/forms/wither_sand.png){ width="24" height="24" } [Spell Erosion Marks](../../tutorials/golden-sandstorm/index.html?lang=en_us#sand_spell_brand) | Directly hit or successfully apply a harmful effect with a spellbook spell. One cast can contribute at most one erosion application per target. Targets are tracked independently. Different casts still share the target's two-second layer gate with melee and Withering Sand. A real Ice Barrage contributes one layer despite multiple hits, followed by Fire Bolt from another book slot to add a second. |
| ![](../../assets/forms/wither_sand.png){ width="24" height="24" } [Husk and Jackal Neutrality](../../tutorials/golden-sandstorm/index.html?lang=en_us#sand_neutral) | Remain unprovoked around husks or qualifying transformative jackals. Neutrality covers husks and qualifying jackals rather than all undead. Ordinary zombies can still naturally acquire you as a target. Stopping provocation and leaving sight still requires a recovery period. Stopping attacks does not immediately erase aggro. |

## Learnable moves

| Move | Trigger and result |
| --- | --- |
| ![](../../assets/forms/quicksand.png){ width="24" height="24" } [Quicksand](../../tutorials/golden-sandstorm/index.html?lang=en_us#quicksand) | Tap the primary key to surround yourself with quicksand in a 5-block radius. Tap again to end it, even while travelling underground. Grounded enemies move 30% slower. With 0–3 of your brands on entry, they take 2, 1.5, 1 or 0.5 seconds to sink. Roots stop walking and jumping for 1.5s. Enemies can still attack and use movement skills. The slow ends on exit. Progress pauses for up to 1s. Each field roots each enemy once. Closing it preserves roots already applied. Lasts 8s, followed by a 14s cooldown. |
| ![](../../assets/forms/sand_stride.png){ width="24" height="24" } [Sand Stride](../../tutorials/golden-sandstorm/index.html?lang=en_us#sand_stride) | Tap the secondary key on solid ground to turn to sand. Use movement keys to steer and tap again to emerge early. Only early emergence drives spikes 2 blocks upward in a 1-block radius, dealing 6 extra physical damage. Travel 7 blocks/s or 10 on sand, red sand or soul sand. Cross one-block steps or thin walls with a safe exit. Deal 6 damage plus 2 per active brand of yours. Deals 1.5× damage to mobs. Each enemy can take one pass hit and one exit hit. Neither changes brands. Melee and ordinary projectiles miss. Area and ongoing damage still apply. Lasts 5s with a 12s cooldown after emerging. |

## Equipment and restrictions

Cannot wear leggings or boots. [Equipment guide](../items/trinkets.md) · Erosion Sand Prism, Withered Sand Ring.

## Beacon perks { #perks }

These SSC perks have form-specific effects. Check the beacon page for costs and prerequisites. A perk purchase does not unlock an evolution node.

| Perk | Effect in this form |
| --- | --- |
| Sandstorm Response I | Reduces Wither Sand's successful-release cooldown by 3 seconds (26 to 23 by default). Its interruption cooldown is unchanged. |
| Sandstorm Response II | Replaces rank I. Reduces Wither Sand's successful-release cooldown by 6 seconds in total (26 to 20 by default). Does not stack with rank I or reduce interruption cooldown. |
| Erosion Amplification | Increases the health-damage ratio and cap of passive brand bursts and active detonations by 25%. Normally 20% to 25%, cap 20 to 25. Withered Sand Ring cap 26 to 32.5. Accessory splash is not amplified a second time. |
| Brand Excitation | Passive. Each eligible Wither Sand hit adds 2 brand stacks, still capped at 3. Preserves green protection and stacking intervals, without an extra burst from the bonus stack. Normal melee and accessory splash stack gains are unchanged. |
| Dry Sand Vitality I | Permanently grants 2 maximum health while in this form. Does not grant an immediate heal. |
| Dry Sand Vitality II | Replaces rank I. Grants 4 maximum health in total while in this form. Does not stack with rank I or grant an immediate heal. |
| Brand Recall | Skill key 3, standing or sneaking. Consumes your eligible non-green brands in the current dimension, healing 2% maximum health per stack, up to 20% per cast. Does not trigger bursts, splash or detonation healing. Cooldown 10 seconds. No cooldown without an eligible brand. |
| Undead Discernment | Removes the damage penalty against undead. Hits with at least 4 raw damage no longer lose 3 base damage. |
