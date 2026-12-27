window.SSCA_TUTORIAL = {
  "form": "ssc_addon:spider_moon_weaver",
  "article": "sp_forms/sp_moon_weaver",
  "title": {
    "zh_cn": "月织蛛",
    "en_us": "Moon Weaver"
  },
  "lessons": [
    {
      "id": "web_mode",
      "kind": "ACTIVE",
      "node": "",
      "icon": "web_mode.png",
      "text": {
        "zh_cn": {
          "title": "织网模式与手势",
          "trigger": "点按主动能力（3）〔{tertiary}〕，切换搭路与攻击模式。",
          "effect": "模式跨形态保存。普通长按主键后松开，按当前模式发射搭路弹或攻击网弹。搭路模式下潜行长按，或不潜行双击后按住，可平铺脚下桥路。",
          "note": "长按判定约0.25秒，双击窗口约0.3秒。起手需要至少6点蛛丝法力，这6点只是启动门槛，不会一次性额外扣除。"
        },
        "en_us": {
          "title": "Weaving Modes and Gestures",
          "trigger": "Press Active Ability (3) [{tertiary}] to switch between Bridge and Attack modes.",
          "effect": "The mode survives form changes. Hold and release normally to fire the current mode’s projectile. In Bridge mode, sneak-hold or double-tap-and-hold without sneaking to build a flat bridge.",
          "note": "A hold is recognized after about 0.25 seconds; the double-tap window is about 0.3 seconds. Starting requires six web mana, but this is a threshold rather than an extra upfront payment."
        }
      },
      "media": "4k/web_bridge",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "web_shot",
      "kind": "ACTIVE",
      "node": "",
      "icon": "web_shot.png",
      "text": {
        "zh_cn": {
          "title": "三档攻击织网",
          "trigger": "切到攻击模式，按住 {primary} 蓄力后松开。",
          "effect": "默认在20／40／60 tick提示三个档位，最高档保持不再耗法。实际蓄力每tick消耗0.25，达到这三个时点分别累计5／10／15。松开后按实际档位冷却1／2／3秒。铺网核心半径依次3／5／6格，外围还有稀疏溅射。",
          "note": "落点 8 格内按距离、档位和已有缠身判定裹茧，未裹茧时缠身 5 秒。直击另加 200、400 或 600 刻缠绕，累计 500 刻转成完整裹茧。白名单受保护。提前松开按第一档结算，费用按蓄力时间计算。"
        },
        "en_us": {
          "title": "Three Attack Tiers",
          "trigger": "Select Attack mode, hold {primary}, then release.",
          "effect": "Tier cues occur at twenty, forty and sixty ticks. Full charge can be held without further cost. Each charging tick costs 0.25 mana, totaling five, ten and fifteen at those thresholds. Release cooldowns are one, two and three seconds. Patch core radii are three, five and six blocks, with sparse outer splashes.",
          "note": "Within 8 blocks, cocoon chance depends on distance, charge and existing webs. A failed cocoon applies Web Bound for 5 s. Direct hits add 200, 400 or 600 binding ticks, with 500 triggering a full cocoon. Allies are protected. Early release uses tier I and bills actual charge time."
        }
      },
      "media": "4k/web_shot",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "web_bridge",
      "kind": "ACTIVE",
      "node": "",
      "icon": "web_bridge.png",
      "text": {
        "zh_cn": {
          "title": "平铺搭桥与搭路弹",
          "trigger": "搭路模式下潜行长按 {primary} 后松开。普通长按则发射搭路弹。",
          "effect": "平铺按三个档位生成10／14／18格蛛丝桥，普通搭路弹可在命中表面建立蛛丝梯。附属搭桥和搭梯允许替换已有网膜，避免攻击模式留下的薄网阻断道路。",
          "note": "蓄力耗法和分档冷却与攻击模式相同。桥块和薄层网膜是两种方块，临时桥不会触发蛛网亲和。"
        },
        "en_us": {
          "title": "Flat Bridges and Bridge Bolts",
          "trigger": "In Bridge mode, sneak-hold {primary} and release; a normal hold fires a bridge bolt.",
          "effect": "The three flat-bridge tiers build ten, fourteen or eighteen blocks. A bridge bolt can build a silk ladder on impact. Addon bridge and ladder placement can replace existing membranes so an attack patch does not obstruct construction.",
          "note": "Charging costs and cooldown tiers match attack mode. Temporary bridge blocks are distinct from thin web membranes and do not trigger Web Affinity."
        }
      },
      "media": "4k/web_bridge",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "web_swing",
      "kind": "ACTIVE",
      "node": "",
      "icon": "web_swing.png",
      "text": {
        "zh_cn": {
          "title": "挂墙摆荡与收放绳",
          "trigger": "瞄准方块按 {secondary} 挂丝。按 {jump} 收绳，空中按 {sneak} 放绳，用移动键调整方向。",
          "effect": "最远 32 格。飞弹每飞行 2 格消耗 1 点法力，每放长 2 格绳也消耗 1 点。收绳和维持不额外扣费。再按 {secondary} 主动断开，结束或射空后冷却 5 秒。",
          "note": "至少 1 点法力才能发射。法力不足不会开始冷却。距离过远或绳路被实体方块遮挡时会断开。收绳期间不能同时二段跳。"
        },
        "en_us": {
          "title": "Swinging and Reeling",
          "trigger": "Aim at a block and press {secondary} to attach. Use {jump} to reel in, {sneak} in midair to let out silk and movement keys to steer.",
          "effect": "Reach is 32 blocks. Spend 1 mana per 2 blocks of flight and per 2 blocks of extension. Holding and reeling in cost nothing extra. Press {secondary} again to detach. Ending or missing starts a 5 s cooldown.",
          "note": "Launching requires at least 1 mana. Insufficient mana starts no cooldown. Excess distance or a solid obstruction breaks the line. Reeling in prevents a simultaneous double jump."
        }
      },
      "media": "4k/web_swing",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "alternate": "4k/grapple",
      "angle": "self"
    },
    {
      "id": "web_tether",
      "kind": "ACTIVE",
      "node": "",
      "icon": "web_tether.png",
      "text": {
        "zh_cn": {
          "title": "牵引友敌与非玩家强化",
          "trigger": "用 {secondary} 的飞弹命中生物。",
          "effect": "命中额外消耗8点蛛丝法力，不足扣到零。固定16格绳长，不可放长。约12格开始软拉，超过16格加强牵引，近距离可自由活动。友方绿边、敌方蓝边只向施法者显示。",
          "note": "白名单也能连接，便于协作。对被你牵住的非玩家敌方生物，你造成伤害增加15%，其对你伤害减少40%。玩家和白名单不获这组额外修正。再次按副键可断开。"
        },
        "en_us": {
          "title": "Tethering Friends and Enemies",
          "trigger": "Hit a living target with the {secondary} projectile.",
          "effect": "Impact costs eight additional web mana, clamped at zero if insufficient. The rope is fixed at sixteen blocks and cannot extend. Soft pulling begins around twelve blocks and strengthens beyond sixteen; nearby movement remains free. Friendly green and hostile blue outlines are visible only to the caster.",
          "note": "Whitelisted allies can also be tethered. Against an unprotected non-player target you tether, deal fifteen percent more damage and take forty percent less damage from it. This extra modifier excludes players and protected targets. Press secondary again to detach."
        }
      },
      "media": "4k/web_tether",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "moon_snare",
      "kind": "ACTIVE",
      "node": "",
      "icon": "moon_snare.png",
      "text": {
        "zh_cn": {
          "title": "牵月丝",
          "trigger": "用月髓忆环学习。按住 {primary}，用左键依次选中20格内的两个方块表面。先选月牙结所在的拉拽端。两点相距2～16格，松手取消尚未连好的线。",
          "effect": "第一个碰线的目标受到4点物理伤害，最多在0.4秒内被拉向第一端8格。碰到另一根丝会立即转向，再受一次伤害。撞墙停止，摔落照常。",
          "note": "每根12点蛛丝法力，最多两根，各保留30秒。每次充能独立恢复8秒。破坏支点或截断连线即可拆除。自己、白名单、自己的宠物和召唤物及首领免疫。"
        },
        "en_us": {
          "title": "Lunar Snare",
          "trigger": "Learn with a Moonmarrow Memory Ring. Hold {primary} and left-click two visible surfaces within 20 blocks. Place the crescent anchor first. Span 2–16 blocks. Release to cancel an unfinished line.",
          "effect": "The first creature to touch the silk takes 4 physical damage and is pulled up to 8 blocks toward the first anchor in 0.4s. Another snare redirects the pull and hits again. Walls stop the pull. Fall damage applies.",
          "note": "12 web mana per line. Keep up to two for 30s each. Each charge returns in 8s. Break either anchor or block the line to disarm it. You, listed allies, your pets and summons, and bosses are safe."
        }
      },
      "media": "4k/moon_snare",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "moon_curtain",
      "kind": "ACTIVE",
      "node": "",
      "icon": "moon_curtain.png",
      "text": {
        "zh_cn": {
          "title": "月幕",
          "trigger": "用月髓忆环学习。按住 {secondary}，左键选两个地面点，或点一次墙面。绿色可放，红色不可放。松手取消未完成的布置。瞄准32格内的高亮丝线点按，隔墙也能激活或收起。",
          "effect": "地面选1～10格向上织3格，墙面向外延伸最多10格后下垂3格。展开8秒，接触减速60%，离开再持续5秒。不造成伤害，不叠加缠绕。",
          "note": "每处20点蛛丝法力，预埋30秒，充能各恢复8秒。最多两处，新幕替换最早一处。未展开时破坏支点可拆除。自己、白名单、自己的宠物和召唤物及首领免疫。"
        },
        "en_us": {
          "title": "Moonveil",
          "trigger": "Learn with a Moonmarrow Memory Ring. Hold {secondary} and left-click two ground points or one wall face. Green means valid. Release to cancel an unfinished placement. Aim near your highlighted line and tap within 32 blocks, even through walls.",
          "effect": "On ground, stretch 1–10 blocks and weave upward 3 blocks. From a wall, extend outward up to 10 blocks and drape down 3. The veil lasts 8s. It slows by 60% on contact and for 5s after leaving, without damage or entanglement.",
          "note": "20 web mana per placement. Store for 30s. Charges return independently in 8s. A third veil replaces the oldest. Anchors are needed only before activation. You, listed allies, your pets and summons, and bosses are safe."
        }
      },
      "media": "4k/moon_curtain",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "web_affinity",
      "kind": "PASSIVE",
      "node": "",
      "icon": "web_affinity.png",
      "text": {
        "zh_cn": {
          "title": "蛛网亲和",
          "trigger": "站在或触碰原版蜘蛛网、附属网膜。",
          "effect": "移速属性增加20%，每秒额外回复1点蛛丝法力，受到伤害减少20%。",
          "note": "额外回复与自然回复分别结算，法术蓄力会暂停额外回复。原版蛛网和自织网膜的最终移速可能不同，临时桥块不触发这项亲和。"
        },
        "en_us": {
          "title": "Web Affinity",
          "trigger": "Stand in or touch vanilla cobwebs or addon membranes.",
          "effect": "Gain twenty percent movement speed, one extra web mana per second, and twenty percent damage reduction.",
          "note": "Bonus regeneration is separate from natural recovery and pauses while channeling. Vanilla cobwebs and woven membranes can give different final speeds. Temporary bridges do not qualify."
        }
      },
      "media": "shared/spell-silk_tile",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "同样输入 5 点伤害，普通地面实扣 5 点，原版蛛网和自织网膜各扣 4 点。",
        "en_us": "A 5 point hit cost 5 HP on the floor and 4 HP on either cobweb or woven film."
      }
    },
    {
      "id": "moon_poison",
      "kind": "PASSIVE",
      "node": "",
      "icon": "moon_poison.png",
      "text": {
        "zh_cn": {
          "title": "月毒侵蚀",
          "trigger": "靠近已经蜘网缠身或完整裹茧的敌人。",
          "effect": "每3秒检查附近约8格的受困目标，施加4秒中毒I，持续受困时可刷新。白名单不受此被动影响。",
          "note": "看目标当前是否处于蜘网缠身或裹茧状态，其他玩家施加的控制也能触发。范围按周围的方形区域判定。"
        },
        "en_us": {
          "title": "Moon Poison",
          "trigger": "Approach enemies already Web Bound or fully cocooned.",
          "effect": "Every three seconds, inspect trapped targets within roughly eight blocks and apply four seconds of Poison I, refreshed while trapped. Whitelisted targets are protected.",
          "note": "The target must currently be Web Bound or cocooned. Another player’s control effect can qualify. Range is checked in a box around you."
        }
      },
      "media": "shared/field-t2_poison",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "施加缠身后，留意中毒等级从 0 变为 1，目标累计损失 3 点生命。",
        "en_us": "After the target is bound, Poison rises from level 0 to 1. The target loses 3 health during the clip."
      }
    },
    {
      "id": "cocoon_hunter",
      "kind": "PASSIVE",
      "node": "",
      "icon": "cocoon_hunter.png",
      "text": {
        "zh_cn": {
          "title": "茧化猎手与生物增伤",
          "trigger": "近战攻击完整裹茧的目标。",
          "effect": "基础近战增伤15%。非玩家敌方生物另外增加25%伤害，与前者相乘，近战合计倍率1.4375。",
          "note": "受白名单保护的目标不会触发额外的 25% 对怪增伤。命中裹茧目标时的法力回复与伤害加成分别结算。"
        },
        "en_us": {
          "title": "Cocoon Hunter",
          "trigger": "Melee a fully cocooned target.",
          "effect": "Base melee damage rises fifteen percent. An unprotected non-player cocooned target takes another twenty-five percent, multiplying to 1.4375 for melee.",
          "note": "Protected targets do not trigger the extra 25% mob damage. Mana restored on a cocoon hit is separate from the damage bonus."
        }
      },
      "media": "shared/field-t5_cocoon",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "同一把木剑，两击分开计数。普通目标受 4 点，完整裹茧后受 5.75 点，后续跳字为中毒。",
        "en_us": "The counter resets between wooden sword strikes. Damage rose from 4 to 5.75 against the fully cocooned target. Later ticks are poison."
      }
    },
    {
      "id": "web_jump",
      "kind": "ACTIVE",
      "node": "",
      "icon": "web_jump.png",
      "text": {
        "zh_cn": {
          "title": "蛛丝二段跳",
          "trigger": "离地后松开，再按一次 {jump}。",
          "effect": "一次滞空最多追加一次二段跳，落地后恢复次数。疾跑时还带前冲。",
          "note": "落地前不能追加第三跳。挂着摆荡蛛丝时，{jump} 改为收绳。"
        },
        "en_us": {
          "title": "Silk Double Jump",
          "trigger": "After leaving the ground, release and press {jump} again.",
          "effect": "Gain one extra jump per airtime; landing restores it. Sprinting also adds forward momentum.",
          "note": "No third jump is available before landing. While attached to a swing line, {jump} reels you in."
        }
      },
      "media": "4k/web_jump",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "web_membrane",
      "kind": "PASSIVE",
      "node": "",
      "icon": "web_membrane.png",
      "text": {
        "zh_cn": {
          "title": "薄层网膜与接触免疫",
          "trigger": "让生物走上或接触网膜。",
          "effect": "非免疫生物接触时水平速度按0.7处理，获得5秒蜘网缠身，并踩毁接触到的那块网。缠身还降低移速，联动挖掘疲劳和虚弱，牛奶不能清除。",
          "note": "白名单、蜘蛛实体、月织蛛和指定悦灵形态免疫接触效果。保护检查使用网主。网主离线或归属未知时，默认保护玩家和已驯服宠物。离开后效果按剩余时间结束。"
        },
        "en_us": {
          "title": "Membrane Contact and Immunity",
          "trigger": "Let living targets touch a membrane.",
          "effect": "An affected target has horizontal motion scaled to 0.7, receives five seconds of Web Bound and destroys the touched membrane block. Web Bound additionally slows movement with Mining Fatigue and Weakness; milk cannot clear it.",
          "note": "Whitelisted targets, spider entities, Moon Weaver and the designated Allay forms are immune to contact. Protection uses the web owner. If the owner is unavailable, players and tamed pets are protected by default. Remaining status time counts down after leaving."
        }
      },
      "media": "4k/web_bridge",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "web_lifetime",
      "kind": "PASSIVE",
      "node": "",
      "icon": "web_lifetime.png",
      "text": {
        "zh_cn": {
          "title": "自然消散与水冲",
          "trigger": "蛛网膜铺好后开始独立计时。",
          "effect": "每块网膜独立在60～90秒间自然消失。水接触会提前冲毁，且不掉落物品。网膜也可燃。",
          "note": "一处网膜被清除后再铺设，会获得新的到期时间。旧计时不会让新网提前消失，保存并重新进入世界也会保留计时。"
        },
        "en_us": {
          "title": "Lifetime and Water",
          "trigger": "Each membrane starts its own timer when placed.",
          "effect": "Each membrane expires independently after sixty to ninety seconds. Water removes it early with no item drops. Membranes are also flammable.",
          "note": "A replacement membrane gets a fresh expiry time. The old timer cannot remove it early. Timers persist when the world is saved and reopened."
        }
      },
      "media": "shared/field-t7_wash0",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "先铺出 32 格网膜。水流经过时，计数逐步降到 0。",
        "en_us": "The counter starts with 32 membrane tiles. Watch the count drop to zero as water flows across them."
      }
    },
    {
      "id": "spell_weave",
      "kind": "PASSIVE",
      "node": "",
      "icon": "spell_weave.png",
      "text": {
        "zh_cn": {
          "title": "投射法术织网",
          "trigger": "用法术书发射投射物法术，起手时至少8点蛛丝法力。",
          "effect": "整次施法只支付8点蛛丝法力。投射物命中地面上表面留下约3×3网膜。直接有效命中不铺地网，并有15%概率完整裹茧，非玩家生物15秒、玩家5秒。",
          "note": "每次施法对同一目标仅判定一次。白名单受保护，穿刺直击或击中墙面不会铺地网。丝量不足时仍能普通施法，无额外消耗或织网效果。"
        },
        "en_us": {
          "title": "Projectile Spell Weaving",
          "trigger": "Start a projectile spellbook cast with at least eight web mana.",
          "effect": "Pay eight web mana once per cast. A top-face ground impact leaves an approximately three-by-three membrane. A direct valid hit leaves no ground patch and has a fifteen percent chance to fully cocoon for fifteen seconds on NPCs or five on players.",
          "note": "Each cast rolls once per target. Protected targets are skipped. Piercing direct hits and wall hits do not lay a ground web. With insufficient silk, the normal spell still fires without extra cost or weaving."
        }
      },
      "media": "shared/spell-spell_web",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "丝量不足时不织网。足丝命中地面铺 9 格网膜，直击不铺网。最后一次随机触发了 300 刻完整裹茧。",
        "en_us": "Low silk produced no film. A funded ground hit covered nine blocks. The last direct hit rolled a 300-tick cocoon without laying a web."
      }
    },
    {
      "id": "lunar_affinity",
      "kind": "PASSIVE",
      "node": "",
      "icon": "lunar_affinity.png",
      "text": {
        "zh_cn": {
          "title": "织月与月辉亲和",
          "trigger": "使用月辉系法术命中敌人。",
          "effect": "月辉系伤害增加15%，有效命中额外回复2点原版蛛丝法力，受通用命中回资源间隔限制。",
          "note": "月光箭等投射法术触发织网时，起手仍要付 8 点蛛丝法力。有效敌方命中可回 2 点，白名单目标不计。"
        },
        "en_us": {
          "title": "Lunar Affinity and Woven Moon",
          "trigger": "Hit an enemy with a Lunar-element spell.",
          "effect": "Deal fifteen percent more Lunar spell damage and restore two web mana on an eligible hit, subject to the common hit-refund interval.",
          "note": "A projectile spell such as Moonlight Arrow still spends 8 web mana when weaving starts. An eligible enemy hit can return 2 mana. Protected targets do not count."
        }
      },
      "media": "shared/spell-lunar_hit",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "月光箭首击由 4 提至 4.6。月织蛛起手另付 8 点蛛丝，命中返还 2 点。",
        "en_us": "Moonlight Arrow rose from 4 to 4.6 damage. Weaving cost 8 silk and the hit restored 2."
      }
    }
  ]
};
