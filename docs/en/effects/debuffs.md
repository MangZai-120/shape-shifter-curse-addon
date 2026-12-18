# Debuffs

This mod adds several debuff / damage status effects.

---

## Fox Fire Burn

[Fox Fire Burn](https://www.mcmod.cn/item/922802.html) attempts one damage every 20 ticks. Kills credited to the caster can trigger [kill empowerment](../sp_forms/sp_familiar_fox.md).

## Stun

One second after Moonlight Phantom dashes from stealth, the skill checks a five-block radius around the caster’s current position, even in midair. [Stun](https://www.mcmod.cn/item/922803.html) lasts five seconds for players or ten for eligible mobs. It restricts movement, attacks, interactions and skills. Gravity and knockback still apply.

## Frost Freeze

**Frost Freeze** (`effect.ssc_addon.frost_freeze`)

SP Snow Fox's strongest crowd-control debuff.

- **Type**: Slow / Damage Amplify
- **Source**: SP Snow Fox's frost skills

| Effect | Value |
|--------|-------|
| Severe Slow | Movement speed -**35%** |
| Attack Slow | Attack speed -**40%** |
| Vulnerable | Melee, arrow, trident, thrown, magic, sonic and generic damage +35%. Excludes falling, drowning and burning. |

---

## Frost Fall

**Frost Fall** (`effect.ssc_addon.frost_fall`)

SP Snow Fox's persistent slowing debuff.

- **Type**: Slow
- **Source**: Frost Spirit’s Ice Orb and Frost Breath

| Effect | Value |
|--------|-------|
| Slow | Movement speed -**30%** |
| Visual | Trailing snow particles |

---

## Deafen

**Deafen** (`effect.ssc_addon.deafen`)

The special control Desmodus's Sonic Burst applies to player targets.

- **Type**: Sense Deprivation
- **Source**: Desmodus's Sonic Burst (on hitting a player target)
- **Effect**: Temporarily cannot hear any sound (client-side mute)
- **Duration**: 3 seconds
- **Note**: Non-player targets instead gain 3 seconds of Blindness

---

## Poison

[Parasitic Fruit Bat’s poison](https://www.mcmod.cn/item/1038986.html) attempts one magic damage every 25, 12, 6, 3 or 1 ticks at levels I–V. It stops at one health or less.

## Infection

[Spore Bomb](../sp_forms/sp_bat_parasitic_fruit.md) infects eligible enemies within four blocks for ten seconds. Players normally get Poison I and mobs Poison II. Infection blocks food-based healing and cuts outgoing damage by 15%. Every half second, susceptible targets within 1.5 blocks can inherit the remaining time. Removing poison alone leaves infection active. Walking into the mist alone does not apply the impact infection.

## Spider Web Bound

Moon Weaver's webs can slow unprotected targets by 50%. The effect refreshes two-second Mining Fatigue I and Weakness I, which can briefly remain after the web effect ends. [MCMod entry](https://www.mcmod.cn/item/987035.html)

## Sand Blindness

[Golden Sandstorm](../sp_forms/sp_golden_sandstorm.md) inflicts blindness and a 20% speed penalty. Affected mobs have a five-block follow range. [MCMod](https://www.mcmod.cn/item/942558.html)

## Tidal Slow

[Tidal Wave](../sp_forms/sp_fluorescent.md) slows by 15% at level I and 10 percentage points more per level. The pull refreshes a 1.5-second slow. The pendant’s burst can reach 35%. [MCMod](https://www.mcmod.cn/item/987034.html)

## Other Spell and Form Effects

| Effect | Use |
| --- | --- |
| [Erosion Brand I](https://www.mcmod.cn/item/942559.html) / [II](https://www.mcmod.cn/item/942560.html) / [III](https://www.mcmod.cn/item/942561.html) | Displays the number of brands applied by [Golden Sandstorm](../sp_forms/sp_golden_sandstorm.md). |
| [Frost Shatter](https://www.mcmod.cn/item/1017632.html) | Frost Nova halves armor by default. A new hit refreshes the effect. |
| [Curse Mark](https://www.mcmod.cn/item/1017633.html) | Increases damage taken and reduces damage dealt. Strength and duration scale with spell tier. |
| [Sheep Form](https://www.mcmod.cn/item/1038990.html) | Beep Sheep temporarily changes the target's appearance and restricts attacking and block interactions. |
| [Immobilization](https://www.mcmod.cn/item/1038984.html) | Hidden marker on the caster during Array Laser. Stops movement and jumping. The laser controls rotation separately. |

[Elemental anomalies](../spells/anomalies.md) produce Freeze, Lunar Eclipse, Curse Weakness, and other reactions. Disorder, Disintegration, and Breakdown remain registered for older data. In 8.1.1, movement and health penalties use the [current overload tier](../spells/collapse.md).
