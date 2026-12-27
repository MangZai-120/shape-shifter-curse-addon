window.SSCA_TUTORIAL = {
  "form": "ssc_addon:allay_spirit_of_the_fallen",
  "article": "sp_forms/sp_fallen_allay",
  "title": {
    "zh_cn": "堕落之灵",
    "en_us": "Spirit of the Fallen"
  },
  "lessons": [
    {
      "id": "vex",
      "kind": "ACTIVE",
      "node": "",
      "icon": "vex.png",
      "text": {
        "zh_cn": {
          "title": "召唤恼鬼",
          "trigger": "按 {primary}，自动蓄力1秒。",
          "effect": "召唤两只属于自己的堕落恼鬼。恼鬼存在期间不能再次召唤。最后一只消失后才开始20秒冷却。",
          "note": "恼鬼优先寻找发光目标，跳过主人、己方宠物、恼鬼、劫掠阵营和白名单目标。默认存续 35 秒，蓄力受伤打断后冷却 10 秒。"
        },
        "en_us": {
          "title": "Summon Vexes",
          "trigger": "Press {primary} to charge automatically for one second.",
          "effect": "Summon two owned Fallen Vexes. Summoning remains unavailable while they exist; the 20-second cooldown starts when the last one disappears.",
          "note": "Vexes favor glowing targets and skip the owner, owned pets, vexes, raiders and protected targets. They normally last 35 s. Damage during the charge triggers a 10 s failure cooldown."
        }
      },
      "media": "4k/vex",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "scream",
      "kind": "ACTIVE",
      "node": "",
      "icon": "scream.png",
      "text": {
        "zh_cn": {
          "title": "暗影尖啸",
          "trigger": "按 {secondary}，自动蓄力1秒。",
          "effect": "标亮周围25格范围内符合条件的目标，并清除范围内的投射物。玩家发光8秒，非白名单敌方怪物默认延长到16秒。",
          "note": "跳过自己的宠物、恼鬼、劫掠者和白名单目标。成功冷却 20 秒，受伤打断冷却 5 秒。净化也能打断蓄力。"
        },
        "en_us": {
          "title": "Shadow Scream",
          "trigger": "Press {secondary} to charge automatically for one second.",
          "effect": "Reveal eligible targets within the 25-block area and remove projectiles. Players glow for 8 seconds; eligible hostile NPCs glow for 16 seconds by default.",
          "note": "Skips owned pets, vexes, raiders and protected targets. Cooldown is 20 s on success or 5 s after damage interruption. Cleansing can interrupt the charge."
        }
      },
      "media": "4k/scream",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "fallen_mark",
      "kind": "PASSIVE",
      "node": "",
      "icon": "fallen_mark.png",
      "text": {
        "zh_cn": {
          "title": "交战标记",
          "trigger": "攻击敌人，或受到敌人的有效攻击。",
          "effect": "目标或攻击者获得10秒发光，帮助新召唤的恼鬼优先选择目标。",
          "note": "恼鬼可继续攻击仍有效的旧目标。新目标发光时不一定立即转火，交战发光也不会自动获得尖啸的伤害修正。"
        },
        "en_us": {
          "title": "Combat Mark",
          "trigger": "Deal a valid hit to an enemy or receive one from an enemy.",
          "effect": "The victim or attacker glows for 10 seconds, helping newly summoned Vexes choose that target first.",
          "note": "Vexes can keep a valid current target even when a new one glows. A combat glow alone does not grant the scream’s damage modifiers."
        }
      },
      "media": "4k/scream",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "fallen_melee",
      "kind": "PASSIVE",
      "node": "",
      "icon": "fallen_melee.png",
      "text": {
        "zh_cn": {
          "title": "暗影利刃",
          "trigger": "主手持有采掘等级大于1的合适武器时攻击。",
          "effect": "符合条件的武器增加2点攻击伤害，铁剑可触发，木剑不触发。",
          "note": "满足武器条件后，对非玩家生物的额外倍率仍会单独结算。"
        },
        "en_us": {
          "title": "Shadow Blade",
          "trigger": "Attack while holding an eligible main-hand weapon above harvest level 1.",
          "effect": "Eligible weapons add 2 damage. An iron sword qualifies; a wooden sword does not.",
          "note": "When the weapon qualifies, the additional damage multiplier against non-players still applies separately."
        }
      },
      "media": "shared/battle-combat_fallen_blades",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "攻击同样的无甲尸壳。木剑人形 4、堕落之灵 6，铁剑人形 6、堕落之灵 12。铁剑额外触发暗影利刃。",
        "en_us": "Against unarmored husks, a wooden sword dealt 4 as a human and 6 as Fallen Spirit. Iron dealt 6 and 12. Only iron triggered the blade bonus."
      }
    },
    {
      "id": "fallen_npc_damage",
      "kind": "PASSIVE",
      "node": "",
      "icon": "fallen_npc_damage.png",
      "text": {
        "zh_cn": {
          "title": "对怪物的战斗强化",
          "trigger": "攻击未受白名单保护的敌方生物。",
          "effect": "本人及符合归属规则的召唤物对敌方NPC伤害乘1.5。本人尖啸标记期间，对该目标再乘1.25，目标对本人伤害乘0.75。",
          "note": "尖啸专属效果需要施法者归属标记及发光同时有效。普通交战发光不满足这个条件。这里的NPC强化不应用于玩家，白名单保护仍保留。"
        },
        "en_us": {
          "title": "NPC Combat Enhancement",
          "trigger": "Attack an enemy mob outside friendly protection.",
          "effect": "Owner and eligible owned summons deal 1.5 times damage to hostile NPCs. During the owner’s Scream mark, owner damage gains another 1.25 multiplier and damage from that NPC to the owner is multiplied by 0.75.",
          "note": "Scream modifiers require both the caster-owned Scream marker and active glow. Ordinary combat glow is insufficient. These NPC bonuses do not apply to players, and whitelist protection remains."
        }
      },
      "media": "shared/battle-combat_fallen_damage",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "同一把木剑，人形打出 4 点。堕落之灵尖啸标记前后打出 6、7.5 点，受到同一敌人的伤害由 4 降至 3 点。",
        "en_us": "The wooden sword dealt 4 as a human. Fallen Spirit dealt 6 before the scream mark and 7.5 after. Incoming damage fell from 4 to 3."
      }
    },
    {
      "id": "fallen_chain",
      "kind": "PASSIVE",
      "node": "",
      "icon": "fallen_chain.png",
      "text": {
        "zh_cn": {
          "title": "咒息连锁",
          "trigger": "用诅咒标记等直接诅咒法术命中有效敌人。",
          "effect": "向原目标5格内最近且可见的另一有效敌人追加相同效果。整次施法最多追加一个目标，不递归连锁。",
          "note": "连锁成功后，整次施法只额外增加一次已付崩解度的 15%。不能再次选中原目标，自身周围的持续范围效果也不会触发连锁。"
        },
        "en_us": {
          "title": "Curse Chain",
          "trigger": "Hit an eligible enemy with a direct curse such as Curse Mark.",
          "effect": "Apply the same effect to the nearest visible eligible additional enemy within 5 blocks of the original. At most one extra target is affected per whole cast, without recursive chaining.",
          "note": "A successful chain adds 15% of the paid disintegration once per cast. It cannot reselect the original target. Persistent areas around the caster do not trigger a chain."
        }
      },
      "media": "shared/battle-combat_fallen_chain",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "同等级诅咒标记，单一目标崩解度增加 15。另有两名敌人时，只有最近且可见的敌人被连锁，崩解度增加 17.25。",
        "en_us": "The same Curse Mark added 15 load on one target. With two extra enemies, only the nearest visible one was chained. Load rose to 17.25."
      }
    },
    {
      "id": "curse_affinity",
      "kind": "PASSIVE",
      "node": "",
      "icon": "curse_affinity.png",
      "text": {
        "zh_cn": {
          "title": "诅咒亲和",
          "trigger": "施放有持续时间的诅咒法术。",
          "effect": "受亲和影响的诅咒法术持续时间乘以 1.15。例如默认 8 秒的效果可延长至 9.2 秒。",
          "note": "不等于瞬时伤害提高，也不会加强所有其它系的状态。"
        },
        "en_us": {
          "title": "Curse affinity",
          "trigger": "Cast a curse spell with a duration.",
          "effect": "Eligible curse durations are multiplied by 1.15. An 8 s effect therefore lasts 9.2 s.",
          "note": "This is not an instant-damage bonus or an improvement to every element."
        }
      },
      "media": "shared/spell-curse_duration",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "同级恐惧低语的状态时长，人形 120 刻，堕落之灵 138 刻，跳蛛 132 刻。",
        "en_us": "Dread Whisper lasted 120 ticks as a human, 138 as Fallen Spirit and 132 as Salticidae."
      }
    },
    {
      "id": "fallen_food",
      "kind": "TRAIT",
      "node": "",
      "icon": "fallen_food.png",
      "text": {
        "zh_cn": {
          "title": "嗜肉食性",
          "trigger": "饥饿时优先准备符合食性的熟肉。",
          "effect": "普通食物中仅熟肉符合这个形态的食谱。",
          "note": "例如熟牛肉可以正常食用，生牛肉与胡萝卜无法食用。兼容标签中的豁免物品另算。"
        },
        "en_us": {
          "title": "Cooked-meat Diet",
          "trigger": "Keep suitable cooked meat on hand for hunger.",
          "effect": "Among ordinary foods, only cooked meats fit this form’s diet.",
          "note": "Cooked beef is suitable. Raw beef and carrots are rejected. Items with a dietary exemption tag follow that exception."
        }
      },
      "media": "shared/p-food_fallen",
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
      "id": "fallen_fire",
      "kind": "PASSIVE",
      "node": "",
      "icon": "fallen_fire.png",
      "text": {
        "zh_cn": {
          "title": "焰灵体质",
          "trigger": "受到火焰类伤害时自动生效。",
          "effect": "免疫被识别为火焰类的伤害。",
          "note": "免疫火焰时，其他类型的环境伤害仍可能生效。"
        },
        "en_us": {
          "title": "Flame Immunity",
          "trigger": "Applies automatically to fire damage.",
          "effect": "Damage identified as fire damage is prevented.",
          "note": "Fire immunity leaves other environmental hazards in effect."
        }
      },
      "media": "shared/p-flames",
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
      "id": "fallen_faction",
      "kind": "TRAIT",
      "node": "",
      "icon": "fallen_faction.png",
      "text": {
        "zh_cn": {
          "title": "劫掠阵营",
          "trigger": "在堕落之灵形态下靠近村民或劫掠者。",
          "effect": "劫掠阵营生物视你为同伴，你也无法正常伤害受阵营保护的生物。村民会退避。",
          "note": "想获得堕落之灵，先变为 SSC 悦灵，再在诅咒之月的夜晚使用月髓十字环。"
        },
        "en_us": {
          "title": "Raider Faction",
          "trigger": "Approach villagers or raiders in Fallen Spirit form.",
          "effect": "Raid-faction creatures treat you as an ally, and you cannot normally damage faction-protected creatures. Villagers flee.",
          "note": "To become Fallen Spirit, use the Moon Essence Cross on a Cursed Moon night while in SSC’s Allay form."
        }
      },
      "media": "shared/world-fallen_faction",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "堕落之灵挥击两次，卫道士仍有 24 点生命，也没有锁定玩家。随后农民从 2 格外退到约 16.6 格。",
        "en_us": "After two hits from Spirit of the Fallen, the vindicator still had 24 HP and no target. The farmer retreated from 2 blocks to about 16.6."
      }
    }
  ]
};
