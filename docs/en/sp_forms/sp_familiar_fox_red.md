# Red · Story form

![](../../assets/forms/red_fire_ring.png){ width="30" height="30" } **Piercing fireballs and quick potions**

Line up approaching enemies for the first 12 blocks of the fireball, then turn on the ring when they close in. Step away before drinking from the potion bag. The drink still takes time.

[Gameplay guide](../../tutorials/red/index.html?lang=en_us) · [All forms](overview.md) · [MCMod](https://www.mcmod.cn/item/953996.html)

红 · `ssc_addon:familiar_fox_red`

Default primary **Flame Ring**, secondary **Foxfire Ball**. Use the [Moonmarrow Memory Ring](skills.md#familiar-fox) to learn Soul Lantern and Guardian Foxfire. Equip moves in the book out of combat. Controls below assume the default layout.

## How to unlock { #unlock }

**Timed transformation** A permanent SSC Familiar Fox has a default 5% chance to become Red when using the Moon Essence Cross on a cursed moon night. [Spirit Realm Lord](sp_familiar_fox.md) gets another 5% check once per cursed moon. Both last 12,000 ticks, about 10 minutes, then revert to Spirit Realm Lord.

**Permanent story path** Collect Chapters 1–8 and the epilogue of [Moon Scar](../lore/story_collection.md) plus [Familiar Research Record FF-E-013](../lore/familiar_research.md). These ten books unlock Power of the Moon Scar. As Spirit Realm Lord, sleep uninterrupted for 100 ticks (5 seconds) on a cursed moon night to wake as Red without a timer.

Story Red can revert with the Moon Essence Cross at any time without consuming it. For timed Red, wait for expiry.

This form is present in both the 8.1.1 release and public 8.2.0-dev.39 build. Values use 8.2.0-dev.91 defaults.

## In practice { #play }

Red starts at 100 of 120 mana and recovers 1.5 every half-second when regeneration is active. The first defense threshold is 50. At 96, total damage reduction reaches 60%. Penalties begin below 10 and worsen below 5. Red has 4 less maximum health than a human.

The ordinary ring starts at 99 mana and requires 16 to keep going. With the Blue Fire Amulet, start at 119 and pay 2.7 every 4 ticks. The ring reaches 3.6 blocks, deals 8 base damage about every 16 ticks, applies 3 seconds of foxfire and has a 28-second cooldown.

Put your most useful potion in the leftmost bag slot. Red reserves hotbar slot nine for the bag. When the form ends, the bag vanishes and drops the contents. Move away from lava, the void and other players before a timed transformation expires.

## Controls and timing

| Move guide | Trigger and result |
| --- | --- |
| ![](../../assets/forms/red_fire_ring.png){ width="24" height="24" } [Normal Fire Ring](../../tutorials/red/index.html?lang=en_us#red_ring) | With at least 99 mana, press the primary key to activate. Press again to close. Burn enemies within 6 blocks. By default, spend 1.5 mana every 0.2 seconds and deal 5 base damage every 0.8 seconds, applying 4 seconds of foxfire. Non-player targets take a further 1.5 multiplier. |
| ![](../../assets/forms/red_fire_breath.png){ width="24" height="24" } [Foxfire Fireball](../../tutorials/red/index.html?lang=en_us#red_fireball) | Aim at enemies and press the secondary key. Spend 20 mana to launch a fireball. It pierces creatures within the first 12 blocks, then slows down and explodes on a creature or wall. Direct contacts also create waist-height chain rings. Default cooldown is 5 seconds. Base pierce, blast and chain damage are 8 magic, 6 physical and 4 physical, with a further 1.5 multiplier against non-player targets. Chains reach 2 blocks without chaining again. Walls block blast damage. |
| ![](../../assets/forms/fire_spark.png){ width="24" height="24" } [Mana Absorption](../../tutorials/red/index.html?lang=en_us#familiar_absorb) | Hold Sneak and press Use on a creature. Drain a creature to replenish native Mana and hunger. The amount depends on your form, target type and unlocked talents. The target takes damage and absorption enters cooldown. Rewards vary by creature. |
| ![](../../assets/forms/fire_spark.png){ width="24" height="24" } [Dedicated Potion Bag](../../tutorials/red/index.html?lang=en_us#red_potion_bag) | The ninth hotbar slot gains a potion bag. Hold Sneak and press Use to open it. Use normally to consume the quick-slot potion. Place a potion in the leftmost quick slot for direct drinking or throwing. Ordinary throws have a 5-second interval. Drinking takes 37 ticks, about 1.85 seconds. The real inventory is opened and filled before drinking. Leaving Red removes the bag and drops its remaining contents. |

## Resources, passives and spells

| Guide | Trigger and result |
| --- | --- |
| ![](../../assets/forms/fire_spark.png){ width="24" height="24" } [Empower on a kill](../../tutorials/red/index.html?lang=en_us#kill_empower) | Get a kill with a normal fire ring or secondary skill. Empower your next primary or secondary skill with a free use. It does not grant one free use of each. |
| ![](../../assets/forms/blue_fire_ring.png){ width="24" height="24" } [Soul harvest](../../tutorials/red/index.html?lang=en_us#familiar_reap) | Reap 10 mana from a kill. An active ring adds 5 mana and 3 health. |
| ![](../../assets/forms/fire_spark.png){ width="24" height="24" } [Mana Capacity and Recovery](../../tutorials/red/index.html?lang=en_us#red_mana_regen) | The addon adds 20 maximum mana. Once spending stops and the recovery pause ends, Red naturally restores 1.5 mana every half-second. Relevant skills reset a recovery pause of about 6 seconds. Absorption and kill rewards are separate recovery sources. |
| ![](../../assets/forms/blue_fire_ring.png){ width="24" height="24" } [Mana protection](../../tutorials/red/index.html?lang=en_us#familiar_shield) | Keep your mana above the protection threshold. Reduce incoming damage while mana remains high. |
| ![](../../assets/forms/fire_spark.png){ width="24" height="24" } [Low-mana weakness](../../tutorials/red/index.html?lang=en_us#mana_starvation) | At low mana, attacking, moving and mining weaken. Very low mana is more dangerous. |
| ![](../../assets/forms/blue_fire_ring.png){ width="24" height="24" } [Spirit Immunity](../../tutorials/red/index.html?lang=en_us#familiar_immunity) | Immunity extends beyond the original form to Slowness, Weakness, Mining Fatigue and other effects. |
| ![](../../assets/forms/contract_mark.png){ width="24" height="24" } [Spirit Sight](../../tutorials/red/index.html?lang=en_us#familiar_spirit_sight) | Look at nearby creatures, including those behind a wall. Spirit sight expands from the original 15 blocks to 20 and reveals outlines through walls. Turn to check creatures concealed by terrain within range. |
| ![](../../assets/forms/contract_mark.png){ width="24" height="24" } [Hidden Presence](../../tutorials/red/index.html?lang=en_us#familiar_hidden_aura) | Approach a monster from a distance without attacking it. Monsters detect you from 33% less distance, letting you approach more closely. This does not immediately erase a monster's existing target. |
| ![](../../assets/forms/fire_rocket.png){ width="24" height="24" } [Mana-accelerated casting](../../tutorials/red/index.html?lang=en_us#familiar_acceleration) | Start a spell with enough native mana. Spend mana to shorten preparation, with slightly more collapse. The locked release phase keeps its speed. Low mana gives normal preparation. |
| ![](../../assets/forms/fire_ring.png){ width="24" height="24" } [Familiar Spell Affinity](../../tutorials/red/index.html?lang=en_us#familiar_affinity) | Book spells have a 0.85 base cost multiplier. Equipment, proficiency and rounding affect final disintegration. Native mana costs are separate. |
| ![](../../assets/forms/red_fire_ring.png){ width="24" height="24" } [Maximum Health Adjustment](../../tutorials/red/index.html?lang=en_us#red_health) | With a 20-health human baseline, Red has 16 maximum health. |
| ![](../../assets/forms/red_fire_breath.png){ width="24" height="24" } [Faster Hand-Thrown Potions](../../tutorials/red/index.html?lang=en_us#red_potion_throw) | Hand-thrown potion launch speed increases by 50%. This is a launch-speed bonus. Landing position also depends on gravity and release height. The potion bag uses a separate throw path. |
| ![](../../assets/forms/fire_spark.png){ width="24" height="24" } [Reduced Food Benefits](../../tutorials/red/index.html?lang=en_us#red_food) | Red reduces ordinary food and saturation gains by 80%, a stricter limit than the upstream stage-three familiar. Integer hunger values can round. Absorption grants hunger separately, providing another source alongside ordinary food. |

## Learnable moves

| Move | Trigger and result |
| --- | --- |
| ![](../../assets/forms/soul_lantern.png){ width="24" height="24" } [Soul Lantern](skills.md#familiar-fox) | Place a lantern on ground within 16 blocks for 12 mana. It draws nearby combat mobs within 12 blocks for up to 15 seconds. Purge can dispel it. Cooldown starts for 12 seconds when it goes out. |
| ![](../../assets/forms/guardian_foxfire.png){ width="24" height="24" } [Guardian Foxfire](skills.md#familiar-fox) | Spend 18 mana to summon three flames. Aim within 30° of a target and tap or hold to fire homing shots for 4 magic damage each. The last shot starts an 8-second cooldown. |

## Equipment and restrictions

Cannot wear leggings or boots. [Equipment guide](../items/trinkets.md) · Blue Fire Amulet, Dramatic Bell, Potion Bag.

## Beacon perks { #perks }

These SSC perks have form-specific effects. Check the beacon page for costs and prerequisites. A perk purchase does not unlock an evolution node.

| Perk | Effect in this form |
| --- | --- |
| Deflective Protection | While not blocking and above 5 mana, take 50% less projectile damage at a cost of 5 mana per hit. This stacks with the Red familiar's protection at 50 or more mana. |
| Returning Shield | Successfully block a projectile with a shield while sneaking to spend 5 mana and fire a small fireball at the attacker. Requires at least 5 mana. |
| Reflexive Siphon 1 | Restore 2 mana whenever a single hit deals more than 0.1 actual health damage to an enemy. No additional cooldown. Hits fully stopped by shields or absorption do not restore mana. |
| Reflexive Siphon 2 | Replaces Siphon I. Restore 4 mana for each hit dealing more than 0.1 actual health damage to an enemy. Keeps the same damage checks and no additional cooldown. Does not stack with rank I. |
| Mana Capacity 1 | Increase player mana capacity by 25, raising the Red familiar's capacity from 120 to 145 without other bonuses. Existing skill thresholds are unchanged. |
| Mana Capacity 2 | Replaces Mana Capacity I. Increase player mana capacity by 50, for a capacity of 170 without other bonuses. Existing skill thresholds are unchanged. |
| Permeable Mana Field 1 | Allow Speed, Haste and Invisibility. These effects are limited to level I with their normal duration preserved. All other immunities remain. |
| Permeable Mana Field 2 | Replaces Permeable Field I and additionally allows Strength, Water Breathing and Night Vision. All six effects are limited to level I with their normal duration preserved. All other immunities remain. |
| Potion Charms | Pick up paper in your inventory and right-click a glistering melon slice, fermented spider eye or spider eye. Spend 5 mana to craft a strong healing, harming or poison charm. Red familiars can right-click to fire each charm, with a 1-second cooldown per charm type. |
