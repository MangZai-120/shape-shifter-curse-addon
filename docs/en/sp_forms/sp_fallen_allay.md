# Spirit of the Fallen · Allay SP

![](../../assets/forms/summon_vex.png){ width="30" height="30" } **Mark a target before summoning vexes**

Attack once to establish a combat mark, or wait for incoming projectiles and clear them with a scream. Then summon the two fallen vexes so they can find the enemy you are fighting.

[Gameplay guide](../../tutorials/fallen-spirit/index.html?lang=en_us) · [All forms](overview.md) · [Crystal Sound](sp_allay.md) · [MCMod](https://www.mcmod.cn/item/926014.html)

堕落之灵 · `ssc_addon:allay_spirit_of_the_fallen`

Default primary **Summon Vexes**, secondary **Shadow Scream**. Swap their order in the book. No extra moves are available through memory items for this form.

## How to unlock { #unlock }

As the SSC special Allay form (`shape-shifter-curse:allay_sp`), hold Use with the [Moon Essence Cross](../items/evolution_items.md) for 1.6 seconds on a cursed moon night.

**Put the cross away after evolving.** Using it at the wrong time with the correct branch consumes it. Using it again as Spirit of the Fallen on a cursed moon night causes a lethal explosion.

This form is present in both the 8.1.1 release and public 8.2.0-dev.39 build. Values use 8.2.0-dev.91 defaults.

## In practice { #play }

Losing sight of a vex does not free the summon. The 20-second cooldown starts after the last one disappears. Against a target marked by your scream, deal 1.25 times damage and take 0.75 times its damage. You and eligible summons also get a 1.5 multiplier against hostile non-players.

Bring another enemy within 5 blocks of the first and keep the line of sight clear for a curse chain. Applicable curse durations gain a 1.15 multiplier, turning 8 seconds into 9.2. Bring cooked meat. Villagers will retreat from you.

## Controls and timing

| Move guide | Trigger and result |
| --- | --- |
| ![](../../assets/forms/summon_vex.png){ width="24" height="24" } [Summon Vexes](../../tutorials/fallen-spirit/index.html?lang=en_us#vex) | Press the primary key to charge automatically for one second. Summon two owned Fallen Vexes. Summoning remains unavailable while they exist. The 20-second cooldown starts when the last one disappears. Vexes initially prefer glowing targets and skip their owner, owned pets, Vexes, raiders and protected targets. The lifetime indicator is 35 seconds. Actual completion follows entity removal. Damage during preparation causes a 10-second failure cooldown. |
| ![](../../assets/forms/shadow_scream.png){ width="24" height="24" } [Shadow Scream](../../tutorials/fallen-spirit/index.html?lang=en_us#scream) | Press the secondary key to charge automatically for one second. Reveal eligible targets within the 25-block area and remove projectiles. Players glow for 8 seconds. Eligible hostile NPCs glow for 16 seconds by default. Skip owned pets, owned Vexes, raiders and protected targets. Success cooldown is 20 seconds. Damage interruption gives a 5-second failure cooldown. Purification also interrupts preparation. |

## Resources, passives and spells

| Guide | Trigger and result |
| --- | --- |
| ![](../../assets/forms/shadow_scream.png){ width="24" height="24" } [Combat Mark](../../tutorials/fallen-spirit/index.html?lang=en_us#fallen_mark) | Deal a valid hit to an enemy or receive one from an enemy. The victim or attacker glows for 10 seconds, helping newly summoned Vexes choose that target first. Vexes retain a valid existing target. A new glowing enemy does not guarantee an immediate switch. Combat glow alone does not grant Scream-specific damage modifiers. |
| ![](../../assets/forms/wind_claws.png){ width="24" height="24" } [Shadow Blade](../../tutorials/fallen-spirit/index.html?lang=en_us#fallen_melee) | Attack while holding an eligible main-hand weapon above harvest level 1. Eligible weapons add 2 damage. An iron sword qualifies. A wooden sword does not. Humans and Spirit of the Fallen attack matching unarmoured targets with both weapons. |
| ![](../../assets/forms/wind_claws.png){ width="24" height="24" } [NPC Combat Enhancement](../../tutorials/fallen-spirit/index.html?lang=en_us#fallen_npc_damage) | Owner and eligible owned summons deal 1.5 times damage to hostile NPCs. During the owner’s Scream mark, owner damage gains another 1.25 multiplier and damage from that NPC to the owner is multiplied by 0.75. Scream modifiers require both the caster-owned Scream marker and active glow. Ordinary combat glow is insufficient. |
| ![](../../assets/forms/shadow_scream.png){ width="24" height="24" } [Curse Chain](../../tutorials/fallen-spirit/index.html?lang=en_us#fallen_chain) | Hit an eligible enemy with a direct curse such as Curse Mark. Apply the same effect to the nearest visible eligible additional enemy within 5 blocks of the original. At most one extra target is affected per whole cast, without recursive chaining. Only a successful chain adds 15% of the actual paid disintegration cost, once per cast. Existing original targets are excluded. Self-centred persistent areas do not trigger it. |
| ![](../../assets/forms/nightmare_fear.png){ width="24" height="24" } [Curse affinity](../../tutorials/fallen-spirit/index.html?lang=en_us#curse_affinity) | Applicable curses last 1.15 times as long. A level 1 Curse Mark increases from 8 to 9.2 seconds. |
| ![](../../assets/forms/summon_vex.png){ width="24" height="24" } [Cooked-meat Diet](../../tutorials/fallen-spirit/index.html?lang=en_us#fallen_food) | While hungry, try raw meat, plant food and cooked meat. Among ordinary foods, only cooked meats fit this form’s diet. Raw beef and carrots are rejected. Cooked beef is consumed and restores hunger. Items in the compatible diet-exemption tag keep their separate rules. |
| ![](../../assets/forms/red_fire_ring.png){ width="24" height="24" } [Flame Immunity](../../tutorials/fallen-spirit/index.html?lang=en_us#fallen_fire) | Damage identified as fire damage is prevented. Fire immunity does not prevent every environmental damage type. |
| ![](../../assets/forms/summon_vex.png){ width="24" height="24" } [Raider Faction](../../tutorials/fallen-spirit/index.html?lang=en_us#fallen_faction) | Raid-faction creatures treat you as an ally, and you cannot normally damage faction-protected creatures. Villagers flee. Obtain the form by using a Moon Marrow Cross Ring as an upstream Allay during a Cursed Moon night. Acquisition is text-only. |

## Equipment and restrictions

Cannot wear leggings or boots.
