# Available Commands

## /ssc_addon

The main command prefix of this mod.

### Usage

```
/ssc_addon <subcommand> [args]
```

## Player commands

| Command | Use |
| --- | --- |
| `/ssc_addon my_whitelist` | Open your whitelist manager. |
| `/ssc_addon debug form / mana / anim` | Inspect your current form, energy, or animation diagnostics. |
| `/ssc_addon palette export` | Export your current form colors as a share code. |
| `/ssc_addon palette apply <code>` | Apply a form color share code to yourself. |

## Operator commands

These commands require permission level 2.

| Command | Use |
| --- | --- |
| `/ssc_addon set_mana <player> <nonnegative integer>` | Set existing form resources such as SSC mana, Frost, Allay magic, Mist Blood, and Anubis soul energy, capped per resource. |
| `/ssc_addon moon_dust_spellbook exp addon <positive integer> [equipped]` | Add XP to the held book. Append `equipped` for the equipped book. |
| `/ssc_addon moon_dust_spellbook cd reset [players]` | Reset spell cooldowns. Alias `/ssc_addon reset_spell_cd [players]`. |
| `/ssc_addon give_unanalyzed_scroll <spell path> [level]` | Give an unanalyzed scroll. Defaults to level 1. Use Tab for paths such as `fire_bolt`. |
| `/ssc_addon mark_owner <entity>` | Mark the executor as the owner of the selected entity for effects that need attack attribution. |
| `/ssc_addon evolution unlock_all / reset [player]` | Unlock or reset SSCA evolution talents. |
| `/ssc_addon get_book <book ID> [language]` | Give a story book. Use `zh_cn` or `en_us` for language. |
| `/ssc_addon list_books [language]` | List available story books. |
| `/ssc_addon reload_books` | Reload the story book collection. |
| `/ssc_addon skill <form> <skill> [player]` | Trigger a supported form skill. Use Tab for available names. |
| `/ssc_addon block <player> <form> <skill>` | Block the skill. Use `unblock` with the same arguments to restore it or `list_blocks <player>` to inspect restrictions. |
| `/ssc_addon resistance get / set <value> / add <amount> [player]` | Inspect or change Mancianima’s resonance resistance. |
| `/ssc_addon mancianima_assault reset / lock / status [player]` | Manage the daily bell assault cooldown. |
| `/ssc_addon reload` | Reload the SSCA configuration. |

[MCMod command reference](https://www.mcmod.cn/item/922952.html)

---

## Friend Marker

### Add Friend Marker

Right-click another player while holding the [Friend Marker](../items/tools.md#friend-marker) to add them to your whitelist.

### Clear Friend Marker

Right-click another player while holding the [Clear Friend Marker](../items/tools.md#clear-friend-marker) to remove them from the whitelist.

---

## Item Acquisition

You can use the vanilla `/give` command to obtain mod items:

```
/give @p ssc_addon:sp_upgrade_thing 1      # Moon Essence Cross
/give @p ssc_addon:evolution_stone 1        # Evolution Stone
```

## Story book IDs

[MCMod · Book IDs](https://www.mcmod.cn/item/923280.html) · [Commands](https://www.mcmod.cn/item/922952.html)

Use `/ssc_addon list_books en_us` to list the books. For example, `/ssc_addon get_book 35 en_us` gives you chapter one of The Spring of Immortality. Use `zh_cn` for Chinese.

| ID | Story |
| --- | --- |
| 1–9 | [Moon Trace](../lore/story_collection.md) |
| 10–12 | [Moon Essence Cross poems](../lore/moon_ring_poems.md) |
| 13–17 | [FF-E-013](../lore/familiar_research.md), [Jungle Ghost](../lore/jungle_ghost.md), [Millennium](../lore/millennium_war.md), [The Vanishing Camel Bells](../lore/vanishing_camel_bells.md), [Mancianima Research](../lore/mancianima_research.md) |
| 18–26 | [Soreth East Road](../lore/soreth_east_road.md) |
| 27–33 | [Chronicle of Azure Harbor](../lore/azure_harbor.md) |
| 34 | [Spinning the Moon](../lore/spinning_the_moon.md) |
| 35–37 | [The Spring of Immortality](../lore/spring_of_immortality.md) |
