window.SSCA_TUTORIAL = {
  "form": "ssc_addon:anubis_wolf_golden_sandstorm",
  "article": "sp_forms/sp_golden_sandstorm",
  "title": {
    "zh_cn": "金沙岚",
    "en_us": "Golden Sandstorm"
  },
  "lessons": [
    {
      "id": "sandstorm",
      "kind": "ACTIVE",
      "node": "",
      "icon": "sandstorm.png",
      "text": {
        "zh_cn": {
          "title": "凋零金沙",
          "trigger": "非潜行时按 {primary}，保持蓄力完成。",
          "effect": "蓄力1秒并减速50%，对15格内符合条件的非白名单目标施加3秒沙盲和1层侵蚀烙印。成功释放后冷却26秒。",
          "note": "蓄力期间生命下降会打断技能，进入 7 秒失败冷却。沙暴跳过受到白名单保护的目标。"
        },
        "en_us": {
          "title": "Withering Sand",
          "trigger": "Press {primary} while not sneaking and complete the charge.",
          "effect": "Charge for one second at fifty percent slower movement. Eligible unprotected targets within fifteen blocks receive three seconds of Sand Blindness and one erosion layer. Successful release starts a twenty-six-second cooldown.",
          "note": "Losing health during the charge interrupts it and starts a 7 s failure cooldown. The storm skips protected targets."
        }
      },
      "media": "4k/sandstorm",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "brand_detonate",
      "kind": "ACTIVE",
      "node": "",
      "icon": "brand_detonate.png",
      "text": {
        "zh_cn": {
          "title": "引爆标记",
          "trigger": "非潜行时按 {secondary}，结算已有非绿色烙印。",
          "effect": "每个有效目标受到当前生命20%的引爆伤害，上限20、最低1。三层目标先触发一次被动爆发，再按剩余生命结算引爆。成功冷却10秒，并一次回复自身已损生命的20%。",
          "note": "没有符合条件的敌方烙印时，不进入冷却也不会回血。直接近战可对白名单目标叠层，但主动引爆跳过这些目标并保留其烙印。"
        },
        "en_us": {
          "title": "Detonate Marks",
          "trigger": "Press {secondary} while not sneaking to settle existing non-green marks.",
          "effect": "Each eligible target takes twenty percent of current health, capped at twenty and floored at one. A three-layer target first takes a passive burst, then detonation is calculated from remaining health. Success has a ten-second cooldown and heals twenty percent of your missing health once.",
          "note": "Without an eligible enemy brand, there is no cooldown or healing. Direct melee can brand protected targets, but active detonation skips them and leaves their brands intact."
        }
      },
      "media": "4k/sandstorm",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "quicksand",
      "kind": "ACTIVE",
      "node": "",
      "icon": "quicksand.png",
      "text": {
        "zh_cn": {
          "title": "陷沙",
          "trigger": "用进化忆石学习。点按 {primary} 展开半径5格的随身流沙，再按提前收圈。可带入沙行，沙行中也能收圈。",
          "effect": "贴地敌人减速30%。首次入圈按你施加的0～3层烙印，分别在2、1.5、1、0.5秒后定身1.5秒。定身时仍可转向、攻击和使用位移技能。",
          "note": "离圈立即解除减速，进度暂停1秒，超过1秒重算。每圈每人只定身一次，收圈后已触发的定身保留。圈持续8秒，结束后冷却14秒。"
        },
        "en_us": {
          "title": "Quicksand",
          "trigger": "Learn with an Evolution Memory Stone. Tap {primary} to surround yourself with quicksand in a 5-block radius. Tap again to end it, even while travelling underground.",
          "effect": "Grounded enemies move 30% slower. With 0–3 of your brands on entry, they take 2, 1.5, 1 or 0.5 seconds to sink. Roots stop walking and jumping for 1.5s. Enemies can still attack and use movement skills.",
          "note": "The slow ends on exit. Progress pauses for up to 1s. Each field roots each enemy once. Closing it preserves roots already applied. Lasts 8s, followed by a 14s cooldown."
        }
      },
      "media": "4k/quicksand",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "sand_stride",
      "kind": "ACTIVE",
      "node": "",
      "icon": "sand_stride.png",
      "text": {
        "zh_cn": {
          "title": "沙行",
          "trigger": "用进化忆石学习。站在安全地面点按 {secondary} 化沙，以移动键控制方向，最多5秒。再按提前现身。提前现身时，脚下半径1格的砂刺向上刺出2格，额外造成6点物理伤害。自然结束不触发。",
          "effect": "每秒移动7格，在沙子、红沙、灵魂沙上为10格。可上下1格台阶，能穿有安全出口的1格厚普通墙。穿过敌人造成6点伤害，自己的有效烙印每层加2点，非玩家伤害为1.5倍。",
          "note": "穿行对每个目标只伤一次，现身穿刺可再命中，两者都不改变烙印。潜行可避开近战和普通飞行物，范围和持续伤害仍然有效。期间不能攻击、使用物品或发动新技能。现身后冷却12秒。"
        },
        "en_us": {
          "title": "Sand Stride",
          "trigger": "Learn with an Evolution Memory Stone. Tap {secondary} on solid ground to turn to sand. Use movement keys to steer and tap again to emerge early. Only early emergence drives spikes 2 blocks upward in a 1-block radius, dealing 6 extra physical damage.",
          "effect": "Travel 7 blocks/s or 10 on sand, red sand or soul sand. Cross one-block steps or thin walls with a safe exit. Deal 6 damage plus 2 per active brand of yours. Deals 1.5× damage to mobs.",
          "note": "Each enemy can take one pass hit and one exit hit. Neither changes brands. Melee and ordinary projectiles miss. Area and ongoing damage still apply. You cannot attack, use items or start new abilities. Lasts 5s with a 12s cooldown after emerging."
        }
      },
      "media": "4k/sand_stride",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "erosion_mark",
      "kind": "PASSIVE",
      "node": "",
      "icon": "erosion_mark.png",
      "text": {
        "zh_cn": {
          "title": "侵蚀烙印与层数颜色",
          "trigger": "近战命中、凋零金沙命中或符合条件的法术命中。",
          "effect": "最多3层，持续10秒。重复命中可刷新持续时间。默认形态施法配置下，同一目标的近战、沙暴和法术共用约2秒的叠层间隔。",
          "note": "黄、橙、红分别表示 1、2、3 层。间隔未到的命中能刷新时长，但不能增加层数。佩戴蚀沙棱晶后，同一目标的叠层间隔由 2 秒延长到 2.6 秒。"
        },
        "en_us": {
          "title": "Erosion Layers and Colours",
          "trigger": "Land melee hits, Withering Sand or qualifying spell hits.",
          "effect": "Up to three layers last ten seconds, with repeated hits able to refresh the duration. Under the default form-casting settings, melee, sandstorm and spell layers share a roughly two-second gate per target.",
          "note": "Yellow, orange and red indicate one, two and three layers. An early hit refreshes duration without adding a layer. Erosion Sand Prism increases the per-target interval from 2 to 2.6 s."
        }
      },
      "media": "4k/erosion_mark",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "erosion_burst",
      "kind": "PASSIVE",
      "node": "",
      "icon": "erosion_burst.png",
      "text": {
        "zh_cn": {
          "title": "满层被动爆发",
          "trigger": "目标已有3层，并在叠层间隔允许后再次命中。",
          "effect": "触发当前生命20%的额外爆发，上限20、最低1，并回复自身最大生命的10%。之后清除层数，目标显示绿色。",
          "note": "爆发后显示绿色 10 秒。前 5 秒不能再叠层，后 5 秒可以重新积累。爆发治疗与普通命中回血分别结算。"
        },
        "en_us": {
          "title": "Full-layer Passive Burst",
          "trigger": "Hit a target already carrying three layers after the shared gate allows another application.",
          "effect": "Trigger extra damage equal to twenty percent of current health, capped at twenty and floored at one, and heal ten percent of your maximum health. Layers clear and the target turns green.",
          "note": "The green state lasts 10 s after a burst. Stacking is blocked for the first 5 s and resumes during the next 5 s. Burst healing and ordinary hit healing are separate."
        }
      },
      "media": "shared/battle-combat_sand_burst",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "间隔超过两秒连续近战。前三击各 1 点，烙印由黄转橙再转红。第四击含爆发共 9.2 点，标记转绿，本次命中合计回血 3 点。",
        "en_us": "Melee hits over 2 s apart dealt 1 each as the brand went yellow, orange and red. The fourth hit burst for 9.2 total, turned the mark green and healed 3."
      }
    },
    {
      "id": "sand_recovery",
      "kind": "PASSIVE",
      "node": "",
      "icon": "sand_recovery.png",
      "text": {
        "zh_cn": {
          "title": "专属恢复与饱食限制",
          "trigger": "通过调息、自己施加的凋零跳伤或直接击杀恢复。",
          "effect": "禁用饱食度自然回血。脱战每10秒、交战每6秒调息恢复1生命。自己施加的凋零每次造成伤害恢复1生命，玩家直接击杀恢复4生命，冥狼击杀可恢复3生命。",
          "note": "近期攻击、受击和附近仍在交战的目标都会影响战斗状态。撤离时先拉开距离。调息、爆发与其他命中回血分别结算。"
        },
        "en_us": {
          "title": "Dedicated Recovery and Hunger Healing",
          "trigger": "Recover through resting, your own attributed Wither ticks or direct kills.",
          "effect": "Hunger-based natural healing is disabled. Resting restores one health every ten seconds outside combat or six seconds in combat. Each attributed Wither damage tick heals one; direct player kills heal four and nether wolf kills can heal three.",
          "note": "Recent attacks, damage taken and nearby opponents can keep you in combat. Gain distance when withdrawing. Breathing, bursts and other on-hit healing resolve separately."
        }
      },
      "media": "shared/p-sand_rest",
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
      "id": "sand_counter",
      "kind": "PASSIVE",
      "node": "",
      "icon": "sand_counter.png",
      "text": {
        "zh_cn": {
          "title": "反噬冲击",
          "trigger": "受到符合条件的攻击时自动触发。",
          "effect": "向4格内非白名单生物施加向外击退、轻微上抛和5秒凋零I，内置冷却15秒。",
          "note": "即使没有命中目标也会进入冷却。冷却期间再次受击不会刷新反噬。自己施加的凋零每次造成伤害时仍可触发专属恢复。"
        },
        "en_us": {
          "title": "Counter Burst",
          "trigger": "Automatically triggers on a qualifying incoming attack.",
          "effect": "Push unprotected living targets outward within four blocks, add a slight upward lift and apply Wither I for five seconds. Internal cooldown is fifteen seconds.",
          "note": "The cooldown starts even if nothing is hit. Further hits cannot refresh the counter during cooldown. Damage ticks from your Wither can still trigger healing."
        }
      },
      "media": "shared/battle-combat_sand_counter",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "受击后，四格内的目标获得 5 秒凋零，远处敌人未中招。15 秒冷却中再次受击，没有刷新凋零。",
        "en_us": "An incoming hit applied 5 s of Wither within four blocks. The distant target stayed clear. Another hit during the 15 s cooldown did not refresh Wither."
      }
    },
    {
      "id": "sand_immunity",
      "kind": "PASSIVE",
      "node": "",
      "icon": "sand_immunity.png",
      "text": {
        "zh_cn": {
          "title": "凋零与沙盲适应",
          "trigger": "尝试施加凋零、失明和沙盲。",
          "effect": "金沙岚额外免疫凋零、失明与沙盲。原有的生命恢复状态效果免疫仍保留。",
          "note": "免疫的「生命恢复」指 Regeneration 状态。调息、爆发和击杀提供的直接治疗仍然有效。"
        },
        "en_us": {
          "title": "Wither and Sand Adaptation",
          "trigger": "Attempt to apply Wither, Blindness and Sand Blindness.",
          "effect": "Golden Sandstorm additionally blocks Wither, Blindness and Sand Blindness while retaining the inherited Regeneration immunity.",
          "note": "Regeneration immunity affects the status effect. Direct healing from breathing, brand bursts and kills still works."
        }
      },
      "media": "shared/p-sandproof",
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
      "id": "golden_fire_affinity",
      "kind": "PASSIVE",
      "node": "",
      "icon": "golden_fire_affinity.png",
      "text": {
        "zh_cn": {
          "title": "火系亲和与燎原返还",
          "trigger": "用书内火系法术命中，或命中已经燃烧的目标。",
          "effect": "火系伤害默认乘1.15。命中原本已燃烧的目标返还本次成本20%，火系击杀返还50%。同一次施法的返还受预算和重复结算窗口限制。",
          "note": "返还会减少已经支付的崩解度。形态技能的冷却时间不受影响。"
        },
        "en_us": {
          "title": "Fire Affinity and Wildfire Refund",
          "trigger": "Hit with a spellbook Fire spell, including a target already burning before impact.",
          "effect": "Fire damage is multiplied by 1.15. Hitting an already-burning target refunds twenty percent of the cast cost; a Fire kill refunds fifty percent. Per-cast budgets and duplicate-settlement windows limit refunds.",
          "note": "A refund removes disintegration you already paid. Form skill cooldowns stay unchanged."
        }
      },
      "media": "shared/spell-lunar_fire",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "一级火球首击由 5 提至 5.75。金沙岚攻击已着火目标或完成击杀后，崩解从实付 15 分别降到 12 和 7。",
        "en_us": "Fireball rose from 5 to 5.75. Golden Sandstorm paid 15 collapse, ending at 12 against a burning target and 7 on a kill."
      }
    },
    {
      "id": "sand_spell_brand",
      "kind": "PASSIVE",
      "node": "",
      "icon": "sand_spell_brand.png",
      "text": {
        "zh_cn": {
          "title": "法术烙印",
          "trigger": "书内法术直接命中或成功施加负面状态。",
          "effect": "同一次施法对同一目标最多贡献一次烙印。不同目标分别记录。不同施法仍与近战、沙暴共用同一目标的2秒叠层门槛。",
          "note": "同一轮冰锥齐射多次命中同一目标也只贡献一层。等叠层间隔结束，再用另一轮施法或近战追加。"
        },
        "en_us": {
          "title": "Spell Erosion Marks",
          "trigger": "Directly hit or successfully apply a harmful effect with a spellbook spell.",
          "effect": "One cast can contribute at most one erosion application per target; targets are tracked independently. Different casts still share the target's two-second layer gate with melee and Withering Sand.",
          "note": "Multiple hits on one target from a single Ice Barrage add at most one layer. Wait out the stacking interval before using another cast or a melee hit."
        }
      },
      "media": "shared/spell-sand_cast",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "同轮弹幕有 3 支冰锥接触目标，实际扣血 1 次，烙印 1 层。间隔后用另一栏火球术，烙印叠到 2 层。",
        "en_us": "3 shards touched the same target. It lost HP once and gained one brand. The next-slot Fireball added the second stack after the delay."
      }
    },
    {
      "id": "sand_neutral",
      "kind": "PASSIVE",
      "node": "",
      "icon": "sand_neutral.png",
      "text": {
        "zh_cn": {
          "title": "尸壳与胡狼中立",
          "trigger": "未挑衅尸壳或咒文胡狼时。",
          "effect": "金沙岚的中立范围仅覆盖尸壳与符合条件的咒文胡狼，并非所有亡灵。普通僵尸仍能正常索敌。",
          "note": "攻击原本中立的目标会引发敌意。脱离视线后仍需等仇恨消退，停止攻击不会立即恢复中立。"
        },
        "en_us": {
          "title": "Husk and Jackal Neutrality",
          "trigger": "Remain unprovoked around husks or qualifying transformative jackals.",
          "effect": "Neutrality covers husks and qualifying jackals rather than all undead. Ordinary zombies can still naturally acquire you as a target.",
          "note": "Attacking a neutral target provokes it. Break line of sight and allow hostility to fade. Ceasing attacks alone does not immediately restore neutrality."
        }
      },
      "media": "shared/world-sand_neutral",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "金沙岚没有主动攻击。从约 4.3 格走近至 3.1 格，普通僵尸始终锁定玩家，尸壳始终没有目标。",
        "en_us": "Golden Sandstorm approached from 4.3 to 3.1 blocks without attacking. The zombie kept its target. The husk had none."
      }
    }
  ]
};
