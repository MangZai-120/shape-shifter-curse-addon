window.SSCA_TUTORIAL = {
  "form": "ssc_addon:axolotl_upgrade",
  "article": "sp_forms/upgrade_axolotl",
  "title": {
    "zh_cn": "进化美西螈",
    "en_us": "Upgrade Axolotl"
  },
  "lessons": [
    {
      "id": "aquatic_unlock",
      "kind": "PASSIVE",
      "node": "aquatic_adapt",
      "icon": "aquatic_unlock.png",
      "text": {
        "zh_cn": {
          "title": "水生适应",
          "trigger": "解锁水生适应节点后进入水中。",
          "effect": "获得水下夜视、更快游泳和贴水跃出的能力。",
          "note": "这些收益主要用于水域，不会消除陆地保湿需求。"
        },
        "en_us": {
          "title": "Aquatic adaptation",
          "trigger": "Unlock Aquatic adaptation and enter water.",
          "effect": "Gain underwater vision, faster swimming and water-surface leaps.",
          "note": "These are water benefits; you still need moisture on land."
        }
      },
      "media": "4k/aquatic_unlock",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "evolution_exp",
      "kind": "TRAIT",
      "node": "",
      "icon": "evolution_exp.png",
      "text": {
        "zh_cn": {
          "title": "经验与进化点",
          "trigger": "在幻形者之书的进化加点页输入原版经验点数，按「+」投入，或选「最多」。8.1 起需要手动投入经验。",
          "effect": "每 2 点原版经验换 1 点进化经验，零头保留。美西螈在 5、10、15、20、30、40 级各得 1 点，使魔还在 45 级得 1 点。",
          "note": "这两条路线都在 50 级再获得 1 点，用来选择一个终阶。点满主干后要手动确认选择，另一条分支随即锁定。"
        },
        "en_us": {
          "title": "Experience and evolution points",
          "trigger": "Open evolution talents in the Shifter book. Enter vanilla XP and press +, or choose Max. From 8.1 onward, invest XP manually.",
          "effect": "Every 2 vanilla XP gives 1 evolution XP. Odd points carry over. Axolotl earns one point at levels 5, 10, 15, 20, 30 and 40. Familiar also earns one at 45.",
          "note": "Both routes grant one more point at level 50 for a final branch. Complete the main path and confirm one choice to lock out the other."
        }
      },
      "media": "shared/invest",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "evolution",
      "kind": "TRAIT",
      "node": "",
      "icon": "evolution.png",
      "text": {
        "zh_cn": {
          "title": "通过加点成长",
          "trigger": "打开幻形者之书中的 SSCA 加点页。",
          "effect": "先学水生适应和水流推进，再学水流冲刺。投掷水矛与涡流引导都解锁后，才能学成为水。每个可购买的主干节点花 1 点。",
          "note": "未解锁的技能不会响应。点击节点即可查看前置能力。"
        },
        "en_us": {
          "title": "Grow through evolution",
          "trigger": "Open the SSCA evolution page in your codex.",
          "effect": "Learn Aquatic Adaptation and Water Propulsion before Water Dash. Unlock both Throw Water Spear and Vortex Guidance before Become Water. Each purchased main-path node costs one point.",
          "note": "Locked skills do not respond. Select a node to see its prerequisites."
        }
      },
      "media": "shared/evolve-axolotl",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "water_propel",
      "kind": "PASSIVE",
      "node": "water_propel",
      "icon": "water_propel.png",
      "text": {
        "zh_cn": {
          "title": "水流推进",
          "trigger": "解锁水流推进后，按住 {sneak} 向前爬行，或在陆地上疾跑、疾跑跳跃。",
          "effect": "有湿润度时，趴地爬行和陆地疾跑都会加速。疾跑时能自动跨上一格高的方块，起跳时获得额外前冲。",
          "note": "被动加速与主动冲刺分开。主动冲刺需要另学「水流冲刺」。"
        },
        "en_us": {
          "title": "Water Propulsion",
          "trigger": "After unlocking Water Propulsion, hold {sneak} and move forward to crawl, or sprint and jump on land.",
          "effect": "While you have moisture, crawling and sprinting are faster on land. Sprinting lets you step up one-block ledges automatically, and sprint jumps carry you farther forward.",
          "note": "This passive speed bonus is separate from the active dash. Unlock the dash node to use it."
        }
      },
      "media": "4k/aquatic_unlock",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "upgrade_dash",
      "kind": "ACTIVE",
      "node": "water_spurt",
      "icon": "upgrade_dash.png",
      "text": {
        "zh_cn": {
          "title": "水流冲刺",
          "trigger": "学会水流冲刺后，陆地和水中都快速连按两下 {sprint}，两次按下间隔不超过 0.35 秒。",
          "effect": "沿视线向前冲刺。默认陆地消耗 12 点湿润度，水中不消耗，冷却 5 秒。",
          "note": "以疾跑键的两次按下为准。双击前进、自动疾跑或一直按住疾跑键都不能代替这次输入。"
        },
        "en_us": {
          "title": "Water Dash",
          "trigger": "After unlocking the dash, double-tap {sprint} within 0.35 s on land or in water.",
          "effect": "Dash in your look direction. The base cost is 12 moisture on land and zero in water, with a 5 s cooldown.",
          "note": "The action requires two presses of the sprint binding. Double-tapping forward, auto-sprinting or holding the key does not count."
        }
      },
      "media": "4k/upgrade_dash",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "upgrade_spear",
      "kind": "ACTIVE",
      "node": "water_spear",
      "icon": "upgrade_spear.png",
      "text": {
        "zh_cn": {
          "title": "投掷水矛",
          "trigger": "解锁投掷水矛后按 {primary}，悬浮蓄力时移动准星瞄准。",
          "effect": "向斜后方跃起，蓄力 1.35 秒后沿直线投出水矛。默认消耗 18 点湿润度，释放后冷却 8 秒。直击基础伤害 12，周围 2 格内其他敌人受到 5 点基础伤害。",
          "note": "身后和上方要留出空间。直击目标不再受溅射，敌方非玩家生物的两种基础伤害分别为 18 和 7.5。无需手持水矛物品。"
        },
        "en_us": {
          "title": "Throw Water Spear",
          "trigger": "Unlock Throw Water Spear and press {primary}. Aim while hovering.",
          "effect": "Leap back and up, then fire a straight spear after 1.35 s. It costs 18 moisture and starts an 8 s cooldown on release. Base damage is 12 on a direct hit and 5 to other enemies within 2 blocks.",
          "note": "Leave room behind and above you. The direct target avoids the splash. Against hostile non-players the base values are 18 and 7.5 respectively. No spear item is needed."
        }
      },
      "media": "4k/upgrade_spear",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "vortex_guide",
      "kind": "ACTIVE",
      "node": "vortex_guide",
      "icon": "vortex_guide.png",
      "text": {
        "zh_cn": {
          "title": "涡流引导",
          "trigger": "解锁涡流引导节点后，按 {secondary}。",
          "effect": "引导 3 秒，每 0.5 秒回复 2 点生命，最多回复 12 点。完成后获得 4 点吸收生命，持续 30 秒。",
          "note": "引导期间移动变慢。默认不消耗湿润度，释放后冷却 8 秒。先脱离危险再引导。"
        },
        "en_us": {
          "title": "Vortex guidance",
          "trigger": "Unlock Vortex guidance and press {secondary}.",
          "effect": "Channel for 3 s to heal 2 health every 0.5 s, up to 12 total. Completing the channel grants 4 absorption for 30 s.",
          "note": "You move more slowly while channeling. It costs no moisture by default and starts an 8 s cooldown on release. Take cover first."
        }
      },
      "media": "4k/vortex_guide",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "moisture",
      "kind": "TRAIT",
      "node": "",
      "icon": "moisture.png",
      "text": {
        "zh_cn": {
          "title": "保持湿润",
          "trigger": "离水后自动流失湿润度。",
          "effect": "回到水中或接触雨水，可补充湿润度。",
          "note": "湿润度耗尽会持续脱水掉血。远行前准备加湿器。"
        },
        "en_us": {
          "title": "Stay moist",
          "trigger": "Moisture drains while away from water.",
          "effect": "Water and rain replenish your moisture.",
          "note": "At zero moisture, dehydration hurts you. Prepare a humidifier for travel."
        }
      },
      "media": "shared/p-moisture_compare",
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
      "id": "water_merge",
      "kind": "PASSIVE",
      "node": "become_water",
      "icon": "water_merge.png",
      "text": {
        "zh_cn": {
          "title": "成为水",
          "trigger": "在进化加点页解锁「成为水」。",
          "effect": "默认在干燥陆地上每秒失去 3 点湿润度，进化初期每 2 秒还会额外失去 3 点。学会后取消额外损耗，平均每秒由 4.5 点降到 3 点。",
          "note": "仍然需要补湿，并非永久免疫脱水。"
        },
        "en_us": {
          "title": "Become Water",
          "trigger": "Unlock Become Water in the evolution tree.",
          "effect": "Dry land normally costs 3 moisture per second. Early in the route you lose 3 more every 2 s. This talent removes the extra drain, lowering the average from 4.5 to 3 per second.",
          "note": "You still need water; this is not dehydration immunity."
        }
      },
      "media": "shared/world-water_merge",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "在同一段干燥陆地上移动 4 秒，解锁「成为水」前损失 18 点湿润度，解锁后损失 12 点。",
        "en_us": "Over 4 seconds on the same dry route, moisture loss dropped from 18 to 12 after unlocking Become Water."
      }
    },
    {
      "id": "upgrade_health",
      "kind": "TRAIT",
      "node": "",
      "icon": "upgrade_health.png",
      "text": {
        "zh_cn": {
          "title": "固定生命与脱水",
          "trigger": "进入进化美西螈形态后自动生效。",
          "effect": "形态固定增加2点生命上限，不使用本体随湿润变化的生命上限加成。",
          "note": "湿润度耗尽仍然会脱水掉血。固定生命加成不会代替补湿。"
        },
        "en_us": {
          "title": "Fixed health and dehydration",
          "trigger": "This applies automatically in Evolved Axolotl form.",
          "effect": "The form adds two fixed maximum health without the original moisture-dependent health bonus.",
          "note": "Empty moisture still causes dehydration damage. The fixed health bonus does not replace hydration."
        }
      },
      "media": "shared/p-wet_vitals",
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
      "id": "tidal_cost",
      "kind": "PASSIVE",
      "node": "",
      "icon": "tidal_cost.png",
      "text": {
        "zh_cn": {
          "title": "潮汐施法",
          "trigger": "在水中或雨中使用装备的法术书。",
          "effect": "接触水或淋雨时，书内法术费用乘以 0.85。寒霜系的形态亲和还会把冷却乘以 0.95。",
          "note": "离开水雨后不再享有潮汐减耗。仍需遵守正常施法规则。"
        },
        "en_us": {
          "title": "Tidal casting",
          "trigger": "Use an equipped spellbook in water or rain.",
          "effect": "In water or rain, spellbook costs are multiplied by 0.85. Frost affinity also multiplies frost cooldowns by 0.95.",
          "note": "The water discount ends when dry. Normal casting rules still apply."
        }
      },
      "media": "shared/p-tidal_book",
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
      "id": "evolution_branches",
      "kind": "TRAIT",
      "node": "",
      "icon": "evolution_branches.png",
      "text": {
        "zh_cn": {
          "title": "最终进化分支",
          "trigger": "达到进化50级，并解锁本路线全部主干能力。",
          "effect": "50级获得最后1点。点完主干后，用它确认一个最终形态，另一条分支随即锁定。",
          "note": "选择深渊霸主后，在诅咒之月夜晚使用月髓十字环。选择荧光幼灵后用进化石，无需等到夜晚。"
        },
        "en_us": {
          "title": "Final evolution branches",
          "trigger": "Reach evolution level 50 and unlock all main-route abilities.",
          "effect": "Level 50 grants the last point. Finish the main talents and spend that point on one final form. This locks the other branch.",
          "note": "For Abyssal Overlord, use the Moon Essence Cross on a Cursed Moon night. For Fluorescent, use the Evolution Stone at any time."
        }
      },
      "media": "shared/evolve-axolotl",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    }
  ]
};
