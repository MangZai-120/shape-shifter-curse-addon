# Pocket Space

**One bound scroll leads to one room.** Pass that scroll to a friend to share storage. Use another unbound scroll to make a separate room. The level at first binding sets room size permanently. Upgrading the scroll later keeps the original room.

## First visit

1. Check your [Pocket Space scroll](https://www.mcmod.cn/item/999910.html) against the [level and cooldown table](levels.md#pocket_space). Upgrade before binding if you want more room to build.
2. Dismount, let passengers off and wait for [Boundary Bind](../effects/debuffs.md) to expire. Cast somewhere safe. The default book channel takes 12 seconds and damage can interrupt it. The server prepares the room without a portal frame.
3. Step off the north platform before building. Keep an aisle to the exit. Sleeping and casting Pocket Space again from inside the dimension are unavailable.

| Level at first binding | I | II | III | IV | V |
| --- | --- | --- | --- | --- | --- |
| Interior side length in blocks | 16 | 22 | 28 | 34 | 40 |
| Floor area in blocks | 256 | 484 | 784 | 1,156 | 1,600 |

## Returning through the north platform

**Step completely off** the platform, then walk back onto its top and remain grounded for 60 consecutive ticks (3 seconds). Jumping or stepping away resets the timer. Wait out Boundary Bind before trying again. Each visitor returns to their own point of entry.

## Building limits

The [Pocket Space dimension](https://www.mcmod.cn/item/999911.html) uses `ssc_addon:pocket_space`. All rooms share it. Floors sit at Y=64 and neighboring room slots are 512 blocks apart. Build inside the room and leave the protected shell and platform recess clear.

| Generated block | Function |
| --- | --- |
| `pocket_space_floor` | Fixed base for construction. It drops no ordinary item and pistons cannot move it. |
| `pocket_space_bedrock_wall` | Transparent sides and ceiling. They still block passage. |
| `pocket_space_portal` | North exit. Keep its top clear so you can stand on it long enough. |

All three blocks generate with the room. They have no ordinary inventory item.

## If you misplace the scroll

Every 100 ticks the server checks online players’ inventories, scrolls inside books and loaded item drops. Chests, offline players’ inventories and unloaded drops can fall outside that check. **Missing a scan does not start a five-minute room wipe.** This applies to Fabric 1.20.1 builds 8.1.1, 8.2.0-dev.39 and .91.

Check your original book, storage and anyone who borrowed the scroll. A second scroll of the same spell cannot inherit the original room automatically. Keep the bound scroll and a world backup before relying on the room for valuables.
