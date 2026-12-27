# Parasitic Fruit Bat · Bat SP

![](../../assets/forms/parasitic_seed.png){ width="30" height="30" } **Track both host and caster limits**

Choose the effect before throwing. Vine slows and brings airborne hosts down. Bitter weakens and reveals. Rot poisons ordinary creatures but slows and weakens undead. Sour slows and reveals. Manual fruit selection only changes enemy effects.

[Gameplay guide](../../tutorials/parasitic-fruit/index.html?lang=en_us) · [All forms](overview.md) · [Desmodus](sp_bat_desmodus.md) · [MCMod](https://www.mcmod.cn/item/958818.html)

**Individual guides**  [Charge and release](../../tutorials/parasitic-fruit/index.html?lang=en_us#fruit_charge) · [Choose a fruit](../../tutorials/parasitic-fruit/index.html?lang=en_us#fruit_selection) · [Four hostile fruit types](../../tutorials/parasitic-fruit/index.html?lang=en_us#fruit_types) · [Mixed layers and expiry](../../tutorials/parasitic-fruit/index.html?lang=en_us#fruit_layers) · [Twin pods](../../tutorials/parasitic-fruit/index.html?lang=en_us#fruit_twin)

寄生果蝠 · `ssc_addon:bat_parasitic_fruit`

Default primary **Parasitic Seed**, secondary **Spore Bomb**. Use the [Evolution Memory Stone](skills.md#bat-parasitic-fruit) to learn Fruit Turret and Grudge Vines. Equip moves in the book out of combat. Controls below assume the default layout.

## How to unlock { #unlock }

As the SSC permanent Bat form (`shape-shifter-curse:bat_3`), hold Use with the [Evolution Stone](../items/evolution_items.md) for 1.6 seconds at any time. Starting from [Evolved Bat](upgrade_bat.md), finish every core node and select Parasitic Fruit Bat at evolution level 50 before using the item under the same conditions.

8.1.1 supports direct evolution from the permanent SSC form. 8.2.0-dev.39 also supports the SSCA starting route listed here. Values use 8.2.0-dev.91 defaults.

## In practice { #play }

A host holds three layers in total across all casters. A fourth replaces the oldest layer. Every layer roots and expires independently. Each caster can maintain three hosts. Planting on a fourth removes only that caster’s layers from their oldest host.

Out of combat, allies above 70% health get Haste I. Others recover 2 health. In combat, allies above 80% get Speed II, those at 50–80% get Absorption I and 2 health, and those below 50% get Absorption II and 4 health. Extra layers do not multiply healing or absorption.

Twin pods seek another valid host within 4 blocks. Without a second host, they plant another layer on the first. The humus ring extends hostile effects by 50% and shortens supportive effects by 30%. Eat seeds or wait for a refill when the meter runs low.

## Controls and timing

| Move guide | Trigger and result |
| --- | --- |
| ![](../../assets/forms/parasitic_seed.png){ width="24" height="24" } [Planting and fruit selection](../../tutorials/parasitic-fruit/index.html?lang=en_us#parasitic_seed) | Aim, hold the primary key for 0.5–1.5 seconds and release. Longer charges travel farther. Shorter holds cancel. Double tap to cycle Automatic, Vine, Bitter, Rotten and Sour. A successful throw costs 1 seed with a 1-second cooldown. Twin Pod costs 2 with a 2-second cooldown. Automatic resolves enemy fruit on impact. Manual mode fixes its kind. Allies always receive automatic support. All casters share 3 total layers on each target. A fourth replaces the oldest. Kinds coexist, with tiers counted per kind. Each layer lasts independently for 5 seconds in combat or 15 out of combat. After 1 second of rooting, fruit pulses every 1.25 seconds. Equal effects use the strongest level. Healing and absorption do not multiply with layers. Misses leave a ground seed field without refund. The small slot shows your selection and the primary side bar shows charge. Selection survives reconnects and respawns. Changing form resets Automatic. Peaceful allies above 70% health gain Haste I, otherwise 2 health. In combat, above 80% grants Speed II, 50–80% grants Absorption I and 2 health, and below 50% grants Absorption II and 4 health. |
| ![](../../assets/forms/parasitic_seed.png){ width="24" height="24" } [Ground Seed Fields](../../tutorials/parasitic-fruit/index.html?lang=en_us#fruit_ground) | A miss leaves a green field of radius 1 for 12 seconds. Eligible mobs and players can pick it up. The caster must wait half a second. The host’s combat state on pickup sets a fresh 5- or 15-second lifetime, keeping the original fruit choice. Missing still spends the seed and starts cooldown. |
| ![](../../assets/forms/spore_bomb.png){ width="24" height="24" } [Infection Spore Bomb](../../tutorials/parasitic-fruit/index.html?lang=en_us#spore) | Press the secondary key to throw a spore bomb. Costs one seed energy with a one-second cooldown. On impact, whitelisted targets within four blocks receive ten seconds of healing spores, restoring one health every three seconds. Others become infected, take periodic damage, briefly glow, lose hunger healing and deal fifteen percent less damage. The explosion itself deals no direct damage. Infection spreads to unprotected targets within 1.5 blocks using the source's remaining duration. Non-player enemies also receive enhanced harmful-effect levels, which can affect periodic damage. Infection poison follows poison ticks and cannot by itself reduce health below one. |
| ![](../../assets/forms/parasitic_seed.png){ width="24" height="24" } [Eating Vanilla Seeds](../../tutorials/parasitic-fruit/index.html?lang=en_us#seed_food) | Hold vanilla seeds in the main hand, sneak and hold Use to eat. Finishing an actual eating action restores one seed energy. Wheat, beetroot, pumpkin, melon and torchflower seeds, plus pitcher pods, qualify. At most eight seed meals may finish in a rolling three-minute window. Wait until eating completes. |

## Resources, passives and spells

| Guide | Trigger and result |
| --- | --- |
| ![](../../assets/forms/parasitic_seed.png){ width="24" height="24" } [Host limit and individual timers](../../tutorials/parasitic-fruit/index.html?lang=en_us#fruit_limit) | Each layer has its own timer of 5 seconds when planted in combat or 15 outside combat. Another hit adds a new layer and leaves older expiry times unchanged. At three layers a team-colored outline appears unless the infection outline takes priority. |
| ![](../../assets/forms/parasitic_seed.png){ width="24" height="24" } [Lingering Clouds and Purification](../../tutorials/parasitic-fruit/index.html?lang=en_us#fruit_cloud) | Land a spore bomb on a block and let targets enter its cloud. A block impact also leaves a cloud two blocks in radius for ten seconds. Unprotected entrants become infected and protected entrants receive healing, using the cloud's remaining lifetime. Explosion infection and cloud pulses are separate effects. Entering the cloud does not itself copy explosion infection. Allay Purification can cure infection and disperse nearby clouds. |
| ![](../../assets/forms/parasitic_seed.png){ width="24" height="24" } [Seed Energy and Combat Recovery](../../tutorials/parasitic-fruit/index.html?lang=en_us#seed_energy) | Energy is capped at ten. Both skills cost one. Restore one every five seconds outside combat or every eight seconds in combat. Recovery stops at the cap. Insufficient energy produces no projectile or new skill cooldown. Recent damage dealt or taken counts as combat, and a nearby attacker can keep combat active longer. |
| ![](../../assets/forms/parasitic_seed.png){ width="24" height="24" } [Plant Growth](../../tutorials/parasitic-fruit/index.html?lang=en_us#crop_growth) | Stand near plants that can still grow. Every second, plants within five blocks each have a five percent chance to receive an extra growth opportunity.  Vanilla random growth is disabled in the film set to isolate this passive. Growth is probabilistic. |
| ![](../../assets/forms/spore_bomb.png){ width="24" height="24" } [Spell Debuff Transmission](../../tutorials/parasitic-fruit/index.html?lang=en_us#debuff_spread) | Apply an eligible spellbook debuff and keep other enemies near its host. Eligible harmful spells cost twenty-five percent more collapse. An enemy continuously within three blocks of a host for 2.5 seconds can inherit its remaining debuffs. Each host creates at most two children, across at most three generations. This is a separate spellbook interaction. Ordinary fruit pulses do not spread to neighbors. Whitelist protection remains active. Fire, native skills and expired effects do not enter this spell transmission chain. |
| ![](../../assets/forms/spore_bomb.png){ width="24" height="24" } [NPC Debuff Boost and Healing Reduction](../../tutorials/parasitic-fruit/index.html?lang=en_us#fruit_npc_debuff) | Apply harmful effects to enemy non-player living targets, or heal an enemy fruit host. Harmful effects gain one extra level against enemy non-player living targets by default. An enemy fruit host receives fifty percent less healing. Stacks further raise applicable fruit levels. An eight-health heal only restores four while fruit healing reduction is active. Transmission copies the existing boosted level without repeatedly boosting each generation. |
| ![](../../assets/forms/parasitic_seed.png){ width="24" height="24" } [Summoning Affinity](../../tutorials/parasitic-fruit/index.html?lang=en_us#fruit_summon) | Cast a Summon-element spellbook spell. Effective spell level gains one, capped at five. The stored scroll level is not permanently changed. |
| ![](../../assets/forms/parasitic_seed.png){ width="24" height="24" } [Fixed Base Health](../../tutorials/parasitic-fruit/index.html?lang=en_us#fruit_health) | Base maximum health is sixteen, replacing the inherited bat sunlight-dependent health configuration. Equipment, extra attributes and other mods can still alter final maximum health. |

## Learnable moves

| Move | Trigger and result |
| --- | --- |
| ![](../../assets/forms/fruit_turret.png){ width="24" height="24" } [Fruit Turret](../../tutorials/parasitic-fruit/index.html?lang=en_us#fruit_turret) | Hold the primary key, point in a direction and left click to plant on ground within 3 blocks below. Release to cancel. Twin Pod fires for 2 every 0.75s. Nut Lobber deals 6 every 2s. Burst Berry blasts for 4 every 3s. Dew Bloom heals allies for 2 every 2s within 5 blocks. Honey Drop homes in to heal 3 every 1.5s. Costs 2 seeds. Cooldown 3s. Seedlings grow from 2 to 10 health in 5s, then last 30s. A fourth plant replaces the oldest. Only you see their timers. |
| ![](../../assets/forms/grudge_vine.png){ width="24" height="24" } [Grudge Vines](../../tutorials/parasitic-fruit/index.html?lang=en_us#grudge_vine) | Tap the secondary key to throw a seed. It bursts on a non-ally and drops from walls and allies. Ground traps arm after 1s. Bind nearby foes within 3 blocks for 5s. Skills and spells remain usable. Teleport or cover yourself with a damaging area to escape. Vines take 2 damage before armor, independently of their victims. Costs 2 seeds. Cooldown 8s. Keep up to two traps for 30s. Only you and whitelisted players can see them. Bosses are immune. |

## Equipment and restrictions

Only the helmet slot accepts standard armor. [Equipment guide](../items/trinkets.md) · Humus Ring, Twin Pod.

## Beacon perks { #perks }

These SSC perks have form-specific effects. Check the beacon page for costs and prerequisites. A perk purchase does not unlock an evolution node.

| Perk | Effect in this form |
| --- | --- |
| Posture Adaptation I | Reduces the ground movement penalty from 20% to 12%. |
| Posture Adaptation II | Replaces rank I. Reduces the ground movement penalty to 6%, without stacking ranks. |
| Echolocation | Passive nighttime sonar. Every 3 seconds, reveals living targets within 32 blocks with 3 seconds of glow. Enemies also receive Weakness I for 3 seconds. Whitelisted targets are exempt from Weakness. Works indoors at night, remains inactive during daytime and does not use skill key 2. |
| Wingbeat | While gliding, press skill key 3 to add 1.5 forward velocity at a direct cost of 1 food point (half a food icon). Requires at least 1 food point. Cooldown 2 seconds. Does not activate Parasitic Spiritfruit or Infection Spore Bomb. |
| Arrow Throw | Right-click while holding an arrow in your main hand to throw it at speed 3.0. Cooldown 1 second. Consumes one arrow outside Creative mode and preserves the arrow type and potion effects. |
| Sunlight Resistance I | In sunlight, grants +3 attack damage attribute while empty-handed or holding an item SSC does not classify as a weapon. Existing attack multipliers still apply. Does not change Seed Energy. |
| Sunlight Resistance II | Replaces rank I. Grants +6 attack damage attribute in total under the same sunlight and hand conditions, without stacking ranks. Existing attack multipliers still apply. Does not change Seed Energy. |
