# Orcafis nests and families

[Watch the Orcafis family tutorial](../../tutorials/orcafis-nest/index.html?lang=en_us)

Find a nesting mother to hatch as a calf. To transform directly in water, use an [Orcafis Egg](orcafis.md#egg) from your inventory. Already an [Orcafis Calf](../sp_forms/orcafis_baby.md)? Skip to [joining a family](#family).

[Follow Mom home](#return-home) · [Collect your catch](#catch) · [Food basket](#basket) · [Rescue](#rescue) · [Egg pursuit](#retrieval) · [Moving a basket](#move-basket)

!!! note "Check the version"
    The [8.2.0-dev.94 public build](https://modrinth.com/mod/shape-shifter-curse-addon/version/77eGKE5O) includes adoption, baskets, rescue, revenge, [fixed whitelist entries for parents](#parents) and [the trip home with Mom](#return-home). Guarded hatching was already available in dev.39. Movable baskets and egg pursuit are marked below with their development builds.

## Finding a nest { #where }

**Follow an open stretch of Overworld coastline.** In newly generated chunks, look for wrecks on shore and natural cave openings near sea level. An underground guardian needs to see you. A regular adult attracted by [bait](orcafis.md) has no nest and cannot start a hatch.

- **Check the approach.** From dev.92, both types of nest need a clear route to open ocean. The nest center must be within 32 horizontal blocks of the ocean surface and no more than 2 blocks above or below sea level. The passage needs 5 blocks of width and an 11 × 11 patch of water at least 3 blocks deep outside it. Leave this route clear if you build a dock.
- **Look along coastal cliffs.** A sea cave nest can expand inward from an existing opening. Each candidate that meets the spacing, terrain and ocean access requirements gets one roll. The chance is 70% in lush caves and 20% in other eligible caves. Even a large lush cave can be empty.
- **Older worlds.** Existing nests and player builds are left intact. You may still find old cave nests deep underground.

With command permissions, locate either structure. A first search for a distant cave nest can briefly pause the server.

```mcfunction
/locate structure ssc_addon:orcafis_nest
/locate structure ssc_addon:orcafis_cave_nest
```

## Hatch or escape { #hatching }

1. **Capture.** Under default rules, stay human and within 24 blocks of the nest center. A nesting mother can leave you at 1 health and try to swallow you. Creative and spectator players, calves and players transforming or changing paths cannot be captured. Fathers cannot start this sequence.
2. **Return to the nest.** She waits until it is safe to lay the egg. Defeat her before she lays it to free a swallowed companion.
3. **To hatch,** stay near Mom inside the nest. Each stage takes about 20 seconds, for a total of about 60 seconds. If you see a space warning, roll somewhere with more room around and above the shell.
4. **To keep your form,** roll away while she snores and stop when she wakes to listen. Outside the care area, growth drains twice as fast as it builds. The shell breaks after at least 8 consecutive seconds outside and once growth reaches zero. Taking fall damage outside also cracks the shell.

### Can I escape after she spots me? { #retrieval }

**Yes.** From dev.96, rolling for 4 consecutive ticks (about 0.2 seconds) while Mom listens can start a chase. Watch the prompt. The display also shows shell strength and hatch progress separately.

| What you see | What you can do |
| --- | --- |
| She wakes to listen | Stop and wait for the next snore. Bobbing straight up and down in water is safe. |
| She spotted you! Roll away! | She has to catch up, lower her head and touch the egg. Turn as she dips, or roll more than 24 blocks from the nest center before she picks you up. |
| She is carrying you back to the nest | Rolling and growth pause while she carries you. You can move again when she sets you down. |

**Where do the 24 blocks start?** Capture uses the nest center. In dev.94, an egg stays warm within 24 blocks of its mother. From dev.96, it normally needs to be within 24 blocks of both Mom and the nest center. During a chase only the nest center matters, so the other eggs can keep growing as she moves away.

## Joining a family { #family }

A nest can have several children. Each calf can have only one mother. Hatching under her care establishes the bond automatically. Calves who chose their form at the start, switched paths or used an egg can seek adoption.

- Bring **8 fish** in your main inventory or off hand. Raw and cooked fish of different species count together. Interact with a nesting mother and select “Ask her to adopt you” to spend the fish. She refuses if you have hurt her before or her family still holds a grudge against you.
- Hatchlings and adopted calves receive the same care. Only her children in calf form see [their mother’s dark blue markings](#parents). Switching forms preserves the family bond but pauses daily interactions and removes Hunting Together.
- Use your main hand to interact with her body, head or tail. Stay within **6 blocks** of the part you are facing, measured from your eyes. Wait until she finishes guarding eggs, fighting or helping another calf before asking her to leave.

| Request | What happens |
| --- | --- |
| Mom, I’m hungry | Before your fifth point, she fishes for about 2 minutes and brings back 4–12 raw fish. Each calf gets one meal or shared hunt per game day. |
| Mom, let’s hunt | Earning your fifth point at level 25 replaces fishing with hunts. For 10 minutes after a successful hunt, swim 15% faster and deal 2 extra damage with an empty-handed bite against non-player targets touching water. Spent points still count. |
| Mom, protect me | She accompanies you. Choose “Head home, Mom” in the same place to send her back alone. |
| Mom! This one's for you | Spend 1 fish to restore 10 of her health. A mother at full health takes no fish. |
| [Mom, take me home](#return-home) | Mom leads and you follow automatically until the nest is nearby. |

## Following Mom home { #return-home }

[Watch the return trip and how to leave early](../../tutorials/orcafis-nest/index.html?lang=en_us#return_home)

**Choose “Mom, take me home” at the bottom of the menu to travel together.** “Head home, Mom” in the upper right sends her back alone.

![The bottom button in the Chinese family menu starts the trip home together](../../assets/orcafis-92/return-home.png)

1. **Check your distance.** In calf form, move more than 32 blocks from the nest center. This distance includes the difference in elevation. Approach your own mother and press Use. You must be touching water or she must have water underfoot. If she is escorting you, you can also ask on land.
2. **Missing button?** Stop rushing, dismount, end any elytra flight and release Sneak. Mom must be free or helping you. She cannot start a trip while guarding an egg, fighting, helping another calf or already leading a calf home.
3. **Let Mom lead.** The camera turns toward home and pulls back into third person. From dev.93 it pans gently around bends. You swim beside her and drop behind her in narrow passages. You can still look around. If you lag more than 12 blocks behind, she waits until you are back within 9. A gap of more than 24 blocks ends automatic following.
4. **Take control again.** You automatically stop following within 32 blocks of the nest center. Press Sneak (Left Shift by default) to stop early. The camera returns to its previous perspective and Mom continues home. Following also ends if Mom has to fight or tend an egg. After combat or reloading the world, ask again to resume following.

### Why does Mom stop when she is protecting me?

Choose “Mom, protect me” to lead the way yourself. She slows to a stop about 5 blocks away and starts moving again as you reach a gap of about 7 blocks. She can take detours and cross shallow banks. On land, she may burrow to catch up if she falls far behind or remains stuck.

## What do parents catch? { #catch }

From dev.92, both the two-minute fishing trip and Dad’s deliveries bring **raw fish only, excluding pufferfish**. Vanilla catches contain raw cod, raw salmon and tropical fish. You can still mix raw and cooked fish for adoption, feeding and rescue. Pufferfish count for those interactions too. The shipwreck loot roll is separate.

Unclaimed catches in older saves convert to the same number of raw fish. Items already in a basket or a player’s inventory stay as they are.

**Will my catch go into the basket?** Fish requested for you are kept separately from the [shared supplies](#basket). Be within 16 blocks of the returning parent at the nest to receive as many fish as your inventory can hold. Make room and interact with Mom to collect the rest. If Dad has taken over, call him at the nest.

**Must I restart an interrupted trip?** Parents deal with threats first, then resume fishing. If you asked Mom to come home, ask for food again to resume the trip. Catching the fish uses your daily request even before you collect them. Completing a hunt uses the same request.

### Starting a hunt { #hunting }

Enter the water together and complete your rush **within one minute of asking**. Approach the parent and wait for “Rush with the wave now!” Use your primary skill in water within 24 blocks of the parent, then check for [Hunting Together](../effects/buffs.md#orca-hunting). A land rush does not trigger the effect. Dad can teach the lesson after Mom dies.

## Father and the food basket { #basket }

Dad is 15% larger than Mom, has darker coloring and has 345 health. If a player or mob attacks a calf within 64 blocks of the nest center or 32 blocks of Mom, Dad can come to help. A distant father usually arrives about 5 seconds after answering. He may need longer to find a safe place to land.

Once the family has children, Dad normally delivers **28–52 raw fish** every 3–5 game days. Each delivery has a 25% chance of including 1–3 kinds of shipwreck loot. Combat or an unloaded nest can delay a delivery. An emergency trip brings no extra supplies.

![](../../assets/orcafis-92/basket.png){ width="60" height="60" } Look for the **54-slot Orcafis Food Basket**. Children of the same nest share it while in calf form. Outsiders cannot open it and hoppers cannot extract its contents. Overflow drops beside the basket.

### Can I take the basket home? { #move-basket }

**From dev.95 you can.** Empty it first, then mine it in calf form as a member of the brood. Anything left inside spills onto the ground. The dropped basket stays bound to its original family even if someone else places it. In dev.94 only its contents drop.

For deliveries, place it **within 24 blocks of the nest center** and keep its chunk loaded when Dad arrives. If he cannot find his family’s basket there, look for fish and treasure on the ground near the nest center. Overflow from a full basket still drops beside it.

From dev.92, resource packs can replace the [32 × 32 basket texture](../../assets/orcafis-92/orcafis_basket.png) at `assets/ssc_addon/textures/block/orcafis_basket.png`. The default appearance is unchanged.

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

**How do I ask Dad for help after Mom dies?** Return to the nest’s dimension in calf form. Use SSC’s sound key within 24 blocks of the nest center. Dad can fish, lead hunts and protect you. He has no daily command menu. Since dev.91, calling him can bring him back to resume even a fishing trip interrupted by an unloaded chunk.

If Dad dies first, Mom keeps guarding the nest. You can seek adoption elsewhere only after both parents die.

## Telling the parents apart { #parents }

![In-game view from a calf, with Mom on the left and Dad on the right](../../assets/orcafis-91/parents.png)

*In dev.91, Mom has a pale throat and dark blue markings along her neck and tail. Dad is larger and darker. [Another angle](../../assets/gameplay/orcafis-family.png)*

**Why are my parents marked “Fixed”?** Since dev.91, when the server enables the whitelist, open [`/ssc_addon my_whitelist`](../commands/commands.md#whitelist) and select the “Mobs” tab. Your living parents appear automatically. You cannot remove them manually. Dad stays listed while offshore.

![The Chinese creature tab shows Mom and Dad as fixed members in default mode](../../assets/orcafis-91/whitelist.png)

Fixed entries use no manual slots and leave the default protections in place when you have added nobody yourself. Adding other entries does not remove your parents’ protection. Disabling the whitelist hides the fixed entries but keeps direct damage protection between parent and child. Lunar Phase compares **health percentages**. You can donate health if yours is higher. If yours is lower, you cannot drain a parent. A downed parent cannot take part in a swap. Use fish to rescue them.

**No suitable fishing grounds nearby?** Keep the passage to the sea clear and let the surrounding water load. Parents need an open patch at least 11 × 11 blocks across and 3 blocks deep. New nests in dev.92 remember the direction of the sea, so parents look for fish in connected water beyond the passage first. If that fails or an old nest has no recorded direction, they search 28–52 blocks out and then 9–27 blocks out. An unsuccessful search leaves your daily request available.

**Can I recover my belongings after joining another family?** Yes. From dev.91, once both parents have died, their children can still open the old basket in calf form after adoption elsewhere. The fixed whitelist entries change to your new parents. Your new family does not gain access to the old basket.
