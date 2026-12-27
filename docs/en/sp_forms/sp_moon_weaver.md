# Moon Weaver · Spider SP

![](../../assets/forms/moon_web.png){ width="30" height="30" } **Choose a snare or a bridge first**

Tap SSC Active Skill 3 to switch between attack and traversal. The selection survives form changes. Before crossing a ravine, check the icon and use traversal mode. Sneak and hold, or double-tap and hold without sneaking, to lay the bridge underfoot.

[Gameplay guide](../../tutorials/moon-weaver/index.html?lang=en_us) · [All forms](overview.md) · [Salticidae](sp_salticidae.md) · [MCMod](https://www.mcmod.cn/item/984311.html)

月织蛛 · `ssc_addon:spider_moon_weaver`

Default primary **Moonweaving**, secondary **Web Swing**. Use the [Moonmarrow Memory Ring](skills.md#moon-weaver) to learn Lunar Snare and Moonveil. Equip moves in the book out of combat. Controls below assume the default layout.

## How to unlock { #unlock }

As the SSC permanent Spider form (`shape-shifter-curse:spider_3`), hold Use with the [Moon Essence Cross](../items/evolution_items.md) for 1.6 seconds on a cursed moon night. Starting from [Evolved Spider](upgrade_spider.md), finish every core node and select Moon Weaver at evolution level 50 before using the item under the same conditions.

**Put the cross away after evolving.** Using it at the wrong time with the correct branch consumes it. Using it again as Moon Weaver on a cursed moon night causes a lethal explosion.

8.1.1 supports direct evolution from the permanent SSC form. 8.2.0-dev.39 also supports the SSCA starting route listed here. Values use 8.2.0-dev.91 defaults.

## In practice { #play }

Start with at least 6 silk mana. The windup spends it over time, with no extra 6-point opening charge. Bridges span 10, 14 or 18 blocks. Water and fire can destroy the membrane, so keep a swing anchor available over rivers.

A wall anchor lets you swing and reel in or out. Hitting a creature fixes the tether at 16 blocks and charges up to 8 more silk mana on contact. Check whether your crosshair is on the wall or a teammate.

## Controls and timing

| Move guide | Trigger and result |
| --- | --- |
| ![](../../assets/forms/moon_web.png){ width="24" height="24" } [Weaving Modes and Gestures](../../tutorials/moon-weaver/index.html?lang=en_us#web_mode) | Tap SSC Active Skill 3 to switch between traversal and attack. The mode survives form changes. In traversal mode, sneak and hold the primary move or double-tap and hold without sneaking for a flat bridge. A hold takes about 0.25 seconds. The double-tap window is about 0.3 seconds. Start with at least 6 silk mana. |
| ![](../../assets/forms/moon_web.png){ width="24" height="24" } [Three Attack Tiers](../../tutorials/moon-weaver/index.html?lang=en_us#web_shot) | Select Attack mode, hold the primary key, then release. Tier cues occur at twenty, forty and sixty ticks. Full charge can be held without further cost. Each charging tick costs 0.25 mana, totaling five, ten and fifteen at those thresholds. Release cooldowns are one, two and three seconds. Patch core radii are three, five and six blocks, with sparse outer splashes. Within eight blocks of impact, cocoon probability depends on distance, tier and existing Web Bound. Unsuccessful rolls apply five seconds of Web Bound. Direct hits also add two hundred, four hundred or six hundred entanglement ticks. Five hundred produces a full cocoon, so tier three directly guarantees it. Whitelisted targets are protected. Early release still uses tier one and does not necessarily cost exactly five mana. |
| ![](../../assets/forms/moon_web.png){ width="24" height="24" } [Flat Bridges and Bridge Bolts](../../tutorials/moon-weaver/index.html?lang=en_us#web_bridge) | In Bridge mode, sneak-hold the primary key and release. A normal hold fires a bridge bolt. The three flat-bridge tiers build ten, fourteen or eighteen blocks. A bridge bolt can build a silk ladder on impact. Addon bridge and ladder placement can replace existing membranes so an attack patch does not obstruct construction. Charging costs and tier cooldowns match Attack mode. Bridge blocks and thin membranes are different blocks. |
| ![](../../assets/forms/web_swing.png){ width="24" height="24" } [Swinging and Reeling](../../tutorials/moon-weaver/index.html?lang=en_us#web_swing) | Aim at a block and press the secondary key. Jump reels in, airborne sneak reels out, and movement keys steer. Reach is thirty-two blocks. The projectile costs one mana per two blocks flown. Extending the rope also costs one per two blocks. Reeling in and merely staying attached add no ongoing fee. Press again to detach. Ending or missing starts a five-second cooldown. At least one mana is needed to fire. Insufficient mana starts no cooldown. Excess distance or solid obstruction breaks silk. While attached, Jump reels in the line. |
| ![](../../assets/forms/moon_web.png){ width="24" height="24" } [Tethering Friends and Enemies](../../tutorials/moon-weaver/index.html?lang=en_us#web_tether) | Hit a living target with the secondary key projectile. Impact costs eight additional web mana, clamped at zero if insufficient. The rope is fixed at sixteen blocks and cannot extend. Soft pulling begins around twelve blocks and strengthens beyond sixteen. Nearby movement remains free. Friendly green and hostile blue outlines are visible only to the caster. Whitelisted allies can also be tethered. Against an unprotected non-player target you tether, deal fifteen percent more damage and take forty percent less damage from it. This extra modifier excludes players and protected targets. Press secondary again to detach. |
| ![](../../assets/forms/moon_web.png){ width="24" height="24" } [Silk Double Jump](../../tutorials/moon-weaver/index.html?lang=en_us#web_jump) | Release and press jump again after leaving the ground. Gain one extra jump per airtime. Landing restores it. Sprinting also adds forward momentum.  While swinging, Jump reels in the line. |

## Resources, passives and spells

| Guide | Trigger and result |
| --- | --- |
| ![](../../assets/forms/moon_web.png){ width="24" height="24" } [Web Affinity](../../tutorials/moon-weaver/index.html?lang=en_us#web_affinity) | Stand in or touch vanilla cobwebs or addon membranes. Gain twenty percent movement speed, one extra web mana per second, and twenty percent damage reduction. Extra mana stacks with inherited regeneration and pauses during universal spell charging. Inherited conditional modifiers also affect final speed, so cobweb and membrane totals can differ. |
| ![](../../assets/forms/venom_strike.png){ width="24" height="24" } [Moon Poison](../../tutorials/moon-weaver/index.html?lang=en_us#moon_poison) | Approach enemies already Web Bound or fully cocooned. Every three seconds, inspect trapped targets within roughly eight blocks and apply four seconds of Poison I, refreshed while trapped. Whitelisted targets are protected. The search uses an expanded block box. |
| ![](../../assets/forms/moon_web.png){ width="24" height="24" } [Cocoon Hunter](../../tutorials/moon-weaver/index.html?lang=en_us#cocoon_hunter) | Melee a fully cocooned target. Base melee damage rises fifteen percent. An unprotected non-player cocooned target takes another twenty-five percent, multiplying to 1.4375 for melee.  Protected targets exclude the extra NPC twenty-five percent. Restoring mana when hitting cocooned prey is inherited upstream behavior. |
| ![](../../assets/forms/moon_web.png){ width="24" height="24" } [Membrane Contact and Immunity](../../tutorials/moon-weaver/index.html?lang=en_us#web_membrane) | Let living targets touch a membrane. An affected target has horizontal motion scaled to 0.7, receives five seconds of Web Bound and destroys the touched membrane block. Web Bound additionally slows movement with Mining Fatigue and Weakness. Milk cannot clear it. Whitelisted targets, spider entities, Moon Weaver and the designated Allay forms are immune to contact. Protection uses the web owner. If the owner is unavailable, players and tamed pets are protected by default. Remaining status time counts down after leaving. |
| ![](../../assets/forms/moon_web.png){ width="24" height="24" } [Lifetime and Water](../../tutorials/moon-weaver/index.html?lang=en_us#web_lifetime) | Wait for actual membrane expiry, or place water against it. Each membrane expires independently after sixty to ninety seconds. Water removes it early with no item drops. Membranes are also flammable. Stale expiry tasks cannot remove it early. Deadlines survive saves. The lifetime scene stays empty without accelerating world time. |
| ![](../../assets/forms/moon_web.png){ width="24" height="24" } [Projectile Spell Weaving](../../tutorials/moon-weaver/index.html?lang=en_us#spell_weave) | Start a projectile spellbook cast with at least eight web mana. Pay eight web mana once per cast. A top-face ground impact leaves an approximately three-by-three membrane. A direct valid hit leaves no ground patch and has a fifteen percent chance to fully cocoon for fifteen seconds on NPCs or five on players. Each cast rolls once per target. Whitelisted targets are protected. Piercing direct hits disable later ground weaving, and walls receive no floor patch. Insufficient web mana permits an ordinary cast without the extra payment or effects. |
| ![](../../assets/forms/moon_web.png){ width="24" height="24" } [Lunar Affinity and Woven Moon](../../tutorials/moon-weaver/index.html?lang=en_us#lunar_affinity) | Hit an enemy with a Lunar-element spell. Deal fifteen percent more Lunar spell damage and restore two web mana on an eligible hit, subject to the common hit-refund interval. The separate eight-mana projectile-weaving payment still applies. Restoring two on hit does not make the cast free. Protected targets do not count as hostile hits. |

## Learnable moves

| Move | Trigger and result |
| --- | --- |
| ![](../../assets/forms/moon_snare.png){ width="24" height="24" } [Lunar Snare](../../tutorials/moon-weaver/index.html?lang=en_us#moon_snare) | Hold the primary key and left-click two visible surfaces within 20 blocks. Place the crescent anchor first. Span 2–16 blocks. Release to cancel an unfinished line. The first creature to touch the silk takes 4 physical damage and is pulled up to 8 blocks toward the first anchor in 0.4s. Another snare redirects the pull and hits again. Walls stop the pull. Fall damage applies. 12 web mana per line. Keep up to two for 30s each. Each charge returns in 8s. Break either anchor or block the line to disarm it. You, listed allies, your pets and summons, and bosses are safe. |
| ![](../../assets/forms/moon_curtain.png){ width="24" height="24" } [Moonveil](../../tutorials/moon-weaver/index.html?lang=en_us#moon_curtain) | Hold the secondary key and left-click two ground points or one wall face. Green means valid. Release to cancel an unfinished placement. Aim near your highlighted line and tap within 32 blocks, even through walls. On ground, stretch 1–10 blocks and weave upward 3 blocks. From a wall, extend outward up to 10 blocks and drape down 3. The veil lasts 8s. It slows by 60% on contact and for 5s after leaving, without damage or entanglement. 20 web mana per placement. Store for 30s. Charges return independently in 8s. A third veil replaces the oldest. Anchors are needed only before activation. You, listed allies, your pets and summons, and bosses are safe. |

## Equipment and restrictions

Only the helmet slot accepts standard armor. [Equipment guide](../items/trinkets.md) · Spider accessories and extra-arm tools still work.

## Beacon perks { #perks }

These SSC perks have form-specific effects. Check the beacon page for costs and prerequisites. A perk purchase does not unlock an evolution node.

| Perk | Effect in this form |
| --- | --- |
| Four-Legged Adaptation | Reduces the ground walking and sprinting speed penalty from 20% to 10%. Inactive in water. |
| Cocoon Digestion I | Raises the fluid cocoon drop chance from cocooned kills from 40% to 55%, retaining SSC's drop blacklist and kill ownership checks. |
| Cocoon Digestion II | Replaces rank I. Raises the fluid cocoon drop chance from cocooned kills to 65%, without stacking ranks. Retains SSC's drop blacklist and kill ownership checks. |
| Bridge Weaver | Enhances the primary skill's bridge mode, including flat bridges and bridge shots. Charge thresholds become 14/28/42 ticks (0.7/1.4/2.1 seconds), while cumulative tier costs remain 5/10/15 mana. Preserves cooldowns and early release behavior. Does not use the secondary key. Values shown use default configuration. |
| Perceptual Web | Touching or standing on cobwebs, bridge webs or web membranes reveals living targets within 32 blocks and refreshes 1 second of Strength II every 0.5 seconds. Existing Web Affinity remains independent. |
| Rapid Spinner | Enhances the primary skill's attack mode. Charge thresholds become 14/28/42 ticks (0.7/1.4/2.1 seconds), while cumulative tier costs remain 5/10/15 mana. Preserves cooldowns and early release behavior. Does not affect bridge mode or swinging. Values shown use default configuration. |
| Stabilized Web Bullet | Right-click one cobweb with another in your inventory to consume 2 cobwebs and 10 web mana, producing 1 original fully charged web projectile item usable in any form. |
| Silk Secretion I | Raises base web mana regeneration from 0.2 to 0.35 per second, stacking independently with Web Affinity's 1 mana per second. |
| Silk Secretion II | Replaces rank I. Raises base web mana regeneration to 0.5 per second without stacking ranks. Stacks independently with Web Affinity's 1 mana per second. |
