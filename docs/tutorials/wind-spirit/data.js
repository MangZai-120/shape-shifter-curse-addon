window.SSCA_TUTORIAL = {
  "form": "ssc_addon:ocelot_wind_spirit",
  "article": "sp_forms/sp_ocelot_wind_spirit",
  "title": {
    "zh_cn": "风灵",
    "en_us": "Wind Spirit"
  },
  "lessons": [
    {
      "id": "wind_dash",
      "kind": "ACTIVE",
      "node": "",
      "icon": "wind_dash.png",
      "text": {
        "zh_cn": {
          "title": "风之冲刺",
          "trigger": "按 {primary} 起飞，悬浮时瞄准落点再按一次。",
          "effect": "上升约5格、悬浮最多3秒，随后向落点冲刺，最大瞄准距离16格。落点3格内基础伤害12，对敌方怪物默认18。",
          "note": "技能结束后开始 12 秒冷却。悬浮超时未再次按键会缓慢落下，不触发主动落地伤害。白名单目标免伤。"
        },
        "en_us": {
          "title": "Wind Dash",
          "trigger": "Press {primary} to rise; aim and press it again while hovering.",
          "effect": "Rise about five blocks and hover for up to three seconds, then dash to the aimed landing point within sixteen blocks. Landing damage has a three-block radius: twelve base damage, or eighteen against eligible enemy mobs.",
          "note": "Cooldown begins when the skill ends and lasts 12 s. Letting the hover expire gives a slow descent without active impact damage. Protected targets are safe."
        }
      },
      "media": "4k/wind_dash",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "wind_claws",
      "kind": "ACTIVE",
      "node": "",
      "icon": "wind_claws.png",
      "text": {
        "zh_cn": {
          "title": "疾风连爪",
          "trigger": "按住 {attack}，松开结束。",
          "effect": "身前连续横扫并轻微前冲。间隔从约20 tick缩短到7 tick，持续3秒后达到最快。基础伤害8，仍受原版攻击充能和持续攻击衰减影响。",
          "note": "耐力随出爪消耗，连击最多约10秒。打空后从零回复约8秒，提前松手则从剩余进度回复。连击移速最多降低45%。不佩戴御风爪铃，不解锁 Perk。"
        },
        "en_us": {
          "title": "Gale Claws",
          "trigger": "Hold {attack}; release it to stop.",
          "effect": "Sweep in front of you with a small forward lunge. The interval ramps from about twenty ticks to seven after three seconds. Base damage is eight, with ordinary attack-charge scaling and sustained-attack decay.",
          "note": "Claws consume stamina and last up to about ten seconds. Empty stamina takes about eight seconds to recover; early release recovers from the remaining amount. Movement slows by up to forty-five percent. No stamina necklace or Perks are used."
        }
      },
      "media": "4k/wind_claws",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "claw_boost",
      "kind": "ACTIVE",
      "node": "",
      "icon": "claw_boost.png",
      "text": {
        "zh_cn": {
          "title": "疾风增幅",
          "trigger": "贴近目标准备命中时按 {secondary}。",
          "effect": "接下来的0.5秒内，徒手或形态近战伤害乘1.5。对符合条件的敌方怪物还有额外乘2，总计乘3。冷却2秒。",
          "note": "只有短暂的命中窗口，在贴近敌人、即将命中时使用。持械攻击不享受加成，挥空不会延长窗口。"
        },
        "en_us": {
          "title": "Gale Empowerment",
          "trigger": "Press {secondary} immediately before a close hit.",
          "effect": "For half a second, unarmed or form-melee damage is multiplied by 1.5. Eligible enemy mobs take a further multiplier of two, for three in total. Cooldown is two seconds.",
          "note": "Activate just before a close hit. Weapon attacks gain no bonus and a miss does not extend the brief window."
        }
      },
      "media": "4k/wind_claws",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "wind_tornado",
      "kind": "ACTIVE",
      "node": "",
      "icon": "wind_tornado.png",
      "text": {
        "zh_cn": {
          "title": "龙卷风",
          "trigger": "用月髓忆环学习，脱战装备。脚下6格内有地面时按 {primary} 放出龙卷风，再按一次使其消散。",
          "effect": "沿面朝方向贴地前进，3秒走12格。风柱半径3格、高4格，聚拢并带走敌人。每个目标只受一次伤害，玩家4点，非玩家6点。敌对玩家只受一半吸力，凋灵和末影龙不会被拖动。",
          "note": "能跨1格台阶，遇高墙或深坑消散。风柱中心进入自己的风墙后吸力提高50%。不消耗连爪耐力，消散后冷却8秒。"
        },
        "en_us": {
          "title": "Tornado",
          "trigger": "Learn with a Moonmarrow Memory Ring and equip out of combat. With ground within 6 blocks below, press {primary} to cast and press again to disperse.",
          "effect": "Travels along the ground for 12 blocks in 3s. Pulls foes within a 3-block radius and 4-block height. Hits each once for 4 damage to players or 6 to mobs. Players feel half the pull. Withers and the Ender Dragon resist displacement.",
          "note": "Climbs one block and disperses at high walls or deep drops. Pull increases by 50% inside your Wind Wall. Uses no claw stamina. Cooldown starts on dispersal and lasts 8s."
        }
      },
      "media": "4k/wind_tornado",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "wind_wall",
      "kind": "ACTIVE",
      "node": "",
      "icon": "wind_wall.png",
      "text": {
        "zh_cn": {
          "title": "风墙",
          "trigger": "用月髓忆环学习，脱战装备。瞄准16格内可见地面按 {secondary}。瞄空不消耗冷却。",
          "effect": "展开半径5格、高4格的环形风墙，持续6秒。圈内自己加速20%，敌人减速20%。友方移速不变，同类效果不叠加。任何人都能穿过风墙。",
          "note": "只有撞上环形墙面的敌方攻击性飞行物会沿来路弹回。友方飞行物和顶部来袭的攻击可以通过。风墙无伤害，不消耗连爪耐力，结束后冷却12秒。"
        },
        "en_us": {
          "title": "Wind Wall",
          "trigger": "Learn with a Moonmarrow Memory Ring and equip out of combat. Aim at visible ground within 16 blocks and press {secondary}. A miss costs no cooldown.",
          "effect": "Raise a ring 5 blocks in radius and 4 blocks high for 6s. Inside, you move 20% faster and enemies move 20% slower. Allies are unaffected. Speed effects do not stack. Everyone can cross the wall.",
          "note": "Hostile projectiles bounce back only on contact with the sides. Friendly shots and attacks through the open top pass freely. Deals no damage and uses no claw stamina. The 12s cooldown starts when it fades."
        }
      },
      "media": "4k/wind_wall",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "landing_surge",
      "kind": "PASSIVE",
      "node": "",
      "icon": "landing_surge.png",
      "text": {
        "zh_cn": {
          "title": "落地风涌",
          "trigger": "从明显高度落地，且这次滞空期间没有攻击命中。",
          "effect": "达到1.5格下落阈值后，落地对身边约3格范围造成6点伤害并击退，内置冷却5秒。",
          "note": "滞空时徒手、连爪或投射物等成功造成伤害都会阻止本次落地风涌。白名单与墙后目标不受影响。"
        },
        "en_us": {
          "title": "Landing Surge",
          "trigger": "Land after a significant fall without damaging a target during that airborne period.",
          "effect": "A fall of at least 1.5 blocks can release a landing surge for six damage and knockback in roughly three blocks, with a five-second internal cooldown.",
          "note": "Dealing damage in the air with fists, claw flurries or projectiles prevents the landing surge. Protected targets and enemies behind walls are safe."
        }
      },
      "media": "4k/wind_dash",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "wind_pressure",
      "kind": "PASSIVE",
      "node": "",
      "icon": "wind_pressure.png",
      "text": {
        "zh_cn": {
          "title": "风压领域",
          "trigger": "符合条件的新发射弹射物出现在自己8格内。",
          "effect": "敌方弹射物速度乘0.7，且每枚只处理一次。自身和受白名单保护来源的弹射物不受影响。",
          "note": "只检查发射后的前 5 个游戏刻。已经飞行很久的箭进入范围时不会被补上减速。"
        },
        "en_us": {
          "title": "Wind Pressure",
          "trigger": "A qualifying newly launched projectile is within eight blocks.",
          "effect": "Enemy projectile speed is multiplied by 0.7 once. Your own projectiles and those from protected, whitelisted owners are unaffected.",
          "note": "Only the first 5 ticks after launch count. Arrows that enter range later do not receive a delayed slowdown."
        }
      },
      "media": "shared/field-t1_wind",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "三支箭的初速相同。敌方箭的读数降到 0.37，自己和同伴的箭均为 0.53。",
        "en_us": "All three arrows started at the same speed. The enemy arrow dropped to 0.37 while both friendly arrows registered 0.53."
      }
    },
    {
      "id": "mobile_casting",
      "kind": "PASSIVE",
      "node": "",
      "icon": "mobile_casting.png",
      "text": {
        "zh_cn": {
          "title": "移动施法",
          "trigger": "起手蓄力法术后，用普通步行调整位置。",
          "effect": "蓄力时可按正常步速的30%移动，覆盖法术原有的禁动或准备期位移限制。",
          "note": "进入不可打断阶段前，疾跑、能触发奔跑的潜行或形态技能可能打断蓄力。之后这些操作受限，仍可步行。锁定目标或落点不能超过有效射程的 1.5 倍。"
        },
        "en_us": {
          "title": "Mobile Casting",
          "trigger": "Begin preparing a spell, then adjust your position by walking.",
          "effect": "Preparation allows thirty percent of normal walking speed, overriding the spell's usual immobilization or preparation movement restrictions.",
          "note": "Before the protected phase, sprinting, sprint-triggering sneaks or form skills can interrupt. Those inputs are then restricted while walking remains available. A locked target or point must stay within 1.5 times effective range."
        }
      },
      "media": "shared/spell-move_cast",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "同一个口袋空间法术蓄力期间按住前进，比较人形和风灵的实际位移。",
        "en_us": "Walking forward while charging Pocket Space shows the difference in movement between the human and Wind Spirit."
      }
    },
    {
      "id": "space_affinity",
      "kind": "PASSIVE",
      "node": "",
      "icon": "space_affinity.png",
      "text": {
        "zh_cn": {
          "title": "空间亲和",
          "trigger": "用装备的法术书成功施放空间系法术。",
          "effect": "空间法术冷却乘0.9。成功施放还返还本次成本的15%，按当前系统表现为减少已支付崩解。",
          "note": "成功施放时结算返还，无需命中目标。形态冲刺和连爪使用各自规则，不属于书内空间法术。"
        },
        "en_us": {
          "title": "Space Affinity",
          "trigger": "Successfully cast a Space spell from an equipped spellbook.",
          "effect": "Space spell cooldown is multiplied by 0.9. A successful cast also refunds fifteen percent of its cost, reducing paid collapse in the current system.",
          "note": "Refunds resolve on a successful cast without requiring a hit. Form dashes and claw attacks follow their own rules outside the spellbook."
        }
      },
      "media": "shared/spell-blink",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "空间闪烁的初始冷却从 16 秒缩至 14.4 秒。风灵支付 30 点崩解，释放后剩 25。",
        "en_us": "Blink dropped from 16 to 14.4 seconds. Wind Spirit paid 30 collapse and retained 25 after release."
      }
    },
    {
      "id": "wind_traits",
      "kind": "TRAIT",
      "node": "",
      "icon": "wind_traits.png",
      "text": {
        "zh_cn": {
          "title": "豹猫限制调整",
          "trigger": "以风灵形态疾跑、进食、游泳或使用盾牌。",
          "effect": "风灵可正常疾跑、吃熟食并使用盾牌。移除了原版豹猫的额外饥饿、疲劳、水中缓速及部分限制。",
          "note": "基础生命、攀爬、跳跃、夜视、摔落免疫与护甲槽限制仍沿用原有规则。"
        },
        "en_us": {
          "title": "Adjusted Ocelot Restrictions",
          "trigger": "Sprint, eat, swim or use a shield in Wind Spirit form.",
          "effect": "Wind Spirit allows ordinary sprinting, cooked food and shields, and removes the upstream extra hunger, exhaustion, water slowdown and related restrictions.",
          "note": "Base health, climbing, jumps, night vision, fall immunity and armor slot restrictions retain their original rules."
        }
      },
      "media": "shared/field-t1_wind_traits",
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
