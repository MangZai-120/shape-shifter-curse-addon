# Red — A Mere Legend

**Learnable moves** · Use the [Moonmarrow Memory Ring](skills.md#familiar-fox) to learn Soul Lantern, Guardian Foxfire. Equip them in the book out of combat.

> "Red is not regression, but another answer.\
> When the Spirit Realm Lord's flame breaks free of its given vow, it grows sharper, shorter — more like a freedom about to slip out of control."

Red can appear temporarily during a Cursed Moon or permanently through the story route. It pairs an area fire ring with a piercing fireball.

---

## Form Profile

| Item | Description |
| --- | --- |
| Registry name | `ssc_addon:familiar_fox_red` |
| Classification | Parallel branch of SP Familiar Fox |
| Affinity | Familiar Fox / Limited-time Red branch |
| Combat role | High-risk Sustained AOE / Foxfire Fireball |

---

## Evolution Requirements

Red has two acquisition paths: a **limited-time random branch** and the **Power of the Moon Scar story path (permanent)**.

### Path 1: Limited-time Random Branch

| Condition | Requirement |
| --- | --- |
| Base form | SP Familiar Fox (`ssc_addon:familiar_fox_spirit_realm_lord`) |
| Trigger | During the Cursed Moon |
| Branch check | First check per Cursed Moon has a **5%** chance to convert to Red |
| Duration | Receives the `ssc_addon_red_expire` tag, lasts **12000 ticks (10 minutes)**, then reverts to SP Familiar Fox |
| Alternate trigger | When the base mod's permanent Familiar Fox evolves with the Moon Essence Cross on a Cursed Moon night, the cross has a 5% chance to grant temporary Red. It returns to Spirit Realm Lord after ten minutes by default |

### Path 2: Power of the Moon Scar Story Path (Permanent)

| Condition | Requirement |
| --- | --- |
| Prerequisite form | SP Familiar Fox (`ssc_addon:familiar_fox_spirit_realm_lord`) |
| Prerequisite advancement | Unlock the hidden advancement "**Power of the Moon Scar**" — collect all books related to the Lord of the Spirit Realm: Moon Scar: Lord of the Spirit Realm Chapters 1–8 + Epilogue (9 books) plus the Familiar Research Record FF-E-013 |
| Guidance hint | Once the advancement is unlocked while in SP Familiar Fox form, you receive a one-time whisper hint guiding you to sleep |
| Trigger | **Stay asleep for 100 ticks (5 seconds) on a Cursed Moon night**. The player automatically wakes and transforms into Red |
| Duration | **Permanent** — it does not expire and revert like the limited-time branch |
| Reversion | While in the story Red state, use the **Moon Essence Cross** at any time to freely revert to SP Familiar Fox (without consuming the item) |
| Note | This path does not apply the `ssc_addon_red_expire` tag, so it is never reverted by the limited-time branch's expiry logic; the two paths are independent |

---

## Active Skills

### Blue Fire Ring (Primary)

The normal ring requires 99 mana to start and 16 to sustain. Every four ticks it spends 1.5 mana. Within six blocks it deals 5 base damage every 16 ticks and adds four seconds of Fox Fire Burn. Cooldown after shutdown is 20 seconds.

With a Blue Fire Amulet, start at 119 mana. The ring spends 2.7 mana per four ticks and hits for 8 within 3.6 blocks every 16 ticks. Burn lasts three seconds and cooldown is 28 seconds. Both rings multiply damage to mobs by 1.5.

### Foxfire Fireball (default secondary)

Spend 20 mana to launch a fireball, with a five-second cooldown. A frontal blast reaches four blocks for 5 magic damage. The projectile pierces targets for 8 magic damage over its first 12 blocks, then slows. The explosion deals up to 6 physical damage. A direct hit can also cause a two-block chain burst for 4 physical damage. Mob damage is multiplied by 1.5.

### Kill empowerment

A kill with an ordinary ring, fireball or their burn on an unprotected target opens a ten-second window. Spend it on a free ring or a free fireball that bypasses normal cooldown. The window cannot stack or refresh. Empowered kills cannot start another window.

---

## Passive Talents

### Soul Reaping

Outside recovery delays Red restores 1.5 mana every half second.

* Kills restore **10 mana** baseline.
* With the ring active, gain 5 more mana and 3 health per kill. Wearing the amulet during a normal or empowered ring raises these bonuses to 10 mana and 5 health.

### Psionic Veil

Red has 120 base mana capacity and starts at 100. At 50 mana, incoming damage is halved. At 96 mana the extra 20% reduction brings the combined reduction to 60%. Low-mana penalties start below 10 and worsen below 5.

### Spirit Incarnation

Red inherits the advanced-spirit status immunities and base Familiar Fox abilities — but this doesn't fully offset its thinner HP pool.

### Potion Bag

While in Red form, hotbar slot 9 auto-receives a Potion Bag. Leaving Red form removes the bag and drops its contents.

### Frail Constitution

Red gains an additional **−4 max HP** adjustment. Its fireball rewards precise positioning.

---

## Weaknesses & Limits

| Limit | Notes |
| --- | --- |
| Lower HP | Max HP further reduced by **4** |
| Mana dependency | Penalties below 10 and 5 mana |
| Engagement risk | Ring needs melee; HP penalty amplifies mistakes |
| Armor limits | No leggings or boots |
| Underwater | Bad for long underwater fights |

---

## Combat Role

| Dimension | SP Familiar Fox | Red |
| --- | --- | --- |
| Acquisition | Moon Essence Cross | 5% Cursed Moon conversion |
| Basic ring | 6 blocks, ~4 dmg / 16 t, 3 s Fox Fire | 6 blocks, ~5 dmg / 16 t, 4 s Fox Fire |
| Amulet ring | 3.6 blocks, ~6 dmg / 20 t | 3.6 blocks, ~8 dmg / 16 t |
| Secondary | Breath, 15 mana, 1 s | Fireball, 20 mana, 5 s |
| Survival | No extra HP penalty | Max HP −4 |

Red emphasizes using an empowered fireball to push HP down, then rolling Blue Fire Ring + Soul Reaping for sustain. Don't drag it into low-mana states, don't eat frontal bursts.

---

## Inner Monologue

> "Vow Three: protect your allies."

[MCMod · Red](https://www.mcmod.cn/item/953996.html)
