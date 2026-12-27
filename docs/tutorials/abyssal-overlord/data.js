window.SSCA_TUTORIAL = {
  "form": "ssc_addon:axolotl_abyssal_overlord",
  "article": "sp_forms/sp_axolotl",
  "title": {
    "zh_cn": "深渊霸主",
    "en_us": "Abyssal Overlord"
  },
  "lessons": [
    {
      "id": "vortex",
      "kind": "ACTIVE",
      "node": "",
      "icon": "vortex.png",
      "text": {
        "zh_cn": {
          "title": "涡流冲击",
          "trigger": "按 {primary} 开始蓄力，再按一次提前释放，最长蓄力 4 秒后自动释放。",
          "effect": "蓄力时牵引附近的敌人，释放时在身边造成范围伤害并击退。满蓄力基础伤害为 16 点。",
          "note": "默认每半秒消耗 8 点湿润度，累计最多 60 点。释放后冷却 15 秒。免疫牵引的目标仍可能受伤。"
        },
        "en_us": {
          "title": "Vortex impact",
          "trigger": "Press {primary} to charge. Press again to release early or hold the charge for the full 4 s to release automatically.",
          "effect": "Pull nearby enemies toward you while charging. Release to damage and knock back enemies around you. A full charge deals 16 base damage.",
          "note": "Spend 8 moisture every 0.5 s by default, up to 60 total. Cooldown starts on release and lasts 15 s. Targets immune to the pull may still take damage."
        }
      },
      "media": "4k/vortex",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "vortex_protection",
      "kind": "PASSIVE",
      "node": "",
      "icon": "vortex_protection.png",
      "text": {
        "zh_cn": {
          "title": "涡流期间的防护",
          "trigger": "开始为涡流冲击蓄力时自动生效。",
          "effect": "蓄力期间受到的伤害降低 50%，同时自身移动速度降低。",
          "note": "被涡流吸附的敌方非玩家生物暂时无法对你造成攻击伤害。这项保护不等于对所有来源完全免疫。"
        },
        "en_us": {
          "title": "Vortex Protection",
          "trigger": "Protection starts when you begin charging Vortex Impact.",
          "effect": "Take 50% less damage while charging, at the cost of slower movement.",
          "note": "Enemy non-player creatures caught by the pull cannot damage you with their attacks. Other damage sources are not fully negated."
        }
      },
      "media": "4k/vortex",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "play_dead",
      "kind": "ACTIVE",
      "node": "",
      "icon": "play_dead.png",
      "text": {
        "zh_cn": {
          "title": "假死",
          "trigger": "不潜行时按 {secondary}。再按一次提前结束。",
          "effect": "最多假死 6 秒，摆脱附近怪物的仇恨，受到的伤害降低 60%。不戴活性珊瑚项链时，每半秒恢复 2.5 点生命。",
          "note": "使用其他技能前要先结束假死。假死会打断涡流并触发其完整冷却。完整假死的冷却从启动起算 31 秒，提前结束后剩余 25 秒。"
        },
        "en_us": {
          "title": "Play dead",
          "trigger": "Press {secondary} without sneaking; press again to end.",
          "effect": "Play dead for up to 6 s, clear nearby mob aggression and take 60% less damage. Without an Active Coral Necklace, recover 2.5 health every 0.5 s.",
          "note": "End Playing Dead before using other skills. It interrupts Vortex and triggers its full cooldown. A full use has a 31 s cooldown from activation. Ending early leaves 25 s."
        }
      },
      "media": "4k/play_dead",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "tide_guard",
      "kind": "ACTIVE",
      "node": "",
      "icon": "tide_guard.png",
      "text": {
        "zh_cn": {
          "title": "护潮",
          "trigger": "用月髓忆环学习，脱战装备。点按 {primary} 举盾或收盾。盾面宽3格、高2格，跟随准星转动，最长持续5秒。",
          "effect": "拦截穿过正面的敌方近战和飞行物。爆心或范围技能落点到受击者之间穿过盾面时减伤80%，同一波只扣费一次。侧后方、盾内及没有明确方向的攻击可绕过水盾。",
          "note": "举盾期间不能普攻或使用物品。成功发动其他技能会先收盾。举盾会打断涡流并使其进入完整冷却。水流魔力效率使维持费用降至每秒3点，每次拦截5点。低于一次拦截费用时收盾。"
        },
        "en_us": {
          "title": "Tide Guard",
          "trigger": "Learn with a Moonmarrow Memory Ring. Equip out of combat. Tap {primary} to raise or lower a 3 by 2 block shield that follows your aim for up to 5s.",
          "effect": "Stops enemy strikes and projectiles crossing the front. Area effects lose 80% damage when the line from their origin crosses the shield. A single blast costs one block. Attacks from behind, inside or without a clear origin bypass it.",
          "note": "Raising the shield cancels Vortex Impact with its full cooldown. Attacks and item use are locked until you lower it or activate another skill. Water Magic Efficiency lowers costs to 3 per second and 5 per block. The shield drops below one block of moisture."
        }
      },
      "media": "4k/tide_guard",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "ebb_tide",
      "kind": "ACTIVE",
      "node": "",
      "icon": "ebb_tide.png",
      "text": {
        "zh_cn": {
          "title": "退潮",
          "trigger": "用月髓忆环学习，脱战装备。点按 {secondary} 从当前位置掀起环形浪潮。可在陆地和水下施放。",
          "effect": "浪头高3格，1秒扩至半径6格，每个敌人只命中一次。造成6点伤害、缓慢Ⅱ 2秒，并向外推约4格。击退抗性会削弱推力，凋灵和末影龙不会被推动。",
          "note": "浪潮不穿墙，跳过白名单友方，不放置水方块。消耗45点湿润度，水流魔力效率降至27点。浪散后冷却10秒。"
        },
        "en_us": {
          "title": "Ebb Tide",
          "trigger": "Learn with a Moonmarrow Memory Ring. Equip out of combat. Tap {secondary} to send a wave out from your position on land or underwater.",
          "effect": "A 3-block-high wave expands to a 6-block radius in 1s. Each foe takes 6 damage and Slowness II for 2s once. Knockback resistance reduces the 4-block push. Withers and the Ender Dragon cannot be pushed.",
          "note": "The wave respects walls and allies and places no water. Costs 45 moisture, or 27 with Water Magic Efficiency. The 10s cooldown starts when the wave ends."
        }
      },
      "media": "4k/ebb_tide",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "water_burst",
      "kind": "ACTIVE",
      "node": "",
      "icon": "water_burst.png",
      "text": {
        "zh_cn": {
          "title": "水爆跳跃",
          "trigger": "站在地面，按住 {sneak} 再按 {secondary}。",
          "effect": "用水爆把自己弹起，快速改变高度和位置。普通水爆默认消耗 20 点湿润度，冷却 3 秒。",
          "note": "站在地面时，潜行加副技能键始终触发水爆或喷泉腰带，任何配装均可使用。"
        },
        "en_us": {
          "title": "Water burst",
          "trigger": "On the ground, hold {sneak} and press {secondary}.",
          "effect": "Launch yourself upward with a water burst. A normal burst costs 20 moisture and has a 3 s cooldown by default.",
          "note": "Sneak on the ground and press the secondary key for Water Burst or the Fountain Belt with any loadout."
        }
      },
      "media": "4k/water_burst",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "spear_craft",
      "kind": "ACTIVE",
      "node": "",
      "icon": "spear_craft.png",
      "text": {
        "zh_cn": {
          "title": "凝聚水矛",
          "trigger": "主手留空、副手持箭，对空按 {use}。对着箱子、村民等可交互目标时会优先交互。",
          "effect": "消耗 1 支普通箭和 15 点湿润度制作一根水矛。水矛消失后等 3.5 秒才能再制作。",
          "note": "背包里已有水矛或正举起护潮水盾时无法制作。制作完成后再使用水矛攻击。"
        },
        "en_us": {
          "title": "Create a water spear",
          "trigger": "Leave your main hand empty, hold arrows in your offhand and press {use} while aiming into the air. Aiming at a chest or villager lets you interact with it first.",
          "effect": "Spend one ordinary arrow and 15 moisture to craft a spear. Wait 3.5 s after losing it before making another.",
          "note": "You cannot craft another while carrying a spear or holding up the water shield. Use the completed spear to attack."
        }
      },
      "media": "4k/spear_craft",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "rain_wetness",
      "kind": "PASSIVE",
      "node": "",
      "icon": "rain_wetness.png",
      "text": {
        "zh_cn": {
          "title": "雨润",
          "trigger": "站在能直接淋到雨的露天位置。",
          "effect": "即使在陆地上，也会在雨中恢复湿润度。",
          "note": "屋顶遮挡会阻止这项恢复。观察湿润度条，确认雨水正在补充资源。"
        },
        "en_us": {
          "title": "Rain Hydration",
          "trigger": "Stand outdoors where rain reaches you.",
          "effect": "Recover moisture in rain, even while on land.",
          "note": "A roof blocks this recovery. Watch your moisture meter to confirm the refill."
        }
      },
      "media": "shared/p-abyss_rain",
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
      "id": "natural_regen",
      "kind": "PASSIVE",
      "node": "",
      "icon": "natural_regen.png",
      "text": {
        "zh_cn": {
          "title": "快速代谢",
          "trigger": "生命值低于上限时自动恢复。",
          "effect": "每2秒额外固定恢复0.75点生命。",
          "note": "这项额外恢复不依赖饱食度提供的自然回血，最多回到生命上限。"
        },
        "en_us": {
          "title": "Rapid Metabolism",
          "trigger": "This passive works while you are below maximum health.",
          "effect": "Recover an extra 0.75 health every 2 seconds.",
          "note": "This extra healing works independently of hunger-based regeneration and stops at maximum health."
        }
      },
      "media": "shared/p-abyss_regen",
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
      "id": "water_healing",
      "kind": "PASSIVE",
      "node": "",
      "icon": "water_healing.png",
      "text": {
        "zh_cn": {
          "title": "湿润催化治疗",
          "trigger": "施放月华治愈，恢复自己的生命。",
          "effect": "额外消耗10点湿润度，使本次法术治疗量提高50%。",
          "note": "湿润度不足时按普通治疗结算。法术的即时治疗与形态持续恢复分别计算。"
        },
        "en_us": {
          "title": "Moisture-catalyzed healing",
          "trigger": "Cast Lunar Mend to restore your own health.",
          "effect": "Spend 10 extra moisture to increase this spell's healing by 50%.",
          "note": "Without enough moisture, the ordinary heal applies. The spell’s immediate healing and the form’s passive regeneration are separate."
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
    },
    {
      "id": "tidal_cost",
      "kind": "PASSIVE",
      "node": "",
      "icon": "tidal_cost.png",
      "text": {
        "zh_cn": {
          "title": "潮汐施法",
          "trigger": "在水中或雨中使用装备的法术书。",
          "effect": "接触水或淋雨时，书内法术费用乘以 0.85。寒霜系的形态亲和还会把冷却乘以 0.95。",
          "note": "离开水雨后不再享有潮汐减耗。仍需遵守正常施法规则。"
        },
        "en_us": {
          "title": "Tidal casting",
          "trigger": "Use an equipped spellbook in water or rain.",
          "effect": "In water or rain, spellbook costs are multiplied by 0.85. Frost affinity also multiplies frost cooldowns by 0.95.",
          "note": "The water discount ends when dry. Normal casting rules still apply."
        }
      },
      "media": "shared/p-tidal_book",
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
