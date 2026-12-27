# Spell anomalies and reactions

For Fierce Frost, fill either Fire or Frost on an enemy, then fill the other **within 5 seconds**. One hit of each seldom fills both. Use the buildup column in [spell levels](levels.md) to estimate how many eligible hits remain.

## Reading the target’s gauges

1. Each of seven schools has a separate **500-point** cap. Partial gauges share a 20-second retention timer that refreshes on new buildup.
2. The first full gauge triggers its basic effect and stays full for 5 seconds. Further hits of that school cannot trigger it again during the hold. A different newly filled gauge refreshes all still-full indicators to 5 seconds.
3. When another school fills inside the link window, the combination replaces its basic effect. Both triggers spend their opportunity to react. Indicator and debuff timers run independently.

The caster’s own meter tracks [disintegration](collapse.md). See the [status guide](../effects/debuffs.md) for the icons and the differences between Frozen, Frost Freeze and Frost Fall.

## Single-school triggers

| School | Default effect |
| --- | --- |
| Fire | Deal 8 fire reaction damage immediately. |
| Frost | [Freeze](https://www.mcmod.cn/item/1038982.html) for 5 s. A valid hit can break the ice early and leave a three-second slow. |
| Lunar | Lunar Eclipse I halves healing for 6 s. |
| Curse | Withering Curse I reduces outgoing damage by 20% for 6 s. |
| Summon | Spirit Mark I increases incoming summon damage by 25% for 8 s. |
| Void | Void Erosion I increases incoming spell damage by 15% for 6 s. |
| Space | Boundary Bind slows movement by 30% for 5 s and restricts Blink, Recall and Pocket Space travel. |

## All 21 combinations

Order does not change the combination, but the first school still determines the initial basic effect.

| Pair | Result |
| --- | --- |
| Fire + Frost | Deal 8 magic reaction damage in a five-block radius. Fierce Frost slows survivors by 50% for 5 s. |
| Fire + Lunar | Lunar Eclipse II reduces healing by 75% for 6 s. |
| Fire + Curse | Apply Withering Curse I in a three-block radius for 5 s. |
| Fire + Summon | Flame Spirit lasts 6 s. Each of the next three eligible summon hits adds 2 fire reaction damage. |
| Fire + Void | Deal 4 magic reaction damage immediately. |
| Fire + Space | A three-block-radius Flame Field deals 1 fire reaction damage per second for 5 s. |
| Frost + Lunar | Extend Lunar Eclipse to at least 9 s. |
| Frost + Curse | Withering Curse III reduces outgoing damage by 35% for 6 s. |
| Frost + Summon | Frost Hunt adds 6 magic reaction damage to the next eligible summon hit within 6 s. |
| Frost + Void | Deal 6 magic reaction damage immediately. |
| Frost + Space | Ice Lock prevents sprinting for 5 s. |
| Lunar + Curse | Extend both Lunar Eclipse and Withering Curse to at least 9 s. |
| Lunar + Summon | Spirit Moon lasts 6 s. Each eligible summon hit heals the summoner for up to 1 health, capped at 4 actual healing. |
| Lunar + Void | Void Erosion II increases incoming spell damage by 25% for 6 s. |
| Lunar + Space | Apply Lunar Eclipse I in a three-block radius for 5 s. |
| Curse + Summon | Ill-Fated Spirit halves damage dealt to summons for 6 s. |
| Curse + Void | Apply Withering Curse II and Void Erosion II for 6 s. Outgoing damage falls by 30% and incoming spell damage rises by 25%. |
| Curse + Space | Apply Withering Curse I and Ice Lock in a three-block radius for 5 s. |
| Summon + Void | Spirit Mark II increases incoming summon damage by 40% for 8 s. |
| Summon + Space | Apply Spirit Mark I in a three-block radius for 8 s. |
| Void + Space | Apply Void Erosion I in a three-block radius for 5 s. |

## Overlapping effects

- Shattered Ice Slow, Boundary Bind and Fierce Frost use the strongest slow.
- A hit eligible for both Spirit Mark and Void Erosion uses the larger vulnerability. Withering Curse and Ill-Fated Spirit likewise use the stronger reduction against summons.
- Flame Spirit, Frost Hunt and Spirit Moon rely on hit or healing budgets created by actual reactions. An icon alone cannot tell you how much remains.

[MCMod anomaly reference](https://www.mcmod.cn/item/1040547.html)
