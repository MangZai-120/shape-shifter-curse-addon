# Energy devices and potions

Choose the resource first. **Universal Energy** replenishes form resources, **Compressed Energy** restores hunger, and **Moon Dust** lowers casting strain.

## Set up a bottling line

1. Place an extractor with its opening facing you. Put a tank directly beside it and a bottler against the network. See [crafting recipes](recipes.md#bench).
2. In a familiar form with usable mana, enter the extractor from the front. Every 5 ticks, 2 mana become 3 units of stored machine energy. Use the tank to check the network total and capacity.
3. Put glass bottles in the bottler inputs and choose manual or automatic operation. One lane needs 25 energy and one bottle per cycle. Running all three lanes together takes 75 energy and three bottles.
4. Feed empties with top or side hoppers and extract completed bottles from below into potion storage. If production stalls, check the output slots, energy supply and direct adjacency.

| Device | Capacity and operation |
| --- | --- |
| [Energy Extractor](https://www.mcmod.cn/item/987015.html) | Holds 200 as a buffer. At 20 ticks per second, uninterrupted operation adds 12 per second. |
| [Energy Storage Tank](https://www.mcmod.cn/item/987011.html) | Adds 1,000 capacity. Adjacent tanks and extractors share a network. Leave space in neighboring tanks before dismantling. Removing an isolated tank loses its energy. |
| [Energy Bottler](https://www.mcmod.cn/item/987012.html) | Three lanes take 60 ticks (3 s) per cycle. Each output holds eight bottles. |
| [Potion Storage Box](https://www.mcmod.cn/item/987014.html) | Eight slots of up to eight bottles. Accepts hopper automation for Universal Energy Potions. |
| [Energy Converter](https://www.mcmod.cn/item/987013.html) | Use to toggle. Converts outward at 16 Team Reborn E per SSCA energy, capped at 512 E per tick. Supports push and pull. |
| [Creative Energy Tank](https://www.mcmod.cn/item/987020.html) | Creative testing device. Refills the connected tanks every second without adding counted capacity. |

## Drinking, splash and lingering variants

For each group below, brew a drinking bottle with gunpowder for a splash version, then add dragon’s breath for a lingering one. Aim near the target’s feet and allow for distance falloff.

| Drink | Splash | Lingering |
| --- | --- | --- |
| ![](../../assets/reference/item/universal_energy_potion.png){ width="30" } [Universal Energy Potion](https://www.mcmod.cn/item/987019.html) | ![](../../assets/reference/item/universal_energy_potion_splash.png){ width="30" } [Splash Universal Energy Potion](https://www.mcmod.cn/item/997744.html) | ![](../../assets/reference/item/universal_energy_potion_lingering.png){ width="30" } [Lingering Universal Energy Potion](https://www.mcmod.cn/item/997743.html) |
| ![](../../assets/reference/item/infinite_energy_potion.png){ width="30" } [Infinite Compressed Energy Potion](https://www.mcmod.cn/item/958826.html) | ![](../../assets/reference/item/infinite_energy_potion_splash.png){ width="30" } [Splash Infinite Compressed Energy Potion](https://www.mcmod.cn/item/958825.html) | ![](../../assets/reference/item/infinite_energy_potion_lingering.png){ width="30" } [Lingering Infinite Compressed Energy Potion](https://www.mcmod.cn/item/958827.html) |
| [Wither Potion](https://www.mcmod.cn/item/987018.html) | [Splash Wither Potion](https://www.mcmod.cn/item/988617.html) | [Lingering Wither Potion](https://www.mcmod.cn/item/988618.html) |

### Universal Energy

The bottler produces this potion. A full dose normally restores 25 compatible form resource points, such as Allay mana, mist blood, frost or soul energy. Parasitic Fruit Bat gets 2 seeds. Nova and forms without a compatible pool cannot use it to recharge. Drinking returns the glass bottle. Splash strength falls with distance and each lingering application uses half a dose. Hunger is unchanged.

### Infinite Compressed Energy

Craft the first bottle with the [special recipe](recipes.md#special). The empty bottle recharges after use. Wait 10, 15 or 20 seconds for the drink, splash or lingering version respectively. Once full, it is ready again. These restore hunger and can also replenish familiar mana. Keep the next bottle you need in the leftmost slot of the [potion bag](tools.md).

### Wither potions

As Netherjudge, hold a potion or Wither Rose on the inventory cursor and click a slot containing the other ingredient. Anyone can use the result. A full dose inflicts Wither II for 20 seconds. Drinking affects you, so brew splash or lingering variants for combat.

## Dividing a bottle

Put three empty tubes and one eligible drinkable potion in four separate slots. You receive three doses and keep the glass bottle. Duration is about one third of the original with the amplifier preserved. Supported instant effects are divided by dose. Drinking takes 40% of the original time rounded up. A 32-tick bottle therefore takes 13 ticks per tube.

- Ordinary filled tubes stack to three by default or up to sixteen with a compatible stacking ability. Drinking returns an empty tube.
- Splash, lingering, transformation-targeted and unsupported instant potions cannot be divided this way. Tubes cannot go into a brewing stand.
- A **Moon Dust bottle** removes 60 disintegration over a 2 s drink. A tube removes 20 in 0.8 s. A direct **support potion** hit removes up to 35 with a half-second throw cooldown. Relief can only clear existing strain.

[Potion icons](tools.md#moon-dust-potions) · [Safety and recovery](../spells/collapse.md) · [Status icons](../effects/buffs.md#relief-tube)
