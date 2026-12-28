# Mancianima · Familiar Fox SP

![](../../assets/forms/contract_mark.png){ width="30" height="30" } **Read the mark before committing**

Move closer after marking. Wait 3 seconds at orange and press again to turn the mark red. Pursue a badly injured target with Soul Leap, or wait 3 more seconds and channel the mark for 2 seconds to refill mana. The two finishes award different bonuses.

[Gameplay guide](../../tutorials/mancianima/index.html?lang=en_us) · [All forms](overview.md) · [Spirit Realm Lord](sp_familiar_fox.md) · [MCMod](https://www.mcmod.cn/item/947197.html)

契灵 · `ssc_addon:familiar_fox_mancianima`

Default primary **Spirit Brand**, secondary **Soul Leap**. Use the [Evolution Memory Stone](skills.md#familiar-fox-mancianima) to learn Switch Places and Sunset. Equip moves in the book out of combat. Controls below assume the default layout.

## How to unlock { #unlock }

As the SSC permanent Familiar Fox form (`shape-shifter-curse:familiar_fox_3`), hold Use with the [Evolution Stone](../items/evolution_items.md) for 1.6 seconds at any time. Starting from [Upgrade Familiar](upgrade_familiar_fox.md), finish every core node and select Mancianima at evolution level 50 before using the item under the same conditions.

This form is present in both the 8.1.1 release and public 8.2.0-dev.39 build. Values use 8.2.0-dev.92 defaults.

## In practice { #play }

Stay within 24 blocks or the mark drops back to yellow. Red lasts 15 seconds. A green crosshair outline can obscure the mark, so aim slightly beside the target to check the color.

Ordinary Soul Leap has a 3.5-second cooldown and marked pursuit has its own 10-second timer. Pursuit starts from half the target’s missing health, capped at 37 for players and 74 for other creatures before damage modifiers. The pursuit itself must kill to reset skills and refill resistance and mana.

Check the merchants, guards and escape route before ringing a village bell. Leaving the area pauses the raid. Returning resumes it. Logging out or exceeding one game day ends the attempt. The one-day cooldown begins after success.

## Controls and timing

| Move guide | Trigger and result |
| --- | --- |
| ![](../../assets/forms/contract_mark.png){ width="24" height="24" } [Three-Stage Contract Mark](../../tutorials/mancianima/index.html?lang=en_us#contract_mark) | Aim and press the primary key. Press again when the stage is ready to turn it red, then press once more to channel damage. The initial mark costs 15 mana. Within 24 blocks it turns orange. After 3 seconds it can become red. Wait another 3 seconds to start a 2-second channel. Successful completion refills native mana. Each stage needs a fresh key press. Red lasts 15 seconds and falls back to yellow beyond 24 blocks. Initial marking has a default 5-second cooldown, with 15 seconds added after successful damage. A permanent stage-three familiar can use an Evolution Stone to become Mancianima. |
| ![](../../assets/forms/soul_teleport.png){ width="24" height="24" } [Two Soul Leap modes](../../tutorials/mancianima/index.html?lang=en_us#soul_teleport) | Press the secondary key in Raycast mode. In Platform mode, hold to preview and release to confirm. Default cost is 5 mana, maximum distance is 8 blocks and ordinary cooldown is 3.5 seconds. Platform mode shows a private purple landing preview. |
| ![](../../assets/forms/soul_teleport.png){ width="24" height="24" } [Red-Mark Pursuit and Kill Rewards](../../tutorials/mancianima/index.html?lang=en_us#red_execution) | Aim at your own valid red-marked target and press the secondary key. Spend 20 mana and channel for 1 second to leap behind the target. Damage is based on 50% of its missing health. A kill from this pursuit resets primary, secondary and link cooldowns, and refills resistance and mana. Default damage-calculation caps are 74 against NPCs and 37 against players, before further modifiers. The link has its own 10-second cooldown while ordinary teleport uses 3.5 seconds. Marking or an unrelated ordinary kill does not grant this pursuit reward. |
| ![](../../assets/forms/contract_mark.png){ width="24" height="24" } [Merchant Drain](../../tutorials/mancianima/index.html?lang=en_us#contract_drain) | With an empty main hand, hold Sneak and press Use on a villager or wandering trader. Default interval is 3 seconds. Each use restores 15 mana and 3 hunger and deals 6 base damage to an NPC target. Watch the real interaction, target health and resource changes. Whitelist protection applies. This is separate from ordinary trading and inherited familiar absorption. |
| ![](../../assets/forms/contract_mark.png){ width="24" height="24" } [Evoker Totem Exchange](../../tutorials/mancianima/index.html?lang=en_us#contract_evoker) | Hold a Nether Star and press Use on an evoker. Consume 1 Nether Star to receive 2 Totems of Undying. Rewards drop if the inventory is full. This is a form interaction. |
| ![](../../assets/forms/summon_vex.png){ width="24" height="24" } [Bell Assault](../../tutorials/mancianima/index.html?lang=en_us#bell_raid) | Ring a bell with villagers or merchants nearby. After 10 seconds of preparation, a raider force arrives and nearby iron golems pursue Mancianima. Clearing the marked merchant list drops 2 Emerald Blocks and 1 Totem of Undying. Watch preparation, remaining targets and actual rewards. Only successful completion starts the one-Minecraft-day cooldown. Leaving pauses the session. Returning resumes it. A day-long timeout or disconnect ends it. A second player supplies the arrival overview. |

## Resources, passives and spells

| Guide | Trigger and result |
| --- | --- |
| ![](../../assets/forms/play_dead.png){ width="24" height="24" } [Resistance Charges and Recovery](../../tutorials/mancianima/index.html?lang=en_us#contract_guard) | Start with two resistance charges. Each blocks one creature attack and protects for 4 ticks. Recover one charge every 15 seconds without taking damage. Environmental damage restarts the wait. Your own attacks do not. |
| ![](../../assets/forms/contract_mark.png){ width="24" height="24" } [Red-Mark Damage Modifiers](../../tutorials/mancianima/index.html?lang=en_us#contract_duel) | Mancianima deals 1.25 times damage to its own red-marked target. That target deals 0.75 times damage to Mancianima. The modifier requires a valid red mark. Other enemies do not receive this reduction. |
| ![](../../assets/forms/contract_mark.png){ width="24" height="24" } [Homing Projectile Spells](../../tutorials/mancianima/index.html?lang=en_us#homing) | Cast a projectile book spell with a visible enemy near the crosshair. Within the spell range and a 15-degree cone, choose a visible legal target closest to the crosshair centre. Pay 10 extra native mana for the projectile to follow it. A locked target with insufficient mana prevents casting. With no legal target, fire straight without the homing payment. Ordinary arrows do not gain this spell behaviour. Maximum travel distance still applies. |
| ![](../../assets/forms/contract_mark.png){ width="24" height="24" } [Mana and Nearby Raider Recovery](../../tutorials/mancianima/index.html?lang=en_us#mancianima_mana) | Native mana drives marks, Soul Leap and homing. Every 3 seconds, each raider within 10 blocks adds 1 mana, up to 5 per pulse. Natural regeneration, nearby-raider recovery and skill completion refills are separate sources. |
| ![](../../assets/forms/wind_claws.png){ width="24" height="24" } [Unarmed and Held-Item Melee](../../tutorials/mancianima/index.html?lang=en_us#contract_melee) | Unarmed attacks use fixed armor-bypassing base damage. 2 against players and 4 against NPCs by default. Held-item attacks multiply damage by 0.8. Use unmarked targets to avoid adding the separate red-mark damage bonus. |
| ![](../../assets/forms/contract_mark.png){ width="24" height="24" } [Ordinary Ranged-Weapon Penalty](../../tutorials/mancianima/index.html?lang=en_us#contract_projectiles) | Persistent projectiles from bows, crossbows and tridents multiply both launch speed and the damage parameter by 0.8. These are separate from homing spells. Actual arrow damage also depends on velocity and armor, so a 20% damage-parameter reduction does not imply exactly 20% less final health loss. |
| ![](../../assets/forms/contract_mark.png){ width="24" height="24" } [Additional Status Immunities](../../tutorials/mancianima/index.html?lang=en_us#contract_immunity) | Beyond upstream familiar immunities, Mancianima also blocks Slowness, Weakness, Mining Fatigue and several addon statuses. Perk exemptions are excluded. Immunity to a status does not mean immunity to every direct damage source associated with it. |
| ![](../../assets/forms/contract_mark.png){ width="24" height="24" } [32-Block Spirit Sight and Crosshair Outline](../../tutorials/mancianima/index.html?lang=en_us#contract_sight) | Nearby creatures within 32 blocks have a private outline. Crosshair targets turn green. Moving off them reveals the yellow, orange or red mark colour. This outline is private to the caster, so it is filmed in first person. Refer to the first lesson for mark stages. |
| ![](../../assets/forms/contract_mark.png){ width="24" height="24" } [Creature Neutrality and Raider Protection](../../tutorials/mancianima/index.html?lang=en_us#contract_neutral) | Approach an ordinary monster and then attack it. Also try a melee attack against a raider. Ordinary monsters do not initially acquire Mancianima. A successful attack provokes retaliation. Melee attacks cannot damage raider-faction creatures. Wardens and iron golems are exceptions to this initial neutrality. Neutrality is not damage immunity and does not guarantee every skill protects faction allies. Configure your whitelist correctly. |
| ![](../../assets/forms/contract_mark.png){ width="24" height="24" } [Villager and Trader Relations](../../tutorials/mancianima/index.html?lang=en_us#raider_relations) | Approach villagers and wandering traders and attempt ordinary trading. Merchants flee and receive a movement-speed modifier. Ordinary trading is refused. Fleeing uses actual pathfinding. Targets initially face Mancianima and then move on their own. Kill loot and crouching drain are separate interactions. |
| ![](../../assets/forms/contract_mark.png){ width="24" height="24" } [Merchant Loot](../../tutorials/mancianima/index.html?lang=en_us#contract_loot) | Kill a villager or wandering trader with trade offers and inspect the actual drops. Choose up to two sale stacks from its offers. Without usable trades, basic food drops instead. A separate 30% roll can add 1 to 3 emeralds. The profession and available trade offers determine possible sale items. |
| ![](../../assets/forms/fire_ring.png){ width="24" height="24" } [Familiar Spell Affinity](../../tutorials/mancianima/index.html?lang=en_us#familiar_affinity) | Book spells have a 0.85 base cost multiplier. Equipment, proficiency and rounding affect final disintegration. Native mana costs are separate. |

## Learnable moves

| Move | Trigger and result |
| --- | --- |
| ![](../../assets/forms/mancianima_swap.png){ width="24" height="24" } [Switch Places](skills.md#familiar-fox-mancianima) | Trade places with a target within 16 blocks for 10 mana. Both keep their facing. Players and allies qualify. Unsafe landings cancel the swap. Cooldown is 5 seconds. |
| ![](../../assets/forms/mancianima_sunset.png){ width="24" height="24" } [Sunset](skills.md#familiar-fox-mancianima) | Spend 20 mana to blind a player or clear a mob’s aggro within 32 blocks for up to 10 seconds. Hit from the 120° arc behind it for 200% extra spell damage. Cooldown is 20 seconds. |

## Equipment and restrictions

Cannot wear leggings or boots. [Equipment guide](../items/trinkets.md) · Binding Anklet.

## Beacon perks { #perks }

These SSC perks have form-specific effects. Check the beacon page for costs and prerequisites. A perk purchase does not unlock an evolution node.

| Perk | Effect in this form |
| --- | --- |
| Deflective Protection | While not blocking and above 5 mana, take 50% less projectile damage at a cost of 5 mana per hit. Mancianima resistance takes priority. Fully resisted hits cost no extra mana. |
| Returning Shield | Successfully block a projectile with a shield while sneaking to spend 5 mana and fire a small fireball at the attacker. Requires at least 5 mana. Hits canceled by Mancianima resistance do not count as shield blocks. |
| Reflexive Siphon 1 | Restore 2 mana whenever a single hit deals more than 0.1 actual health damage to an enemy. No additional cooldown. Fully blocked or absorbed hits and applying a mark alone grant no mana. |
| Reflexive Siphon 2 | Replaces Siphon I. Restore 4 mana per hit dealing more than 0.1 actual health damage to an enemy. Keeps the same damage checks and no additional cooldown. Does not stack with rank I. |
| Mana Capacity 1 | Increase player mana capacity by 25, raising Mancianima capacity from 100 to 125 without other bonuses. The initial 50 mana is the current amount, not the capacity. Mark and teleport costs are unchanged. |
| Mana Capacity 2 | Replaces Mana Capacity I. Increase player mana capacity by 50, for a capacity of 150 without other bonuses. Mark and teleport costs stay fixed. Execution rewards still restore mana to the actual maximum. |
| Permeable Mana Field 1 | Allow Speed, Haste and Invisibility at level I with their normal duration. Keep all other Mancianima immunities. No potion-duration penalty is added. |
| Permeable Mana Field 2 | Replaces Permeable Field I and additionally allows Strength, Water Breathing and Night Vision. All six effects are limited to level I with their normal duration. Other Mancianima immunities remain. |
| Potion Charms | Pick up paper in your inventory and right-click a glistering melon slice, fermented spider eye or spider eye. Spend 5 mana to craft a strong healing, harming or poison charm. Mancianima can fire the original charms, with a 1-second cooldown per type. |
