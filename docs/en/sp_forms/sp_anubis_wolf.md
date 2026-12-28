# Netherjudge · Anubis Wolf SP

![](../../assets/forms/death_domain.png){ width="30" height="30" } **Fight on terrain the domain can claim**

Check the floor before opening a domain. Workstations and redstone are protected, and airborne enemies can avoid the ground effect. Keep the fight within about 3 blocks above converted terrain and send the pack in.

[Gameplay guide](../../tutorials/netherjudge/index.html?lang=en_us) · [All forms](overview.md) · [Golden Sandstorm](sp_golden_sandstorm.md) · [MCMod](https://www.mcmod.cn/item/938306.html)

冥裁者 · `ssc_addon:anubis_wolf_netherjudge`

Default primary **Death Domain**, secondary **Netherwolf Court**. Use the [Moonmarrow Memory Ring](skills.md#anubis-wolf) to learn Soulfall and Nether Sever. Equip moves in the book out of combat. Controls below assume the default layout.

## How to unlock { #unlock }

As the SSC permanent Anubis Wolf form (`shape-shifter-curse:anubis_wolf_3`), hold Use with the [Moon Essence Cross](../items/evolution_items.md) for 1.6 seconds on a cursed moon night. Starting from [Evolved Jackal](upgrade_anubis_wolf.md), finish every core node and select Netherjudge at evolution level 50 before using the item under the same conditions.

**Put the cross away after evolving.** Using it at the wrong time with the correct branch consumes it. Using it again as Netherjudge on a cursed moon night causes a lethal explosion.

8.1.1 supports direct evolution from the permanent SSC form. 8.2.0-dev.39 also supports the SSCA starting route listed here. Values use 8.2.0-dev.92 defaults.

## In practice { #play }

The ordinary domain starts its 15-second hold after spreading. On open ground it expands by 5 blocks per second to a 24-block radius. No suitable ground means a 10-second failure cooldown. At full souls the empowered version reaches 32 blocks and holds for 25 seconds after expansion.

At 100 souls all four cooldowns refresh once. Both native moves spend that opportunity on the same empowered domain. The two learned moves have their own enhancements. Check the meter before trying to call the ordinary pack.

## Controls and timing

| Move guide | Trigger and result |
| --- | --- |
| ![](../../assets/forms/death_domain.png){ width="24" height="24" } [Death Domain](../../tutorials/netherjudge/index.html?lang=en_us#death_domain) | Press the primary key while standing on convertible ground and not sneaking. Charge for two seconds at seventy percent slower movement. The domain expands five blocks per second to a twenty-four-block radius, sustains for fifteen seconds after expansion, then restores the ground from the outside inward. Successful release starts a fifty-second cooldown. Unprotected targets within roughly three blocks above soul sand or soul soil receive Slowness I, Wither I and a reduction equal to fifteen percent of base maximum health. Leaving removes that reduction. Functional and redstone blocks are protected. No convertible ground means failure and a ten-second cooldown. |
| ![](../../assets/forms/death_domain.png){ width="24" height="24" } [Full-soul Enhanced Domain](../../tutorials/netherjudge/index.html?lang=en_us#enhanced_domain) | Reaching 100 soul resets both original skills. Use either to open the enhanced domain. Spend the full soul bar to shorten charging to one second. Radius increases to thirty-two blocks, sustaining for twenty-five seconds after expansion. Domain Wither becomes level II and six nether wolves are summoned automatically. Opening the domain starts both cooldowns, 50s for the domain and 30s for summoning. Filling soul again allows early replacement of the domain and wolves. |
| ![](../../assets/forms/summon_wolves.png){ width="24" height="24" } [Nether Wolf Court](../../tutorials/netherjudge/index.html?lang=en_us#nether_wolves) | Press the secondary key while not sneaking. Howl for one and a half seconds at fifty percent slower movement. Summon two wolves normally, or four while a Death Domain is active. Basic wolves have twenty health and four attack. Domain-summoned wolves gain ten health, two attack and Speed I. Successful release starts a thirty-second cooldown. The summoned batch dissipates after about thirty seconds. The ordinary cap is six. A failed attempt at the cap has a five-second cooldown. Wolf hits heal the owner. Unchanged upstream passive summoning is excluded. |
| ![](../../assets/forms/death_domain.png){ width="24" height="24" } [Wither Brewing](../../tutorials/netherjudge/index.html?lang=en_us#wither_brewing) | Right-click a potion with a Wither Rose in the inventory, or reverse the two ingredients. Consume one rose and one potion to create a Wither Potion. Drinking it applies Wither II for twenty seconds.  Netherjudge can stack three basic drinkable Wither Potions. |

## Resources, passives and spells

| Guide | Trigger and result |
| --- | --- |
| ![](../../assets/forms/death_domain.png){ width="24" height="24" } [Soul Return](../../tutorials/netherjudge/index.html?lang=en_us#soul_return) | Always active in this form. Each second, gain one soul per Wither level on yourself and non-allied creatures within 16 blocks. Pets and summons you own do not count. Filling the bar resets all four cooldowns once. Casts then start their usual cooldowns. Death Domain and Nether Court share an enhanced domain. Soulfall and Nether Sever have their own upgrades. |
| ![](../../assets/forms/death_domain.png){ width="24" height="24" } [Soul Energy](../../tutorials/netherjudge/index.html?lang=en_us#soul_energy) | Accumulate souls through direct kills, wolf kills or spellbook hits. Maximum energy is one hundred. Direct kills outside the domain grant five, direct kills inside an ordinary domain grant twenty, and wolf kills grant ten. Qualifying kills while you have Wither add ten more. Spellbook hits can also grant two soul energy, subject to the duplicate-hit settlement window. An enhanced domain consumes the full current soul bar. |
| ![](../../assets/forms/summon_wolves.png){ width="24" height="24" } [Court Command and Spell Souls](../../tutorials/netherjudge/index.html?lang=en_us#court_command) | Directly hit or successfully apply a harmful effect with a spellbook spell. Each cast can spend five soul energy once to order one eligible wolf to rush the target. With no wolves, it attempts a safe nearby summon lasting about thirty seconds. The order lasts up to five seconds and ends on a hit. Insufficient souls spend nothing and summon nothing. Sufficient souls pay five and gain two from the spell hit. Invalid targets, unsafe ground or unavailable wolves cause no soul charge. Existing wolves approach on foot. |
| ![](../../assets/forms/death_domain.png){ width="24" height="24" } [Soul Scrutiny](../../tutorials/netherjudge/index.html?lang=en_us#soul_scrutiny) | Qualifying low-health targets gain a cyan outline and periodic soul particles, helping track them behind cover. This twenty-percent visibility threshold differs from Death Sentence's thirty-percent damage threshold. High-health targets do not receive the same outline. |
| ![](../../assets/forms/death_domain.png){ width="24" height="24" } [Death Sentence](../../tutorials/netherjudge/index.html?lang=en_us#death_sentence) | Attack a target at no more than thirty percent of maximum health. Eligible damage to that target increases by twenty percent. No damage accessories or Perks are used. |
| ![](../../assets/forms/summon_wolves.png){ width="24" height="24" } [Wither Hunt](../../tutorials/netherjudge/index.html?lang=en_us#wither_hunt) | Stand away from soul sand or soul soil while a withered living entity is within twenty-four blocks. Gain twenty percent movement speed. When Wither ends or the entity leaves range, speed returns after the short scan interval. The inherited upstream soul-ground movement bonus has separate rules and is not treated as this same effect. |
| ![](../../assets/forms/summon_wolves.png){ width="24" height="24" } [Wither Frenzy and Transfer](../../tutorials/netherjudge/index.html?lang=en_us#wither_frenzy) | Gain Wither, keep it active and attack. While continuously withered, owner and wolf damage multiply by 1.1 below two seconds, 1.2 from two to four seconds and 1.3 afterwards. Each transfer consumes up to five seconds of your remaining Wither and adds the consumed duration to the target, capped at fifteen seconds.  Refreshing Wither does not reset an accumulated tier. Losing it does. Your own Wither damage is reduced by twenty percent and ticks less frequently, but still costs health. Wither brewing can prepare this state. |
| ![](../../assets/forms/death_domain.png){ width="24" height="24" } [Soul-ground Healing](../../tutorials/netherjudge/index.html?lang=en_us#soul_ground_heal) | Stand on soul sand or soul soil. Restore one health every three seconds. Inherited soul-ground movement and Wither-based healing are separate effects. |
| ![](../../assets/forms/death_domain.png){ width="24" height="24" } [Additional Maximum Health](../../tutorials/netherjudge/index.html?lang=en_us#judge_health) | Netherjudge adds four maximum health. |
| ![](../../assets/forms/summon_wolves.png){ width="24" height="24" } [Undead Neutrality](../../tutorials/netherjudge/index.html?lang=en_us#undead_neutral) | Remain unprovoked around undead creatures. Eligible undead do not naturally target Netherjudge. Attacking breaks this neutrality. Restoring neutrality requires stopping provocation and staying out of sight for about thirty seconds. It does not happen immediately when you stop attacking. |
| ![](../../assets/forms/death_domain.png){ width="24" height="24" } [Court Protection against Mobs](../../tutorials/netherjudge/index.html?lang=en_us#judge_npc_guard) | Enemy non-player creatures attack you, your pets or your summons. Eligible mob damage is multiplied by 0.5. The protection also covers pets and summons attributed to the owner. Player attacks do not gain this additional reduction. Self-Wither after a hit is a separate interaction. Feedback reports the immediate health lost to that hit. |

## Learnable moves

| Move | Trigger and result |
| --- | --- |
| ![](../../assets/forms/soul_fall.png){ width="24" height="24" } [Soulfall](../../tutorials/netherjudge/index.html?lang=en_us#soul_fall) | Hold the primary key to preview the ground within 20 blocks. Release to strike once. Affects enemies within 5 blocks horizontally and 3 vertically. Slows by 20% and blocks new skills and spells for 5s. Existing casts continue. Full soul expands the radius to 6 blocks and increases incoming damage by 30% for 5s. Nether Sever remains fixed. The Wither and Ender Dragon only take the vulnerability. |
| ![](../../assets/forms/nether_sever.png){ width="24" height="24" } [Nether Sever](../../tutorials/netherjudge/index.html?lang=en_us#nether_sever) | Tap the secondary key to lock a target within 16 blocks, even through walls. Blink in front of it after 0.8s. The icon only lights up with a valid target in range. Prioritizes your aim, then the enemy with the least combined health and absorption. The limit and fixed damage are 8 for players and 15 for mobs. Full soul grants 32 blocks of reach and raises damage and limits to 14 and 20. Totems cannot prevent this hit. Other revivals still work. Cooldown starts on arrival. |

## Equipment and restrictions

Cannot wear leggings or boots. [Equipment guide](../items/trinkets.md) · Crystal of the Anubis Scepter, Ankh Stone.

## Beacon perks { #perks }

These SSC perks have form-specific effects. Check the beacon page for costs and prerequisites. A perk purchase does not unlock an evolution node.

| Perk | Effect in this form |
| --- | --- |
| Pack Response I | Reduce passive wolf summoning cooldown to 21 seconds. A wolf's death restores 2 health to you. Keep the crystal's additional summon count. Netherwolf Court retains its 30-second cooldown. |
| Pack Response II | Upgrade passive summons. Summon 3 wolves when attacking or 2 when hit, with a cap of 3. With the crystal, these become 4, 3 and a cap of 4. Keep the 21-second cooldown and rank I death healing. Soul Excitation adds one further slot. |
| Pack Amplification | Wolves from passive summons, Netherwolf Court and Death Domain gain Strength I for 30 seconds. |
| Soul Excitation | Passive. Increase the simultaneous wolf cap by 1 for passive, Court and domain summons. Summons per activation stay unchanged. This does not automatically spawn wolves. The active cap rises from 6 to 7, or from 8 to 9 with the crystal. |
| Wither Tolerance I | Wither damage intervals become 1.5 times longer. Every 3 seconds for Wither I and 1.5 seconds for Wither II. |
| Wither Tolerance II | Replaces Wither Tolerance I. Double Wither damage intervals to 4 seconds for Wither I and 2 seconds for Wither II. |
| Soul Recall | Press SSC Active Skill 3 to remove your Wither and recall all wolves, stopping any pending summons. Cooldown. 10 seconds. With Pack Response I learned, each recalled living wolf restores 2 health. |
| Undead Discernment | Remove your damage penalty against undead. Hits of at least 4 damage no longer lose 3 base damage. |
