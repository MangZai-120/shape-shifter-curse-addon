# Disintegration and casting rhythm

If repeated casting slows you down, check the white line on your HUD. **Higher numbers mean greater strain.** The line marks your current safety threshold. The meter fills at twice that value, but the number can continue rising.

## Can I afford another cast?

1. Identify your safety threshold `N` and current disintegration `C`. Handheld scrolls and spellbook casts share a single player meter.
2. Look up the next cast’s base load in [spell levels](levels.md). Adjust for formations, form affinity, inscriptions and proficiency. Successful casts build familiarity with that spell and reduce future strain.
3. Suppose you have 85 load and a threshold of 100. Another 15 brings you exactly to the safe limit. Another 30 puts you at 115 and triggers the first slowdown. An interrupted channel still leaves the portion you already paid.

Above the threshold, spells can fail, deviate or cause backlash. Random failure checks occur during interruptible preparation. A protected release phase retains its protection. Move to cover before the severe slowdowns begin.

## Default penalties

These are the 8.2.0-dev.91 defaults. Each upper endpoint belongs to its row. Two health points equal one heart.

| Current load | If N = 100 | Speed loss | Direct health drain | Visual effects |
| --- | --- | --- | --- | --- |
| C ≤ N | Up to 100 | None | None | None |
| N < C ≤ 1.2N | Over 100 to 120 | 15% | None | None |
| 1.2N < C ≤ 1.4N | Over 120 to 140 | 30% | None | None |
| 1.4N < C ≤ 1.6N | Over 140 to 160 | 40% | 1 per second | None |
| 1.6N < C ≤ 1.8N | Over 160 to 180 | 60% | 1 every 0.5 s | Nausea |
| C > 1.8N | Over 180 | 80% | 2 every 0.5 s | Nausea, blindness and Wither visuals |

Drain bypasses armor and absorption. Creative players avoid this ongoing drain. A lethal tick can still trigger an available Totem of Undying or Nova life. Magic Disorder, Disintegration and Bodily Breakdown are retained legacy effect IDs. Current overload stages are calculated independently.

## Recovering

| Option | Default behavior |
| --- | --- |
| Stop casting | Recovery starts about 6 s after the last increase. Without a book or with a tier I book, recover 5 per second. Tier II gives about 6.67 and tier III about 8.33. |
| Stack recovery formations | Each level adds 20% natural recovery. A tier II book with two levels gives about `5 × 4 ÷ 3 × 1.4 = 9.33` per second. |
| Convert form energy | Outside a cast and above the trigger line, trade 2 compatible form energy each second for 10 points of relief. At levels I–V the trigger lines are 80%, 60%, 40%, 20% and 0% of the safety threshold. |
| [Moon Dust potions](../items/tools.md#moon-dust-potions) | A full bottle removes 60, a tube 20 and a direct splash hit up to 35. |

Changing forms or respawning after death clears current strain and the recovery delay. See [spell anomalies](anomalies.md) for the separate gauges on targets.

## Raising your threshold

Examples of base safety are 90 for Frost Spirit, 120 for Abyssal Overlord, 200 for Spirit Realm Lord and 250 for Red. Unlisted forms default to 100. Temporary sheep transformation retains the original form’s base safety.

Every 600 player spell XP adds 50 safety. The highest capacity formation in your equipped book adds 10 per level. For a Spirit Realm Lord with 600 player spell XP and a level III capacity formation, the total is `200 + 50 + 30 = 280`. Track book upgrade XP and long-term player progress separately.

[Spellbooks and formations](guide.md) · [MCMod reference diagrams](https://www.mcmod.cn/item/1036560.html)
