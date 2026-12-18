# Fluorescent — Deep Sea Glow

**Learnable moves** · Use the [Evolution Memory Stone](skills.md#fluorescent) to learn Prism Pearl, Ricochet Light. Equip them in the book out of combat. You can also select this branch at level 50 on the [evolution tree](upgrade_axolotl.md).

Fluorescent is the Evolution Stone SP branch of the axolotl line — an amphibious form built around **moisture management, tidal control, and charged laser bursts**. Nearly unbeatable in water, it must carefully manage moisture on land.

!!! warning "Irreversible"
    Unlike vanilla SSC SP forms, all SP forms in this addon **cannot** be reverted with inhibitors.

***

## Form Profile

| Item | Description |
| --- | --- |
| Classification | Permanent Axolotl · Evolution Stone branch |
| Combat role | Water control / Charged laser burst / Survival |

***

## Evolution Requirements

| Condition | Requirement |
| --- | --- |
| Base form | Permanent Axolotl (`shape-shifter-curse:axolotl_3`) or level 50 Upgrade Axolotl with Fluorescent selected |
| Evolution item | Evolution Stone |

***

## Active Skills

### Tidal Surge (Secondary Skill Key)

* Charge **25 ticks (1.25s)** with 50% slow; then fire a tidal ball flying 4 blocks/s for 8 seconds.
* Press again mid-flight to trigger **deceleration & tether**: a 6-block water field centered on the ball tethers non-whitelisted creatures for **8.5s**; tethered targets beyond 6 blocks are pulled back linearly.
* CD **160 ticks (8s)**.
* With the Sea Crystal Pendant, the charge becomes a one-shot dash-blast ball — sprint acceleration, AoE damage and slow on explosion.

### Magic Circle Laser (Primary Skill Key)

* Base: charge **7s** fully immobilized, then fire a **32-block** straight laser dealing ~**120** magic damage to non-whitelisted targets along the line.
* With the Sea Crystal Pendant: three circles unfold behind you; within a **5s window**, each press fires a compact laser — 24-block range, 0.75-block radius, 12 physical × 4 hits per laser, +6s CD each; window ends after 3 lasers or 5s idle. -50% movement throughout, 10° auto-aim cone. CD cap **1200 ticks (60s)**.

***

## Passive Talents

### Slime Membrane

**20%** chance to fully dodge physical attacks (melee, projectiles, thorns, cactus, darts); excludes magic, fire, lava, suffocation, hunger, void. Passive defense — ignores whitelist.

### Mucus Slow Fall

Complete immunity to fall damage.

### Moisture Drain

* Out of water and no rain: **3 moisture per second** (1.5%/s).
* At zero moisture: 2 dehydration damage per second (armor-piercing).
* On fire with ≥10 moisture: auto-extinguish for 10 moisture per second.

### Water Affinity

Inherited axolotl instincts — water breathing, underwater vision, swim speed, carnivorous diet, no helmet.

***

## Story Form: Aling { #aling }

As Fluorescent, collect the seven [Chronicle of Azure Harbor books](../lore/azure_harbor.md) from loot chests and earn the Fluorescent advancement. On a Cursed Moon night, stay asleep for **100 ticks (5 seconds)** to transform permanently into **Aling**. Waking early cancels that attempt. You can later use the Moon Essence Cross to return to Fluorescent without consuming the item.

- On dry ground Aling loses 3 moisture every 27 ticks, compared with every 20 ticks for Fluorescent. The Vegetation perk cuts that loss to 1 per interval.
- Aling has the triple Array Laser without the pendant. Its range, damage, and hit radius are 1.2 times those of the pendant-equipped Fluorescent version.
- The normal tidal orb flies and tethers for 20% longer. During a tether it attempts 4 physical damage per second, or 6 against unprotected non-player targets. The pendant changes this into a detonation and slow.
- The form grants +2 maximum health. Inherited moisture thresholds also affect the total.

[Aling gameplay tutorial](../../tutorials/aling/index.html?lang=en_us) · [MCMod entry](https://www.mcmod.cn/item/984308.html)

***

## Weaknesses

| Limitation | Description |
| --- | --- |
| Moisture dependency | Continuous drain on land; dehydration damage at zero |
| No helmet | Inherited axolotl restriction |
| Sluggish on land | Reduced land movement speed |
| Charge risk | Fully immobilized while charging the laser |

[MCMod · Fluorescent](https://www.mcmod.cn/item/987010.html)
