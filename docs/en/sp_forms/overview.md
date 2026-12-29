# Forms and evolution routes

**Start with your current form.** Before enabling the curse, choose a [starting form](#starts) in the book. If you have a permanent or special SSC form, check the [branch table](#branches). To change moves, see [skills and loadouts](skills.md).

This guide uses the defaults for Minecraft 1.20.1 Fabric, SSC 1.10.4 and SSCA 8.2.0-dev.92. The 32 forms include 10 starting forms, 20 item branches and two story forms. Temporary spell transformations such as sheep belong in the [spell catalog](../spells/catalog.md).

## Which forms are in my version? { #versions }

| Version | Forms | Starts | What to look for |
| --- | --- | --- | --- |
| 8.1.1 release | 24 | 4 | Start as Familiar, Axolotl, Snow Fox or Bough. |
| 8.2.0-dev.39 public test | 29 | 9 | Adds Bat, Ocelot, Jackal, Spider and Orcafis Calf as starts. |
| 8.2.0-dev.88 | 32 | 10 | Includes all three deer forms and separate beacon trees for Bough and Orcafis Calf. |
| 8.2.0-dev.89 | 32 | 10 | Adds lessons for Bough and Evolved Snow Fox. The Shifter’s Book can now open web tutorials for all 32 forms. |
| 8.2.0-dev.90 | 32 | 10 | [Orcafis families](../entities/orcafis_nest.md) add nest interactions to the existing calf path. |
| 8.2.0-dev.91 | 32 | 10 | A calf’s living parents become [fixed whitelist entries](../entities/orcafis_nest.md#parents). After losing Mom, call from the nest to ask Dad to continue caring for you. |
| 8.2.0-dev.92 | 32 | 10 | Calves can [follow Mom home](../entities/orcafis_nest.md#return-home) and are immune to suffocation inside blocks. New nests are coastal. Parents catch only raw fish and exclude pufferfish. |
| 8.2.0-dev.94 public build | 32 | 10 | Includes the Orcafis family features above. |
| 8.2.0-dev.100 development build | 32 | 10 | Calves can pick [Serrated Teeth](orcafis_baby.md#rockbreaker) at level 5 for both biting and mining. The route still costs 9 points. |

The two direct deer evolutions arrived in dev.40, followed by the independent starting route in dev.45. The server also needs an SSC build with Sika Deer. If a page is missing, check the version and whether the server has enabled that route.

## Choose a starting form { #starts }

Before enabling the curse, open the Shifter’s Book and select the SSCA evolution path. Turn pages with the arrows and press Choose This Form. Choosing the Orcafis Calf here requires no egg.

| Book order | Play style | Core points |
| --- | --- | --- |
| ![](../../assets/forms/fire_spark.png){ width="30" height="30" } [Upgrade Familiar](upgrade_familiar_fox.md) | Split early mana between defense and damage | 7 · [Nodes](upgrade_familiar_fox.md#nodes) |
| ![](../../assets/forms/water_dash_upgrade_axolotl.png){ width="30" height="30" } [Upgrade Axolotl](upgrade_axolotl.md) | Chain two independent dashes | 6 · [Nodes](upgrade_axolotl.md#nodes) |
| ![](../../assets/forms/node-ground_rebound.png){ width="30" height="30" } [Evolved Snow Fox](upgrade_snow_fox.md) | Use elevation and leave room to roll | 8 · [Nodes](upgrade_snow_fox.md#nodes) |
| ![](../../assets/forms/node-bough.png){ width="30" height="30" } [Bough](bough.md) | Secure your Brain Fruit before fighting | 8 · [Nodes](bough.md#nodes) |
| ![](../../assets/forms/bat_echo.png){ width="30" height="30" } [Evolved Bat](upgrade_bat.md) | Scout by echo before diving from the ceiling | 8 · [Nodes](upgrade_bat.md#nodes) |
| ![](../../assets/forms/ocelot_return.png){ width="30" height="30" } [Evolved Ocelot](upgrade_ocelot.md) | Draw enemies across your return line | 8 · [Nodes](upgrade_ocelot.md#nodes) |
| ![](../../assets/forms/anubis_wolf_brand.png){ width="30" height="30" } [Evolved Jackal](upgrade_anubis_wolf.md) | Mark at range, reap up close | 8 · [Nodes](upgrade_anubis_wolf.md#nodes) |
| ![](../../assets/forms/spider_shot.png){ width="30" height="30" } [Evolved Spider](upgrade_spider.md) | Shoot a ladder or lay a bridge | 8 · [Nodes](upgrade_spider.md#nodes) |
| ![](../../assets/forms/sika_deer_scan.png){ width="30" height="30" } [Evolved Sika Deer](upgrade_sika_deer.md) | Manage courage before blocking or striking | 8 · [Nodes](upgrade_sika_deer.md#nodes) |
| ![](../../assets/forms/orca_rush.png){ width="30" height="30" } [Orcafis Calf](orcafis_baby.md) | Hold depth and bring your passenger ashore | 9 · [Nodes](orcafis_baby.md#nodes) |

## Investing experience { #xp }

Enter vanilla **XP points** on the evolution page and press +, or choose the maximum. Bough starts with Invest XP. Every 2 vanilla XP grant 1 evolution XP, with odd points carried forward. The table shows cumulative vanilla XP from zero. Your displayed XP level does not transfer directly.

| Level | Total XP | Level | Total XP |
| --- | --- | --- | --- |
| 5 | 110 | 30 | 2790 |
| 10 | 320 | 35 | 4090 |
| 15 | 630 | 40 | 5840 |
| 20 | 1100 | 45 | 8040 |
| 25 | 1820 | 50 | 10690 |

Each core node costs 1 point. At a junction, unlock every prerequisite. The XP totals above apply to all routes, but each route has its own milestones.

| Route | Core-point levels |
| --- | --- |
| Axolotl | 5, 10, 15, 20, 30, 40 |
| Familiar | 5, 10, 15, 20, 30, 40, 45 |
| Snow Fox, Bough, Bat, Ocelot, Jackal, Spider and Sika Deer | 5, 10, 15, 20, 25, 30, 40, 45 |
| Orcafis Calf | 5, 10, 15, 20, 25, 30, 35, 40, 50 |

**The level 50 point depends on your route.** Eight routes let you choose one branch after completing the core, locking the other. Bough keeps the point while the two branches remain preview-only. The calf spends its ninth point on its final tide talent and stays a calf.

## Final branches and evolution items { #branches }

Permanent SSC forms can use the corresponding item directly. From an independent start, make your level 50 choice first, then hold Use for 1.6 seconds. The **Moon Essence Cross** requires a cursed moon night. The **Evolution Stone** works at any time. See [recipes and sources](../items/evolution_items.md).

| SSC prerequisite | SSCA start | Moon Essence Cross | Evolution Stone |
| --- | --- | --- | --- |
| Familiar Fox permanent form | [Upgrade Familiar](upgrade_familiar_fox.md) | [Spirit Realm Lord](sp_familiar_fox.md) | [Mancianima](sp_familiar_fox_mancianima.md) |
| Axolotl permanent form | [Upgrade Axolotl](upgrade_axolotl.md) | [Abyssal Overlord](sp_axolotl.md) | [Fluorescent Axolotl](sp_fluorescent.md) |
| Snow Fox permanent form | [Evolved Snow Fox](upgrade_snow_fox.md) | [Frostspine](sp_frostspine.md) | [Frost Spirit](sp_snow_fox.md) |
| Bat permanent form | [Evolved Bat](upgrade_bat.md) | [Desmodus](sp_bat_desmodus.md) | [Parasitic Fruit Bat](sp_bat_parasitic_fruit.md) |
| Ocelot permanent form | [Evolved Ocelot](upgrade_ocelot.md) | [Wind Spirit](sp_ocelot_wind_spirit.md) | [Nova](sp_ocelot_nova.md) |
| Anubis Wolf permanent form | [Evolved Jackal](upgrade_anubis_wolf.md) | [Netherjudge](sp_anubis_wolf.md) | [Golden Sandstorm](sp_golden_sandstorm.md) |
| Spider permanent form | [Evolved Spider](upgrade_spider.md) | [Moon Weaver](sp_moon_weaver.md) | [Salticidae](sp_salticidae.md) |
| Sika Deer permanent form | [Evolved Sika Deer](upgrade_sika_deer.md) | [Mistveil Deer](sp_mistveil.md) | [Crownwood Deer](sp_crownwood.md) |
| Allay special form | SSC only | [Spirit of the Fallen](sp_fallen_allay.md) | [Crystal Sound](sp_allay.md) |
| Feral Cat special form | SSC only | [Nightmare](sp_nightmare.md) | [Moonlight Phantom](sp_wild_cat.md) |

**Use the cross carefully.** A missing or mismatched branch at an independent start is rejected before payment. With a correct branch but the wrong time, Survival consumes the cross. A wrong ordinary form on a cursed moon night can take 10 damage and 20 seconds of Slowness II, Weakness II and Mining Fatigue II. Reusing the cross on a cross-evolved form that night causes a lethal strength-6 explosion.

## Story paths for Red and Aling { #stories }

- [Red](sp_familiar_fox_red.md) has a temporary 5% chance path lasting 10 minutes by default. For permanent Red, collect all ten Moon Scar books and complete the sleep event as [Spirit Realm Lord](sp_familiar_fox.md).
- [Aling](sp_aling.md) requires the seven Azure Harbor books and [Fluorescent Axolotl](sp_fluorescent.md).
- Both stories require five uninterrupted seconds of sleep on a cursed moon night. Use the cross at any time to return from a story transformation without consuming it.

## Change your starting route { #change }

While still in a starting form, earn at least 3 points and hold Use with a [Psionic Orb](../items/evolution_items.md) to choose a different route. Two spent points and one unspent point qualify. Survival consumes one orb. To switch to Orcafis Calf, hold Use with an [Orcafis Egg](../entities/orcafis.md#egg) instead for 60 consecutive ticks (about 3 seconds). Stay in contact with water without riding or carrying passengers.

A transfer rolls back three ordinary milestones on the old route and recalculates points at the retained level on the new route. A level 30 Evolved Snow Fox has crossed six ordinary milestones. Subtract three and it keeps level 15, granting three points on the Familiar route. This transfer is unavailable on SSC’s original curse path or after transforming into a final branch.

## Who counts as an ally? { #allies }

Check [/ssc_addon my_whitelist](../commands/commands.md). With default protection, an empty list covers players, tame pets whose owners are in the same world, and creatures with recognized owner tags. Manually adding a player or creature switches to explicit entries plus pets and summons of listed players. Your own Brain Fruit remains protected.

**Still in default mode after adoption?** Since dev.91, with the whitelist enabled on the server, living parents appear as “Fixed” on the “Mobs” tab. They take no manual slots and leave the default protections in place if you have added nobody yourself.

Most area attacks skip protected targets. Healing checks eligibility separately. Nova’s Shared Life rescues the caster and explicitly listed players. Some [spells](../spells/catalog.md) have their own targeting rules. Server settings can disable whitelist protection and change how support effects select allies.

[Skills and loadouts](skills.md) · [Custom evolution routes](../dev/evolution_data_driven.md) · [MCMod evolution guide in Chinese](https://www.mcmod.cn/post/6557.html)
