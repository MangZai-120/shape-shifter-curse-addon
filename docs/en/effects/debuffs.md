# Debuffs, control and anomalies

Check whether you can move, then identify the source. **Frost Fall slows movement, Frost Freeze also changes attack speed and incoming damage, and Frozen comes from frost buildup.** Some markers show only in the inventory. Different skills can display the same effect differently. These icons match the 8.2.0-dev.91 build.

[Buffs and instant effects](buffs.md) · [All reactions](../spells/anomalies.md) · [Overload penalties](../spells/collapse.md)

## Movement and control

### Rooted

![](../../assets/reference/mob_effect/rooted.png){ width="36" } [Inventory, HUD varies by source](https://www.mcmod.cn/item/1038984.html) · `ssc_addon:rooted`

Crownwood Deer can root a target, preventing movement and jumps. [Fluorescent](../sp_forms/sp_fluorescent.md) also roots itself during its laser. The skill controls turning separately.

### Bound by Roots

![](../../assets/reference/mob_effect/bough_binding_roots.png){ width="36" } Inventory only · `ssc_addon:bough_binding_roots`

An upright Bough with the binding talent slows a damaged target by 35% for 5 s if the nearest surface is less than 3 blocks beneath its feet. A full 3-block gap avoids the check.

### Sandbound

![](../../assets/reference/mob_effect/sand_bound.png){ width="36" } Inventory only · `ssc_addon:sand_bound`

Quicksand first slows by 30%. Stay for 40 ticks without brands and movement and jumping stop for 1.5 s. Each brand cuts the wait by 10 ticks. Leave for over 20 ticks to reset the buildup. Each patch binds a given target once.

### Grudge Vines

![](../../assets/reference/mob_effect/grudge_vine.png){ width="36" } Inventory only · `ssc_addon:grudge_vine`

Vines catch exposed targets within 3 blocks, forcing dismount and stopping item use for up to 5 s. Two points of eligible attack damage break the vines. Fire, starvation and falls do not count.

### Stun

![](../../assets/reference/mob_effect/stun.png){ width="36" } [Inventory, HUD varies by source](https://www.mcmod.cn/item/922803.html) · `ssc_addon:stun`

The stun dash checks a five-block radius after 1 s. It restricts players for 5 s and eligible mobs for 10 s. Gravity and knockback still apply. Jump attacks and transformations can also use a short hidden marker.

### Web Bound

![](../../assets/reference/mob_effect/spider_web_bound.png){ width="36" } [HUD and inventory](https://www.mcmod.cn/item/987035.html) · `ssc_addon:spider_web_bound`

Moon Weaver webs and projectiles slow by 50% for 5 s and refresh brief Mining Fatigue I and Weakness I. Leave the web first. Milk cannot clear the web’s own restriction.

### Moonveil slow

![](../../assets/reference/mob_effect/moon_curtain.png){ width="36" } HUD and inventory · `ssc_addon:moon_curtain`

Touching a Moon Weaver’s curtain slows enemies by 60% for 5 s. Continued contact refreshes it. The similarly named Lunar Veil spell protects allies.

### Tidal Slow

![](../../assets/reference/mob_effect/tidal_slow.png){ width="36" } [HUD and inventory](https://www.mcmod.cn/item/987034.html) · `ssc_addon:tidal_slow`

A captured target can be slowed for 1.5 s. The base reduction is 15%, increasing by 10 percentage points per tier. A pendant-enhanced burst can reach 35%.

### Sheep Form

![](../../assets/reference/mob_effect/sheep_form.png){ width="36" } [HUD and inventory](https://www.mcmod.cn/item/1038990.html) · `ssc_addon:sheep_form`

Beep Sheep temporarily prevents attacks and normal block placement or breaking. Bosses and mobs with more than 50 maximum health are immune.

## Senses, burning and erosion

### Blood Splash

![](../../assets/reference/mob_effect/blood_splash.png){ width="36" } Inventory only · `ssc_addon:blood_splash`

Surviving players who take damage from a Blood Orb within 4 blocks and with a clear line of sight see blood for 2.5 s. Ordinary mobs receive blindness instead. Fully negated hits do not trigger it.

### Deafened

![](../../assets/reference/mob_effect/deafen.png){ width="36" } [HUD and inventory](https://www.mcmod.cn/item/987033.html) · `ssc_addon:deafen`

Desmodus’s sonic hit suppresses player hearing for 3 s. Mobs receive blindness instead.

### Fox Fire Burn

![](../../assets/reference/mob_effect/fox_fire_burn.png){ width="36" } [HUD and inventory](https://www.mcmod.cn/item/922802.html) · `ssc_addon:fox_fire_burn`

Foxfire and the Blue Fire Ring attempt 1 point of damage every 20 ticks. Attributed kills can trigger the [caster’s kill reward](../sp_forms/sp_familiar_fox.md).

### Sand Blindness

![](../../assets/reference/mob_effect/sand_blind.png){ width="36" } [HUD and inventory](https://www.mcmod.cn/item/942558.html) · `ssc_addon:sand_blind`

Withering sand blinds and slows by 20%. Affected mobs have a five-block detection range.

### Erosion Brand I

![](../../assets/reference/mob_effect/erosion_brand_marker_1.png){ width="36" } [HUD and inventory](https://www.mcmod.cn/item/942559.html) · `ssc_addon:erosion_brand_marker_1`

The first [Golden Sandstorm](../sp_forms/sp_golden_sandstorm.md) brand cuts the Sandbound delay to 30 ticks.

### Erosion Brand II

![](../../assets/reference/mob_effect/erosion_brand_marker_2.png){ width="36" } [HUD and inventory](https://www.mcmod.cn/item/942560.html) · `ssc_addon:erosion_brand_marker_2`

The second tier replaces the first icon and cuts the delay to 20 ticks.

### Erosion Brand III

![](../../assets/reference/mob_effect/erosion_brand_marker_3.png){ width="36" } [HUD and inventory](https://www.mcmod.cn/item/942561.html) · `ssc_addon:erosion_brand_marker_3`

At tier III a single icon remains and the delay falls to 10 ticks.

### Poison

![](../../assets/reference/mob_effect/bat_poison.png){ width="36" } [HUD and inventory](https://www.mcmod.cn/item/1038986.html) · `ssc_addon:bat_poison`

This Parasitic Fruit Bat poison attempts 1 magic damage every 25, 12, 6, 3 or 1 ticks at tiers I–V. It stops at 1 health. Infection has a separate timer.

#### Infection

The [Parasitic Fruit Bat](../sp_forms/sp_bat_parasitic_fruit.md) can infect eligible enemies within 4 blocks of a spore impact for 10 s, suppressing hunger-based healing and lowering damage by 15%. Every half-second it checks susceptible targets within 1.5 blocks and passes on the remaining time. Removing poison alone leaves the infection active.

## Frost and curses

<span id="frost-fall-old"></span>

### Frost Fall

![](../../assets/reference/mob_effect/frost_fall.png){ width="36" } [HUD and inventory](https://www.mcmod.cn/item/922805.html) · `ssc_addon:frost_fall`

Frost Spirit’s Frost Fall reduces movement speed by 30%. It does not slow attacks.

<span id="frost-freeze-old"></span>

### Frost Freeze

![](../../assets/reference/mob_effect/frost_freeze.png){ width="36" } [HUD and inventory](https://www.mcmod.cn/item/922804.html) · `ssc_addon:frost_freeze`

Movement speed falls by 35% and attack speed by 40%. Melee, arrows, tridents, thrown hits, magic, indirect magic, sonic booms and generic damage increase by 35%. Falls, drowning and burning are excluded.

### Frozen

![](../../assets/reference/mob_effect/frozen.png){ width="36" } [HUD and inventory](https://www.mcmod.cn/item/1038982.html) · `ssc_addon:frozen`

A full frost gauge freezes the target for 5 s. A valid hit can break the ice early and leave a slow.

### Shattered Ice Slow

![](../../assets/reference/mob_effect/frozen_recovery.png){ width="36" } [HUD and inventory](https://www.mcmod.cn/item/1038983.html) · `ssc_addon:frozen_recovery`

An early break slows movement by 25% for 3 s. Only the strongest of this, Boundary Bind and Fierce Frost applies.

### Frost Shatter

![](../../assets/reference/mob_effect/frost_shatter.png){ width="36" } [HUD and inventory](https://www.mcmod.cn/item/1017632.html) · `ssc_addon:frost_shatter`

Frost Nova halves armor and subsequent hits refresh its timer. Frost Freeze’s incoming damage modifier is separate.

### Vicious Circle

![](../../assets/reference/mob_effect/curse_circle.png){ width="36" } HUD and inventory · `ssc_addon:curse_circle`

Leave during the 0.5 s warning to escape a three-block-radius circle. Once armed, crossing the horizontal boundary even by knockback or teleport deals damage once. Jumping in place is safe. Cleansing ends it.

### Curse Mark

![](../../assets/reference/mob_effect/curse_mark.png){ width="36" } [HUD and inventory](https://www.mcmod.cn/item/1017633.html) · `ssc_addon:curse_mark`

The marked target takes more damage and deals less. Strength and duration scale with the spell. Lunar Mend can cleanse it.

## Anomalies and reaction markers

### Lunar Eclipse

![](../../assets/reference/mob_effect/anomaly_lunar_eclipse.png){ width="36" } [HUD and inventory](https://www.mcmod.cn/item/1038995.html) · `ssc_addon:anomaly_lunar_eclipse`

Healing falls by 50% at tier I and 75% at tier II or higher.

### Withering Curse

![](../../assets/reference/mob_effect/anomaly_curse_weakness.png){ width="36" } [HUD and inventory](https://www.mcmod.cn/item/1038996.html) · `ssc_addon:anomaly_curse_weakness`

Outgoing damage falls by 20%, 30% or 35% at tiers I–III.

### Spirit Mark

![](../../assets/reference/mob_effect/anomaly_summon_mark.png){ width="36" } [HUD and inventory](https://www.mcmod.cn/item/1038997.html) · `ssc_addon:anomaly_summon_mark`

Summon hits deal 25% more damage at tier I, normally for 8 s.

### Void Erosion

![](../../assets/reference/mob_effect/anomaly_void_erosion.png){ width="36" } [HUD and inventory](https://www.mcmod.cn/item/1038998.html) · `ssc_addon:anomaly_void_erosion`

Incoming spell damage rises by 15% at tier I, normally for 6 s.

### Boundary Bind

![](../../assets/reference/mob_effect/anomaly_space_bind.png){ width="36" } [HUD and inventory](https://www.mcmod.cn/item/1038999.html) · `ssc_addon:anomaly_space_bind`

Movement slows by 30%. Space Blink, Space Recall and Pocket Space travel are restricted.

### Fierce Frost

![](../../assets/reference/mob_effect/anomaly_frost_slow.png){ width="36" } [HUD and inventory](https://www.mcmod.cn/item/1039000.html) · `ssc_addon:anomaly_frost_slow`

Survivors of a Fire and Frost reaction are slowed by 50% for 5 s.

### Ice Lock

![](../../assets/reference/mob_effect/anomaly_no_sprint.png){ width="36" } [HUD and inventory](https://www.mcmod.cn/item/1039001.html) · `ssc_addon:anomaly_no_sprint`

A Frost and Space reaction prevents sprinting for 5 s.

### Flame Spirit

![](../../assets/reference/mob_effect/anomaly_flame_spirit.png){ width="36" } [HUD and inventory](https://www.mcmod.cn/item/1039002.html) · `ssc_addon:anomaly_flame_spirit`

Up to three valid summon hits within 6 s each add 2 fire reaction damage.

### Frost Hunt

![](../../assets/reference/mob_effect/anomaly_frost_hunt.png){ width="36" } [HUD and inventory](https://www.mcmod.cn/item/1039003.html) · `ssc_addon:anomaly_frost_hunt`

The next valid summon hit within 6 s adds 6 magic reaction damage.

### Spirit Moon

![](../../assets/reference/mob_effect/anomaly_spirit_moon.png){ width="36" } [HUD and inventory](https://www.mcmod.cn/item/1039004.html) · `ssc_addon:anomaly_spirit_moon`

For 6 s each summon hit can restore up to 1 health to the summoner, capped at 4 actual healing.

### Ill-Fated Spirit

![](../../assets/reference/mob_effect/anomaly_summon_weakness.png){ width="36" } [HUD and inventory](https://www.mcmod.cn/item/1039005.html) · `ssc_addon:anomaly_summon_weakness`

Damage dealt to summons falls by 50% for 6 s.

### Flame Field

![](../../assets/reference/mob_effect/anomaly_fire_zone.png){ width="36" } [HUD and inventory](https://www.mcmod.cn/item/1039006.html) · `ssc_addon:anomaly_fire_zone`

Fire and Space leave a three-block-radius field for 5 s. Move clear of the marked ground.

## Legacy save entries

### Magic Disorder

![](../../assets/reference/mob_effect/disorder.png){ width="36" } [Legacy only](https://www.mcmod.cn/item/1038992.html) · `ssc_addon:disorder`

An old overload marker. Current penalties use disintegration relative to the safety threshold.

### Disintegration

![](../../assets/reference/mob_effect/disintegration.png){ width="36" } [Legacy only](https://www.mcmod.cn/item/1038993.html) · `ssc_addon:disintegration`

Retained for old data. Nausea or slowdown in current builds does not apply this marker.

### Bodily Breakdown

![](../../assets/reference/mob_effect/breakdown.png){ width="36" } [Legacy only](https://www.mcmod.cn/item/1038994.html) · `ssc_addon:breakdown`

An old high-load marker. Current health loss follows the overload stage.
