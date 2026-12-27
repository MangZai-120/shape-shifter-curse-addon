# Salticidae · Spider SP

![](../../assets/forms/jump_kill.png){ width="30" height="30" } **Leave a clear path back to the anchor**

Red outlines indicate candidates. Release the leap when the target turns green. Check for corners and solid walls behind you. After landing, pull back along the safety line or spend it to empower the venom dash.

[Gameplay guide](../../tutorials/salticidae/index.html?lang=en_us) · [All forms](overview.md) · [Moon Weaver](sp_moon_weaver.md) · [MCMod](https://www.mcmod.cn/item/984312.html)

跳蛛 · `ssc_addon:spider_salticidae`

Default primary **Pounce**, secondary **Venom Strike**. Use the [Evolution Memory Stone](skills.md#salticidae) to learn Vaulting Stomp and Fang Volley. Equip moves in the book out of combat. Controls below assume the default layout.

## How to unlock { #unlock }

As the SSC permanent Spider form (`shape-shifter-curse:spider_3`), hold Use with the [Evolution Stone](../items/evolution_items.md) for 1.6 seconds at any time. Starting from [Evolved Spider](upgrade_spider.md), finish every core node and select Salticidae at evolution level 50 before using the item under the same conditions.

8.1.1 supports direct evolution from the permanent SSC form. 8.2.0-dev.39 also supports the SSCA starting route listed here. Values use 8.2.0-dev.91 defaults.

## In practice { #play }

The 8-second return window starts when the leap ends and works during its cooldown. The line breaks beyond 48 blocks from the anchor, including vertical distance. Spending it on a dash leaves no return trip, so choose a landing first.

Salticidae eats meat and does not use Moon Weaver’s silk mana. Change your food supply when leaving a stage III spider. A liquid-food sac still poisons this form. Beware of fire and Bane of Arthropods in melee.

## Controls and timing

| Move guide | Trigger and result |
| --- | --- |
| ![](../../assets/forms/jump_kill.png){ width="24" height="24" } [Charged Pounce and Hit Results](../../tutorials/salticidae/index.html?lang=en_us#jump_kill) | Hold the primary key, aim, then release to pounce. Charge caps at three seconds, expanding acquisition from three to sixteen blocks while halving movement speed. Base impact is eight physical damage, Poison II for eight seconds and a 0.35-second root. Unprotected NPCs double that impact and both durations. Hit cooldown is twelve seconds. A miss is eight. The form’s flat two melee-type damage also applies. Default unarmored player impact is ten and NPC impact eighteen. Later poison and the automatic curse are separate. The base hit is 8 before modifiers. |
| ![](../../assets/forms/jump_kill.png){ width="24" height="24" } [Candidates, Locking and Losing Lock](../../tutorials/salticidae/index.html?lang=en_us#jump_lock) | Move the crosshair while charging. Release selects the final target. Visible candidates gain red outlines. The target nearest the crosshair within roughly twelve degrees turns green, visible only to you. Protected and block-obscured targets are excluded. Flight predicts the target’s motion. Moving farther than forty percent of the original jump distance from its initial locked position breaks tracking. Without a target, you still pounce along your view. |
| ![](../../assets/forms/web_swing.png){ width="24" height="24" } [Safety Silk Recall](../../tutorials/salticidae/index.html?lang=en_us#safety_silk) | Pounce near the ground, then press the primary key after the jump ends. A full eight-second recall window begins when the pounce ends. Recall works even during primary cooldown and returns along the silk toward the takeoff anchor. Each anchor permits one recall and is consumed afterward. Recall follows a real path with collision and slows near the anchor. Flight time no longer consumes the post-pounce window. Broken or consumed silk is not recreated when the jump ends. |
| ![](../../assets/forms/venom_strike.png){ width="24" height="24" } [Basic Venom and Friendly Protection](../../tutorials/salticidae/index.html?lang=en_us#venom) | With no safety silk, aim and press the secondary key. A forward three-and-a-half-block cube deals four base magic damage and applies fifteen seconds of Poison I. Unprotected NPC damage is multiplied by 1.5, giving six by default. Cooldown is ten seconds. Whitelisted targets are protected. The area center follows aim. The old two-block cube description is outdated. |
| ![](../../assets/forms/venom_strike.png){ width="24" height="24" } [Silk-enhanced Venom Dash](../../tutorials/salticidae/index.html?lang=en_us#venom_dash) | Press the secondary key while valid safety silk remains after a pounce. Consume the silk and dash six blocks along the release direction. Enemy collision deals two base magic damage and stops the dash. A four-and-a-half-block burst then deals six base magic damage and fifteen seconds of Poison II. Both damage inputs gain the 1.5 NPC multiplier. Collision and burst settle separately. Eight direct damage to unarmored players or twelve to NPCs, before later poison. The fix bypasses only this dash’s collision immunity. Whitelist protection remains. Post-dash inertia is separate from the six-block skill distance. |
| ![](../../assets/forms/jump_kill.png){ width="24" height="24" } [Jump Boost, Double Jump and Safe Landing](../../tutorials/salticidae/index.html?lang=en_us#spider_jump) | Jump normally, release, then press jump again in midair. The first jump gains an extra 1.65 velocity multiplier alongside inherited jump modifiers. One air jump is available per airtime and resets on landing. Salticidae replaces inherited fall protection with complete fall-damage immunity. Three presses produce only the first jump and one air boost. A separate high fall verifies immunity. The 1.65 multiplier affects launch velocity, rather than directly multiplying final height. The air jump has its own velocity. |

## Resources, passives and spells

| Guide | Trigger and result |
| --- | --- |
| ![](../../assets/forms/jump_kill.png){ width="24" height="24" } [Silk Reach and Break Conditions](../../tutorials/salticidae/index.html?lang=en_us#silk_limits) | Watch the ground anchor, timer and recall path. Maximum effective silk distance is forty-eight blocks, measured in a straight three-dimensional line to the ground anchor. Excess distance, expiry, thick solid obstruction or a stalled recall invalidates it. Takeoff must be near a standable surface to create an anchor. High-air takeoff has no ground return silk. The forty-eight-block silk limit is separate from sixteen-block charged acquisition. |
| ![](../../assets/forms/jump_kill.png){ width="24" height="24" } [Venom Fangs](../../tutorials/salticidae/index.html?lang=en_us#venom_fang) | Deal a valid damaging hit to an unprotected living target. Fangs apply five seconds of Poison I. Ordinary left-click melee demonstrates it here. Stronger or longer poison still follows normal status merging. Protected targets receive no fang poison. The current hit trigger also permits native skill damage, after which the skill’s stronger poison may replace it. No Venom Gland accessory is equipped. |
| ![](../../assets/forms/jump_kill.png){ width="24" height="24" } [Predator Strength](../../tutorials/salticidae/index.html?lang=en_us#spider_melee) | Melee-type damage gains a flat two. Against an unarmored target, the same wooden sword deals four as a human and six as Salticidae. The modifier checks damage type, so the pounce’s player-melee source also benefits. Weapons, armor and other multipliers can change final health loss. |
| ![](../../assets/forms/jump_kill.png){ width="24" height="24" } [Base Maximum Health](../../tutorials/salticidae/index.html?lang=en_us#spider_health) | Base maximum health is sixteen, or eight hearts. Equipment, other attributes and mods can still change the final maximum. |
| ![](../../assets/forms/jump_kill.png){ width="24" height="24" } [Automatic Pounce Curses and Affinity](../../tutorials/salticidae/index.html?lang=en_us#spider_curse) | Deal actual pounce damage to a legal enemy while carrying a curse in your equipped spellbook. Prefer the selected ready non-red curse, otherwise another ready non-red curse slot at random. The automatic cast pays twenty percent of normal collapse, uses ten percent of normal cooldown and consumes no scroll uses. Salticidae also increases curse duration ten percent. Status duration rises from one hundred twenty to one hundred thirty-two ticks. Both manual and automatic casts keep affinity. Automatic aiming preserves your camera. Rejected pounce damage does not trigger a spell. |
| ![](../../assets/forms/jump_kill.png){ width="24" height="24" } [Free White-curse Fallback](../../tutorials/salticidae/index.html?lang=en_us#curse_fallback) | Land a pounce with no spellbook or no available non-red carried curse. Automatically cast a random level-one white curse for free, with no added collapse and no scroll item created or consumed. Fallback never shortens an existing scroll or shared cooldown. Loose inventory scrolls are excluded from equipped-book selection. Projectile fallback spells still fire real projectiles. Later hits depend on position and flight rather than forcing a status onto the victim. |
| ![](../../assets/forms/jump_kill.png){ width="24" height="24" } [Meat Diet and Resource Tradeoff](../../tutorials/salticidae/index.html?lang=en_us#salt_diet) | Hold meat and hold Use to eat. Salticidae uses a meat diet instead of the third-stage spider’s string and fluid-cocoon diet, and does not retain its web-mana resource. Native pounce, recall and venom use their cooldowns without Moon Weaver’s weaving-mana cost. |

## Learnable moves

| Move | Trigger and result |
| --- | --- |
| ![](../../assets/forms/stomp_leap.png){ width="24" height="24" } [Vaulting Stomp](../../tutorials/salticidae/index.html?lang=en_us#stomp_leap) | Tap the primary key on the ground, a wall or in midair to leap 6 blocks. Steer toward the bright landing ring. Tap again to brake for 0.5s and drop straight down for up to 3s. Land on a head for 6 physical damage, or 12 from the moment you tap again. Hitting one foe launches you up 6 blocks, even repeatedly. A normal landing is harmless. A ground slam deals 12 within 2 blocks and 8 out to 4, up to 2 blocks vertically. Solid walls and floors block it. Damage immunity still allows a bounce. Braking and diving block new attacks, but an active safety line can pull you back at any time. Landing, entering water, timing out or being interrupted starts a 10s cooldown. |
| ![](../../assets/forms/fang_volley.png){ width="24" height="24" } [Fang Volley](../../tutorials/salticidae/index.html?lang=en_us#fang_volley) | Tap the secondary key on the ground or in midair. Throw 5 fangs from left to right over 0.4s. Each fang follows your current aim. Fangs arc about 8 blocks when thrown level. They pass through allies and stop at an enemy or block. Each deals 5 physical damage. Only a damaging hit applies or refreshes Poison I for 5s, or Poison II for 3.5s with a Venom Gland. Normal damage immunity applies. The side bar shows fangs left. Starting a stomp lets the volley finish. The 8s cooldown begins with the last throw. |

## Equipment and restrictions

Only the helmet slot accepts standard armor. [Equipment guide](../items/trinkets.md) · Venom Gland.

## Beacon perks { #perks }

These SSC perks have form-specific effects. Check the beacon page for costs and prerequisites. A perk purchase does not unlock an evolution node.

| Perk | Effect in this form |
| --- | --- |
| Four-Legged Adaptation | Reduces the ground walking and sprinting speed penalty from 20% to 10%. Inactive in water. |
| Cocoon Digestion I | A direct Jump Kill defeat against an unprotected target restores 2 health (1 heart). Later poison kills, normal melee and other players' kills do not trigger this healing. |
| Cocoon Digestion II | Replaces rank I. A direct Jump Kill defeat against an unprotected target restores 4 health (2 hearts), without stacking ranks. Later poison kills, normal melee and other players' kills do not trigger this healing. |
| Bridge Weaver | Reduces full Jump Kill charge time from 3 to 2.1 seconds (42 ticks). Targeting range remains 3 to 16 blocks and safety silk rules are retained. Values shown use default configuration. |
| Perceptual Web | While charging Jump Kill, reveals living targets within 32 blocks. Actual locking still obeys Jump Kill's targeting range. A Jump Kill hit that removes real health grants Strength II for 3 seconds. Fully absorbed or shielded hits do not grant it. |
| Rapid Spinner | Reduces the secondary venom skill cooldown from 10 to 7 seconds for both normal spray and the safety silk dash. Values shown use default configuration. |
| Stabilized Web Bullet | Increases the three direct venom damage values by 25%. Spray 4 to 5, dash collision 2 to 2.5, burst 6 to 7.5. Does not increase poison tick damage. Venom Gland and non-player multipliers are retained. Values shown are default base damage. |
| Silk Secretion I | Reduces successful and missed Jump Kill cooldowns by 15%. Hit 12 to 10.2 seconds, miss 8 to 6.8 seconds. Values shown use default configuration. |
| Silk Secretion II | Replaces rank I. Reduces successful and missed Jump Kill cooldowns by 25%, without stacking ranks. Hit 12 to 9 seconds, miss 8 to 6 seconds. Values shown use default configuration. |
