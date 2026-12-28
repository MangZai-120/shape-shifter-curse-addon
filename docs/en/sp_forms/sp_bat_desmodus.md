# Desmodus · Bat SP

![](../../assets/forms/blood_mist.png){ width="30" height="30" } **Use shade and choose where to leave the mist**

Build thirst in shade with melee hits or sound waves. Check enemy positions while misted. Let the mist expire to disengage, or press the primary move again after one second and complete the burst windup.

[Gameplay guide](../../tutorials/desmodus/index.html?lang=en_us) · [All forms](overview.md) · [Parasitic Fruit Bat](sp_bat_parasitic_fruit.md) · [MCMod](https://www.mcmod.cn/item/958817.html)

吸血蝙蝠 · `ssc_addon:bat_desmodus`

Default primary **Mist Form**, secondary **Sonic Wave**. Use the [Moonmarrow Memory Ring](skills.md#bat-desmodus) to learn Hunting Dive and Blood Orb. Equip moves in the book out of combat. Controls below assume the default layout.

## How to unlock { #unlock }

As the SSC permanent Bat form (`shape-shifter-curse:bat_3`), hold Use with the [Moon Essence Cross](../items/evolution_items.md) for 1.6 seconds on a cursed moon night. Starting from [Evolved Bat](upgrade_bat.md), finish every core node and select Desmodus at evolution level 50 before using the item under the same conditions.

**Put the cross away after evolving.** Using it at the wrong time with the correct branch consumes it. Using it again as Desmodus on a cursed moon night causes a lethal explosion.

8.1.1 supports direct evolution from the permanent SSC form. 8.2.0-dev.39 also supports the SSCA starting route listed here. Values use 8.2.0-dev.92 defaults.

## In practice { #play }

Below 25 thirst, damage taken falls by 15%. Between 25 and 49 there is neither that protection nor stage-based lifesteal. Lifesteal starts at 50 and the highest tier begins at 75. One hit near 25 can cost you the protection.

The garnet adds 50% to thirst from regular attacks, sound waves and mist bursts. Out-of-combat decay also accelerates by 50%, with an extra 1 lost per second. The ring boosts high-tier lifesteal but inflicts 1 magic damage each second at full health. Use cover when travelling by day.

## Controls and timing

| Move guide | Trigger and result |
| --- | --- |
| ![](../../assets/forms/blood_mist.png){ width="24" height="24" } [Mist Form](../../tutorials/desmodus/index.html?lang=en_us#mist) | Press the primary key to become mist. Hide your model and ignore damage other than the void for about 4.5 seconds. The ten-second cooldown begins when mist ends. Entering and maintaining mist costs no blood. Normal right-click interactions and Sonic Wave are blocked during mist. The void remains dangerous. |
| ![](../../assets/forms/blood_mist.png){ width="24" height="24" } [Condensed Burst](../../tutorials/desmodus/index.html?lang=en_us#mist_burst) | After one second in mist, press the primary key again. Charge for another second, end mist and damage unprotected targets within four blocks with knockback. Base damage is twelve, doubled to twenty-four against hostile non-player living targets by default. High-blood damage bonuses apply separately. Movement is halved while charging. Whitelisted and distant targets provide controls. The first three hits also grant twelve, six and three blood. Mist cooldown starts when the burst ends. |
| ![](../../assets/forms/sonic_wave.png){ width="24" height="24" } [Sonic Wave](../../tutorials/desmodus/index.html?lang=en_us#sonic) | Aim and press the secondary key. Send a cylinder eight blocks long and 3.5 blocks wide along your view. Base physical damage is six, or twelve against hostile non-player living targets by default. Apply three seconds of Nausea plus Deafness to players or Blindness to other living targets. Cooldown. Eight seconds. Whitelisted targets are protected. Sonic hits also grant blood. |

## Resources, passives and spells

| Guide | Trigger and result |
| --- | --- |
| ![](../../assets/forms/blood_mist.png){ width="24" height="24" } [Blood Gain and Decay](../../tutorials/desmodus/index.html?lang=en_us#blood_resource) | Land melee or skill hits, or kill living targets. Blood is capped at one hundred. Unprotected melee hits grant eight with a 0.3-second internal gate. Burst and sonic hits grant twelve, six and three for the first three targets. Kills grant fifteen. Decay starts twelve seconds after the last combat event. Four per second under cover, six in open daylight or two in open night. Simply remaining in combat does not generate blood every second. Burst and sonic damage also trigger the generic melee-type gain. A single target gives twenty total in the recorded default setup. |
| ![](../../assets/forms/blood_mist.png){ width="24" height="24" } [Blood Stages and Lifesteal](../../tutorials/desmodus/index.html?lang=en_us#blood_stages) | Attack or take damage at different blood levels. Below twenty-five blood, take fifteen percent less damage. At twenty-five to forty-nine, neither that reduction nor stage lifesteal applies. Fifty to seventy-four gives thirty percent lifesteal. At seventy-five or more, outgoing damage rises fifteen percent and lifesteal reaches 52.5 percent.  Hits also raise blood, so crossing a threshold can change the stage during a hit. No blood accessories are equipped. |
| ![](../../assets/forms/blood_mist.png){ width="24" height="24" } [High-blood Mist Aura](../../tutorials/desmodus/index.html?lang=en_us#blood_aura) | Enter mist with at least seventy-five blood. Each second, damage unprotected targets within two blocks for two, or four against hostile non-player living targets by default. Each successfully damaged target heals you for two health. The aura only operates in mist and excludes the high-blood fifteen percent outgoing bonus. Its fixed healing is separate from ordinary hit lifesteal. |
| ![](../../assets/forms/blood_mist.png){ width="24" height="24" } [Daylight Weakness](../../tutorials/desmodus/index.html?lang=en_us#sun_weak) | Stand under an unobstructed sky during daytime. Attack attribute falls twenty percent and movement speed attribute falls ten percent. Out-of-combat blood decay increases to six per second. Solid overhead cover removes these additional daylight penalties. Inherited ground movement and sun-related health behavior can still affect final attributes. This lesson covers the addon daylight modifiers. |
| ![](../../assets/forms/blood_mist.png){ width="24" height="24" } [Moonlit Excitement](../../tutorials/desmodus/index.html?lang=en_us#moon_buff) | Remain outside at night with the sky visible. Gain fifteen percent attack and five percent movement speed. Out-of-combat blood decay falls to two per second. Both nighttime and sky visibility are required. Indoor nighttime does not grant these outdoor attribute bonuses. |
| ![](../../assets/forms/blood_mist.png){ width="24" height="24" } [Iron Vulnerability](../../tutorials/desmodus/index.html?lang=en_us#iron_weak) | Take a hit from an attacker holding an iron weapon or tool. Take fifteen percent extra damage. Iron swords, axes, pickaxes, shovels and hoes qualify. The attacker holds a wooden sword or iron sword while the input damage and blood stage remain equal. Other mechanics such as low-blood reduction and armor can still affect final damage. |
| ![](../../assets/forms/sonic_wave.png){ width="24" height="24" } [Night Echolocation](../../tutorials/desmodus/index.html?lang=en_us#echolocation) | Automatically activates at night, including indoors. Every three seconds, living targets within twelve blocks glow for about one second. This is the form's native addon echo without the enhanced echolocation Perk. |
| ![](../../assets/forms/blood_mist.png){ width="24" height="24" } [Blood Casting](../../tutorials/desmodus/index.html?lang=en_us#blood_casting) | Begin a spellbook cast with at least fifteen blood. Pay fifteen blood at the start to reduce collapse growth for that cast by thirty-five percent. Insufficient blood still permits ordinary-cost casting. Payment happens once per cast and is not refunded on interruption. Native form skills do not inherit this blood cost. |
| ![](../../assets/forms/blood_mist.png){ width="24" height="24" } [Lunar Mend Affinity](../../tutorials/desmodus/index.html?lang=en_us#blood_mend) | Cast Lunar Mend. Lunar Mend healing is multiplied by 1.25 in Desmodus form. This bonus belongs specifically to Lunar Mend, rather than every healing source. |

## Learnable moves

| Move | Trigger and result |
| --- | --- |
| ![](../../assets/forms/bat_dive.png){ width="24" height="24" } [Hunting Dive](../../tutorials/desmodus/index.html?lang=en_us#bat_dive) | Tap the primary key to dive 8 blocks and latch onto the first enemy for 3s. Tap again to spring about 2 blocks toward the crosshair. Pulse every second within 3 blocks of the prey for 4 physical damage, or 6 to mobs. Gain 5 Blood per enemy hurt. Start from behind or at least 3 blocks higher to deal 20% more to the prey. Turn freely and avoid direct hits while attached. Area damage and ongoing effects still hurt. Attacks, items and new skills are disabled. Cooldown 10s after leaving or missing. |
| ![](../../assets/forms/blood_orb.png){ width="24" height="24" } [Blood Orb](../../tutorials/desmodus/index.html?lang=en_us#blood_orb) | With 50 Blood, tap the secondary key to slow to a halt over 0.65s. Aim while the growing orb drains 2 Blood per tick. It launches at 1.25s. Throw about 16 blocks on level ground. The orb bursts on an enemy or block for 14 magic damage, or 21 to mobs, within 4 unobstructed blocks. Blood obscures injured players for 2.5s. Ordinary mobs are blinded. Bosses take damage only. Hits do not interrupt charging. Hard crowd control cancels it and refunds the Blood spent. Resume movement from rest and start a 12s cooldown on launch. Allies do not detonate the orb. |

## Equipment and restrictions

Only the helmet slot accepts standard armor. [Equipment guide](../items/trinkets.md) · Blood Garnet, Bloodlust Ring.

## Beacon perks { #perks }

These SSC perks have form-specific effects. Check the beacon page for costs and prerequisites. A perk purchase does not unlock an evolution node.

| Perk | Effect in this form |
| --- | --- |
| Posture Adaptation I | Reduces the ground movement penalty from 20% to 12%. Does not remove the additional sunlight penalty. |
| Posture Adaptation II | Replaces rank I. Reduces the ground movement penalty to 6%, without stacking ranks. Does not remove the additional sunlight penalty. |
| Echolocation | Passively enhances nighttime sonar. Range 12 to 32 blocks, pulsing every 3 seconds with 3 seconds of glow. Enemies also receive Weakness I for 3 seconds. Whitelisted targets are exempt from Weakness. Works indoors at night. Adds no daytime activation and does not use skill key 2. |
| Wingbeat | While gliding, press skill key 3 to add 1.5 forward velocity at a direct cost of 1 food point (half a food icon). Requires at least 1 food point. Cooldown 2 seconds. Does not activate Mist Form or Sonic Wave. |
| Arrow Throw | Right-click while holding an arrow in your main hand to throw it at speed 3.0. Cooldown 1 second. Consumes one arrow outside Creative mode and preserves the arrow type and potion effects. |
| Sunlight Resistance I | In sunlight, grants +3 attack damage attribute while empty-handed or holding an item SSC does not classify as a weapon. Existing attack multipliers still apply. Does not reduce sunlight weakness, bloodthirst decay or the sunlight maximum-health penalty. |
| Sunlight Resistance II | Replaces rank I. Grants +6 attack damage attribute in total under the same sunlight and hand conditions. Existing attack multipliers still apply. Does not reduce sunlight weakness, bloodthirst decay or the sunlight maximum-health penalty. |
