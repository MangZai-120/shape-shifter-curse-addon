window.SSCA_TUTORIAL = {
  "form": "ssc_addon:snow_fox_frost_spirit",
  "article": "sp_forms/sp_snow_fox",
  "title": {
    "zh_cn": "寒霜之灵",
    "en_us": "Frost Spirit"
  },
  "lessons": [
    {
      "id": "snow_mode",
      "kind": "ACTIVE",
      "node": "",
      "icon": "snow_mode.png",
      "text": {
        "zh_cn": {
          "title": "近战与远程模式",
          "trigger": "按住 {sneak} 再按 {primary} 切换模式。",
          "effect": "近战模式移速乘1.1，远程模式乘0.9。切换冷却5秒。",
          "note": "切换模式另有一条 15 秒的回能冷却，每次可恢复 60 点霜寒。短时间内反复切换不能重复回能。"
        },
        "en_us": {
          "title": "Melee and Ranged Modes",
          "trigger": "Hold {sneak} and press {primary} to switch.",
          "effect": "Melee movement speed is multiplied by 1.1; ranged speed by 0.9. Switching has a 5-second cooldown.",
          "note": "Changing stance can restore 60 frost on a separate 15 s cooldown. Repeated switches during that window restore nothing."
        }
      },
      "media": "4k/snow_storm",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "snow_teleport",
      "kind": "ACTIVE",
      "node": "",
      "icon": "snow_teleport.png",
      "text": {
        "zh_cn": {
          "title": "瞬移攻击",
          "trigger": "近战模式按 {primary}，附近需要有敌对目标。",
          "effect": "消耗30霜寒，攻击10格内最多3个目标，每10刻换一个，结束后返回原处。结束后冷却20秒。",
          "note": "基础物理伤害6。目标有霜冻时本次攻击额外增加3点基础伤害。无目标且霜寒足够时消耗20，失败冷却12秒。"
        },
        "en_us": {
          "title": "Teleport Assault",
          "trigger": "Press {primary} in melee mode with hostile targets nearby.",
          "effect": "Spend 30 Frost to hit up to 3 targets within 10 blocks, 10 ticks apart, then return. The 20-second cooldown starts on completion.",
          "note": "Base physical damage is 6, plus 3 against Frost Freeze targets. A no-target attempt spends 20 Frost when available and has a 12-second failure cooldown."
        }
      },
      "media": "4k/snow_teleport",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "snow_dash",
      "kind": "ACTIVE",
      "node": "",
      "icon": "snow_dash.png",
      "text": {
        "zh_cn": {
          "title": "雪刺冲刺",
          "trigger": "近战模式朝目标按 {secondary}。",
          "effect": "消耗15霜寒，沿路造成8点基础物理伤害，附加3秒霜冻。结束后冷却6秒。",
          "note": "默认冲刺距离 8 格，速度每刻 1.5 格。技能结束后可能因惯性继续移动，给落点留出余量。"
        },
        "en_us": {
          "title": "Snow Spike Dash",
          "trigger": "Aim toward a hostile target and press {secondary} in melee mode.",
          "effect": "Spend 15 Frost to deal 8 base physical damage along the path and apply Frost Freeze for 3 seconds. Cooldown is 6 seconds after completion.",
          "note": "Dash up to 8 blocks at 1.5 blocks per tick by default. Momentum can carry you farther after the dash ends, so leave landing room."
        }
      },
      "media": "4k/snow_dash",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "snow_storm",
      "kind": "ACTIVE",
      "node": "",
      "icon": "snow_storm.png",
      "text": {
        "zh_cn": {
          "title": "冰风暴",
          "trigger": "远程模式瞄准区域，点按 {primary}。",
          "effect": "消耗30霜寒，自动蓄力1.5秒。风暴持续10秒，每秒对3.5格内目标结算2点基础物理伤害。",
          "note": "最远释放 30 格，6 格内强牵引，10 格内弱牵引。点按后无需持续按住，技能结束后冷却 30 秒。"
        },
        "en_us": {
          "title": "Frost Storm",
          "trigger": "Aim at an area and tap {primary} in ranged mode.",
          "effect": "Spend 30 Frost and charge automatically for 1.5 seconds. The storm lasts 10 seconds and deals 2 base physical damage each second within 3.5 blocks.",
          "note": "Cast up to 30 blocks away. The pull is strong within 6 blocks and weaker out to 10. A tap is sufficient. The 30 s cooldown starts when the skill ends."
        }
      },
      "media": "4k/snow_storm",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "snow_ball",
      "kind": "ACTIVE",
      "node": "",
      "icon": "snow_ball.png",
      "text": {
        "zh_cn": {
          "title": "法术冰球",
          "trigger": "远程模式瞄准敌人按 {secondary}。",
          "effect": "消耗15霜寒，冷却5秒。命中施加4秒霜落，不直接扣血。",
          "note": "冰球不受重力影响，每刻前进 0.75 格，最远 50 格、最长存在 5 秒。霜之护符可额外触发追踪冰晶。"
        },
        "en_us": {
          "title": "Frost Ball",
          "trigger": "Aim at a hostile target and press {secondary} in ranged mode.",
          "effect": "Spend 15 Frost with a 5-second cooldown. A hit applies Frost Fall for 4 seconds without direct health damage.",
          "note": "The ball ignores gravity and travels 0.75 blocks per tick, up to 50 blocks or 5 s. A Frost Amulet can add homing crystals."
        }
      },
      "media": "4k/snow_ball",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "frost_resource",
      "kind": "PASSIVE",
      "node": "",
      "icon": "frost_resource.png",
      "text": {
        "zh_cn": {
          "title": "霜寒与自然恢复",
          "trigger": "霜寒未满时，停止消耗并避开伤害，等待自然恢复。",
          "effect": "霜寒上限100。普通环境每秒恢复3，寒冷环境每秒恢复5。受伤或相关技能消耗后暂停恢复5秒。",
          "note": "切换模式可额外恢复 60 点霜寒，独立冷却 15 秒。自然恢复另外计算。"
        },
        "en_us": {
          "title": "Frost and Regeneration",
          "trigger": "When frost is below maximum, stop spending it and avoid taking damage until recovery resumes.",
          "effect": "Maximum Frost is 100. Regenerate 3 per second normally or 5 in cold biomes. Damage or relevant skill use pauses regeneration for 5 seconds.",
          "note": "A stance switch can return 60 frost on its own 15 s cooldown. Natural recovery runs separately."
        }
      },
      "media": "shared/p-temperature",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true
    },
    {
      "id": "frost_shield",
      "kind": "PASSIVE",
      "node": "",
      "icon": "frost_shield.png",
      "text": {
        "zh_cn": {
          "title": "霜寒护盾",
          "trigger": "保留至少 20 点霜寒，在受到符合条件的伤害时自动触发。",
          "effect": "符合条件且大于0.5的伤害会消耗20霜寒，将本次伤害乘0.5。",
          "note": "例如，满足条件的 6 点伤害经过护盾后变为 3 点。霜寒不足 20 点时无法支付护盾消耗。"
        },
        "en_us": {
          "title": "Frost Shield",
          "trigger": "Keep at least 20 frost available. Eligible hits trigger the shield automatically.",
          "effect": "An eligible hit above 0.5 damage spends 20 Frost and multiplies that hit by 0.5.",
          "note": "For example, an eligible 6-point hit falls to 3 before other modifiers. Less than 20 frost cannot pay for the shield."
        }
      },
      "media": "shared/p-ice_guard",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true
    },
    {
      "id": "snow_skill_guard",
      "kind": "PASSIVE",
      "node": "",
      "icon": "snow_skill_guard.png",
      "text": {
        "zh_cn": {
          "title": "位移技能期间免伤",
          "trigger": "冲刺或瞬移攻击进入生效阶段时自动触发。",
          "effect": "冲刺和瞬移攻击活动期间默认100%免伤。",
          "note": "技能结束后这段保护立即结束。需要消耗 20 点霜寒的受击护盾另行判定。"
        },
        "en_us": {
          "title": "Protection During Movement Skills",
          "trigger": "Protection activates during the movement phase of a dash or teleport attack.",
          "effect": "Both skills provide 100% damage immunity while active by default.",
          "note": "Protection ends with the skill. The on-hit shield that spends 20 frost is checked separately."
        }
      },
      "media": "shared/battle-combat_snow_guard",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "冲刺中和结束后，同样的近战攻击分别扣 0、2 点生命。瞬移中与结束后分别扣 0、2 点。保护只持续到技能结束。",
        "en_us": "Melee cost 0 health during the dash and 2 after. During and after teleport it cost 0 and 2. Protection ends with the skill."
      }
    },
    {
      "id": "snow_statuses",
      "kind": "TRAIT",
      "node": "",
      "icon": "snow_statuses.png",
      "text": {
        "zh_cn": {
          "title": "霜冻与霜落",
          "trigger": "以近战冲刺或远程冰球命中未受白名单保护的敌人。",
          "effect": "霜冻持续3秒：移速减35%、攻速减40%，相关物理与魔法伤害增加35%。霜落持续4秒：移速减30%。",
          "note": "霜冻和霜落都不会把目标完全冻住。寒霜异常满条触发的「冰封」有独立的控制和破冰规则。"
        },
        "en_us": {
          "title": "Frost Freeze and Frost Fall",
          "trigger": "Hit an unprotected enemy with the melee dash or the ranged frost ball.",
          "effect": "Frost Freeze lasts 3 seconds: movement -35%, attack speed -40%, and relevant physical and magic damage taken +35%. Frost Fall lasts 4 seconds: movement -30%.",
          "note": "Frost Freeze and Frost Fall both leave the target able to move. The Frozen effect from a full frost gauge has its own control and break rules."
        }
      },
      "media": "4k/snow_storm",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "snow_health",
      "kind": "TRAIT",
      "node": "",
      "icon": "snow_health.png",
      "text": {
        "zh_cn": {
          "title": "基础生命上限",
          "trigger": "进入寒霜之灵形态后自动生效。",
          "effect": "基础最大生命减少 8 点。例如人形上限为 20 点时，普通温度下寒霜之灵为 12 点。",
          "note": "先计算形态修正，再考虑温度、装备和天赋。"
        },
        "en_us": {
          "title": "Base Maximum Health",
          "trigger": "Applies automatically in Frost Spirit form.",
          "effect": "Base maximum health falls by 8. With a human base of 20, Frost Spirit has 12 at normal temperatures.",
          "note": "Temperature, equipment and perks can further modify this form’s health."
        }
      },
      "media": "shared/p-fox_vitals",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true
    },
    {
      "id": "snow_temperature",
      "kind": "TRAIT",
      "node": "",
      "icon": "snow_temperature.png",
      "text": {
        "zh_cn": {
          "title": "冷热环境变化",
          "trigger": "依次进入普通、寒冷和高温群系，等待属性更新。",
          "effect": "寒冷环境生命上限加4、移速加15%。高温环境或下界生命上限减4、移速减15%。",
          "note": "以基础最大生命 20 点、无额外修正为例，普通环境为 12 点，寒冷环境 16 点，高温环境 8 点。"
        },
        "en_us": {
          "title": "Temperature Changes",
          "trigger": "Enter neutral, cold and hot biomes and wait for attributes to update.",
          "effect": "Cold biomes grant +4 maximum health and +15% movement speed. Hot biomes or the Nether give -4 health and -15% speed.",
          "note": "With a base of 20 and no other modifiers, maximum health is 12 in normal conditions, 16 in cold areas and 8 in heat."
        }
      },
      "media": "shared/p-temperature",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true
    },
    {
      "id": "snow_no_slip",
      "kind": "PASSIVE",
      "node": "",
      "icon": "snow_no_slip.png",
      "text": {
        "zh_cn": {
          "title": "冰面防滑",
          "trigger": "在冰面行走后松开移动键。",
          "effect": "冰标签方块的滑度降低0.38，减少松开按键后的余滑。",
          "note": "减少的是松键后的余滑，疾跑与姿态仍会影响移动速度。"
        },
        "en_us": {
          "title": "Ice Traction",
          "trigger": "Walk on ice and release the movement key.",
          "effect": "Slipperiness on ice-tagged blocks decreases by 0.38, reducing coasting after release.",
          "note": "The effect reduces sliding after you stop moving. Sprinting and stance still affect movement speed."
        }
      },
      "media": "shared/field-pairs_ice",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "先看人形，再看寒霜之灵。松开前进键时位移归零，两次余滑分别约 1.26 和 0.15 格。",
        "en_us": "Travel resets when the key is released. The human coasted about 1.26 blocks on ice. The Frost Spirit slid just 0.15."
      }
    },
    {
      "id": "snow_npc_damage",
      "kind": "PASSIVE",
      "node": "",
      "icon": "snow_npc_damage.png",
      "text": {
        "zh_cn": {
          "title": "对非玩家生物的伤害加成",
          "trigger": "攻击未受保护的敌方非玩家生物。",
          "effect": "寒霜之灵对敌方非玩家生物造成的伤害默认乘1.5。",
          "note": "仍要遵守白名单规则。寒霜系亲和与霜冻的易伤另行计算。"
        },
        "en_us": {
          "title": "Damage to Non-player Creatures",
          "trigger": "Attack an unprotected enemy mob.",
          "effect": "Frost Spirit deals 1.5 times damage to hostile non-player creatures by default.",
          "note": "Friendly protection still applies. Frost affinity and the vulnerability from Frost Freeze are separate modifiers."
        }
      },
      "media": "shared/battle-combat_snow_damage",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "等木剑攻击冷却回满，再打无甲尸壳。人形造成 4 点伤害，寒霜之灵造成 6 点。对玩家不适用这项倍率。",
        "en_us": "A fully charged wooden sword dealt 4 to an unarmored husk in human form and 6 as Frost Spirit. This bonus applies to enemy mobs."
      }
    },
    {
      "id": "ice_affinity",
      "kind": "PASSIVE",
      "node": "",
      "icon": "ice_affinity.png",
      "text": {
        "zh_cn": {
          "title": "冰系伤害亲和",
          "trigger": "从魔法书施放冰锥等寒霜系法术。",
          "effect": "书内冰系法术伤害默认乘1.15。",
          "note": "攻击敌方非玩家生物时，形态的对怪倍率还会单独结算。"
        },
        "en_us": {
          "title": "Ice Damage Affinity",
          "trigger": "Cast a frost spell such as Frost Spike from your book.",
          "effect": "Book-based ice spell damage is multiplied by 1.15 by default.",
          "note": "Your form’s damage multiplier against hostile non-players also applies separately."
        }
      },
      "media": "shared/spell-winter_spell",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "同级冰锥命中无甲生物，人形 6，寒霜之灵和寒棘狐均为 10.35。后两者同时受冰系亲和与生物伤害加成。",
        "en_us": "The same Ice Spike hit for 6 as a human and 10.35 as either fox. Both ice affinity and the non-player bonus apply."
      }
    },
    {
      "id": "frost_ready",
      "kind": "PASSIVE",
      "node": "",
      "icon": "frost_ready.png",
      "text": {
        "zh_cn": {
          "title": "冰系连携准备",
          "trigger": "原生技能有效命中后，3秒内接冰系法术。",
          "effect": "下一次冰系法术的崩解增长乘0.85。重复命中只刷新时限，不叠加层数。",
          "note": "冰系法术正式起手时消耗准备，之后即使被打断也不会退还。"
        },
        "en_us": {
          "title": "Ice Spell Link",
          "trigger": "Land a native skill and cast an ice spell within 3 seconds.",
          "effect": "The next ice spell’s disintegration growth is multiplied by 0.85. Further hits refresh the window without stacking.",
          "note": "Beginning the frost cast consumes the ready effect. A later interruption does not refund it."
        }
      },
      "media": "shared/field-t2_ready",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "冰系连携触发后，一级冰锥的基础崩解增量从 15 降为 12.75。",
        "en_us": "After the combo, the level I spike cost 12.75 disintegration instead of the base 15."
      }
    }
  ]
};
