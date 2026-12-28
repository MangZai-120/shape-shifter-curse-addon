# Buffs, preparation and instant effects

Open your inventory to check an ongoing charge. **An effect can appear in the inventory without a HUD icon.** Instant effects resolve on impact or use. The icons come from 8.2.0-dev.92. Use the IDs to distinguish potions with identical names.

[Debuffs and control](debuffs.md) · [Energy and potions](../items/energy.md) · [Disintegration](../spells/collapse.md)

## Survival, healing and shields

<span id="play-dead"></span>

### Playing Dead

![](../../assets/reference/mob_effect/playing_dead.png){ width="36" } [Inventory only](https://www.mcmod.cn/item/922797.html) · `ssc_addon:playing_dead`

The [Abyssal Overlord](../sp_forms/sp_axolotl.md) lies still with restricted controls. Recover 2.5 health every 0.5 s. With an Active Coral Necklace, six seconds restore up to about 10 health and build absorption toward 40 points, including existing absorption.

### Purified

![](../../assets/reference/mob_effect/purified.png){ width="36" } [Inventory only](https://www.mcmod.cn/item/925146.html) · `ssc_addon:purified`

Crystal Sound’s group cleanse briefly marks the target and can interrupt abilities. Lunar Mend instead spends cleanse charges on harmful effects.

### Mist Form

![](../../assets/reference/mob_effect/mist_form.png){ width="36" } [HUD and inventory](https://www.mcmod.cn/item/987032.html) · `ssc_addon:mist_form`

Desmodus turns to mist for about 4.5 s, preventing attacks and item use. Void damage remains dangerous and cleansing can end the form early.

### Condensed Burst Charge

![](../../assets/reference/mob_effect/mist_charging.png){ width="36" } [Inventory only](https://www.mcmod.cn/item/1038989.html) · `ssc_addon:mist_charging`

After 1 s in mist, activate the ability again to charge. About 1 s later the burst deals 12 base damage and knocks enemies back within 4 blocks. The marker clears on completion or cancellation.

### Regeneration

![](../../assets/reference/mob_effect/bat_regen.png){ width="36" } [HUD and inventory](https://www.mcmod.cn/item/1038985.html) · `ssc_addon:bat_regen`

A friendly fruit from a Parasitic Fruit Bat heals 2 or 4 points once, depending on combat and health. The three-second marker alone grants no further healing.

### Absorption

![](../../assets/reference/mob_effect/bat_absorption.png){ width="36" } [HUD and inventory](https://www.mcmod.cn/item/1038987.html) · `ssc_addon:bat_absorption`

In combat, fruit grants tier I absorption at 50–80% health or tier II below 50%. Each tier gives 2 points for 15 s. Humus Ring multiplies duration by 0.7. Only the unused portion from this source expires.

### Frost Armor

![](../../assets/reference/mob_effect/frost_armor.png){ width="36" } [HUD and inventory](https://www.mcmod.cn/item/1038988.html) · `ssc_addon:frost_armor`

Frost Armor grants absorption for 20 s. Base amounts from level 1 through 5 are 8, 12, 16, 20 and 24 points.

## Stealth and attack setup

<span id="invisibility-preparation"></span>

### Invisibility Prep

![](../../assets/reference/mob_effect/pre_invisibility.png){ width="36" } [HUD and inventory](https://www.mcmod.cn/item/922799.html) · `ssc_addon:pre_invisibility`

[Moonlight Phantom](../sp_forms/sp_wild_cat.md) takes 1 s to enter invisibility at half movement speed. Death or a cleanse cancels preparation.

### True Invisibility

![](../../assets/reference/mob_effect/true_invisibility.png){ width="36" } [HUD and inventory](https://www.mcmod.cn/item/922798.html) · `ssc_addon:true_invisibility`

The main stealth ability lasts 5 s and raises speed by 25%. Your body and armor disappear, but held items and particles can give you away. Attacking, mining or using an item can break stealth after the first 5 ticks.

### Weakness Spotting

![](../../assets/reference/mob_effect/guaranteed_crit.png){ width="36" } [HUD and inventory](https://www.mcmod.cn/item/922801.html) · `ssc_addon:guaranteed_crit`

End stealth with the ability key to gain this effect and Speed II for 5 s. It adds 25% movement speed and affects ordinary non-sprinting melee critical hits. Spells do not gain the guaranteed critical.

### Blue Fire Ring

![](../../assets/reference/mob_effect/blue_fire_ring.png){ width="36" } [HUD and inventory](https://www.mcmod.cn/item/922800.html) · `ssc_addon:blue_fire_ring`

This marks an active ring on the [Spirit Realm Lord](../sp_forms/sp_familiar_fox.md) or [Red](../sp_forms/sp_familiar_fox_red.md). Their abilities handle drain, damage and kill rewards.

## Instant potion effects

### Energy Overflow

![](../../assets/reference/mob_effect/universal_energy.png){ width="36" } [Instant](https://www.mcmod.cn/item/1038991.html) · `ssc_addon:universal_energy`

Splash and lingering Universal Energy Potions use this effect. Recovery depends on hit strength and the target’s available resources.

### Collapse Relief · splash { #relief-bottle }

![](../../assets/reference/mob_effect/moon_dust_relief.png){ width="36" } Instant · `ssc_addon:moon_dust_relief`

A direct hit from the support potion removes up to 35 current disintegration. Distance reduces the dose. Your safety threshold stays the same.

### Collapse Relief · tube { #relief-tube }

![](../../assets/reference/mob_effect/moon_dust_tube_relief.png){ width="36" } Instant · `ssc_addon:moon_dust_tube_relief`

One tube removes 20 disintegration, a third of the full 60-point bottle. This effect shares its name with the support potion but has a distinct icon and ID.

## Hunting Together { #orca-hunting }

![](../../assets/reference/orca_hunting.png){ width="28" } **Added in dev.90. Icon updated in dev.92.** After earning the fifth evolution point, an [Orcafis Calf](../sp_forms/orcafis_baby.md#family-guide) can [rush with Mom or a father who has taken over her duties](../entities/orcafis_nest.md#hunting). Swim speed increases **15% for 10 minutes**. Against non-player targets touching water, an empty-handed bite deals 6 base damage instead of 4, or 9 instead of 7 with Serrated Teeth. Changing out of calf form clears the effect.

`ssc_addon:orca_hunting`
