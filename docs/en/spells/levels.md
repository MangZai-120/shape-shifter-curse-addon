# Spell levels and base values

These 169 entries use the 8.2.0-dev.91 defaults. Click a spell title to return to the [casting guide](catalog.md). The code beneath each name is its command path, for example `/ssc_addon give_unanalyzed_scroll fire_bolt 2`.

- **Cooldown** assumes a full-use scroll in a book and rounds to game ticks. Remaining uses, formations and affinity can change it. Level 2 Lunar Phase takes 367 ticks, or 18.35 s.
- **Base load** is disintegration before mastery, inscriptions, equipment and form effects. Interrupted channels keep the portion paid.
- **Power** is the configured scaling value. Lunar Mend uses healing and Frost Armor grants absorption. Multi-hit spells and summons have their own damage rules. A dash means no generic power.
- **Buildup** covers the spell’s own eligible hits. Reach 500 points to trigger an [elemental anomaly](anomalies.md). [Summon Lunar Spirit](#summon_lunar_spirit) and [Domain](#domain) apply additional buildup through separate effects described in their sections.

[Fire](#school-fire) · [Frost](#school-ice) · [Lunar](#school-lunar) · [Curse](#school-curse) · [Summoning](#school-summon) · [Void](#school-void) · [Space](#school-space)

## Fire { #school-fire }

### [Fire Bolt](catalog.md#school-fire) { #fire_bolt }

`fire_bolt`

| Level | Cooldown (s) | Base load | Power | Buildup |
| --- | --- | --- | --- | --- |
| 1 · White | 10 | 15 | 5 | 120 |
| 2 · Green | 8 | 17 | 6.25 | 153 |
| 3 · Blue | 6 | 19 | 6.25 | 185 |
| 4 · Purple | 4.5 | 21 | 7.5 | 218 |
| 5 · Orange | 3 | 23 | 9 | 250 |

### [Flame Nova](catalog.md#school-fire) { #flame_nova }

`flame_nova`

| Level | Cooldown (s) | Base load | Power | Buildup |
| --- | --- | --- | --- | --- |
| 1 · White | 12 | 20 | 4 | 180 |
| 2 · Green | 12 | 25 | 5 | 215 |
| 3 · Blue | 9 | 31 | 5 | 250 |
| 4 · Purple | 9 | 39 | 6 | 285 |
| 5 · Orange | 6 | 49 | 6 | 320 |

### [Meteor](catalog.md#school-fire) { #meteor }

`meteor`

| Level | Cooldown (s) | Base load | Power | Buildup |
| --- | --- | --- | --- | --- |
| 1 · White | 20 | 30 | 8 | 240 |
| 2 · Green | 17.6 | 36 | 10 | 275 |
| 3 · Blue | 15.5 | 43 | 12 | 310 |
| 4 · Purple | 13.65 | 52 | 13 | 345 |
| 5 · Orange | 12 | 62 | 14 | 380 |

### [Taotie Sovereign](catalog.md#school-fire) { #taotie_sovereign }

`taotie_sovereign`

| Level | Cooldown (s) | Base load | Power | Buildup |
| --- | --- | --- | --- | --- |
| 1 · White | 45 | 30 | — | 160 |
| 2 · Green | 42 | 36 | — | 190 |
| 3 · Blue | 39 | 42 | — | 220 |
| 4 · Purple | 36 | 48 | — | 250 |
| 5 · Orange | 33 | 54 | — | 280 |

### [EXPLOSION](catalog.md#school-fire) { #explosion }

`explosion`

| Level | Cooldown (s) | Base load | Power | Buildup |
| --- | --- | --- | --- | --- |
| 1 · Red | 180 | 300 | 250 | 500 |



## Frost { #school-ice }

### [Frost Spike](catalog.md#school-ice) { #frost_spike }

`frost_spike`

| Level | Cooldown (s) | Base load | Power | Buildup |
| --- | --- | --- | --- | --- |
| 1 · White | 10 | 15 | 6 | 180 |
| 2 · Green | 8 | 19 | 7.5 | 210 |
| 3 · Blue | 6 | 23 | 9 | 240 |
| 4 · Purple | 4.5 | 29 | 10.125 | 270 |
| 5 · Orange | 3 | 37 | 11 | 300 |

### [Ice Barrage](catalog.md#school-ice) { #ice_barrage }

`ice_barrage`

| Level | Cooldown (s) | Base load | Power | Buildup |
| --- | --- | --- | --- | --- |
| 1 · White | 15 | 30 | 4 | 70 |
| 2 · Green | 12.5 | 36 | 5 | 83 |
| 3 · Blue | 10 | 43 | 6.25 | 95 |
| 4 · Purple | 9 | 52 | 7.812 | 108 |
| 5 · Orange | 8 | 62 | 9.766 | 120 |

### [Frost Nova](catalog.md#school-ice) { #frost_nova }

`frost_nova`

| Level | Cooldown (s) | Base load | Power | Buildup |
| --- | --- | --- | --- | --- |
| 1 · White | 20 | 35 | 3 | 280 |
| 2 · Green | 18 | 44 | 3.75 | 315 |
| 3 · Blue | 16.2 | 55 | 4.5 | 350 |
| 4 · Purple | 14.6 | 68 | 5.25 | 385 |
| 5 · Orange | 12 | 85 | 6 | 420 |

### [Frost Armor](catalog.md#school-ice) { #frost_armor }

`frost_armor`

| Level | Cooldown (s) | Base load | Power | Buildup |
| --- | --- | --- | --- | --- |
| 1 · White | 25 | 25 | 8 | 0 |
| 2 · Green | 23.35 | 30 | 12 | 0 |
| 3 · Blue | 21.65 | 36 | 16 | 0 |
| 4 · Purple | 20 | 43 | 20 | 0 |
| 5 · Orange | 18.35 | 52 | 24 | 0 |

### [Frost Rampart](catalog.md#school-ice) { #frost_wall }

`frost_wall`

| Level | Cooldown (s) | Base load | Power | Buildup |
| --- | --- | --- | --- | --- |
| 1 · White | 20 | 25 | 8 | 0 |
| 2 · Green | 18 | 30 | 10 | 0 |
| 3 · Blue | 16 | 35 | 12 | 0 |
| 4 · Purple | 14 | 40 | 14 | 0 |
| 5 · Orange | 12 | 45 | 16 | 0 |



## Lunar { #school-lunar }

### [Moonlight Arrow](catalog.md#school-lunar) { #moonlight_arrow }

`moonlight_arrow`

| Level | Cooldown (s) | Base load | Power | Buildup |
| --- | --- | --- | --- | --- |
| 1 · White | 10 | 12 | 4 | 140 |
| 2 · Green | 8.5 | 15 | 5 | 170 |
| 3 · Blue | 7 | 19 | 6 | 200 |
| 4 · Purple | 6 | 23 | 7 | 230 |
| 5 · Orange | 5 | 29 | 8 | 260 |

### [Lunar Mend](catalog.md#school-lunar) { #lunar_mend }

`lunar_mend`

| Level | Cooldown (s) | Base load | Power | Buildup |
| --- | --- | --- | --- | --- |
| 1 · White | 12 | 20 | 5 | 0 |
| 2 · Green | 12 | 24 | 7 | 0 |
| 3 · Blue | 9 | 29 | 9 | 0 |
| 4 · Purple | 9 | 35 | 11 | 0 |
| 5 · Orange | 6 | 41 | 13 | 0 |

### [Lunar Veil](catalog.md#school-lunar) { #lunar_veil }

`lunar_veil`

| Level | Cooldown (s) | Base load | Power | Buildup |
| --- | --- | --- | --- | --- |
| 1 · White | 25 | 25 | — | 0 |
| 2 · Green | 22.5 | 30 | — | 0 |
| 3 · Blue | 20 | 36 | — | 0 |
| 4 · Purple | 17.5 | 43 | — | 0 |
| 5 · Orange | 15 | 52 | — | 0 |

### [Lunar Phase](catalog.md#school-lunar) { #lunar_phase }

`lunar_phase`

| Level | Cooldown (s) | Base load | Power | Buildup |
| --- | --- | --- | --- | --- |
| 1 · White | 20 | 25 | — | 0 |
| 2 · Green | 18.35 | 30 | — | 0 |
| 3 · Blue | 16.65 | 36 | — | 0 |
| 4 · Purple | 15 | 43 | — | 0 |
| 5 · Orange | 13.35 | 52 | — | 0 |

### [Returning Moon](catalog.md#school-lunar) { #returning_moon }

`returning_moon`

| Level | Cooldown (s) | Base load | Power | Buildup |
| --- | --- | --- | --- | --- |
| 1 · White | 16 | 20 | 2 | 100 |
| 2 · Green | 14.4 | 24 | 3 | 125 |
| 3 · Blue | 12.8 | 28 | 4 | 150 |
| 4 · Purple | 11.2 | 32 | 5 | 175 |
| 5 · Orange | 9.6 | 36 | 6 | 200 |



## Curse { #school-curse }

### [Curse Mark](catalog.md#school-curse) { #curse_mark }

`curse_mark`

| Level | Cooldown (s) | Base load | Power | Buildup |
| --- | --- | --- | --- | --- |
| 1 · White | 15 | 15 | — | 160 |
| 2 · Green | 13.75 | 18 | — | 190 |
| 3 · Blue | 12.5 | 22 | — | 220 |
| 4 · Purple | 11.25 | 26 | — | 250 |
| 5 · Orange | 10 | 31 | — | 280 |

### [Dread Whisper](catalog.md#school-curse) { #dread_whisper }

`dread_whisper`

| Level | Cooldown (s) | Base load | Power | Buildup |
| --- | --- | --- | --- | --- |
| 1 · White | 20 | 18 | — | 200 |
| 2 · Green | 17.5 | 22 | — | 235 |
| 3 · Blue | 15 | 26 | — | 270 |
| 4 · Purple | 12.5 | 31 | — | 305 |
| 5 · Orange | 10 | 37 | — | 340 |

### [Corrupt Mist](catalog.md#school-curse) { #corrupt_mist }

`corrupt_mist`

| Level | Cooldown (s) | Base load | Power | Buildup |
| --- | --- | --- | --- | --- |
| 1 · White | 20 | 28 | — | 60 |
| 2 · Green | 20 | 34 | — | 70 |
| 3 · Blue | 17.5 | 40 | — | 80 |
| 4 · Purple | 15.5 | 48 | — | 90 |
| 5 · Orange | 12 | 58 | — | 100 |

### [Wrath Mark](catalog.md#school-curse) { #wrath_mark }

`wrath_mark`

| Level | Cooldown (s) | Base load | Power | Buildup |
| --- | --- | --- | --- | --- |
| 1 · White | 50 | 38 | 2 | 160 |
| 2 · Green | 50 | 45 | 4 | 190 |
| 3 · Blue | 45.85 | 53 | 6 | 220 |
| 4 · Purple | 41.65 | 60 | 8 | 250 |
| 5 · Orange | 37.5 | 68 | 10 | 280 |

### [Vicious Circle](catalog.md#school-curse) { #curse_circle }

`curse_circle`

| Level | Cooldown (s) | Base load | Power | Buildup |
| --- | --- | --- | --- | --- |
| 1 · White | 24 | 25 | 4 | 160 |
| 2 · Green | 21.6 | 30 | 5 | 190 |
| 3 · Blue | 19.2 | 35 | 6 | 220 |
| 4 · Purple | 16.8 | 40 | 7 | 250 |
| 5 · Orange | 14.4 | 45 | 8 | 280 |



## Summoning { #school-summon }

### [Summon Lunar Spirit](catalog.md#school-summon) { #summon_lunar_spirit }

`summon_lunar_spirit`

| Level | Cooldown (s) | Base load | Power | Buildup |
| --- | --- | --- | --- | --- |
| 1 · White | 40 | 35 | — | 0 |
| 2 · Green | 36.25 | 42 | — | 0 |
| 3 · Blue | 32.5 | 50 | — | 0 |
| 4 · Purple | 28.75 | 61 | — | 0 |
| 5 · Orange | 25 | 72 | — | 0 |

The summoning action adds zero buildup. Each lunar spirit bolt that hits and deals damage adds **25, 29, 33, 36 or 40 Summoning buildup**, based on the effective spell level I–V when the spirit was summoned.

### [Companion Resonance](catalog.md#school-summon) { #companion_resonance }

`companion_resonance`

| Level | Cooldown (s) | Base load | Power | Buildup |
| --- | --- | --- | --- | --- |
| 1 · White | 25 | 15 | — | 0 |
| 2 · Green | 22.5 | 18 | — | 0 |
| 3 · Blue | 20 | 22 | — | 0 |
| 4 · Purple | 17.5 | 26 | — | 0 |
| 5 · Orange | 15 | 31 | — | 0 |

### [Beep Sheep](catalog.md#school-summon) { #beep_sheep }

`beep_sheep`

| Level | Cooldown (s) | Base load | Power | Buildup |
| --- | --- | --- | --- | --- |
| 1 · White | 35 | 20 | — | 220 |
| 2 · Green | 30 | 24 | — | 255 |
| 3 · Blue | 25 | 29 | — | 290 |
| 4 · Purple | 22.5 | 35 | — | 325 |
| 5 · Orange | 20 | 41 | — | 360 |

### [Calamity Pact](catalog.md#school-summon) { #calamity_pact }

`calamity_pact`

| Level | Cooldown (s) | Base load | Power | Buildup |
| --- | --- | --- | --- | --- |
| 1 · White | 65 | 25 | — | 0 |
| 2 · Green | 60 | 30 | — | 0 |
| 3 · Blue | 55 | 35 | — | 0 |
| 4 · Purple | 50 | 40 | — | 0 |
| 5 · Orange | 45 | 45 | — | 0 |

### [Summon Stone Golem](catalog.md#school-summon) { #summon_stone_golem }

`summon_stone_golem`

| Level | Cooldown (s) | Base load | Power | Buildup |
| --- | --- | --- | --- | --- |
| 1 · White | 50 | 40 | 4 | 45 |
| 2 · Green | 45 | 48 | 5 | 55 |
| 3 · Blue | 40 | 56 | 6 | 65 |
| 4 · Purple | 35 | 64 | 7 | 75 |
| 5 · Orange | 30 | 72 | 8 | 85 |



## Void { #school-void }

### [Void Devour](catalog.md#school-void) { #void_devour }

`void_devour`

| Level | Cooldown (s) | Base load | Power | Buildup |
| --- | --- | --- | --- | --- |
| 1 · White | 15 | 22 | 6 | 210 |
| 2 · Green | 13.25 | 26 | 7.02 | 245 |
| 3 · Blue | 11.5 | 32 | 7.98 | 280 |
| 4 · Purple | 9.75 | 38 | 9 | 315 |
| 5 · Orange | 8 | 46 | 10.02 | 350 |

### [Void Erosion](catalog.md#school-void) { #void_erosion }

`void_erosion`

| Level | Cooldown (s) | Base load | Power | Buildup |
| --- | --- | --- | --- | --- |
| 1 · White | 20 | 20 | — | 190 |
| 2 · Green | 18 | 25 | — | 225 |
| 3 · Blue | 16 | 31 | — | 260 |
| 4 · Purple | 14 | 39 | — | 295 |
| 5 · Orange | 12 | 49 | — | 330 |

### [Death Is the End of Everything](catalog.md#school-void) { #death_finale }

`death_finale`

| Level | Cooldown (s) | Base load | Power | Buildup |
| --- | --- | --- | --- | --- |
| 1 · Red | 180 | 300 | 100 | 500 |

### [False Witchcraft](catalog.md#school-void) { #false_witchcraft }

`false_witchcraft`

| Level | Cooldown (s) | Base load | Power | Buildup |
| --- | --- | --- | --- | --- |
| 1 · White | 40 | 30 | — | 0 |
| 2 · Green | 35 | 40 | — | 0 |
| 3 · Blue | 30 | 50 | — | 0 |
| 4 · Purple | 24 | 60 | — | 0 |
| 5 · Orange | 18 | 70 | — | 0 |

### [Light Eater](catalog.md#school-void) { #light_eater }

`light_eater`

| Level | Cooldown (s) | Base load | Power | Buildup |
| --- | --- | --- | --- | --- |
| 1 · White | 10 | 15 | 4 | 140 |
| 2 · Green | 9 | 18 | 5 | 170 |
| 3 · Blue | 8 | 21 | 6 | 200 |
| 4 · Purple | 7 | 24 | 7 | 230 |
| 5 · Orange | 6 | 27 | 8 | 260 |



## Space { #school-space }

### [Space Blink](catalog.md#school-space) { #space_blink }

`space_blink`

| Level | Cooldown (s) | Base load | Power | Buildup |
| --- | --- | --- | --- | --- |
| 1 · White | 16 | 30 | — | 0 |
| 2 · Green | 14 | 38 | — | 0 |
| 3 · Blue | 12 | 47 | — | 0 |
| 4 · Purple | 10 | 59 | — | 0 |
| 5 · Orange | 8 | 73 | — | 0 |

### [Space Stride](catalog.md#school-space) { #space_stride }

`space_stride`

| Level | Cooldown (s) | Base load | Power | Buildup |
| --- | --- | --- | --- | --- |
| 1 · White | 20 | 12 | — | 0 |
| 2 · Green | 20 | 15 | — | 0 |
| 3 · Blue | 17 | 19 | — | 0 |
| 4 · Purple | 17 | 23 | — | 0 |
| 5 · Orange | 14 | 29 | — | 0 |

### [Space Recall](catalog.md#school-space) { #space_recall }

`space_recall`

| Level | Cooldown (s) | Base load | Power | Buildup |
| --- | --- | --- | --- | --- |
| 1 · White | 60 | 60 | — | 0 |
| 2 · Green | 52.5 | 72 | — | 0 |
| 3 · Blue | 45 | 86 | — | 0 |
| 4 · Purple | 37.5 | 103 | — | 0 |
| 5 · Orange | 30 | 124 | — | 0 |

### [Pocket Space](catalog.md#school-space) { #pocket_space }

`pocket_space`

| Level | Cooldown (s) | Base load | Power | Buildup |
| --- | --- | --- | --- | --- |
| 1 · White | 60 | 30 | — | 0 |
| 2 · Green | 52.5 | 36 | — | 0 |
| 3 · Blue | 45 | 43 | — | 0 |
| 4 · Purple | 37.5 | 52 | — | 0 |
| 5 · Orange | 30 | 62 | — | 0 |

### [Domain](catalog.md#school-space) { #domain }

`domain`

The zero in the table refers to the start of casting. Once the domain is fully open, eligible targets inside its inner sphere gain **200 Space buildup**. Every 40 ticks (2 s), it checks again and applies **50** to each eligible target currently inside, including new arrivals. Creative players are excluded.

| Level | Cooldown (s) | Base load | Power | Buildup |
| --- | --- | --- | --- | --- |
| 1 · Red | 180 | 300 | — | 0 |

### [Banishment](catalog.md#school-space) { #banishment }

`banishment`

| Level | Cooldown (s) | Base load | Power | Buildup |
| --- | --- | --- | --- | --- |
| 1 · White | 70 | 60 | — | 0 |
| 2 · Green | 61.25 | 72 | — | 0 |
| 3 · Blue | 52.5 | 96 | — | 0 |
| 4 · Purple | 43.75 | 108 | — | 0 |
| 5 · Orange | 35 | 132 | — | 0 |

### [Finality](catalog.md#school-space) { #finality }

`finality`

| Level | Cooldown (s) | Base load | Power | Buildup |
| --- | --- | --- | --- | --- |
| 1 · Red | 120 | 200 | 15 | 35 |
