window.SSCA_TUTORIAL = {
  "form": "ssc_addon:familiar_fox_upgrade",
  "article": "sp_forms/upgrade_familiar_fox",
  "title": {
    "zh_cn": "进化使魔",
    "en_us": "Upgrade Familiar"
  },
  "lessons": [
    {
      "id": "spark",
      "kind": "ACTIVE",
      "node": "spark",
      "icon": "spark.png",
      "text": {
        "zh_cn": {
          "title": "火花",
          "trigger": "解锁火花节点后，按 {primary}。",
          "effect": "消耗 11 点形态魔力，在面前释放火花并点燃目标。基础伤害 4 点，对敌方非玩家生物为 12 点，冷却 2 秒。",
          "note": "后续解锁火环后，火环会取代这个主技能。"
        },
        "en_us": {
          "title": "Spark",
          "trigger": "Unlock Spark, then press {primary}.",
          "effect": "Spend 11 form mana to ignite targets in front of you. Base damage is 4, or 12 against hostile non-players. Cooldown is 2 s.",
          "note": "Unlocking Fire ring later replaces this primary skill."
        }
      },
      "media": "4k/spark",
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
          "effect": "先点魔力系统。火花和火箭解锁炼药，Buff 免疫解锁灵视。学会炼药和灵视后才能点火环。每个可购买的主干节点花 1 点。",
          "note": "未解锁的技能不会响应。点击节点即可查看前置能力。"
        },
        "en_us": {
          "title": "Grow through evolution",
          "trigger": "Open the SSCA evolution page in your codex.",
          "effect": "Start with the mana system. Spark and Rocket unlock Alchemy. Buff Immunity unlocks Spirit Vision. Learn both Alchemy and Spirit Vision before Fire Ring. Each purchased main-path node costs one point.",
          "note": "Locked skills do not respond. Select a node to see its prerequisites."
        }
      },
      "media": "shared/evolve-familiar_fox",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "upgrade_mana",
      "kind": "PASSIVE",
      "node": "mana_system",
      "icon": "upgrade_mana.png",
      "text": {
        "zh_cn": {
          "title": "解锁 Mana 系统",
          "trigger": "先在加点页选择「解锁 Mana 系统」。",
          "effect": "解锁后开启形态魔力条、汲取与自然恢复。默认初始上限 33，点满主干后为 103，装备与其他加成另算。",
          "note": "这条魔力供形态能力使用，与身体崩解度是两种资源。"
        },
        "en_us": {
          "title": "Unlock Mana System",
          "trigger": "Choose Unlock Mana System in the evolution tree.",
          "effect": "Unlock form mana, siphoning and natural regeneration. The default cap starts at 33 and reaches 103 with the full main path, before equipment and other bonuses.",
          "note": "Native mana powers form abilities. It is separate from casting collapse."
        }
      },
      "media": "shared/p-mana_recovery",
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
      "id": "fire_rocket",
      "kind": "ACTIVE",
      "node": "rocket",
      "icon": "fire_rocket.png",
      "text": {
        "zh_cn": {
          "title": "火箭",
          "trigger": "解锁火箭节点后，主手持木棍按 {use}。",
          "effect": "消耗木棍与魔力，朝准星发射火焰弹。",
          "note": "先准备材料和魔力。它沿用物品使用操作，不是独立副技能。"
        },
        "en_us": {
          "title": "Rocket",
          "trigger": "Unlock Fire rocket; hold a stick and press {use}.",
          "effect": "Spend the stick and mana to launch a fire projectile.",
          "note": "Prepare materials and mana. This uses the item key, not a secondary skill."
        }
      },
      "media": "4k/fire_rocket",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "familiar_absorb",
      "kind": "ACTIVE",
      "node": "",
      "icon": "familiar_absorb.png",
      "text": {
        "zh_cn": {
          "title": "魔力汲取",
          "trigger": "按住 {sneak}，对生物按 {use}。",
          "effect": "从普通生物汲取时可获得饱食度和魔力。初始回 7.5 点魔力，相关节点每项再提高 2.5 点，点满后为 17.5 点。",
          "note": "汲取会伤害目标，两次汲取之间需等待 3 秒。部分敌对目标只提供少量魔力并带来减益。"
        },
        "en_us": {
          "title": "Mana Absorption",
          "trigger": "Hold {sneak} and press {use} on a creature.",
          "effect": "Siphon hunger and mana from ordinary creatures. Start at 7.5 mana and add 2.5 per relevant talent, reaching 17.5 with all four.",
          "note": "Siphoning damages the target and has a 3 s cooldown. Certain hostile targets return less mana and inflict debuffs."
        }
      },
      "media": "4k/familiar_absorb",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "upgrade_immunity",
      "kind": "PASSIVE",
      "node": "buff_immunity",
      "icon": "upgrade_immunity.png",
      "text": {
        "zh_cn": {
          "title": "Buff 免疫",
          "trigger": "解锁「Buff 免疫」节点后生效。",
          "effect": "抵抗相应状态，获得与魔力相关的火焰防护。",
          "note": "部分防护仍需要魔力。不要把有条件的防护当成永久无敌。"
        },
        "en_us": {
          "title": "Buff Immunity",
          "trigger": "Unlock the Buff Immunity node in the evolution tree.",
          "effect": "Resist applicable effects and gain mana-related fire protection.",
          "note": "Some protection still needs mana; it is not unconditional invulnerability."
        }
      },
      "media": "shared/p-weakness",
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
      "id": "alchemy",
      "kind": "PASSIVE",
      "node": "alchemy",
      "icon": "alchemy.png",
      "text": {
        "zh_cn": {
          "title": "炼药能力",
          "trigger": "学会火花和火箭后解锁「炼药能力」，再准备药水与材料。",
          "effect": "把水瓶和闪烁的西瓜片放在光标与背包格中交互，消耗各 1 个和 5 点形态魔力，制成 3 瓶喷溅型治疗 II 药水。",
          "note": "炼制伤害药水用发酵蛛眼，炼制中毒药水用蜘蛛眼。先确认炼药节点已解锁，且有足够魔力。"
        },
        "en_us": {
          "title": "Alchemy",
          "trigger": "Learn Spark and Rocket, then unlock Alchemy and gather the potion and ingredients.",
          "effect": "Click a glistering melon slice with a water bottle on the inventory cursor. Spend one of each plus 5 form mana to make three splash potions of Healing II.",
          "note": "Use a fermented spider eye for Harming or a spider eye for Poison. Unlock Alchemy and check your mana before crafting."
        }
      },
      "media": "shared/world-alchemy",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "解锁炼药后，拿起水瓶右键材料。闪烁的西瓜片、发酵蛛眼、蜘蛛眼分别制出治疗、伤害、剧毒喷溅药水各 3 瓶。",
        "en_us": "With Alchemy, use a water bottle on each ingredient. Glistering melon, fermented spider eye and spider eye each gave 3 splash potions, 9 total."
      }
    },
    {
      "id": "spirit_vision",
      "kind": "PASSIVE",
      "node": "spirit_vision",
      "icon": "spirit_vision.png",
      "text": {
        "zh_cn": {
          "title": "灵视能力",
          "trigger": "学会 Buff 免疫后，解锁「灵视能力」。",
          "effect": "附近生物显现轮廓，方便发现和追踪。",
          "note": "轮廓帮助观察，不代表可以穿墙攻击。"
        },
        "en_us": {
          "title": "Spirit Vision",
          "trigger": "Unlock Spirit Vision after learning Buff Immunity.",
          "effect": "Nearby creatures gain visible outlines for tracking.",
          "note": "An outline helps observation; it does not let attacks pass through walls."
        }
      },
      "media": "shared/p-fox_sight",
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
      "id": "upgrade_ring",
      "kind": "ACTIVE",
      "node": "fire_ring",
      "icon": "upgrade_ring.png",
      "text": {
        "zh_cn": {
          "title": "火环",
          "trigger": "解锁火环节点后，按 {primary}。",
          "effect": "花费 11 点形态魔力，瞬间攻击 4 格内未受保护的目标并将其点燃。基础伤害 8 点，对敌方非玩家生物为 24 点，冷却 2 秒。",
          "note": "火环解锁后取代火花。它是单次释放。非玩家敌方目标承受更高的基础伤害。"
        },
        "en_us": {
          "title": "Fire Ring",
          "trigger": "Unlock Fire Ring, then press {primary}.",
          "effect": "Spend 11 form mana to hit and ignite unprotected targets within 4 blocks. Base damage is 8, or 24 against hostile non-players. Cooldown is 2 s.",
          "note": "Fire Ring replaces Spark. Each press releases one attack; hostile non-player targets receive higher base damage."
        }
      },
      "media": "4k/upgrade_ring",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "familiar_affinity",
      "kind": "PASSIVE",
      "node": "",
      "icon": "familiar_affinity.png",
      "text": {
        "zh_cn": {
          "title": "使魔施法亲和",
          "trigger": "装备魔法书并施放其中的法术。",
          "effect": "各系书内法术的基础费用乘以 0.85。最终崩解增长还会受到法阵、熟练度和形态能力影响。",
          "note": "形态亲和调整书内法术费用。最终结算还取决于其它加成及法术条件。"
        },
        "en_us": {
          "title": "Familiar Spell Affinity",
          "trigger": "Equip a spellbook and cast from it.",
          "effect": "All schools use a 0.85 base cost multiplier when cast from a book. Formations, proficiency and form abilities also modify the final strain.",
          "note": "Form affinity modifies book spell costs; final costs also depend on other bonuses and spell conditions."
        }
      },
      "media": "shared/p-book_mana",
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
          "note": "选择灵界之主后，在诅咒之月夜晚用月髓十字环。选择契灵后使用进化石，不受月相限制。"
        },
        "en_us": {
          "title": "Final evolution branches",
          "trigger": "Reach evolution level 50 and unlock all main-route abilities.",
          "effect": "Level 50 grants the last point. Finish the main talents and spend that point on one final form. This locks the other branch.",
          "note": "For Spirit Realm Lord, use the Moon Essence Cross on a Cursed Moon night. For Mancianima, use an Evolution Stone at any time."
        }
      },
      "media": "shared/evolve-familiar_fox",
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
