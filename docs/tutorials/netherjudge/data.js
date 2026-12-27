window.SSCA_TUTORIAL = {
  "form": "ssc_addon:anubis_wolf_netherjudge",
  "article": "sp_forms/sp_anubis_wolf",
  "title": {
    "zh_cn": "冥裁者",
    "en_us": "Netherjudge"
  },
  "lessons": [
    {
      "id": "death_domain",
      "kind": "ACTIVE",
      "node": "",
      "icon": "death_domain.png",
      "text": {
        "zh_cn": {
          "title": "死亡领域",
          "trigger": "站在可转化地面上，非潜行时按 {primary}。",
          "effect": "普通蓄力2秒并减速70%。领域以每秒5格扩至24格半径，完全展开后维持15秒，再从外向内还原。成功释放时开始50秒冷却。",
          "note": "领域内灵魂沙或灵魂土上方约3格内的非白名单目标受到缓慢I、凋零I和15%基础生命上限削减。离开后移除上限削减。工作台、红石等受保护方块不转化。无可转化地面则失败并进入10秒冷却。"
        },
        "en_us": {
          "title": "Death Domain",
          "trigger": "Press {primary} while standing on convertible ground and not sneaking.",
          "effect": "Charge for two seconds at seventy percent slower movement. The domain expands five blocks per second to a twenty-four-block radius, sustains for fifteen seconds after expansion, then restores the ground from the outside inward. Successful release starts a fifty-second cooldown.",
          "note": "Unprotected targets within roughly three blocks above soul sand or soul soil receive Slowness I, Wither I and a reduction equal to fifteen percent of base maximum health. Leaving removes that reduction. Functional and redstone blocks are protected. No convertible ground means failure and a ten-second cooldown."
        }
      },
      "media": "4k/death_normal",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "enhanced_domain",
      "kind": "ACTIVE",
      "node": "",
      "icon": "enhanced_domain.png",
      "text": {
        "zh_cn": {
          "title": "满灵魂强化领域",
          "trigger": "攒满100魂时，死亡领域和冥狼裁庭立即刷新。使用任一招都能开启增强领域。",
          "effect": "消耗全部灵魂能量，蓄力缩短为1秒。半径扩大到32格，完全展开后维持25秒，领域凋零提升为II，并自动召唤6只冥狼。",
          "note": "成功展开后死亡领域冷却50秒，冥狼裁庭冷却30秒。重新满魂可提前重开，旧领域和狼群由新一轮接替。"
        },
        "en_us": {
          "title": "Full-soul Enhanced Domain",
          "trigger": "Reaching 100 soul resets both original skills. Use either to open the enhanced domain.",
          "effect": "Spend the full soul bar to shorten charging to one second. Radius increases to thirty-two blocks, sustaining for twenty-five seconds after expansion. Domain Wither becomes level II and six nether wolves are summoned automatically.",
          "note": "Opening the domain starts both cooldowns, 50s for the domain and 30s for summoning. Filling soul again allows early replacement of the domain and wolves."
        }
      },
      "media": "4k/enhanced_domain",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "nether_wolves",
      "kind": "ACTIVE",
      "node": "",
      "icon": "nether_wolves.png",
      "text": {
        "zh_cn": {
          "title": "冥狼裁庭",
          "trigger": "非潜行时按 {secondary}。",
          "effect": "嚎叫蓄力1.5秒并减速50%，普通召唤2只，死亡领域激活时召唤4只。基础冥狼生命20、攻击4。领域召出的冥狼额外增加10生命和2攻击，并获得速度I。",
          "note": "主动召唤成功后冷却 30 秒，本批冥狼约 30 秒后消散。默认在场上限 6 只，达到上限时尝试召唤会进入 5 秒失败冷却。冥狼命中可治疗主人。"
        },
        "en_us": {
          "title": "Nether Wolf Court",
          "trigger": "Press {secondary} while not sneaking.",
          "effect": "Howl for one and a half seconds at fifty percent slower movement. Summon two wolves normally, or four while a Death Domain is active. Basic wolves have twenty health and four attack; domain-summoned wolves gain ten health, two attack and Speed I.",
          "note": "Summoning starts a 30 s cooldown and the wolves last about 30 s. At the default cap of six wolves, a failed attempt starts a 5 s cooldown. Their hits can heal their owner."
        }
      },
      "media": "4k/nether_wolves",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "soul_fall",
      "kind": "ACTIVE",
      "node": "",
      "icon": "soul_fall.png",
      "text": {
        "zh_cn": {
          "title": "魂落",
          "trigger": "用月髓忆环学习。按住 {primary} 预览20格内的地面，松开时判定一次。",
          "effect": "半径5格，上下各3格。敌人减速20%，5秒内不能开始新的技能和法术。已开始的施放可以完成。",
          "note": "满魂半径6格，5秒内所受各类伤害增加30%。冥断仍按固定值结算。凋灵和末影龙只受易伤。瞄空取消，空圈也消耗。"
        },
        "en_us": {
          "title": "Soulfall",
          "trigger": "Learn with a Moonmarrow Memory Ring. Hold {primary} to preview the ground within 20 blocks. Release to strike once.",
          "effect": "Affects enemies within 5 blocks horizontally and 3 vertically. Slows by 20% and blocks new skills and spells for 5s. Existing casts continue.",
          "note": "Full soul expands the radius to 6 blocks and increases incoming damage by 30% for 5s. Nether Sever remains fixed. The Wither and Ender Dragon only take the vulnerability."
        }
      },
      "media": "4k/soul_fall",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "nether_sever",
      "kind": "ACTIVE",
      "node": "",
      "icon": "nether_sever.png",
      "text": {
        "zh_cn": {
          "title": "冥断",
          "trigger": "用月髓忆环学习。点按 {secondary} 锁定16格内的残血目标，0.8秒后闪到其面前。可以隔墙。范围内有可选目标时图标才亮起。",
          "effect": "准星优先，否则选有效生命最低的敌人。红血与黄心之和不超过8点，非玩家15点。按门槛造成固定伤害，保留免死。",
          "note": "满魂射程32格，门槛14点，非玩家20点。此次无法用不死图腾保命。落点不安全时重选，闪现成功即进入10秒冷却。"
        },
        "en_us": {
          "title": "Nether Sever",
          "trigger": "Learn with a Moonmarrow Memory Ring. Tap {secondary} to lock a target within 16 blocks, even through walls. Blink in front of it after 0.8s. The icon only lights up with a valid target in range.",
          "effect": "Prioritizes your aim, then the enemy with the least combined health and absorption. The limit and fixed damage are 8 for players and 15 for mobs.",
          "note": "Full soul grants 32 blocks of reach and raises damage and limits to 14 and 20. Totems cannot prevent this hit. Other revivals still work. Cooldown starts on arrival."
        }
      },
      "media": "4k/nether_sever",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "soul_return",
      "kind": "PASSIVE",
      "node": "",
      "icon": "soul_return.png",
      "text": {
        "zh_cn": {
          "title": "魂归",
          "trigger": "冥裁者所有配装自动生效。",
          "effect": "每秒统计16格内自己和非友方生物的凋零等级总和，按总和恢复魂能。凋零Ⅰ每秒1点，凋零Ⅱ每秒2点。",
          "note": "自己的宠物和召唤物不计入。每次攒满魂能，四招冷却立即刷新一次。施放后照常冷却。死亡领域与冥狼裁庭共用增强领域，魂落和冥断各有强化。"
        },
        "en_us": {
          "title": "Soul Return",
          "trigger": "Always active in this form.",
          "effect": "Each second, gain one soul per Wither level on yourself and non-allied creatures within 16 blocks.",
          "note": "Pets and summons you own do not count. Filling the bar resets all four cooldowns once. Casts then start their usual cooldowns. Death Domain and Nether Court share an enhanced domain. Soulfall and Nether Sever have their own upgrades."
        }
      },
      "media": "shared/field-t1_souls",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "目标获得凋零 II 后，魂能从 0 增至 8，移速读数从 10 升至 12。",
        "en_us": "Wither II on the target raises soul energy from 0 to 8 and the speed readout from 10 to 12."
      }
    },
    {
      "id": "soul_energy",
      "kind": "PASSIVE",
      "node": "",
      "icon": "soul_energy.png",
      "text": {
        "zh_cn": {
          "title": "灵魂能量",
          "trigger": "用直接击杀、冥狼击杀或书内法术命中积累灵魂。",
          "effect": "上限100。领域外玩家直接击杀获得5点，普通领域内直接击杀获得20点，冥狼击杀获得10点。自身凋零时符合条件的击杀额外增加10点。",
          "note": "书内法术命中还可积累 2 点灵魂，短时间内重复命中受防重窗口限制。发动满魂增强领域会消耗全部当前灵魂。"
        },
        "en_us": {
          "title": "Soul Energy",
          "trigger": "Accumulate souls through direct kills, wolf kills or spellbook hits.",
          "effect": "Maximum energy is one hundred. Direct kills outside the domain grant five, direct kills inside an ordinary domain grant twenty, and wolf kills grant ten. Qualifying kills while you have Wither add ten more.",
          "note": "Spellbook hits can add 2 soul energy, subject to a short repeat-hit limit. Starting the enhanced domain spends all current soul energy."
        }
      },
      "media": "shared/p-hunt_soul",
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
      "id": "court_command",
      "kind": "PASSIVE",
      "node": "",
      "icon": "court_command.png",
      "text": {
        "zh_cn": {
          "title": "裁庭号令与法术积魂",
          "trigger": "书内法术直接命中或成功施加负面状态。",
          "effect": "每次施法最多消耗5点灵魂，令一只合法冥狼突袭该目标。没有冥狼时尝试在安全位置补召一只，正常存活约30秒。号令最多持续5秒，命中后结束。",
          "note": "需要至少 5 点灵魂。找不到合法目标或没有可用的狼和安全补召位置时不扣费。现有冥狼会赶往目标，不会直接传送。"
        },
        "en_us": {
          "title": "Court Command and Spell Souls",
          "trigger": "Directly hit or successfully apply a harmful effect with a spellbook spell.",
          "effect": "Each cast can spend five soul energy once to order one eligible wolf to rush the target. With no wolves, it attempts a safe nearby summon lasting about thirty seconds. The order lasts up to five seconds and ends on a hit.",
          "note": "You need at least 5 soul energy. No cost is taken without a valid target or an available wolf or safe summon position. Existing wolves travel to the target."
        }
      },
      "media": "shared/field-t1_court",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "留意火球命中后的追击。火球先打出 5 点，后续追击和灼烧计入同一个伤害读数。",
        "en_us": "Watch the wolf follow up after the fireball hits for 5. The counter also includes the pursuit and burn damage."
      }
    },
    {
      "id": "soul_scrutiny",
      "kind": "PASSIVE",
      "node": "",
      "icon": "soul_scrutiny.png",
      "text": {
        "zh_cn": {
          "title": "灵魂审视",
          "trigger": "观察16格内生命不高于20%的生物。",
          "effect": "符合低生命条件的目标显示青色轮廓，并周期性出现灵魂粒子提示，方便隔着障碍追踪。",
          "note": "灵魂审视的提示线是最大生命的 20%，死亡宣告的增伤线是 30%。目标可能已满足增伤条件，但还没出现青色轮廓。"
        },
        "en_us": {
          "title": "Soul Scrutiny",
          "trigger": "Observe living targets within sixteen blocks at no more than twenty percent health.",
          "effect": "Qualifying low-health targets gain a cyan outline and periodic soul particles, helping track them behind cover.",
          "note": "Soul Scrutiny highlights targets at 20% health, while Death Sentence begins at 30%. A target can already take bonus damage before its cyan outline appears."
        }
      },
      "media": "shared/field-t1_glow",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "演示把目标生命调至 21 点，上限是 200 点。隔墙后仍能看见青色轮廓。",
        "en_us": "The target is set to 21 out of 200 HP. Its cyan outline remains visible behind the wall."
      }
    },
    {
      "id": "death_sentence",
      "kind": "PASSIVE",
      "node": "",
      "icon": "death_sentence.png",
      "text": {
        "zh_cn": {
          "title": "死亡宣告",
          "trigger": "攻击相对生命不高于30%的目标。",
          "effect": "满足条件时，对该目标造成的伤害提高20%。",
          "note": "按命中时目标的当前生命占比判定，恰好 30% 也生效。无需等到青色轮廓出现。"
        },
        "en_us": {
          "title": "Death Sentence",
          "trigger": "Attack a target at no more than thirty percent of maximum health.",
          "effect": "Eligible damage to that target increases by twenty percent.",
          "note": "The target’s health percentage at impact determines eligibility. Exactly 30% qualifies. You need not wait for a cyan outline."
        }
      },
      "media": "shared/field-t1_swing",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "同一把铁剑，目标生命值高时造成 6 点伤害，低于 30% 后造成 7.2 点。",
        "en_us": "The same iron sword dealt 6 damage at high health and 7.2 below 30%."
      }
    },
    {
      "id": "wither_hunt",
      "kind": "PASSIVE",
      "node": "",
      "icon": "wither_hunt.png",
      "text": {
        "zh_cn": {
          "title": "凋零追猎",
          "trigger": "自己站在非灵魂沙、非灵魂土区域，24格内存在凋零生物。",
          "effect": "满足条件时获得20%移动速度。目标凋零消失或离开检测范围后，短暂扫描间隔内恢复原速。",
          "note": "凋零消失或目标离开范围后，这项加速会结束。灵魂沙和灵魂土上的移动加成另按地面规则判断。"
        },
        "en_us": {
          "title": "Wither Hunt",
          "trigger": "Stand away from soul sand or soul soil while a withered living entity is within twenty-four blocks.",
          "effect": "Gain twenty percent movement speed. When Wither ends or the entity leaves range, speed returns after the short scan interval.",
          "note": "This speed bonus ends when Wither expires or its target leaves range. Soul sand and soul soil use separate terrain movement rules."
        }
      },
      "media": "shared/field-t1_souls",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "目标获得凋零 II 后，魂能从 0 增至 8，移速读数从 10 升至 12。",
        "en_us": "Wither II on the target raises soul energy from 0 to 8 and the speed readout from 10 to 12."
      }
    },
    {
      "id": "wither_frenzy",
      "kind": "PASSIVE",
      "node": "",
      "icon": "wither_frenzy.png",
      "text": {
        "zh_cn": {
          "title": "凋零狂热与传染",
          "trigger": "自身获得凋零后，维持凋零并攻击。",
          "effect": "凋零持续不足2秒、2至4秒、4秒以上时，自己与冥狼伤害分别乘1.1、1.2、1.3。每次传播最多消耗自己5秒凋零，将实际消耗时长转给目标，目标凋零累计上限15秒。",
          "note": "刷新凋零不会清除已积累的阶梯，等效果消失才清零。自身凋零伤害降低 20%，跳伤间隔也会变长，但仍会损失生命。"
        },
        "en_us": {
          "title": "Wither Frenzy and Transfer",
          "trigger": "Gain Wither, keep it active and attack.",
          "effect": "While continuously withered, owner and wolf damage multiply by 1.1 below two seconds, 1.2 from two to four seconds and 1.3 afterwards. Each transfer consumes up to five seconds of your remaining Wither and adds the consumed duration to the target, capped at fifteen seconds.",
          "note": "Refreshing Wither keeps the accumulated stage until the effect ends. Your own Wither deals 20% less damage and ticks less often, but still drains health."
        }
      },
      "media": "shared/field-t1_wither",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "自身持续凋零超过 4 秒后再攻击。目标随后出现凋零标记。",
        "en_us": "The attacker waits through more than 4 seconds of Wither before striking. Watch the Wither indicator on the target."
      }
    },
    {
      "id": "soul_ground_heal",
      "kind": "PASSIVE",
      "node": "",
      "icon": "soul_ground_heal.png",
      "text": {
        "zh_cn": {
          "title": "灵魂地面恢复",
          "trigger": "站在灵魂沙或灵魂土上。",
          "effect": "每3秒恢复1点生命。",
          "note": "地面治疗按脚下方块判定。灵魂地面的移动加成和凋零相关治疗各自生效。"
        },
        "en_us": {
          "title": "Soul-ground Healing",
          "trigger": "Stand on soul sand or soul soil.",
          "effect": "Restore one health every three seconds.",
          "note": "Healing checks the block under your feet. Soul-terrain speed bonuses and Wither-related healing apply independently."
        }
      },
      "media": "shared/p-soul_floor",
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
      "id": "judge_health",
      "kind": "TRAIT",
      "node": "",
      "icon": "judge_health.png",
      "text": {
        "zh_cn": {
          "title": "额外最大生命",
          "trigger": "进入冥裁者形态后自动生效。",
          "effect": "冥裁者额外增加4点最大生命。",
          "note": "额外的生命修正叠加在原有属性上。仍保留亡灵体质、药水反转和腿部、脚部装备限制。"
        },
        "en_us": {
          "title": "Additional Maximum Health",
          "trigger": "Applies when you enter Netherjudge form.",
          "effect": "Netherjudge adds four maximum health.",
          "note": "The extra health adds to your base attributes. Undead traits, inverted potion effects and restrictions on leggings and boots still apply."
        }
      },
      "media": "shared/p-judge_vitals",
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
      "id": "undead_neutral",
      "kind": "PASSIVE",
      "node": "",
      "icon": "undead_neutral.png",
      "text": {
        "zh_cn": {
          "title": "亡灵中立",
          "trigger": "未挑衅附近亡灵时。",
          "effect": "冥裁者默认不被符合条件的亡灵主动索敌。主动攻击会打破中立。",
          "note": "主动挑衅会打破中立。停止攻击并脱离视线约 30 秒后，关系才可能恢复。"
        },
        "en_us": {
          "title": "Undead Neutrality",
          "trigger": "Remain unprovoked around undead creatures.",
          "effect": "Eligible undead do not naturally target Netherjudge. Attacking breaks this neutrality.",
          "note": "Provoking the target breaks neutrality. Stop attacking and stay out of sight for about 30 s to let hostility fade."
        }
      },
      "media": "shared/world-undead_neutral",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "冥裁者靠近时僵尸没有目标。普攻打掉约 0.9 点生命后，僵尸立即锁定玩家，随后另有凋零伤害。",
        "en_us": "The zombie ignored Netherjudge until a melee hit dealt about 0.9 damage. It then targeted the player and took further Wither damage."
      }
    },
    {
      "id": "judge_npc_guard",
      "kind": "PASSIVE",
      "node": "",
      "icon": "judge_npc_guard.png",
      "text": {
        "zh_cn": {
          "title": "对怪物的裁庭防护",
          "trigger": "敌方非玩家生物攻击自己、自己的宠物或召唤物。",
          "effect": "符合条件的怪物伤害额外乘0.5，自己和归属于自己的宠物、召唤物均可受到保护。",
          "note": "玩家造成的攻击伤害不享受这项减免。受击后自身是否获得凋零会另行判断。"
        },
        "en_us": {
          "title": "Court Protection against Mobs",
          "trigger": "Enemy non-player creatures attack you, your pets or your summons.",
          "effect": "Eligible mob damage is multiplied by 0.5. The protection also covers pets and summons attributed to the owner.",
          "note": "This reduction excludes attacks by players. Whether you gain Wither after a hit is checked separately."
        }
      },
      "media": "shared/p-judge_guard",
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
      "id": "wither_brewing",
      "kind": "ACTIVE",
      "node": "",
      "icon": "wither_brewing.png",
      "text": {
        "zh_cn": {
          "title": "凋零酿造",
          "trigger": "在背包里用凋零玫瑰右键点击药水，或反向操作。",
          "effect": "消耗一朵凋零玫瑰和一瓶药水，制作一瓶凋零药水。饮用成品会获得20秒凋零II。",
          "note": "饮用会使自己凋零，先留出生命和恢复余量。冥裁者的饮用型凋零药水默认每格可放 3 瓶。"
        },
        "en_us": {
          "title": "Wither Brewing",
          "trigger": "Right-click a potion with a Wither Rose in the inventory, or reverse the two ingredients.",
          "effect": "Consume one rose and one potion to create a Wither Potion. Drinking it applies Wither II for twenty seconds.",
          "note": "Drinking inflicts Wither on you. Leave enough health to survive it. Netherjudge can normally stack three drinkable Wither potions per slot."
        }
      },
      "media": "4k/wither_brewing",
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
