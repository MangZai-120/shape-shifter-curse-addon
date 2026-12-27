window.SSCA_TUTORIAL = {
  "form": "ssc_addon:wild_cat_nightmare",
  "article": "sp_forms/sp_nightmare",
  "title": {
    "zh_cn": "食梦魔",
    "en_us": "Nightmare"
  },
  "lessons": [
    {
      "id": "dream",
      "kind": "PASSIVE",
      "node": "",
      "icon": "dream.png",
      "text": {
        "zh_cn": {
          "title": "入梦",
          "trigger": "对同一目标累计造成10点伤害。",
          "effect": "目标进入固定10秒入梦。食梦魔本人看到粉红描边，玩家目标看到粉色晕影。",
          "note": "后续攻击不会延长这10秒，而会触发噬梦。入梦只记录在造成累计伤害的食梦魔名下。不是让目标停止一切行动的定身。"
        },
        "en_us": {
          "title": "Dreaming",
          "trigger": "Deal ten cumulative damage to the same target.",
          "effect": "The target enters a fixed ten-second dream. You see a pink outline; a player target sees a pink screen veil.",
          "note": "Further hits do not refresh the timer and instead trigger Dream Devour. Each nightmare owns its own dream ledger. Dreaming does not immobilize every action."
        }
      },
      "media": "4k/fear",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "dream_guard",
      "kind": "PASSIVE",
      "node": "",
      "icon": "dream_guard.png",
      "text": {
        "zh_cn": {
          "title": "梦境减益防护",
          "trigger": "让敌人入梦后，该目标对你施加带来源的减益时自动判定。",
          "effect": "已被自己入梦的敌人，无法把带来源的负面状态或相应高光标记施加到食梦魔本人。",
          "note": "防护只拦截你名下入梦者对你施加的效果。你仍可给对方施加减益，其他清醒敌人也仍能对你施加减益。"
        },
        "en_us": {
          "title": "Dream Debuff Guard",
          "trigger": "Applies when an enemy in your dream tries to inflict a source-attributed debuff on you.",
          "effect": "An enemy dreaming under your ownership cannot apply source-attributed harmful statuses or supported highlights to you.",
          "note": "The protection only blocks effects sent to you by your own dream targets. You may still debuff them, and awake opponents may still debuff you."
        }
      },
      "media": "shared/battle-combat_night_guard",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "同一敌人来源的 1.8 秒缓慢，入梦前施加成功。铁剑两击让它入梦后，再次施加被梦境防护挡住。",
        "en_us": "A 1.8 s Slowness effect from this enemy worked before the dream. After two sword hits put it into your dream, the same sourced effect was blocked."
      }
    },
    {
      "id": "fear",
      "kind": "ACTIVE",
      "node": "",
      "icon": "fear.png",
      "text": {
        "zh_cn": {
          "title": "恐惧",
          "trigger": "有自己名下的入梦目标时，按 {primary}。",
          "effect": "对这些目标施加15秒恐惧、20%减速、16格粉雾与心跳。恐惧期间把入梦计时持续锁定回20秒。",
          "note": "16格外隐藏梦魔。范围内按2秒隐匿、0.6秒现形循环，攻击会显形1.5秒。结束后强制出梦并给予20秒入梦免疫，期间不累计伤害。通常冷却20秒，无入梦目标不会进入冷却。"
        },
        "en_us": {
          "title": "Fear",
          "trigger": "With targets dreaming under your ownership, press {primary}.",
          "effect": "Apply fifteen seconds of Fear, twenty-percent Slowness, a sixteen-block pink fog and heartbeat. Dream duration stays locked back to twenty seconds.",
          "note": "The nightmare is hidden beyond sixteen blocks; inside, it alternates two seconds hidden and 0.6 seconds visible. Attacking reveals it for 1.5 seconds. Fear ends with forced waking and twenty seconds of dream immunity without damage accumulation. Normal cooldown is twenty seconds; no targets means no cooldown."
        }
      },
      "media": "4k/fear",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "fear_hit",
      "kind": "PASSIVE",
      "node": "",
      "icon": "fear_hit.png",
      "text": {
        "zh_cn": {
          "title": "恐惧首击与仇恨压制",
          "trigger": "对已入梦目标施加恐惧，再连续攻击。",
          "effect": "本轮恐惧首次受到食梦魔或其白名单成员的伤害翻倍，之后的攻击恢复普通结算。",
          "note": "恐惧的首次增伤用掉后，本轮后续受击恢复普通结算。佩戴梦魇戒指会延长恐惧，但取消首次增伤。受影响的怪物难以持续锁定施加恐惧的食梦魔。"
        },
        "en_us": {
          "title": "Fear First Hit and Aggro",
          "trigger": "Apply Fear to a dreaming target, then attack repeatedly.",
          "effect": "The first hit from a nightmare or its whitelisted ally deals double damage during this Fear. Later hits resolve normally.",
          "note": "After the first boosted hit, later hits in the same fear resolve normally. Nightmare Ring lengthens fear but removes that bonus. Affected mobs struggle to keep targeting the caster."
        }
      },
      "media": "shared/battle-combat_night_fear",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "铁剑前两击让目标入梦。施放恐惧后，第一击打出 12 点，下一击恢复到 6 点。每轮恐惧只加倍一次。",
        "en_us": "Two iron sword hits started a dream. After Fear, the next hit dealt 12 and the following hit dealt 6. Only one hit doubles per fear."
      }
    },
    {
      "id": "spook",
      "kind": "ACTIVE",
      "node": "",
      "icon": "spook.png",
      "text": {
        "zh_cn": {
          "title": "惊吓",
          "trigger": "有自己名下的入梦目标时，按 {secondary}。",
          "effect": "只有你和对应目标能看见幽灵苦力怕，只有目标能听到引信声。3秒内未反击，苦力怕无伤消散。目标攻击幻象会引来幽灵野猫，受到12点魔法伤害。",
          "note": "对怪物直接造成 12 点魔法伤害，并将入梦重置为 20 秒。冷却 8 秒，没有入梦目标时不进入冷却。"
        },
        "en_us": {
          "title": "Spook",
          "trigger": "With targets dreaming under your ownership, press {secondary}.",
          "effect": "Only you and the affected player can see their ghost creeper. Only the target hears the fuse. It disappears harmlessly after three seconds. If the target hits it, a ghost cat attacks them for 12 magic damage.",
          "note": "Mobs take 12 magic damage directly and their dream resets to 20 s. Cooldown is 8 s. Without a dreaming target, no cooldown starts."
        }
      },
      "media": "4k/dream",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "dream_devour",
      "kind": "PASSIVE",
      "node": "",
      "icon": "dream_devour.png",
      "text": {
        "zh_cn": {
          "title": "噬梦续航",
          "trigger": "生命未满时，攻击已经入梦的目标，再击杀它。",
          "effect": "对已入梦目标造成伤害，按结算入口伤害的15%回复自身生命。目标死亡时额外回复4点。",
          "note": "刚好让目标入梦的那一击不会提前吸血。等目标入梦后继续攻击，击杀时再单独结算额外回复。"
        },
        "en_us": {
          "title": "Dream Devour",
          "trigger": "While injured, hit an already dreaming target, then kill it.",
          "effect": "Damage to an already dreaming target heals fifteen percent of the damage passed to the settlement hook. Killing that target heals four additional health.",
          "note": "The hit that first sends a target into a dream gives no early life steal. Follow-up hits can heal you, with a separate bonus on a kill."
        }
      },
      "media": "shared/field-t1_night",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "入梦后继续攻击，生命从 3 回到 3.9。最后一击和击杀回复使生命变成 8.8。",
        "en_us": "A hit after the target fell asleep raised health from 3 to 3.9. The finishing hit and the kill restored it to 8.8."
      }
    },
    {
      "id": "dream_casting",
      "kind": "PASSIVE",
      "node": "",
      "icon": "dream_casting.png",
      "text": {
        "zh_cn": {
          "title": "入梦施法",
          "trigger": "用法术命中仍处于你名下入梦状态的目标。",
          "effect": "命中时仍在自己名下入梦：法术伤害乘1.35，负面状态持续时间乘1.35并向上取整到tick，等级不变。",
          "note": "只计算你自己施加的入梦。普通近战、惊吓、药水和增益效果不受这项加成影响。"
        },
        "en_us": {
          "title": "Dream Spellcasting",
          "trigger": "Hit a target that is still in your dream with a spell.",
          "effect": "If the target is still dreaming under your ownership on impact, spell damage is multiplied by 1.35. Harmful duration is multiplied by 1.35 and rounded up to ticks; amplifier is unchanged.",
          "note": "Only your own dreams qualify. Ordinary melee, Spook, potions and beneficial effects are excluded."
        }
      },
      "media": "shared/spell-dream_touch",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "清醒与入梦目标的火球首击为 5 和 6.75。诅咒标记从 160 刻延长到 216 刻，仍为一级。",
        "en_us": "Fireball hit awake and dreaming targets for 5 and 6.75. The mark lasted 160 versus 216 ticks at the same level."
      }
    },
    {
      "id": "nightmare_void",
      "kind": "PASSIVE",
      "node": "",
      "icon": "nightmare_void.png",
      "text": {
        "zh_cn": {
          "title": "虚无亲和",
          "trigger": "从已装备的书中施放虚无系法术并命中合法目标。",
          "effect": "食梦魔的虚无系伤害另有1.15倍亲和。合法书内施法命中可返还本次成本的50%，在当前崩解系统中表现为减少已支付崩解。",
          "note": "同一玩家的命中返还有 1 秒防重窗口，并受整次施法的返还上限约束。入梦目标的 35% 增幅另算。"
        },
        "en_us": {
          "title": "Void Affinity",
          "trigger": "Hit an eligible target with a void spell from your equipped book.",
          "effect": "Nightmare has a separate 1.15 multiplier to Void damage. A qualifying book-cast hit refunds fifty percent of that cast cost, reducing paid collapse in the current system.",
          "note": "A 1 s repeat-hit window and a per-cast cap limit refunds. The 35% dream bonus is calculated separately."
        }
      },
      "media": "shared/spell-void_cost",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "目标始终清醒。虚空吞噬首击从 6 提至 6.9，食梦魔支付 22 点崩解，命中后剩 11。",
        "en_us": "Void Devour dealt 6 versus 6.9 to awake targets. Nightmare paid 22 collapse and kept 11 after the hit."
      }
    },
    {
      "id": "cursed_moon_dream",
      "kind": "PASSIVE",
      "node": "",
      "icon": "cursed_moon_dream.png",
      "text": {
        "zh_cn": {
          "title": "诅咒之月共鸣",
          "trigger": "在诅咒之月当夜积累入梦伤害或施放恐惧。",
          "effect": "入梦阈值从10降为6，恐惧冷却从20秒缩短为14秒。",
          "note": "普通夜晚不触发这项缩减。夜间伤害加成仍然生效，有助于更快达到入梦阈值。"
        },
        "en_us": {
          "title": "Cursed Moon Resonance",
          "trigger": "Build dream damage or cast Fear during a Cursed Moon night.",
          "effect": "Dream threshold falls from ten to six, and Fear cooldown falls from twenty to fourteen seconds.",
          "note": "An ordinary night does not trigger the reduced thresholds. Your night damage bonus can still help reach the dream threshold sooner."
        }
      },
      "media": "shared/field-t2_curse",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "同一目标在白天需要累计 10 点伤害入梦，诅咒之月夜晚的门槛降到 6。",
        "en_us": "The dream threshold on this target was 10 in daylight. It fell to 6 on the cursed moon night."
      }
    },
    {
      "id": "phantom_friend",
      "kind": "PASSIVE",
      "node": "",
      "icon": "phantom_friend.png",
      "text": {
        "zh_cn": {
          "title": "幻翼亲和",
          "trigger": "以食梦魔形态接近幻翼时自动生效。",
          "effect": "幻翼不会把食梦魔设为攻击目标，包括受到食梦魔攻击后的反击索敌。",
          "note": "只改变幻翼的索敌规则。其他怪物仍可能发现并攻击你。"
        },
        "en_us": {
          "title": "Phantom Affinity",
          "trigger": "Applies automatically when a phantom encounters you in Nightmare form.",
          "effect": "A phantom refuses to target the nightmare, including retaliation target selection after the nightmare attacks.",
          "note": "Only phantom targeting changes. Other mobs can still detect and attack you."
        }
      },
      "media": "shared/world-phantom_friend",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "幻翼受击前后各尝试锁定一次。人形两次都被锁定，食梦魔两次都没有，即使幻翼已被打掉 2 点生命。",
        "en_us": "The phantom tried to target each form before and after a hit. Both attempts worked on the human. Neither worked on Nightmare, even after the phantom lost 2 HP."
      }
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
    }
  ]
};
