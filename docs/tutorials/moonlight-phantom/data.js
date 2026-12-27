window.SSCA_TUTORIAL = {
  "form": "ssc_addon:wild_cat_moonlight_phantom",
  "article": "sp_forms/sp_wild_cat",
  "title": {
    "zh_cn": "月光魅影",
    "en_us": "Moonlight Phantom"
  },
  "lessons": [
    {
      "id": "invisibility",
      "kind": "ACTIVE",
      "node": "",
      "icon": "invisibility.png",
      "text": {
        "zh_cn": {
          "title": "真实隐身",
          "trigger": "按 {primary}，预备1秒后进入隐身。",
          "effect": "预备期间移速乘0.5，随后获得5秒真实隐身。隐身结束后才开始12秒冷却。",
          "note": "怪物会失去对你的持续锁定。攻击、挥手、使用物品或挖掘都可能破隐。佩戴隐匿斗篷后，隐身时长与冷却各延长 2 秒。"
        },
        "en_us": {
          "title": "True Invisibility",
          "trigger": "Press {primary}; invisibility starts after one second of preparation.",
          "effect": "Preparation multiplies movement speed by 0.5, followed by five seconds of true invisibility. The twelve-second cooldown begins when invisibility ends.",
          "note": "Mobs lose their lock on you. Attacking, swinging, using items or mining can break stealth. The cloak extends both invisibility and cooldown by 2 s."
        }
      },
      "media": "4k/invisibility",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "weakness_spot",
      "kind": "ACTIVE",
      "node": "",
      "icon": "weakness_spot.png",
      "text": {
        "zh_cn": {
          "title": "主动破隐与暴击",
          "trigger": "主技能真实隐身期间，再按 {primary}。",
          "effect": "主动破隐获得 5 秒弱点识破和速度 II。弱点识破额外提高 25% 移速，使符合条件的非疾跑普通近战必定暴击。",
          "note": "普通攻击破隐不会自动给这组增益。法术也不能靠弱点识破获得必定暴击。"
        },
        "en_us": {
          "title": "Manual Reveal and Critical Hits",
          "trigger": "While primary-skill invisibility is active, press {primary} again.",
          "effect": "Ending stealth manually grants Weakness Spotting and Speed II for 5 s. Weakness Spotting adds 25% movement speed and guarantees critical hits on eligible non-sprinting melee attacks.",
          "note": "Breaking stealth with an attack does not grant these buffs. Spells cannot use the guaranteed melee critical."
        }
      },
      "media": "4k/weakness_spot",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "invisible_dash",
      "kind": "ACTIVE",
      "node": "",
      "icon": "invisible_dash.png",
      "text": {
        "zh_cn": {
          "title": "震慑冲刺",
          "trigger": "先进入真实隐身，再按 {secondary}。",
          "effect": "立即破隐并向前突进，自身短暂缓慢III。1秒后震慑当前位置5格内符合条件的目标。",
          "note": "震慑默认对玩家持续 5 秒，对敌方非玩家生物持续 10 秒。冲刺与主技能共用 12 秒冷却窗口。拥有同一隐身冲刺能力的野猫与白名单目标会被跳过。"
        },
        "en_us": {
          "title": "Stunning Dash",
          "trigger": "Enter true invisibility, then press {secondary}.",
          "effect": "Reveal and dash forward with brief Slowness III. One second later, stun eligible targets within five blocks of your current position.",
          "note": "Stun lasts 5 s on players and 10 s on enemy mobs by default. The dash and main skill share a 12 s cooldown window. Wild Cats with the same stealth dash and protected targets are skipped."
        }
      },
      "media": "4k/invisibility",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "ink",
      "kind": "ACTIVE",
      "node": "",
      "icon": "ink.png",
      "text": {
        "zh_cn": {
          "title": "墨囊致盲",
          "trigger": "主手持墨囊，按 {use}。",
          "effect": "消耗1个墨囊，致盲4.5格范围内符合条件的生物3秒，自身获得1秒短暂真实隐身。冷却4秒。",
          "note": "墨囊提供的短暂隐身不享受主技能的潜影施法保护。致盲仍跳过受白名单保护的目标。"
        },
        "en_us": {
          "title": "Ink Blindness",
          "trigger": "Hold an ink sac in your main hand and press {use}.",
          "effect": "Consume one ink sac, blind eligible creatures within 4.5 blocks for three seconds and gain one second of brief true invisibility. Cooldown is four seconds.",
          "note": "The ink sac’s brief invisibility does not grant the main skill’s casting protection. Blindness skips protected targets."
        }
      },
      "media": "4k/ink",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "spell_cover",
      "kind": "PASSIVE",
      "node": "",
      "icon": "spell_cover.png",
      "text": {
        "zh_cn": {
          "title": "潜影施法",
          "trigger": "主技能真实隐身期间，开始施放法术。",
          "effect": "本次法术蓄力期间维持这次隐身，允许超过原有5秒时长。释放生效或被打断后结束保护。",
          "note": "只适用于主技能隐身，墨囊短隐身无法触发。主动破隐、净化、死亡和换形态都能结束隐身。法术释放后不会额外延长。"
        },
        "en_us": {
          "title": "Hidden Spell Preparation",
          "trigger": "Begin a spell while primary-skill true invisibility is active.",
          "effect": "Retain that invisibility throughout preparation, even beyond its original five seconds. Protection ends when the spell releases or is interrupted.",
          "note": "Only main-skill stealth qualifies. Ink-sac invisibility cannot trigger this. Manual cancellation, cleansing, death and changing form can end stealth. Releasing the spell grants no extra duration."
        }
      },
      "media": "shared/spell-casting_cover",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "主技能隐身后起手施法。分别观察法术释放与受伤中断时，隐身保护何时解除。",
        "en_us": "Cast during primary-skill invisibility. Compare the end of cover after release and after a hit interrupts the cast."
      }
    },
    {
      "id": "hunter_casting",
      "kind": "PASSIVE",
      "node": "",
      "icon": "hunter_casting.png",
      "text": {
        "zh_cn": {
          "title": "猎手施法",
          "trigger": "从已装备的魔法书施放法术。",
          "effect": "书内各系法术的费用与冷却亲和默认均乘0.75。",
          "note": "例如一级火球术在无额外加成时，基础费用从 15 取整为 11，冷却由 10 秒变为 7.5 秒。隐身与冲刺等形态技能冷却不变。"
        },
        "en_us": {
          "title": "Hunter Casting",
          "trigger": "Cast from an equipped spellbook.",
          "effect": "Book-spell cost and cooldown affinity multipliers are both 0.75 by default.",
          "note": "For level 1 Fire Bolt with no other modifiers, base cost rounds from 15 to 11 and cooldown falls from 10 to 7.5 s. Stealth and dash cooldowns stay unchanged."
        }
      },
      "media": "shared/p-hunter_book",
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
      "id": "night_hunter",
      "kind": "PASSIVE",
      "node": "",
      "icon": "night_hunter.png",
      "text": {
        "zh_cn": {
          "title": "夜行之力",
          "trigger": "进入夜晚后自动生效。",
          "effect": "游戏刻 13000 至 23000 期间，暗夜之力使造成的伤害额外增加 1 点。",
          "note": "这项伤害在命中时结算，物品栏里的武器面板可能不会显示。"
        },
        "en_us": {
          "title": "Night hunter",
          "trigger": "Night falls.",
          "effect": "From world time 13000 through 23000, Night Force adds 1 damage to your attacks.",
          "note": "This bonus applies on hit and may be absent from the weapon’s inventory tooltip."
        }
      },
      "media": "shared/p-hunter",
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
      "id": "raw_diet",
      "kind": "TRAIT",
      "node": "",
      "icon": "raw_diet.png",
      "text": {
        "zh_cn": {
          "title": "野性食性",
          "trigger": "进食时优先选择合适的生肉。",
          "effect": "符合生肉标签的食物获得 100% 的基础饥饿和饱和加成。",
          "note": "选生肉补给时也要留意食物自带的负面效果和饱食度上限。"
        },
        "en_us": {
          "title": "Wild diet",
          "trigger": "Prefer suitable raw meat when eating.",
          "effect": "Foods tagged as raw meat gain 100% extra base hunger and saturation.",
          "note": "When packing raw meat, account for the hunger cap and any side effects of the food itself."
        }
      },
      "media": "shared/p-food_cat",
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
      "id": "cat_vision",
      "kind": "PASSIVE",
      "node": "",
      "icon": "cat_vision.png",
      "text": {
        "zh_cn": {
          "title": "强化夜视",
          "trigger": "进入光线昏暗的洞穴或室内时自动生效。",
          "effect": "夜视强度由原版猫眼的0.4提高到1.0，并采用自动启用的完整夜视。",
          "note": "夜视不需要药水。攻击或技能仍要遵守各自的视线和距离限制。"
        },
        "en_us": {
          "title": "Enhanced Night Vision",
          "trigger": "Vision adjusts automatically in dark caves and rooms.",
          "effect": "Night vision rises from upstream Cat Vision strength 0.4 to automatically enabled full strength 1.0.",
          "note": "No night vision potion is required. Attack and skill range and line-of-sight checks still apply."
        }
      },
      "media": "shared/p-cat_sight",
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
      "id": "cat_health",
      "kind": "TRAIT",
      "node": "",
      "icon": "cat_health.png",
      "text": {
        "zh_cn": {
          "title": "生命上限变化",
          "trigger": "进入这一野猫分支时自动生效。",
          "effect": "本形态最大生命修正为减4：普通20生命设置下，当前野猫分支为16，原版野猫SP为18。",
          "note": "装备、天赋和其他属性还会改变最终生命上限。继承的腿甲与靴子限制仍然生效。"
        },
        "en_us": {
          "title": "Maximum Health Change",
          "trigger": "Applies when you enter this Wild Cat branch.",
          "effect": "This form subtracts four maximum health. With the ordinary twenty-health base, this cat form has sixteen and upstream Feral Cat SP eighteen.",
          "note": "Equipment, perks and other attributes can further affect maximum health. The inherited leg and boot slot restrictions still apply."
        }
      },
      "media": "shared/p-cat_vitals",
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
      "id": "cat_npc_control",
      "kind": "PASSIVE",
      "node": "",
      "icon": "cat_npc_control.png",
      "text": {
        "zh_cn": {
          "title": "对怪物的控制强化",
          "trigger": "对未受白名单保护的敌方生物施加野猫震慑。",
          "effect": "敌方非白名单NPC的震慑持续时间乘2，默认从5秒变为10秒。属于有效野猫震慑期间，目标承受的伤害翻倍。",
          "note": "这项强化不适用于玩家。多名野猫同时控制同一个目标时，伤害翻倍不会重复叠加。"
        },
        "en_us": {
          "title": "NPC Control Enhancement",
          "trigger": "Apply the Wild Cat stun to an unprotected enemy mob.",
          "effect": "Eligible NPC stun duration is doubled from five to ten seconds. While a valid cat stun remains active, damage taken by the target is doubled.",
          "note": "The bonus excludes players. Several Wild Cats controlling one target cannot stack the damage doubling."
        }
      },
      "media": "shared/battle-combat_cat_control",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "同一把木剑攻击尸壳，常态 4 点，震慑中 8 点。对怪震慑默认持续 10 秒，首次读到还剩 9.95 秒。",
        "en_us": "A wooden sword dealt 4 to a husk normally and 8 while stunned. The first reading had 9.95 s left on the 10 s stun."
      }
    }
  ]
};
