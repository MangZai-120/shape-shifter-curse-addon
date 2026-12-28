# Commands and friendly targets

Use `/ssc_addon my_whitelist` to manage your own friendly targets. You can read the stories in the [bilingual library](../lore/index.md) without permission to spawn the books in game.

Prefix every subcommand in the tables with `/ssc_addon`. Replace required arguments in angle brackets and optional ones in square brackets. Leave out the brackets themselves. Tab completion helps with spelling.

## Available to all players

| Subcommand | Use |
| --- | --- |
| `my_whitelist` | Open your list of players and mobs. You can add an offline teammate by UUID. |
| `palette export` | Copy a share code for your current form’s colors. |
| `palette apply <code>` | Apply a complete share code to your own form. Export your old colors first if you want to restore them later. |
| `debug form` | Show current form information for troubleshooting. |
| `debug mana` | Check the resources available to your form. |
| `debug anim` | Toggle client animation logging. Run it again after recording the issue. |

### Who is protected? { #whitelist }

Since dev.91, when the server enables the whitelist, [Orcafis parents](../entities/orcafis_nest.md#parents) appear as fixed entries. They take no manual slots. If only fixed entries are present, the empty-list protections still apply.

1. When the server or single-player host enables this system, attacks that use it treat an **empty list** as protection for other players, eligible tamed animals, owned summons and owned Brain Fruits.
2. Add a teammate in the menu or throw a [Friend Marker](../items/tools.md#friend-marker) at a target. **The first entry you add changes the rule**, even if that entry is a mob. Protection now checks the actual list, including relevant owners of pets and summons.
3. If only Alex is listed, Steve loses the automatic protection for players. Each caster has a separate list. Use a [Clear Friend Marker](../items/tools.md#clear-friend-marker) or the menu to remove a target. Removing the last entry you added restores the empty-list rule.

The menu replaces the old `whitelist add/remove/list/clear` commands. Buffs and healing have their own conditions. Placed traps may check explicit allies only, and Lunar Phase uses its own targeting rules. Server PvP settings still apply.

## Operators and single-player cheats

The following commands require permission level 2. Run commands that read a held item, issue a book or open a player screen as a player. Test progress changes in a copy of your world.

### Spells, resources and scrolls

| Subcommand | Effect |
| --- | --- |
| `give_unanalyzed_scroll <spell> [level]` | Receive an unanalyzed scroll generated for this world. The default level is 1. The requested level must exist and be between 1 and 5. See [spell IDs](../spells/levels.md). |
| `moon_dust_spellbook exp addon <positive integer> [equipped]` | Add XP to the main-hand book, falling back to the off hand. Append `equipped` to use only the worn book. At the cap, XP goes to player mastery. |
| `moon_dust_spellbook cd reset [players]` | Clear shared spell cooldowns, cooldown displays in the worn book and the casting delay. Defaults to yourself. |
| `reset_spell_cd [players]` | Short form of the previous command. The console needs an explicit target. |
| `set_mana <players> <nonnegative integer>` | Set existing frost, Allay mana, mist blood, jackal soul energy and SSC mana pools up to their individual caps. Disintegration and book data stay unchanged. |

For example, create a level 2 Fire Bolt scroll. After researching and casting it, clear your cooldowns.

    /ssc_addon give_unanalyzed_scroll fire_bolt 2
    /ssc_addon reset_spell_cd @s

### Forms and progression

| Subcommand | Use |
| --- | --- |
| `skill <form> <skill> [player]` | Attempt one of the actions listed below. Defaults to yourself. The action can still fail its normal checks. |
| `block <player> <form> <skill>` | Store a block for one skill. It takes effect where that skill checks the entry. Verify with `list_blocks` and by trying the skill. |
| `unblock <player> <form> <skill>` | Remove a block. |
| `list_blocks <player>` | List recorded blocks. |
| `evolution unlock_all [player]` | Enable the evolution unlock override for testing. |
| `evolution reset [player]` | Reset evolution data. Wait for any class-change or transformation animation to finish. |
| `mark_owner <entities>` | Run as a player to replace the `ssc_owner:` tag on each selected living target for attribution such as foxfire burns. This does not tame the target. |
| `resistance get [player]` | Check Mancianima’s resonance resistance. |
| `resistance set <nonnegative integer> [player]` or `resistance add <integer> [player]` | Set or adjust resistance. |
| `mancianima_assault status [player]` | Check the daily bell raid state. Replace `status` with `reset` or `lock` to change it. |

These are the combinations recognized by `skill`. Tab completion includes other forms and passives that cannot be invoked here. Snow Fox uses legacy command names. Match the actions below and check your current loadout for the actual key assignments.

| Form | Actions |
| --- | --- |
| `snow_fox` | `melee_primary` dash, `melee_secondary` teleport attack, `ranged_primary` frost ball, `ranged_secondary` frost storm. |
| `anubis_wolf` | `summon_wolves`, `death_domain` |
| `allay` | `jukebox_charge` updates a powered, active jukebox. `group_heal` checks for a heal that is already ready to release. Each runs one update. A command response does not imply that a disc was charged or a channel skipped. |

**Testing Frost Spirit’s frost ball?** `/ssc_addon skill snow_fox ranged_primary` uses a separate command path. It spends 10 frost and launches at 3 blocks per tick. The normal ability spends 15 frost and defaults to 0.75 blocks per tick. To check the actual timing and cooldown, switch to ranged stance and use the equipped [Frost Spirit](../sp_forms/sp_snow_fox.md) skill key.

### Books and settings

| Subcommand | Use |
| --- | --- |
| `list_books [language]` | List available IDs, titles and authors. |
| `get_book <id> [language]` | Receive a book. Choose `zh_cn` or `en_us`, or omit the language for the configured default. |
| `reload_books` | Read the story library again and report its size. |
| `reload` | Notify SSCA of a configuration change. Use vanilla `/reload` for data packs. |

## Story book IDs { #books }

Try `/ssc_addon get_book 35 en_us` for chapter one of *The Spring of Immortality*. Book 38 joined the library in 8.2.0-dev.89. Check earlier builds with `/ssc_addon list_books en_us`.

| IDs | Works |
| --- | --- |
| 1–9 | [Moon Scar · Lord of the Spirit Realm](../lore/story_collection.md) |
| 10–12 | [Songs, sayings and the lunar ring](../lore/moon_ring_poems.md) |
| 13–17 | [FF-E-013](../lore/familiar_research.md), [Ghost of the Jungle](../lore/jungle_ghost.md), [Chronicles of the Millennium](../lore/millennium_war.md), [The Vanishing Camel Bells](../lore/vanishing_camel_bells.md), [Mancianima Research](../lore/mancianima_research.md) |
| 18–26 | [Solaist East Road](../lore/soreth_east_road.md) |
| 27–33 | [Chronicle of Azure Harbor](../lore/azure_harbor.md) |
| 34 | [Spinning the Moon](../lore/spinning_the_moon.md) |
| 35–37 | [The Spring of Immortality](../lore/spring_of_immortality.md) |
| 38 | [MR-A-007](../lore/familiar_research.md#book-38) |

## Giving items

Vanilla `/give` takes the full item ID. These examples give the two [evolution items](../items/evolution_items.md).

    /give @s ssc_addon:sp_upgrade_thing 1
    /give @s ssc_addon:evolution_stone 1

[MCMod commands](https://www.mcmod.cn/item/922952.html) · [Book index](https://www.mcmod.cn/item/923280.html)
