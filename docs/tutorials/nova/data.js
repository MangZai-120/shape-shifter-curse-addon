window.SSCA_TUTORIAL = {
  "form": "ssc_addon:ocelot_nova",
  "article": "sp_forms/sp_ocelot_nova",
  "title": {
    "zh_cn": "朔望",
    "en_us": "Nova"
  },
  "lessons": [
    {
      "id": "nova",
      "kind": "ACTIVE",
      "node": "",
      "icon": "nova.png",
      "text": {
        "zh_cn": {
          "title": "舍身爆炸",
          "trigger": "命数大于0时按 {primary} 开始蓄力。",
          "effect": "蓄力5秒，移速降低70%、获得抗性提升III并禁止疾跑。爆炸5格内对玩家基础伤害50，对符合条件的敌方怪物默认100。5至12格线性衰减。",
          "note": "爆炸结束后开始 30 秒冷却，消耗 1 命，恢复 6 点生命并获得 12 点吸收。不会破坏方块，白名单目标和受保护宠物免伤。"
        },
        "en_us": {
          "title": "Self Detonation",
          "trigger": "Press {primary} with at least one remaining life.",
          "effect": "Charge for five seconds with seventy percent slower movement, Resistance III and no sprinting. Within five blocks the base damage is fifty against players or one hundred against eligible enemy mobs; damage falls linearly from five to twelve blocks.",
          "note": "After the explosion, a 30 s cooldown begins. Spend one life, restore 6 health and gain 12 absorption. Blocks, protected targets and protected pets are unharmed."
        }
      },
      "media": "4k/nova",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "spirit_leap",
      "kind": "ACTIVE",
      "node": "",
      "icon": "spirit_leap.png",
      "text": {
        "zh_cn": {
          "title": "灵跃闪身",
          "trigger": "朝准星方向按 {secondary}，5秒内可再按一次。",
          "effect": "可在空中使用。每次增加20%闪避，持续3秒，第二次刷新加成持续时间。两段后通常由15%升至55%，用满两段进入10秒冷却。",
          "note": "只使用第一段时，等 5 秒的追加窗口结束后才开始 6 秒冷却。用完两段则进入 10 秒冷却。"
        },
        "en_us": {
          "title": "Spirit Leap",
          "trigger": "Press {secondary} toward the crosshair; a second leap is available within five seconds.",
          "effect": "Works in midair. Each leap adds twenty percentage points of dodge for three seconds, and the second leap refreshes that duration. Two leaps normally raise fifteen percent to fifty-five percent, followed by a ten-second cooldown.",
          "note": "Using only the first leap starts a 6 s cooldown after the 5 s follow-up window expires. Using both starts a 10 s cooldown."
        }
      },
      "media": "4k/spirit_leap",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "nova_lend_life",
      "kind": "ACTIVE",
      "node": "",
      "icon": "nova_lend_life.png",
      "text": {
        "zh_cn": {
          "title": "借命",
          "trigger": "用进化忆石学习，脱战装备。瞄准24格内可见的其他玩家，点按 {primary} 挂上月牙爪印。",
          "effect": "保护30秒。目标受到致命伤时消耗你1命，原地恢复至6点生命，获得6颗黄心30秒和1秒无敌。救人后印记消失，冷却20秒。",
          "note": "挂印后可以隔墙保护，超过32格解除。未救人只冷却5秒。优先使用同命，再用借命，最后才消耗队友自己的免死手段。"
        },
        "en_us": {
          "title": "Borrowed Life",
          "trigger": "Learn with an Evolution Memory Stone and equip out of combat. Aim at another visible player within 24 blocks and tap {primary}.",
          "effect": "Mark them for 30s. A lethal hit spends one of your lives to set their health to 6, grant 6 absorption hearts for 30s and protect them for 1s. A rescue ends the mark and starts a 20s cooldown.",
          "note": "The mark works through walls and breaks beyond 32 blocks. Unused marks have a 5s cooldown. Shared Life protects allies first, then Borrowed Life, then their own safeguards."
        }
      },
      "media": "4k/nova_lend_life",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "nova_shared_life",
      "kind": "ACTIVE",
      "node": "",
      "icon": "nova_shared_life.png",
      "text": {
        "zh_cn": {
          "title": "同命",
          "trigger": "用进化忆石学习，脱战装备。瞄准16格内可见地面按 {secondary}，放置持续8秒的月光圈。半径6格，上下各3格。",
          "effect": "只救自己和明确加入白名单的玩家。每人每圈一次，每救一人消耗施法者1命。基础救援恢复至6点生命，获得6颗黄心30秒和1秒无敌。结束后冷却24秒。",
          "note": "自身九命优先。同命可在复活后3秒内再救自己一次，触发轮回猫瞳和九命余响。相同保护优先扣剩余命数最多者的命。命数归零立即结束自己的所有保护。"
        },
        "en_us": {
          "title": "Shared Life",
          "trigger": "Learn with an Evolution Memory Stone and equip out of combat. Aim at ground within 16 blocks and tap {secondary}. The circle lasts 8s, spans a 6-block radius and reaches 3 blocks up and down.",
          "effect": "Each circle guards you and each explicitly whitelisted player once. Spend 1 life per rescue. Restore 6 HP, grant 6 absorption hearts for 30s and protect for 1s. The cooldown lasts 24s after the circle ends.",
          "note": "Your Nine Lives triggers first. The circle can rescue you during its 3s lockout and activates your necklace and quick casting. Among matching wards the caster with the most lives pays. At zero lives all your wards end."
        }
      },
      "media": "4k/life_save",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "nine_lives",
      "kind": "PASSIVE",
      "node": "",
      "icon": "nine_lives.png",
      "text": {
        "zh_cn": {
          "title": "九命复活",
          "trigger": "受到符合条件的致命伤害且仍有命数时自动触发。",
          "effect": "初始与上限均为8命。每次复活消耗1命，原地恢复6点生命，获得12点吸收即6颗黄心，持续30秒，并有1秒无敌。",
          "note": "自身九命有3秒间隔。同命可在这段时间内救自己一次，仍消耗1命。真正死亡后重生回满8命。借命和同命均无法拦截虚空、强制死亡或崩解致死。"
        },
        "en_us": {
          "title": "Nine Lives Revival",
          "trigger": "Automatically triggers on qualifying lethal damage while lives remain.",
          "effect": "Starts with eight lives, which is also the maximum. Revival consumes one life, restores six health in place, grants twelve absorption for thirty seconds and provides one second of invulnerability.",
          "note": "Your Nine Lives has a 3s lockout. Shared Life can rescue you once during this window for 1 life. Respawning after true death restores all 8 lives.Neither ward prevents death by void, forced death or collapse."
        }
      },
      "media": "4k/nova",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "lives_regen",
      "kind": "PASSIVE",
      "node": "",
      "icon": "lives_regen.png",
      "text": {
        "zh_cn": {
          "title": "九命回复",
          "trigger": "停止攻击与受伤，等待进入脱战状态。",
          "effect": "10秒未战斗后，每累计20秒脱战回复1命，战斗中暂停。零命时只可战斗回命。三枚小爪印显示击杀进度，满命隐藏。",
          "note": "任何配装都能战斗回命，零命时也有效。亲手击杀3只非友方生物回1命，普通动物也算，宠物代打不算。击杀敌对玩家或在其真正死亡前10秒内打掉过生命或黄心，回1命，环境死亡也算。同一次死亡只计一次，玩家与生物进度分开，满命不积攒。"
        },
        "en_us": {
          "title": "Regaining Lives",
          "trigger": "Stop attacking and taking damage, then wait to leave combat.",
          "effect": "After 10s out of combat, accumulate 20s out of combat to recover 1 life. At zero you need combat credit. Three paw prints show mob progress and disappear at full lives.",
          "note": "Every loadout can regain lives in combat, even at zero. Personally kill 3 non-allied mobs, including animals, to gain 1 life. Pet kills do not count. Earn 1 life for killing a hostile player or damaging their health or absorption within 10s before true death, including environmental deaths. One credit per death. Player credit preserves mob progress. No progress at full lives."
        }
      },
      "media": "shared/field-t1_lives",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "片段从等待后段开始。保持脱战，注意命数从 6 回到 7 的时刻。",
        "en_us": "The clip starts late in the wait. Watch the count rise from 6 to 7 while out of combat."
      }
    },
    {
      "id": "nova_evasion",
      "kind": "PASSIVE",
      "node": "",
      "icon": "nova_evasion.png",
      "text": {
        "zh_cn": {
          "title": "概率闪避与对怪物防护",
          "trigger": "受到可闪避的攻击时自动判定。",
          "effect": "基础闪避15%，成功时完全免疫该次伤害且不被击退。灵跃可临时增加闪避，最终上限85%。符合条件的敌方怪物造成的伤害额外降低25%。",
          "note": "符合条件的 4 点怪物攻击，未闪避时减至 3 点，闪避成功则为 0。这套机制替代原版固定的箭矢闪避。"
        },
        "en_us": {
          "title": "Dodge and Mob Protection",
          "trigger": "Checked automatically on an eligible incoming attack.",
          "effect": "Base dodge is fifteen percent. A successful dodge prevents that hit and its knockback. Leaps temporarily increase the chance, capped at eighty-five percent. Eligible enemy mobs also deal twenty-five percent less damage.",
          "note": "An eligible 4-point mob hit falls to 3 if it lands or 0 if evaded. This system replaces the original fixed arrow dodge."
        }
      },
      "media": "4k/spirit_leap",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "revive_cast",
      "kind": "PASSIVE",
      "node": "",
      "icon": "revive_cast.png",
      "text": {
        "zh_cn": {
          "title": "复活后的瞬发窗口",
          "trigger": "真正触发九命复活后，在接下来5秒内起手法术。",
          "effect": "该窗口内，法术的起手准备时间变为0。普通状态仍保留原本的准备时间。舍身爆炸触发的九命复活也能开启此窗口。",
          "note": "例如口袋空间平时需要准备 12 秒，窗口内可以跳过起手准备。持续、引导、崩解支付与冷却仍按该法术的规则结算。"
        },
        "en_us": {
          "title": "Post-revival Quick Casting",
          "trigger": "Start a spell within five seconds after an actual Nine Lives revival.",
          "effect": "The spell preparation time becomes zero during this window. Ordinary casting retains its original preparation. A Nine Lives revival caused by self detonation opens the same window.",
          "note": "For example, you can skip Pocket Space’s usual 12 s preparation during the window. Duration, channeling, disintegration payments and cooldown still follow the spell’s rules."
        }
      },
      "media": "shared/spell-last_life",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "先看常规起手，再看九命复活后 5 秒内的起手。口袋空间准备时间从 12 秒变为 0。",
        "en_us": "Pocket Space preparation went from 12 seconds to zero when started within five seconds of a nine-lives revival."
      }
    },
    {
      "id": "nova_health",
      "kind": "TRAIT",
      "node": "",
      "icon": "nova_health.png",
      "text": {
        "zh_cn": {
          "title": "较低的最大生命",
          "trigger": "进入朔望形态后自动生效。",
          "effect": "朔望最大生命为12点，即6颗红心。原版豹猫为14点，人形态为20点。",
          "note": "九命复活带来的黄心属于临时吸收生命。查看最大生命时只计算红心，并留意装备与天赋修正。"
        },
        "en_us": {
          "title": "Reduced Maximum Health",
          "trigger": "Applies when you enter Nova form.",
          "effect": "Nova has twelve maximum health, or six red hearts. The upstream ocelot has fourteen, while a human has twenty.",
          "note": "Yellow hearts from revival are temporary absorption. Count red hearts for maximum health and account for equipment and perks."
        }
      },
      "media": "shared/p-nova_vitals",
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
      "id": "nova_traits",
      "kind": "TRAIT",
      "node": "",
      "icon": "nova_traits.png",
      "text": {
        "zh_cn": {
          "title": "豹猫限制与徒手调整",
          "trigger": "以朔望形态移动、进食或使用盾牌。",
          "effect": "朔望可正常疾跑、吃熟食和举盾，并移除额外饥饿、疲劳与水中缓速。同时不再保留原版豹猫的徒手攻击强化。",
          "note": "攀爬、夜视、跳跃、潜行加速、摔落免疫和护甲槽限制仍然保留。"
        },
        "en_us": {
          "title": "Ocelot Restrictions and Unarmed Damage",
          "trigger": "Move, eat or use a shield in Nova form.",
          "effect": "Nova can sprint, eat cooked food and use shields, and removes extra hunger, exhaustion and water slowdown. It also removes the upstream ocelot unarmed damage enhancement.",
          "note": "Climbing, night vision, jumping, faster sneaking, fall immunity and armor-slot restrictions carry over."
        }
      },
      "media": "shared/field-t1_nova_traits",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "吃熟牛排后，饥饿值从 8 升至 16。随后切换盾牌并举盾。",
        "en_us": "Eating steak raises food from 8 to 16. The player then switches to a shield and raises it."
      }
    }
  ]
};
