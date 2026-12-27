window.SSCA_TUTORIAL = {
  "form": "ssc_addon:bat_desmodus",
  "article": "sp_forms/sp_bat_desmodus",
  "title": {
    "zh_cn": "吸血蝙蝠",
    "en_us": "Desmodus"
  },
  "lessons": [
    {
      "id": "mist",
      "kind": "ACTIVE",
      "node": "",
      "icon": "mist.png",
      "text": {
        "zh_cn": {
          "title": "幽雾化形",
          "trigger": "按 {primary} 化雾。",
          "effect": "约4.5秒内隐去模型并免疫虚空以外的伤害。自然结束后才开始10秒冷却。进入与维持雾化不消耗血渴，零血渴也能使用。",
          "note": "化雾时无法正常使用物品，也不能施放声破超波。虚空伤害仍然危险。"
        },
        "en_us": {
          "title": "Mist Form",
          "trigger": "Press {primary} to become mist.",
          "effect": "Hide your model and ignore damage other than the void for about 4.5 seconds. The ten-second cooldown begins when mist ends. Entering and maintaining mist costs no blood.",
          "note": "You cannot use items normally or release a sonic wave while in mist. Void damage remains dangerous."
        }
      },
      "media": "4k/mist",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "mist_burst",
      "kind": "ACTIVE",
      "node": "",
      "icon": "mist_burst.png",
      "text": {
        "zh_cn": {
          "title": "凝聚爆破",
          "trigger": "化雾满1秒后再次按 {primary}。",
          "effect": "再蓄力1秒后结束雾化，爆破4格内非白名单目标并击退。基础伤害12，对非玩家敌方生物默认翻倍为24。高血渴伤害增益另行计算。",
          "note": "蓄力时移速减半。前三个有效目标依次提供 12、6、3 点血渴。爆破结束后开始雾化冷却。"
        },
        "en_us": {
          "title": "Condensed Burst",
          "trigger": "After one second in mist, press {primary} again.",
          "effect": "Charge for another second, end mist and damage unprotected targets within four blocks with knockback. Base damage is twelve, doubled to twenty-four against hostile non-player living targets by default. High-blood damage bonuses apply separately.",
          "note": "Movement speed halves while charging. The first three eligible hits grant 12, 6 and 3 thirst respectively. Mist cooldown starts after the burst ends."
        }
      },
      "media": "4k/mist",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "sonic",
      "kind": "ACTIVE",
      "node": "",
      "icon": "sonic.png",
      "text": {
        "zh_cn": {
          "title": "声破超波",
          "trigger": "朝目标方向按 {secondary}。",
          "effect": "沿视线放出长8格、直径3.5格的圆柱声波。基础物理伤害6，非玩家敌方生物默认受到12。统一附加3秒反胃，玩家额外失聪，非玩家额外失明。冷却8秒。",
          "note": "声波会跳过白名单保护的目标。命中敌人可以增加血渴。失聪会暂时抑制受影响玩家的听觉，状态结束后恢复。"
        },
        "en_us": {
          "title": "Sonic Wave",
          "trigger": "Aim and press {secondary}.",
          "effect": "Send a cylinder eight blocks long and 3.5 blocks wide along your view. Base physical damage is six, or twelve against hostile non-player living targets by default. Apply three seconds of Nausea plus Deafness to players or Blindness to other living targets. Cooldown: eight seconds.",
          "note": "The wave skips protected targets and grants thirst on an enemy hit. Deafened players temporarily lose their hearing until the effect expires."
        }
      },
      "media": "4k/sonic",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "bat_dive",
      "kind": "ACTIVE",
      "node": "",
      "icon": "bat_dive.png",
      "text": {
        "zh_cn": {
          "title": "猎坠",
          "trigger": "用月髓忆环学习。点按 {primary} 沿准星直冲8格，咬住首个敌人后隐去身形并跟随3秒。再按可提前脱离，朝准星方向弹出约2格。",
          "effect": "每秒对猎物周围3格内的敌人造成4点物理伤害，非玩家6点。每伤到一个目标获得5点血渴。从背后或高出至少3格起手，对主目标额外造成20%伤害。",
          "note": "跟随时能转头，避开直接攻击，仍受范围和持续伤害。不能使用物品、普攻或另放技能。脱离或扑空后冷却10秒。"
        },
        "en_us": {
          "title": "Hunting Dive",
          "trigger": "Learn with a Moonmarrow Memory Ring. Tap {primary} to dive 8 blocks and latch onto the first enemy for 3s. Tap again to spring about 2 blocks toward the crosshair.",
          "effect": "Pulse every second within 3 blocks of the prey for 4 physical damage, or 6 to mobs. Gain 5 Blood per enemy hurt. Start from behind or at least 3 blocks higher to deal 20% more to the prey.",
          "note": "Turn freely and avoid direct hits while attached. Area damage and ongoing effects still hurt. Attacks, items and new skills are disabled. Cooldown 10s after leaving or missing."
        }
      },
      "media": "4k/bat_dive",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "blood_orb",
      "kind": "ACTIVE",
      "node": "",
      "icon": "blood_orb.png",
      "text": {
        "zh_cn": {
          "title": "血蚀弹",
          "trigger": "用月髓忆环学习。血渴至少50时点按 {secondary}。沿惯性减速0.65秒后悬停，蓄力共1.25秒，每刻消耗2点血渴。可以转头，蓄满时自动抛出。",
          "effect": "血球平投约16格，碰敌人或方块爆炸。4格内无遮挡的敌人受到14点魔法伤害，非玩家21点。受伤的玩家视野中央溅血2.5秒，普通怪失明，首领只受伤。",
          "note": "普通受击不会打断，强控打断会退回已扣血渴。投出后从静止重新移动，冷却12秒。友方不引爆血球。"
        },
        "en_us": {
          "title": "Blood Orb",
          "trigger": "Learn with a Moonmarrow Memory Ring. With 50 Blood, tap {secondary} to slow to a halt over 0.65s. Aim while the growing orb drains 2 Blood per tick. It launches at 1.25s.",
          "effect": "Throw about 16 blocks on level ground. The orb bursts on an enemy or block for 14 magic damage, or 21 to mobs, within 4 unobstructed blocks. Blood obscures injured players for 2.5s. Ordinary mobs are blinded. Bosses take damage only.",
          "note": "Hits do not interrupt charging. Hard crowd control cancels it and refunds the Blood spent. Resume movement from rest and start a 12s cooldown on launch. Allies do not detonate the orb."
        }
      },
      "media": "4k/blood_orb",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "blood_resource",
      "kind": "PASSIVE",
      "node": "",
      "icon": "blood_resource.png",
      "text": {
        "zh_cn": {
          "title": "血渴积累与衰减",
          "trigger": "普攻、技能命中或直接击杀生物。",
          "effect": "血渴上限100。非白名单普攻命中加8，内部间隔0.3秒。雾爆或声波按前3个命中目标加12／6／3。击杀加15。",
          "note": "最后一次交战 12 秒后开始衰减。遮蔽处每秒失去 4 点，露天白天 6 点，露天夜间 2 点。仅保持战斗状态不会自动增加血渴。"
        },
        "en_us": {
          "title": "Blood Gain and Decay",
          "trigger": "Land melee or skill hits, or kill living targets.",
          "effect": "Blood is capped at one hundred. Unprotected melee hits grant eight with a 0.3-second internal gate. Burst and sonic hits grant twelve, six and three for the first three targets; kills grant fifteen.",
          "note": "Decay begins 12 s after the last combat event. Lose 4 per second under cover, 6 under open daytime sky and 2 under open night sky. Combat alone does not generate thirst."
        }
      },
      "media": "shared/p-blood_pool",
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
      "id": "blood_stages",
      "kind": "PASSIVE",
      "node": "",
      "icon": "blood_stages.png",
      "text": {
        "zh_cn": {
          "title": "血渴阶段与吸血",
          "trigger": "让血渴进入不同阶段后攻击或受击。",
          "effect": "血渴低于25时减伤15%。25至49没有此减伤或阶段吸血。50至74时吸血30%。75以上造成伤害增加15%，吸血提高至52.5%。",
          "note": "普通攻击命中也能积累血渴。接近分界值时，看命中后的当前值来判断下一击享受的效果。"
        },
        "en_us": {
          "title": "Blood Stages and Lifesteal",
          "trigger": "Attack or take damage at different blood levels.",
          "effect": "Below twenty-five blood, take fifteen percent less damage. At twenty-five to forty-nine, neither that reduction nor stage lifesteal applies. Fifty to seventy-four gives thirty percent lifesteal. At seventy-five or more, outgoing damage rises fifteen percent and lifesteal reaches 52.5 percent.",
          "note": "Ordinary melee hits also build thirst. Near a threshold, use the value after the hit to determine which stage applies next."
        }
      },
      "media": "shared/battle-combat_bat_stages",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "起始血渴依次为 10、35、60、80。受伤 3.4、4、4、4 点，普通攻击打出 4、4、4、4.6 点，回 0、0、1.2、2.1 点生命。",
        "en_us": "At 10, 35, 60 and 80 starting thirst, damage taken was 3.4, 4, 4, 4. Melee dealt 4, 4, 4, 4.6 and healed 0, 0, 1.2, 2.1."
      }
    },
    {
      "id": "blood_aura",
      "kind": "PASSIVE",
      "node": "",
      "icon": "blood_aura.png",
      "text": {
        "zh_cn": {
          "title": "高血渴血雾光环",
          "trigger": "血渴至少75时进入雾化。",
          "effect": "每秒对2格内非白名单目标造成2点光环伤害，对非玩家敌方生物默认为4。每个成功受伤的目标让自己回复2点生命。",
          "note": "光环只在化雾期间生效，不额外叠加高血渴的 15% 增伤。固定回复和普通攻击吸血分开结算。"
        },
        "en_us": {
          "title": "High-blood Mist Aura",
          "trigger": "Enter mist with at least seventy-five blood.",
          "effect": "Each second, damage unprotected targets within two blocks for two, or four against hostile non-player living targets by default. Each successfully damaged target heals you for two health.",
          "note": "The aura is active only in mist and does not stack with the 15% high-thirst damage bonus. Its fixed heal is separate from ordinary life steal."
        }
      },
      "media": "shared/battle-combat_bat_aura",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "尸壳在两格内。以 55、82 血渴化雾时，目标累计失去 0、16 点生命，自己恢复 0、8 点。光环需要至少 75 血渴。",
        "en_us": "With a husk within two blocks, entering mist at 55 and 82 thirst dealt 0, 16 total damage and healed 0, 8. The aura needs at least 75 thirst."
      }
    },
    {
      "id": "sun_weak",
      "kind": "TRAIT",
      "node": "",
      "icon": "sun_weak.png",
      "text": {
        "zh_cn": {
          "title": "日光虚弱",
          "trigger": "日间站在头顶天空无遮挡的位置。",
          "effect": "攻击属性降低20%，移动速度属性降低10%。脱战血渴衰减提高至每秒6。",
          "note": "躲到有实体方块遮挡的地方可解除额外日光惩罚。原版蝙蝠的地面迟缓和日晒生命变化仍按各自条件结算。"
        },
        "en_us": {
          "title": "Daylight Weakness",
          "trigger": "Stand under an unobstructed sky during daytime.",
          "effect": "Attack attribute falls twenty percent and movement speed attribute falls ten percent. Out-of-combat blood decay increases to six per second.",
          "note": "Solid cover removes the extra sunlight penalty. The base bat’s ground slowdown and sunlight-related health changes still follow their own conditions."
        }
      },
      "media": "shared/p-day_blood",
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
      "id": "moon_buff",
      "kind": "PASSIVE",
      "node": "",
      "icon": "moon_buff.png",
      "text": {
        "zh_cn": {
          "title": "月夜亢奋",
          "trigger": "夜间且头顶天空无遮挡。",
          "effect": "攻击属性增加15%，移动速度属性增加5%。脱战血渴衰减降为每秒2。",
          "note": "夜间和头顶露天两个条件必须同时满足。进入有遮挡的室内会失去这组增益。"
        },
        "en_us": {
          "title": "Moonlit Excitement",
          "trigger": "Remain outside at night with the sky visible.",
          "effect": "Gain fifteen percent attack and five percent movement speed. Out-of-combat blood decay falls to two per second.",
          "note": "Both nighttime and open sky are required. Moving indoors removes these bonuses."
        }
      },
      "media": "shared/p-day_blood",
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
      "id": "iron_weak",
      "kind": "TRAIT",
      "node": "",
      "icon": "iron_weak.png",
      "text": {
        "zh_cn": {
          "title": "银血脆性",
          "trigger": "攻击者主手拿着铁制武器或工具命中你。",
          "effect": "受到的伤害额外增加15%。识别铁剑、铁斧、铁镐、铁锹和铁锄。",
          "note": "判定看攻击者主手的物品。血渴阶段、护甲和其他减伤仍会改变最终扣血。"
        },
        "en_us": {
          "title": "Iron Vulnerability",
          "trigger": "Take a hit from an attacker holding an iron weapon or tool.",
          "effect": "Take fifteen percent extra damage. Iron swords, axes, pickaxes, shovels and hoes qualify.",
          "note": "The check uses the attacker’s main-hand item. Your thirst stage, armor and other reductions can still change final damage."
        }
      },
      "media": "shared/p-blood_iron",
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
      "id": "echolocation",
      "kind": "PASSIVE",
      "node": "",
      "icon": "echolocation.png",
      "text": {
        "zh_cn": {
          "title": "夜间回声定位",
          "trigger": "夜间自动触发，不要求露天。",
          "effect": "每3秒为12格内生物施加约1秒发光，便于追踪。室内也能生效。",
          "note": "基础回声在室内也能触发。强化回声天赋另有加成。"
        },
        "en_us": {
          "title": "Night Echolocation",
          "trigger": "Automatically activates at night, including indoors.",
          "effect": "Every three seconds, living targets within twelve blocks glow for about one second.",
          "note": "Base echolocation also works indoors. Its enhancement perk applies separately."
        }
      },
      "media": "shared/p-echo",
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
      "id": "blood_casting",
      "kind": "PASSIVE",
      "node": "",
      "icon": "blood_casting.png",
      "text": {
        "zh_cn": {
          "title": "血契施法",
          "trigger": "使用法术书，起手时血渴至少15。",
          "effect": "起手自动支付15血渴，本次法术崩解增长减少35%。血值不足时仍能按普通成本施法。",
          "note": "血渴在起手时扣一次，打断不返还。这笔费用只随符合条件的法术结算。"
        },
        "en_us": {
          "title": "Blood Casting",
          "trigger": "Begin a spellbook cast with at least fifteen blood.",
          "effect": "Pay fifteen blood at the start to reduce collapse growth for that cast by thirty-five percent. Insufficient blood still permits ordinary-cost casting.",
          "note": "The cost is paid once when the cast starts. Interruptions do not refund it. It applies only to eligible spells."
        }
      },
      "media": "shared/p-blood_book",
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
      "id": "blood_mend",
      "kind": "PASSIVE",
      "node": "",
      "icon": "blood_mend.png",
      "text": {
        "zh_cn": {
          "title": "月华治愈亲和",
          "trigger": "使用月华治愈。",
          "effect": "该法术在吸血蝙蝠形态下的治疗量额外乘1.25。",
          "note": "额外 25% 治疗仅对月华治愈生效，其他治疗来源沿用各自规则。"
        },
        "en_us": {
          "title": "Lunar Mend Affinity",
          "trigger": "Cast Lunar Mend.",
          "effect": "Lunar Mend healing is multiplied by 1.25 in Desmodus form.",
          "note": "Only Lunar Mend gains the 25% healing bonus. Other healing sources follow their own rules."
        }
      },
      "media": "shared/p-healing_book",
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
