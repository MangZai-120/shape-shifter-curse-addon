# Editing evolution routes with data packs

This guide targets pack authors and developers using SSCA 8.2.0-dev.91 on Fabric 1.20.1. For gameplay, see the [player route guide](../sp_forms/overview.md).

## Start by moving one node

1. Extract `data/ssc_addon/ssca_evolution/routes/bat.json` from the matching game build. Keep the full file and the exact resource path in your test pack. A second namespace with the same filename creates a duplicate route ID.
2. Find `bat_takeoff`. Change only `row` to a free position in that column. Keep node IDs, costs and prerequisites intact. Save as UTF-8 and enable the pack in a test world.
3. Run vanilla `/reload` and check the server log. Reopen the book, inspect the Evolved Bat layout and connections, then compare on a second client. `/ssc_addon reload` handles mod settings.
4. Invest experience in survival, buy the node and check its actual effects. Rejoin and verify progress. Remove the override and reload to restore the original layout.

This is one node from the shipped file. Keep the surrounding `nodes` array and other route fields in the full file.

    {
      "id": "bat_takeoff",
      "icon": "minecraft:rabbit_foot",
      "col": 1,
      "row": 0,
      "prereqs": [
        "bat_base"
      ],
      "cost": 1,
      "grants_powers": [
        "shape-shifter-curse:form_bat_3_jump_high",
        "shape-shifter-curse:form_bat_3_jump_boost"
      ]
    }

After `bat_base`, this purchase costs one point and grants two SSC jump powers. Moving it leaves existing progress associated with `bat_takeoff`.

## Shipped examples

There are **10 enabled routes**. Eight offer final choices, Bough has two preview nodes and Orcafis Calf has no final branch. The disabled `example.json` demonstrates a legacy automatic branch pattern. Use the current branching examples for a manual choice.

| Route and file stem | Starting form | Nodes | Ordinary milestones | Final branch |
| --- | --- | --- | --- | --- |
| Evolved Jackal · `anubis_wolf` | `ssc_addon:anubis_wolf_upgrade` | 11 | 5, 10, 15, 20, 25, 30, 40, 45 | Choice at 50 |
| Upgrade Axolotl · `axolotl` | `ssc_addon:axolotl_upgrade` | 9 | 5, 10, 15, 20, 30, 40 | Choice at 50 |
| Evolved Bat · `bat` | `ssc_addon:bat_upgrade` | 11 | 5, 10, 15, 20, 25, 30, 40, 45 | Choice at 50 |
| Bough · `bough` | `ssc_addon:bough` | 11 | 5, 10, 15, 20, 25, 30, 40, 45 | Preview |
| Evolved Familiar · `familiar_fox` | `ssc_addon:familiar_fox_upgrade` | 10 | 5, 10, 15, 20, 30, 40, 45 | Choice at 50 |
| Evolved Ocelot · `ocelot` | `ssc_addon:ocelot_upgrade` | 11 | 5, 10, 15, 20, 25, 30, 40, 45 | Choice at 50 |
| Orcafis Calf · `orcafis_baby` | `ssc_addon:orcafis_baby` | 10 | 5, 10, 15, 20, 25, 30, 35, 40, 50 | No branch |
| Evolved Sika Deer · `sika_deer` | `ssc_addon:sika_deer_upgrade` | 11 | 5, 10, 15, 20, 25, 30, 40, 45 | Choice at 50 |
| Evolved Snow Fox · `snow_fox` | `ssc_addon:snow_fox_upgrade` | 11 | 5, 10, 15, 20, 25, 30, 40, 45 | Choice at 50 |
| Evolved Spider · `spider` | `ssc_addon:spider_upgrade` | 11 | 5, 10, 15, 20, 25, 30, 40, 45 | Choice at 50 |

## Route and node fields

The server’s `EvolutionRegistry` scans `data/<namespace>/ssca_evolution/routes/*.json`. The filename stem becomes the route ID. A leading underscore skips the file. Disabled routes still undergo parsing. Distinct resources cannot share the same stem or canonical starting form.

| Field | Rules and common mistakes |
| --- | --- |
| `enabled`, `display_name` | Enabled by default. Use a translation key for the display name. The selector also needs a registered `start_form`. |
| `start_form`, `base_node` | Supply a namespaced form ID and a starting node that is free, automatic and has neither prerequisites nor a branch. Without an explicit base, the loader looks for an automatic main-path node. |
| `level_milestones` | Strictly increasing integers from 1 to 50. Missing or empty uses 5, 10, 15, 20, 30, 40, 45. Two vanilla XP points yield one evolution XP. |
| `nodes` | Use 1–256 nodes per route. Each `id` must be unique within the route, nonblank and at most 256 characters. All `prereqs` must resolve without cycles. |
| `cost`, `auto_unlock` | Default cost is 1. Costs are nonnegative integers. Give automatic nodes an explicit `"cost": 0`. |
| `col`, `row`, `icon` | Grid coordinates are integers from −1024 to 1024 and default to zero. Use an item ID for the icon. Legal positions can still overlap. |
| `name`, `desc` | Defaults are `evolution.ssc_addon.<route>.node.<id>.name` and the corresponding `.desc`. Supply both languages for new text. |
| `require_full_path` | Check the complete prerequisite chain for purchases. See Sika Deer. |
| `require_full_branch_path` | Check complete chains at final choices only. See Bat, Ocelot, Jackal and Spider. |

### Manual final branches

- Set `branch_choice_level` after the last ordinary milestone and at most 50. The system appends a point at this level. Do not also list it among ordinary milestones.
- Define at least two entries in `branches`. Each must have exactly one manual one-point choice node with a matching `branch` key.
- Each branch supplies either a valid `sp_form` or `preview_only: true`. All `requires_nodes` must resolve. Preview nodes are unavailable for purchase. The legacy `auto_branch_level` uses separate automatic logic.
- This example is the Sika Deer `branches` object. A player selects the node, then follows the [evolution item rules](../items/evolution_items.md) to transform.

    {
      "moon_ring": {
        "sp_form": "ssc_addon:sika_deer_mistveil",
        "requires_nodes": [
          "sika_deer_kick"
        ]
      },
      "evolution_stone": {
        "sp_form": "ssc_addon:sika_deer_crownwood",
        "requires_nodes": [
          "sika_deer_kick"
        ]
      }
    }

## When does an ability become active?

`grants_powers` can reference existing Apoli powers. `EvolutionTalents` reconciles them with actual unlocks. If an ability is missing, look for `Missing power` and the route and node in the log. Attached powers can also check a talent condition. This fragment comes from Bough’s binding roots.

    {
      "type": "ssc_addon:has_talent",
      "talent_id": "bough_bind"
    }

### Adding an entirely new route

1. Supply actual form registration, models, animations, translations and abilities. The route file describes progression only.
2. Choose stable route and node IDs. `EvolutionFormSelectionScreen` uses the client registry and includes enabled routes with registered starting forms. Check `EvolutionArtwork` and `EvolutionTreePlan` for custom illustrations and layouts.
3. Verify the form mappings in `SpUpgradeItem` and `EvolutionStoneItem`. A valid branch cannot transform if its item cannot resolve the destination.
4. After server reload, check that clients receive the routes. Use a new player, a returning player with progress and a second observer. Check selection, unmet prerequisites, point spending, branch exclusion, transfer, death and reconnection. Test costs in survival as well as creative.

### Troubleshooting order

Read the first route error on the server, then check the client selector and finally the power. Duplicate stems, invalid forms, unknown prerequisites and illegal costs can prevent loading. Before changing IDs already stored in worlds, plan a migration and verify saves and reloads on a backup copy. See [operator commands](../commands/commands.md).
