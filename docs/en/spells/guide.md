# Spellcasting and Rune Research

This guide covers the default rules for SSCA 8.1.1 on Fabric 1.20.1. Server data packs can adjust costs and balance.

## Equip a book and cast

1. Hold a [Moon Dust Spellbook](https://www.mcmod.cn/item/999131.html), then **sneak and right-click** to open it and insert spell scrolls.
2. Equip the book in the spellbook accessory slot provided by Trinkets, Curios, or Accessories, depending on your installation.
3. Hold the spell-selection key and scroll to select a spell. Press the cast key to use it. Usable scrolls can also be cast directly. See Controls for key bindings.

> You can also bind Previous Spell and Next Spell separately. Look for scrolls in loot chests and trades with librarians or wandering traders, or craft them through research.

| Book level | Spell slots | Formation slots | Book XP for next upgrade |
| --- | ---: | ---: | ---: |
| I | 3 | 1 | 600 |
| II | 5 | 3 | 900 |
| III | 7 | 6 | Maximum level |

Upgrade at the [Spell Preparation Table](https://www.mcmod.cn/item/999132.html) with one Shaping Core in the catalyst slot and one Moondust Pure Crystal in the fuel slot. The book needs no charging. Upgrading resets the book's XP and preserves your player casting XP. The table also equips and removes enhancement formations. Casting adds to your [disintegration](collapse.md).

## From found scroll to research entry

1. Put one unanalyzed scroll and one [blank formation paper](https://www.mcmod.cn/item/999880.html) in the [Spell Research Table](https://www.mcmod.cn/item/999133.html). Clear the output. Analysis takes 10 seconds by default, spends the paper, and retains the scroll. Researchable spells also produce a reference diagram.
2. Identify runes in the Research Notes. Once you reach Rank I, keep a matching diagram from this world in your inventory and fill the foundation slots by hand. Projecting a known spell from the catalog displays a reference overlay.
3. Run a free test before completing the formation. Successful completion spends paper, ink for the runes used, and raw moondust, then records the spell in the catalog. An empty outer ring yields a normal scroll. A valid enhancement ring yields a rune scheme.
4. Complete a tier-I formation, then use valid foundations one tier above your current rank for free advancement training up to Rank V. The spell determines its maximum scroll tier. Rune rules, diagrams, and schemes are tied to the world.

[Watch the 18-part Spell Research Table tutorial](../../tutorials/spell-research/index.html)

### Rune slots and material costs

Identify Source, Gain and Stability in the notes to start rank I research. There are seven elemental and eleven functional runes. Left-click to fill, right-click to erase and rerun the trial after editing. [MCMod · Runes](https://www.mcmod.cn/item/1047377.html)

| Rank | I | II | III | IV | V |
| --- | ---: | ---: | ---: | ---: | ---: |
| Gold foundation | 3 | 3 | 5 | 11 | 19 |
| Blue outer ring | 0 | 5 | 5 | 8 | 12 |

Foundation order determines the spell. Leave the ring empty for a normal scroll or fill it for a scheme. Spend one paper per craft and one raw moondust per filled slot. Group functional runes under normal ink and elemental runes by school. Halve each count and round up separately. For example, a full rank II layout with three Fire and five functional runes costs one paper, eight dust, two Fire inks and three normal inks. The arrangement still has to pass the trial.

Research and upgrades can draw materials from your inventory. For analysis, learning and scribing, put materials in the designated slots.

## Scroll upgrades and maintenance

| Action | Where | Requirements and result |
| --- | --- | --- |
| Upgrade | Research Table · Rune Upgrade | Build the next-tier foundation with an empty outer ring and insert an analyzed scroll of the same spell one tier below. Default ink cost equals the target tier. Pure crystal cost is the target tier minus two, with a minimum of zero. Charges, cooldown, imprint, and pocket binding carry over. The selected casting tier resets. |
| Imprint | Preparation Table · Scroll Preparation | Pair a scheme from this world with an analyzed scroll of the same spell and tier. The scheme is consumed. Charges, cooldown, selected casting tier, and pocket binding carry over. |
| Repair | Preparation Table · Scroll Preparation | By default, one matching ink and two raw moondust restore all charges on an eligible scroll. |
| Dismantle | Preparation Table · Scroll Preparation | Consumes the scroll and returns raw moondust equal to half its tier, rounded up by default. A bound pocket space remains in the world. |

## Enhancement formations

Analyze a found formation and hold use to consume it and record its school, variant, and tier. Learn it at the research table with raw moondust, normally twice its tier. You can then scribe copies using one blank paper and matching ink equal to its tier. Universal formations use normal ink and have four separately learned variants. Equip the resulting formation in a book slot. Rune schemes imprint individual scrolls.

[MCMod · Spell items and formation inks](https://www.mcmod.cn/item/list/24327-1.html)

### Choosing formations

[Fire](https://www.mcmod.cn/item/999912.html) opposes [Ice](https://www.mcmod.cn/item/999913.html), [Lunar](https://www.mcmod.cn/item/999914.html) opposes [Curse](https://www.mcmod.cn/item/999915.html), and [Summon](https://www.mcmod.cn/item/999916.html) opposes [Void](https://www.mcmod.cn/item/999917.html). Each level adds 12% damage and cuts cooldown by 5% for its school, reversing both for its opposite. Disintegration gain rises 10% for both and 2.5% for other schools. Equal opposing levels cancel the damage and cooldown changes, but both costs remain.

[Space](https://www.mcmod.cn/item/999918.html) has no opposite. Each level reduces Space cooldown by 5% and increases range by 6% without changing damage. Disintegration gain rises 10% for Space and 2.5% elsewhere.

[Universal](https://www.mcmod.cn/item/999919.html) variants can raise the safe threshold by 10 per level, increase casting XP by 10% per level or speed natural recovery by 20% per level. The fourth spends two form energy per second to remove ten disintegration while idle above its trigger, which drops from 80% of the safe threshold to zero. Only the natural recovery variant stacks. Other variants use their highest equipped level.
