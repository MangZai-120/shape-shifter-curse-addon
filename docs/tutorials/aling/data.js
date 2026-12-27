window.SSCA_TUTORIAL = {
  "form": "ssc_addon:axolotl_aling",
  "article": "sp_forms/sp_aling",
  "title": {
    "zh_cn": "阿澪",
    "en_us": "Aling"
  },
  "lessons": [
    {
      "id": "aling_laser",
      "kind": "ACTIVE",
      "node": "",
      "icon": "aling_laser.png",
      "text": {
        "zh_cn": {
          "title": "天生三连射激光",
          "trigger": "先按 {primary} 展开三座法阵，再逐次按键发射，最多射击三发。",
          "effect": "阿澪天生使用连射模式，无需海晶荧光坠。每发有0.4秒发射间隔，默认射程28.8格，基础物理伤害20点。",
          "note": "停止发射 5 秒后法阵收起。每发累积 6 秒冷却，三发共 18 秒，在技能结束后开始倒计时。目标护甲与非玩家伤害加成另算。"
        },
        "en_us": {
          "title": "Innate Three-Shot Laser",
          "trigger": "Press {primary} to deploy three arrays, then press again for each shot, up to three.",
          "effect": "Aling naturally uses this mode without a Sea Crystal Pendant. Each shot has a 0.4-second interval, 28.8-block default range and 20 base physical damage.",
          "note": "The arrays close after 5 s without another shot. Each shot adds 6 s of cooldown, up to 18 s for three shots, starting when the skill ends. Armor and the non-player damage bonus apply separately."
        }
      },
      "media": "4k/aling_laser",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "aling_tide",
      "kind": "ACTIVE",
      "node": "",
      "icon": "aling_tide.png",
      "text": {
        "zh_cn": {
          "title": "持续伤害潮汐球",
          "trigger": "按 {secondary} 蓄力1.25秒发球，再按一次让球减速并捕获附近目标。",
          "effect": "被束缚的目标越过6格软边界会被拉回，最远限制8格。阿澪的束缚持续10.2秒，期间每秒造成4点基础伤害。",
          "note": "最长飞行 9.6 秒，不消耗湿润度。球消失后冷却 8 秒。对非玩家敌人的加成和目标护甲会影响实际伤害。"
        },
        "en_us": {
          "title": "Damaging Tidal Orb",
          "trigger": "Press {secondary} for a 1.25-second charge, then press again to slow the orb and capture nearby targets.",
          "effect": "Captured targets crossing the 6-block boundary are pulled back, with an 8-block hard limit. Aling tethers for 10.2 seconds and deals 4 base damage each second.",
          "note": "The orb flies for up to 9.6 s and costs no moisture. Its 8 s cooldown starts when it disappears. Target armor and bonuses against hostile mobs affect final damage."
        }
      },
      "media": "4k/aling_tide",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "prism_pearl",
      "kind": "ACTIVE",
      "node": "",
      "icon": "prism_pearl.png",
      "text": {
        "zh_cn": {
          "title": "折光珠",
          "trigger": "用进化忆石学习，脱战装备。按住 {primary} 预览珠子和标线，松开在前方8格放珠，遇墙提前停下。移动准星，再按一次锁定出射方向，瞄空取前方32格。第三次点按从珠心发射，随后珠子消散。",
          "effect": "自己的法阵激光和跳光中心线经过珠心0.75格内时转向，已走过的距离计入总射程。法阵激光保留穿墙，三连发瞄珠优先。阿澪额外保留半伤直射分支。潮汐球不折射。",
          "note": "一次只能放一颗，从放置起保留20秒。激光蓄力或照射期间不能手动发射。独立发射不分叉，基础伤害16点，对非玩家24点，射程24格。发射后冷却8秒，超时冷却4秒。"
        },
        "en_us": {
          "title": "Prism Pearl",
          "trigger": "Learn with an Evolution Memory Stone. Equip out of combat. Hold {primary} to preview the pearl and guide line. Release to place it up to 8 blocks ahead. Aim and tap again to lock its direction. Aiming at empty space selects a point 32 blocks ahead. Tap a third time to fire and consume it.",
          "effect": "Your Sigil Laser and Ricochet Light turn within 0.75 blocks of the center, using their remaining range. Sigil Laser still pierces walls. Triple shots prioritize an aimed pearl. Aling retains a straight half-damage branch. Tidal orbs pass unchanged.",
          "note": "Lasts 20s from placement. Wait for laser charging or firing to finish before firing the pearl. Its independent shot stops at walls, never splits and deals 16 damage to players or 24 to mobs over 24 blocks. Cooldown 8s on use or 4s on expiry."
        }
      },
      "media": "4k/prism_pearl",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "ricochet_light",
      "kind": "ACTIVE",
      "node": "",
      "icon": "ricochet_light.png",
      "text": {
        "zh_cn": {
          "title": "跳光",
          "trigger": "用进化忆石学习，脱战装备。按住 {secondary} 预览弹道，移动准星调整反弹和折射路线，松开时发射。只有施法者能看见标线，其他玩家能看见放好的折光珠和发射后的光束。",
          "effect": "穿过敌人，基础伤害10点，对非玩家15点。碰墙按入射角反弹一次，阿澪可反弹两次。只有撞墙后再次经过同一目标才追加半伤，整发最多命中同一目标两次。",
          "note": "总射程32格，冷却3秒。可以先反弹再折射，或先折射再反弹。阿澪的半伤直光继承分叉时的剩余路程和反弹次数，不再分叉。两招均不扣湿润度。"
        },
        "en_us": {
          "title": "Ricochet Light",
          "trigger": "Learn with an Evolution Memory Stone. Equip out of combat. Hold {secondary} to preview the path, adjust your aim, then release to fire. Only you see the guide lines. Others see the placed pearl and the fired rays.",
          "effect": "Pierces foes for 10 base damage or 15 against mobs. Bounces once off solid surfaces, twice as Aling. Each target can take one extra hit at half damage after a wall bounce.",
          "note": "Total range 32 blocks. Cooldown 3s. Bounce before or after refraction. Aling’s straight half-damage branch inherits remaining range and bounces and cannot split again. Neither skill costs moisture."
        }
      },
      "media": "4k/ricochet_light",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "mucus_dodge",
      "kind": "PASSIVE",
      "node": "",
      "icon": "mucus_dodge.png",
      "text": {
        "zh_cn": {
          "title": "皮肤保护膜",
          "trigger": "受到敌方物理攻击时自动判定。",
          "effect": "默认每次符合条件的物理攻击有 20% 概率被完全闪避。",
          "note": "近战和远程物理攻击都可触发。不要把概率闪避当成常驻无敌。"
        },
        "en_us": {
          "title": "Protective mucus",
          "trigger": "An enemy physical attack hits you.",
          "effect": "By default, each eligible physical attack has a 20% chance to miss you completely.",
          "note": "Works on melee and ranged physical hits. The chance is not permanent invulnerability."
        }
      },
      "media": "shared/battle-combat_aling_dodge",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "阿澪受到 10 次近战攻击，闪避 1 次。未闪避时扣 1.5 点生命。默认闪避率为 20%，这组随机结果只说明触发方式。",
        "en_us": "Aling dodged 1 of 10 melee attempts. A landed hit cost 1.5 health. This sample illustrates the ability. The default chance is 20%."
      }
    },
    {
      "id": "fall_immunity",
      "kind": "PASSIVE",
      "node": "",
      "icon": "fall_immunity.png",
      "text": {
        "zh_cn": {
          "title": "坠落保护",
          "trigger": "落地时自动生效。",
          "effect": "免疫坠落造成的伤害。",
          "note": "不保护你免受岩浆、虚空或落点敌人的攻击。"
        },
        "en_us": {
          "title": "Fall protection",
          "trigger": "Land after a fall.",
          "effect": "Take no falling damage.",
          "note": "Lava, the void and enemies at your landing point remain dangerous."
        }
      },
      "media": "shared/p-wet_fall",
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
      "id": "aling_moisture",
      "kind": "TRAIT",
      "node": "",
      "icon": "aling_moisture.png",
      "text": {
        "zh_cn": {
          "title": "湿润消耗与脱水",
          "trigger": "离开水和雨后开始消耗湿润度。",
          "effect": "未使用相关Perk时，阿澪陆地每27刻（1.35秒）消耗3点湿润，普通荧光幼灵为每20刻（1秒）。湿润耗尽后仍每秒受到2点脱水伤害。",
          "note": "回到水中或露天淋雨可停止这项陆地损耗。湿润度接近零时优先找水。"
        },
        "en_us": {
          "title": "Moisture Drain and Dehydration",
          "trigger": "Moisture starts draining once you leave water and rain.",
          "effect": "Without the relevant Perk, Aling drains 3 moisture every 27 ticks (1.35 seconds); ordinary Fluorescent drains it every 20 ticks (1 second). Dehydration still deals 2 damage per second.",
          "note": "Return to water or stand in open rain to stop this land drain. Seek water before the meter reaches zero."
        }
      },
      "media": "shared/p-moisture_compare",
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
      "id": "fire_extinguish",
      "kind": "PASSIVE",
      "node": "",
      "icon": "fire_extinguish.png",
      "text": {
        "zh_cn": {
          "title": "湿润灭火",
          "trigger": "身上着火时，保持至少 10 点湿润度。",
          "effect": "自动消耗 10 点湿润度，将自己身上的火焰熄灭。",
          "note": "先离开火焰方块，避免刚熄灭又被点燃。湿润不足时无法自动灭火。"
        },
        "en_us": {
          "title": "Moisture Extinguish",
          "trigger": "Catch fire while retaining at least 10 moisture.",
          "effect": "Automatically spend 10 moisture to extinguish yourself.",
          "note": "Leave the fire block first to avoid reigniting. Insufficient moisture prevents automatic extinguishing."
        }
      },
      "media": "shared/p-wet_flame",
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
      "id": "aling_health",
      "kind": "PASSIVE",
      "node": "",
      "icon": "aling_health.png",
      "text": {
        "zh_cn": {
          "title": "额外生命上限",
          "trigger": "进入阿澪形态后自动生效。",
          "effect": "在原有美西螈机制之上，阿澪额外获得2点生命上限。",
          "note": "额外的 2 点生命叠加在原有属性上。湿润度变化仍会影响总生命上限。"
        },
        "en_us": {
          "title": "Extra Maximum Health",
          "trigger": "This applies automatically in Aling form.",
          "effect": "Aling gains 2 extra maximum health on top of the inherited axolotl mechanics.",
          "note": "The 2 extra points add to existing attributes. Moisture can still change your final health cap."
        }
      },
      "media": "shared/p-wet_vitals",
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
      "id": "aling_npc_damage",
      "kind": "PASSIVE",
      "node": "",
      "icon": "aling_npc_damage.png",
      "text": {
        "zh_cn": {
          "title": "对非玩家生物的伤害加成",
          "trigger": "攻击未受保护的敌方非玩家生物。",
          "effect": "阿澪自身对敌方非玩家生物的伤害默认乘以1.5。",
          "note": "白名单保护仍生效。这项倍率不适用于玩家，也不会自动套用到所有召唤物的攻击。"
        },
        "en_us": {
          "title": "Damage Against Non-Player Creatures",
          "trigger": "Attack an unprotected hostile non-player target.",
          "effect": "Aling multiplies its own damage against enemy non-player creatures by 1.5 by default.",
          "note": "Friendly protection still applies. The multiplier excludes players and does not automatically extend to every summon’s attacks."
        }
      },
      "media": "shared/battle-combat_aling_damage",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "等木剑攻击冷却回满，再打无甲尸壳。人形造成 4 点伤害，阿澪造成 6 点。对玩家不适用这项倍率。",
        "en_us": "A fully charged wooden sword dealt 4 to an unarmored husk in human form and 6 as Aling. This bonus applies to enemy mobs."
      }
    },
    {
      "id": "projectile_boost",
      "kind": "PASSIVE",
      "node": "",
      "icon": "projectile_boost.png",
      "text": {
        "zh_cn": {
          "title": "投射物催化",
          "trigger": "湿润度足够时，起手施放投射物类法术。",
          "effect": "起手时额外消耗 10 点湿润度，使这次法术投射物的速度和最大射程各提高 50%。",
          "note": "强化时本次崩解增长额外提高 5%。湿润度不足则按普通投射物结算。"
        },
        "en_us": {
          "title": "Projectile catalysis",
          "trigger": "Start a projectile spell with enough moisture.",
          "effect": "Spend an additional 10 moisture at the start of a cast to increase projectile speed and maximum range by 50%.",
          "note": "The enhanced cast adds 5% more disintegration. If moisture is insufficient, the normal projectile is used."
        }
      },
      "media": "shared/spell-wet_projectile",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "一级火球基准速度 16 格/秒、航程 50 格。两种湿润强化形态均为 24 格/秒、75 格。",
        "en_us": "Fireball travelled 50 blocks at 16 blocks/s. Both moisture boosts reached 75 blocks at 24 blocks/s."
      }
    },
    {
      "id": "summon_affinity",
      "kind": "PASSIVE",
      "node": "",
      "icon": "summon_affinity.png",
      "text": {
        "zh_cn": {
          "title": "召唤亲和",
          "trigger": "使用召唤系法术时自动生效。",
          "effect": "召唤系法术的有效等级提高 1 级，最高到该法术的等级上限，最多 5 级。二级召唤月灵因此能召出 2 只。",
          "note": "提升的是召唤效果，不会把其它系法术也一起升级。"
        },
        "en_us": {
          "title": "Summoning affinity",
          "trigger": "Cast a summoning spell.",
          "effect": "Summoning spells gain one effective level, up to the spell’s own cap and at most level 5. A level 2 Summon Lunar Spirit therefore calls two spirits.",
          "note": "This improves summoning effects, not every spell element."
        }
      },
      "media": "shared/spell-moon_summons",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "二级卷轴在人形召唤 1 只月灵，荧光幼灵与阿澪各召唤 2 只。两者支付 42 后，月灵存活时崩解降至 38。",
        "en_us": "The level II scroll summoned one spirit for the human and two each for Fluorescent and Aling. Their collapse fell from 42 to 38 with spirits alive."
      }
    },
    {
      "id": "symbiosis",
      "kind": "PASSIVE",
      "node": "",
      "icon": "symbiosis.png",
      "text": {
        "zh_cn": {
          "title": "月灵共生",
          "trigger": "装备法术书，并维持自己召唤的月灵存活。",
          "effect": "停止施法时，每只存活的自有月灵每 2 秒额外降低 1 点崩解度，最多计算 3 只。",
          "note": "正在施法时不会靠共生抵消起手消耗。保护好月灵。"
        },
        "en_us": {
          "title": "Lunar-spirit symbiosis",
          "trigger": "Equip your spellbook and keep your summoned lunar spirits alive.",
          "effect": "While you are not casting, each of your living lunar spirits removes 1 extra disintegration every 2 s. Up to three spirits count.",
          "note": "This recovery pauses while casting. Keep your spirits safe."
        }
      },
      "media": "shared/spell-moon_summons",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "二级卷轴在人形召唤 1 只月灵，荧光幼灵与阿澪各召唤 2 只。两者支付 42 后，月灵存活时崩解降至 38。",
        "en_us": "The level II scroll summoned one spirit for the human and two each for Fluorescent and Aling. Their collapse fell from 42 to 38 with spirits alive."
      }
    }
  ]
};
