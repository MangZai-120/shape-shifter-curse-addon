# Crystal Sound · Allay SP

![](../../assets/forms/purify.png){ width="30" height="30" } **Read health colors before the group cast**

Check who is protected before purging a fight. Look for red and orange outlines to decide how many allies need help. If just one player is hurt, use the healing tool and save energy for a group cast.

[Gameplay guide](../../tutorials/crystal-sound/index.html?lang=en_us) · [All forms](overview.md) · [Spirit of the Fallen](sp_fallen_allay.md) · [MCMod](https://www.mcmod.cn/item/925139.html)

水晶之音 · `ssc_addon:allay_crystal_sound`

Default primary **Group Purify**, secondary **Group Heal**. Swap their order in the book. No extra moves are available through memory items for this form.

## How to unlock { #unlock }

As the SSC special Allay form (`shape-shifter-curse:allay_sp`), hold Use with the [Evolution Stone](../items/evolution_items.md) for 1.6 seconds at any time.

This form is present in both the 8.1.1 release and public 8.2.0-dev.39 build. Values use 8.2.0-dev.91 defaults.

## In practice { #play }

Purge removes your own positive effects as well. It interrupts most windups, but another Allay can finish a purge already in progress. Weakness and Slowness applied to hostile mobs after the purge remain.

The energy cap is 200. Group healing requires at least 100 and empties the meter on success. A portable beacon stops passive recovery. Switch it off and recharge through ranged hits, or make room for a safe 3-second heal.

When a spell removes health, injured allied players nearby share the healing. Full-health players, pets and summons do not take a share. Plan around a low health cap and slower mining in flight.

## Controls and timing

| Move guide | Trigger and result |
| --- | --- |
| ![](../../assets/forms/purify.png){ width="24" height="24" } [Group Purification](../../tutorials/crystal-sound/index.html?lang=en_us#purify) | Press the primary key to charge automatically for 1.5 seconds. First clear every existing buff and debuff from yourself and unprotected targets within 20 blocks, then apply Weakness II and Slowness I to hostile NPCs for 15 seconds. Success cooldown is 20 seconds. Also interrupt spells and active charges such as Group Heal, except other Allays’ Purification. Damage causes a 4-second failure cooldown. Pressing again cancels. Subsequent NPC debuffs remain, while continuous player cleansing is preserved. |
| ![](../../assets/forms/group_heal.png){ width="24" height="24" } [Group Heal](../../tutorials/crystal-sound/index.html?lang=en_us#group_heal) | With at least 100 energy, press the secondary key and charge for 3 seconds. On success, spend all energy and restore 75% of each eligible target’s maximum health within 20 blocks. Cooldown is 15 seconds. Also grant Resistance I for 10 seconds and absorption calculated from 50% maximum health for 30 seconds. Absorption rounds to 4-health units. A 20-health player receives 12, while a 10-health Crystal Sound receives 4. |
| ![](../../assets/forms/group_heal.png){ width="24" height="24" } [Totem Protection](../../tutorials/crystal-sound/index.html?lang=en_us#allay_totem) | Hold a Totem of Undying and press Use to activate it, then keep it in your inventory. A lethal hit to yourself or an eligible ally within 20 blocks consumes the active totem to prevent death. Activation has a 20-second interval, only one active totem may be carried, and leaving the owner’s inventory deactivates it. |
| ![](../../assets/forms/group_heal.png){ width="24" height="24" } [Portable Beacon](../../tutorials/crystal-sound/index.html?lang=en_us#portable_beacon) | Hold a beacon and press Use to toggle it. Keep the active beacon in your own inventory. Grant Haste II to yourself and eligible units within 20 blocks, spending 1 energy every 3 seconds. Automatic energy regeneration pauses while active. The beacon shuts down when energy runs out. Leaving your inventory also turns it off. Existing Haste can remain until its current duration expires. |
| ![](../../assets/forms/group_heal.png){ width="24" height="24" } [Healing Wand (Form Tool)](../../tutorials/crystal-sound/index.html?lang=en_us#allay_wand) | Select the automatically supplied first-slot wand, aim at an eligible ally within 20 blocks and press Use. Spend 12 energy to restore 8 health, with a 2.5-second cooldown. A clear line of sight and buff-whitelist eligibility are required. This is a supplied form tool, distinct from accessories and self-healing book spells. Use pauses energy regeneration for 3.5 seconds. |
| ![](../../assets/forms/group_heal.png){ width="24" height="24" } [Portable Jukebox (Form Tool)](../../tutorials/crystal-sound/index.html?lang=en_us#allay_portable_music) | In inventory, pick up a music disc and right-click the supplied second-slot jukebox. Use Sneak + Use to toggle it, or Use normally to switch mode. Consume a disc for 300 charge, up to 600. Active playback spends 1 each second. Eligible units within 20 blocks gain 10% movement speed and Haste I, or restore 1 health every 3 seconds with Resistance I and 4 absorption health. Activation starts in speed mode. Mode switching has a 1-second cooldown. This supplied tool is separate from inherited block-jukebox healing and accessories. |

## Resources, passives and spells

| Guide | Trigger and result |
| --- | --- |
| ![](../../assets/forms/group_heal.png){ width="24" height="24" } [Solo Blessing and Interruption](../../tutorials/crystal-sound/index.html?lang=en_us#solo_blessing) | Complete Group Heal with no other eligible player in range. Receive the same 75%-maximum-health heal and absorption, plus Strength II, Resistance II and 30% projectile damage for 20 seconds. Another eligible player prevents the solo bonus even at full health. A damage interruption instead grants Resistance I and Speed I for 10 seconds, with a 3-second failure cooldown, without spending all energy. |
| ![](../../assets/forms/group_heal.png){ width="24" height="24" } [Crystal Energy](../../tutorials/crystal-sound/index.html?lang=en_us#allay_energy) | Maximum energy is 200. Eligible regeneration restores 3 every 8 ticks. Purification, Group Heal completion and emergency food set a regeneration pause. An active portable beacon or a charging book spell also blocks automatic regeneration. |
| ![](../../assets/forms/group_heal.png){ width="24" height="24" } [Emergency Food](../../tutorials/crystal-sound/index.html?lang=en_us#allay_emergency) | Run out of hunger while carrying at least 50 energy. Automatically spend 50 energy to restore 1 hunger point. The condition is checked each second and pauses energy regeneration for 3.5 seconds after triggering. |
| ![](../../assets/forms/group_heal.png){ width="24" height="24" } [Crystal Protection](../../tutorials/crystal-sound/index.html?lang=en_us#allay_guard) | A normal individual hit is capped at 25% of the form’s maximum health. Maximum health is 10 in this setup, so the hit loses at most 2.5 health. Out-of-world and direct-kill damage bypass the cap. |
| ![](../../assets/forms/fluorescent_laser.png){ width="24" height="24" } [Ranged-hit Recovery](../../tutorials/crystal-sound/index.html?lang=en_us#allay_ranged) | Once every 3.5 seconds, a projectile hit restores 8% maximum energy and 1 health. At a 200-energy maximum, that is 16 energy. Distinguish 3-point natural regeneration from 16-point hit recovery. Existing upstream projectile bonuses and other hit healing are not presented as new effects. |
| ![](../../assets/forms/group_heal.png){ width="24" height="24" } [Health Perception](../../tutorials/crystal-sound/index.html?lang=en_us#allay_sight) | Above 80% is green. Above 40% through 80% is orange. 40% or less is red. The wall hides targets at full, 60% and 20% health, while actual target health remains visible. Color represents their current health percentage. |
| ![](../../assets/forms/group_heal.png){ width="24" height="24" } [Advanced-weapon Melee Penalty](../../tutorials/crystal-sound/index.html?lang=en_us#allay_melee) | A main-hand weapon above harvest level 1 multiplies melee damage by 0.5. This affects eligible weapons such as iron and diamond. It does not universally halve unarmed attacks. Existing diet and equipment restrictions remain. Morph-scaling food no longer adds a diet exemption, and creative-flight mining slowdown stacks multiplicatively. |
| ![](../../assets/forms/group_heal.png){ width="24" height="24" } [Trading Discount](../../tutorials/crystal-sound/index.html?lang=en_us#allay_trade) | Press Use on a villager to open its actual trading screen. The interaction grants a brief Hero of the Village II effect for the transaction discount. The interaction does not grant a permanent Hero effect. |
| ![](../../assets/forms/group_heal.png){ width="24" height="24" } [Damage-to-healing Link](../../tutorials/crystal-sound/index.html?lang=en_us#allay_relay) | Deal actual enemy health damage with a book spell while injured allied players are nearby. Share 25% of actual health lost among injured whitelisted players within 16 blocks, including yourself. Each receives at least 0.25 health per event, capped at maximum health. Full-health players take no share. Pets and summons do not participate. Real healing adds 15% of the paid disintegration cost once per whole cast. Self-damage, friendly damage, absorption and overkill do not count. |
| ![](../../assets/forms/group_heal.png){ width="24" height="24" } [Summoning Affinity](../../tutorials/crystal-sound/index.html?lang=en_us#crystal_summon_affinity) | Summoning effect level gains 1, capped at 5. A level 2 cast can summon two lunar spirits. Effect level and cost level follow their respective rules. |
| ![](../../assets/forms/group_heal.png){ width="24" height="24" } [Lunar Cooldown Affinity](../../tutorials/crystal-sound/index.html?lang=en_us#lunar_cooldown) | Lunar spell cooldown is multiplied by 0.9. This is separate from native Purification, Group Heal and totem activation cooldowns. |

## Equipment and restrictions

Cannot wear leggings or boots. [Equipment guide](../items/trinkets.md) · Healing Spell, Allay Jukebox.
