# Orcafis nests and families

[Watch the Orcafis family tutorial](../../tutorials/orcafis-nest/index.html?lang=en_us)

Look for a nest guardian to hatch as a calf. To transform directly in water, use an [Orcafis Egg](orcafis.md#egg) from your inventory. Already an [Orcafis Calf](../sp_forms/orcafis_baby.md)? Skip to [joining a family](#family).

!!! note "Check the version"
    These are the defaults for **8.2.0-dev.91**. The public dev.39 build and dev.89 already include guarded hatching. Adoption, fathers, baskets, rescue and revenge arrived in dev.90. Dev.91 adds [fixed whitelist entries](#parents) and improves fishing, calling Dad and retrieving belongings after adoption.

## Finding a nest { #where }

Search beaches and stony shores for a wreck or explore spacious caves in the Overworld. An underground guardian needs to see you. A regular adult lured with [bait](orcafis.md) has no nursery and cannot start this sequence.

With command permissions, locate either structure.

```mcfunction
/locate structure ssc_addon:orcafis_nest
/locate structure ssc_addon:orcafis_cave_nest
```

## Hatch or escape { #hatching }

1. **Capture.** Under default rules, stay human and within 24 blocks of the nest center. A nesting mother can leave you at 1 health and try to swallow you. Creative and spectator players, calves and players transforming or changing paths cannot be captured. Fathers cannot start this sequence.
2. **Return to the nest.** She waits until it is safe to lay the egg. Defeat her before she lays it to free a swallowed companion.
3. **Hatching.** Stay within 24 blocks of the mother. Growth takes about 20 seconds per stage and 60 seconds in total. If growth stalls, roll somewhere with more space around and above the shell.
4. **Keeping your previous form.** Roll away when you hear snoring. Stop moving when she wakes to listen or she may bring you back. Outside her 24-block care radius, progress drains twice as fast as it grows. The shell breaks once you have spent at least 8 consecutive seconds outside and progress has reached zero. Fall damage outside the radius also breaks it.

The **nest center** determines capture range. The **mother's position** determines warmth, so even the original egg spot can go cold.

## Joining a family { #family }

A nest can have several children. Each calf can have only one mother. Hatching under her care establishes the bond automatically. Calves who chose their form at the start, switched paths or used an egg can seek adoption.

- Bring **8 fish** in your main inventory or off hand. Raw and cooked fish of different species count together. Interact with a nesting mother and select “Ask her to adopt you” to spend the fish. She refuses if you have hurt her before or her family still holds a grudge against you.
- Hatchlings and adopted calves receive the same care. Only her children in calf form see [their mother’s dark blue markings](#parents). Switching forms preserves the family bond but pauses daily interactions and removes Hunting Together.
- Use your main hand to interact with her body, head or tail. Stay within **6 blocks** of the part you are facing, measured from your eyes. Wait until she finishes guarding eggs, fighting or helping another calf before asking her to leave.

| Request | What happens |
| --- | --- |
| Mom, I’m hungry | Before your fifth point, she fishes for about 2 minutes and brings back 4–12 fish. Each calf gets one meal or shared hunt per game day. |
| Mom, let’s hunt | Earning your fifth point at level 25 replaces fishing with hunts. For 10 minutes after a successful hunt, swim 15% faster and deal 2 extra damage with an empty-handed bite against non-player targets touching water. Spent points still count. |
| Protection | She accompanies you. Use the same button to send her home. |
| Give a fish | Spend 1 fish to restore 10 of her health. A mother at full health takes no fish. |

**Will my catch go into the basket?** Fish requested for you are kept separately from the [shared supplies](#basket). Be within 16 blocks of the returning parent at the nest to receive as many fish as your inventory can hold. Make room and interact with Mom to collect the rest. If Dad has taken over, call him at the nest.

**Must I restart an interrupted trip?** Parents deal with threats first, then resume fishing. If you asked Mom to come home, ask for food again to resume the trip. Catching the fish uses your daily request even before you collect them. Completing a hunt uses the same request.

### Starting a hunt { #hunting }

Enter the water together within **one minute** of accepting the hunt. Approach the parent and wait for “Rush with the wave now!” Use your primary skill in water within 24 blocks of the parent, then check for [Hunting Together](../effects/buffs.md#orca-hunting). A land rush does not trigger the effect. Dad can teach the lesson after Mom dies.

## Father and the food basket { #basket }

Dad is 15% larger than Mom, has darker coloring and has 345 health. If a player or mob attacks a calf within 64 blocks of the nest center or 32 blocks of Mom, Dad can come to help. A distant father usually arrives about 5 seconds after answering. He may need longer to find a safe place to land.

Once the family has children, Dad normally delivers **28–52 fish** every 3–5 game days. Each delivery has a 25% chance of including 1–3 kinds of shipwreck loot. Combat or an unloaded nest can delay a delivery. An emergency trip brings no extra supplies.

Look for the **54-slot Orcafis Food Basket**. Children of the same nest share it while in calf form. Outsiders cannot open it and hoppers cannot extract its contents. Overflow drops beside the basket.

Fathers drop no eggs. Mothers and ordinary adults drop the Mother Orcafis Head. Existing heads keep their item ID. Fathers drop the Father Orcafis Head. Neither head displays the family stripes.

## Defense and revenge { #revenge }

Parents do not attack their own children. A calf’s passenger is normally safe from capture. Friends explicitly listed by a calf are also safe when they are in the same world and within 64 blocks of that calf. Attacking the family can still provoke retaliation. A nesting mother can still capture strangers.

- A calf’s death adds the credited killer to the family’s grudges. Parents remember different killers separately and deal with immediate threats first. Dad can pursue an enemy alone while Mom guards eggs.
- Losing a child or her mate raises the mother's pursuit speed by 35% and cuts her attack cooldowns from 8 to 5 seconds. Damage per hit stays the same. **Her rage ends only after the last grudge is settled.**
- A death far from home still counts. Pursuit can start within 64 blocks of the nest center and pauses beyond 96 blocks. Only a kill by either parent settles a grudge against a player. Logging out, changing dimensions or dying to another cause does not clear it.
- Siblings are exempt. Calves from other families are not. A grudge against a mob ends when it dies or despawns. Unloading its chunk does not erase the grudge. An accident without a killer triggers mourning alone.

## Rescue a fallen parent { #rescue }

Each parent with children has **one chance per game day** to survive a lethal hit. Damage that bypasses invulnerability skips this rescue window. When you hear the cry, note the coordinates and bring **8 fish**. If the parent fell in midair, look below the reported location for the ground or water surface.

1. Any calf in the family can help. Interact and select “Hang on, Mom!” or “Hang on, Dad!”
2. Stay in calf form, in interaction range and carrying enough fish for 5 consecutive seconds. Leaving, changing form or losing the fish interrupts the attempt.
3. **The 30-second deadline starts when the parent falls and keeps running during rescue.** Success spends the 8 fish and restores the parent to 30% of maximum health. That leaves Mom at 90 health or Dad at 103.5.

**How do I ask Dad for help after Mom dies?** Return to the nest’s dimension in calf form. Use SSC’s sound key within 24 blocks of the nest center. Dad can fish, lead hunts and protect you. He has no daily command menu. In dev.91, calling him can bring him back to resume even a fishing trip interrupted by an unloaded chunk.

If Dad dies first, Mom keeps guarding the nest. You can seek adoption elsewhere only after both parents die.

## Telling the parents apart { #parents }

![In-game view from a calf, with Mom on the left and Dad on the right](../../assets/orcafis-91/parents.png)

*In dev.91, Mom has a pale throat and dark blue markings along her neck and tail. Dad is larger and darker. [Another angle](../../assets/gameplay/orcafis-family.png)*

**Why are my parents marked “Fixed”?** Since dev.91, when the server enables the whitelist, open [`/ssc_addon my_whitelist`](../commands/commands.md#whitelist) and select the “Mobs” tab. Your living parents appear automatically. You cannot remove them manually. Dad stays listed while offshore.

![The Chinese creature tab shows Mom and Dad as fixed members in default mode](../../assets/orcafis-91/whitelist.png)

Fixed entries use no manual slots and leave the default protections in place when you have added nobody yourself. Adding other entries does not remove your parents’ protection. Disabling the whitelist hides the fixed entries but keeps direct damage protection between parent and child. Lunar Phase compares **health percentages**. You can donate health if yours is higher. If yours is lower, you cannot drain a parent. A downed parent cannot take part in a swap. Use fish to rescue them.

**No suitable fishing grounds nearby?** In dev.91, the parent must reach water to catch fish. Let nearby water load and check for an unobstructed patch at least **11 × 11 blocks across and 3 blocks deep**. Parents search 28–52 blocks from the nest first, then 9–27 blocks away. A failed search leaves the daily request available.

**Can I recover my belongings after joining another family?** Yes. From dev.91, once both parents have died, their children can still open the old basket in calf form after adoption elsewhere. The fixed whitelist entries change to your new parents. Your new family does not gain access to the old basket.
