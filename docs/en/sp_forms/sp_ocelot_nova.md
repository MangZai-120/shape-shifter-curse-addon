# Nova · Ocelot SP

![](../../assets/forms/nova_explosion.png){ width="30" height="30" } **Decide who needs the next life**

The explosion, your own revival and allied rescues all draw on lives. Check the counter before the fight. If you need the last life for yourself, leap away and hunt safer targets to restore the reserve.

[Gameplay guide](../../tutorials/nova/index.html?lang=en_us) · [All forms](overview.md) · [Wind Spirit](sp_ocelot_wind_spirit.md) · [MCMod](https://www.mcmod.cn/item/958820.html)

朔望 · `ssc_addon:ocelot_nova`

Default primary **Nova Burst**, secondary **Spirit Leap**. Use the [Evolution Memory Stone](skills.md#ocelot-nova) to learn Borrowed Life and Shared Life. Equip moves in the book out of combat. Controls below assume the default layout.

## How to unlock { #unlock }

As the SSC permanent Ocelot form (`shape-shifter-curse:ocelot_3`), hold Use with the [Evolution Stone](../items/evolution_items.md) for 1.6 seconds at any time. Starting from [Evolved Ocelot](upgrade_ocelot.md), finish every core node and select Nova at evolution level 50 before using the item under the same conditions.

8.1.1 supports direct evolution from the permanent SSC form. 8.2.0-dev.39 also supports the SSCA starting route listed here. Values use 8.2.0-dev.92 defaults.

## In practice { #play }

Nine Lives starts at 8 and caps at 8. Your own revival has a 3-second lockout, during which a Shared Life circle can still rescue you once. At zero, waiting cannot restore a life. Three personal kills of non-allied creatures restore one.

One leap leaves a 5-second follow-up window before a 6-second cooldown. Both leaps trigger a 10-second cooldown. Use the second for sustained evasion. For short repositioning, distinguish the follow-up window from the cooldown.

## Controls and timing

| Move guide | Trigger and result |
| --- | --- |
| ![](../../assets/forms/nova_explosion.png){ width="24" height="24" } [Self Detonation](../../tutorials/nova/index.html?lang=en_us#nova) | Press the primary key with at least one remaining life. Charge for five seconds with seventy percent slower movement, Resistance III and no sprinting. Within five blocks the base damage is fifty against players or one hundred against eligible enemy mobs. Damage falls linearly from five to twelve blocks. |
| ![](../../assets/forms/spirit_leap.png){ width="24" height="24" } [Spirit Leap](../../tutorials/nova/index.html?lang=en_us#spirit_leap) | Press the secondary key toward the crosshair. A second leap is available within five seconds. Works in midair. Each leap adds twenty percentage points of dodge for three seconds, and the second leap refreshes that duration. Two leaps normally raise fifteen percent to fifty-five percent, followed by a ten-second cooldown. Using only one leap waits for the five-second window to expire, then starts a six-second cooldown. No Perks add extra uses. |

## Resources, passives and spells

| Guide | Trigger and result |
| --- | --- |
| ![](../../assets/forms/nova_explosion.png){ width="24" height="24" } [Nine Lives Revival](../../tutorials/nova/index.html?lang=en_us#nine_lives) | Automatically triggers on qualifying lethal damage while lives remain. Starts with eight lives, which is also the maximum. Revival consumes one life, restores six health in place, grants twelve absorption for thirty seconds and provides one second of invulnerability. Your Nine Lives has a 3s lockout. Shared Life can rescue you once during this window for 1 life. Respawning after true death restores all 8 lives.Neither ward prevents death by void, forced death or collapse. |
| ![](../../assets/forms/nova_explosion.png){ width="24" height="24" } [Regaining Lives](../../tutorials/nova/index.html?lang=en_us#lives_regen) | Stop attacking and taking damage, then wait to leave combat. After 10s out of combat, accumulate 20s out of combat to recover 1 life. At zero you need combat credit. Three paw prints show mob progress and disappear at full lives. Every loadout can regain lives in combat, even at zero. Personally kill 3 non-allied mobs, including animals, to gain 1 life. Pet kills do not count. Earn 1 life for killing a hostile player or damaging their health or absorption within 10s before true death, including environmental deaths. One credit per death. Player credit preserves mob progress. No progress at full lives. |
| ![](../../assets/forms/spirit_leap.png){ width="24" height="24" } [Dodge and Mob Protection](../../tutorials/nova/index.html?lang=en_us#nova_evasion) | Base dodge is fifteen percent. A successful dodge prevents that hit and its knockback. Leaps temporarily increase the chance, capped at eighty-five percent. Eligible enemy mobs also deal twenty-five percent less damage. A temporary maximum-health fixture of one hundred and twenty allows twenty identical four-damage mob attacks. The upstream ocelot takes four per hit, while Nova takes three or dodges for zero. The upstream arrow-dodge power is replaced by this system. |
| ![](../../assets/forms/nova_explosion.png){ width="24" height="24" } [Post-revival Quick Casting](../../tutorials/nova/index.html?lang=en_us#revive_cast) | Start a spell within five seconds after an actual Nine Lives revival. The spell preparation time becomes zero during this window. Ordinary casting retains its original preparation. A Nine Lives revival caused by self detonation opens the same window. This changes preparation only. Spell duration, channeling, collapse payment and cooldown retain their own rules. It grants neither free casting nor prolonged invulnerability. |
| ![](../../assets/forms/nova_explosion.png){ width="24" height="24" } [Reduced Maximum Health](../../tutorials/nova/index.html?lang=en_us#nova_health) | Nova has twelve maximum health, or six red hearts. The upstream ocelot has fourteen, while a human has twenty. This is an additional reduction from the upstream ocelot. No armour or health accessories are equipped, and temporary revival absorption is not counted as maximum health. |
| ![](../../assets/forms/nova_explosion.png){ width="24" height="24" } [Ocelot Restrictions and Unarmed Damage](../../tutorials/nova/index.html?lang=en_us#nova_traits) | Nova can sprint, eat cooked food and use shields, and removes extra hunger, exhaustion and water slowdown. It also removes the upstream ocelot unarmed damage enhancement. Acquisition remains text-only. Perks and accessories are excluded. |

## Learnable moves

| Move | Trigger and result |
| --- | --- |
| ![](../../assets/forms/nova_lend_life.png){ width="24" height="24" } [Borrowed Life](../../tutorials/nova/index.html?lang=en_us#nova_lend_life) | Aim at another visible player within 24 blocks and tap the primary key. Mark them for 30s. A lethal hit spends one of your lives to set their health to 6, grant 6 absorption hearts for 30s and protect them for 1s. A rescue ends the mark and starts a 20s cooldown. The mark works through walls and breaks beyond 32 blocks. Unused marks have a 5s cooldown. Shared Life protects allies first, then Borrowed Life, then their own safeguards. |
| ![](../../assets/forms/nova_shared_life.png){ width="24" height="24" } [Shared Life](../../tutorials/nova/index.html?lang=en_us#nova_shared_life) | Aim at ground within 16 blocks and tap the secondary key. The circle lasts 8s, spans a 6-block radius and reaches 3 blocks up and down. Each circle guards you and each explicitly whitelisted player once. Spend 1 life per rescue. Restore 6 HP, grant 6 absorption hearts for 30s and protect for 1s. The cooldown lasts 24s after the circle ends. Your Nine Lives triggers first. The circle can rescue you during its 3s lockout and activates your necklace and quick casting. Among matching wards the caster with the most lives pays. At zero lives all your wards end. |

## Equipment and restrictions

Only the helmet slot accepts standard armor. [Equipment guide](../items/trinkets.md) · Samsara Cat Eye.

## Beacon perks { #perks }

These SSC perks have form-specific effects. Check the beacon page for costs and prerequisites. A perk purchase does not unlock an evolution node.

| Perk | Effect in this form |
| --- | --- |
| Natural Armor I | Adds 4 armor points. |
| Natural Armor II | Replaces Natural Armor I, for a total of 8 additional armor points. |
| Metabolic Adaptation I | Reduces all hunger consumption by 15%, including exhaustion from movement, mining and natural healing, and direct skill food costs. Fractional food costs accumulate. |
| Metabolic Adaptation II | Replaces Metabolic Adjustment I, for a total 25% reduction in all hunger consumption. Covers exhaustion and direct food costs. Fractional food costs accumulate. |
| Metabolic Overload | Press active skill key 3. Requires at least 8 hunger. Base cost 8, reduced by Metabolic Adjustment. Grants Absorption II and Speed I for 30s and Strength I for 15s. Cooldown. 15s. |
| Ambush | While sneaking with at least 1 hunger, native melee attacks deal 6 extra base damage to enemies. Effective hits cost 1 hunger, reduced by Metabolic Adjustment. Self-Detonation and Spirit Leap do not trigger this effect. |
| Hungry Pounce | Successful native sneaking-jump pounce damage restores 2 hunger. Does not apply to Self-Detonation or Spirit Leap. |
