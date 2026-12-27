window.SSCA_TUTORIAL = {
  "form": "ssc_addon:ocelot_upgrade",
  "article": "sp_forms/upgrade_ocelot",
  "title": {
    "zh_cn": "进化豹猫",
    "en_us": "Evolved Ocelot"
  },
  "lessons": [
    {
      "id": "ocelot_stride",
      "kind": "PASSIVE",
      "node": "ocelot_stride",
      "icon": "ocelot_stride.png",
      "text": {
        "zh_cn": {
          "title": "轻身",
          "trigger": "按住{sneak}跑向一格高的台阶，再按{jump}试跳。",
          "effect": "潜行时能跨上更高的台阶。跳跃力提高25%。",
          "note": "树下起跳前，先看看头顶有没有树枝。"
        },
        "en_us": {
          "title": "Light Step",
          "trigger": "Hold {sneak} and run up to a block, then try {jump}.",
          "effect": "Step higher while sneaking. Jump strength increases by 25%.",
          "note": "Check the branches above before you jump."
        }
      },
      "media": "4k/ocelot_stride",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "evolution_exp",
      "kind": "TRAIT",
      "node": "",
      "icon": "evolution_exp.png",
      "text": {
        "zh_cn": {
          "title": "经验与进化点",
          "trigger": "在进化页面经验条旁的「自定义」处填写原版经验点数，再点「+」投入。点「最多」可一次投入当前可用量。",
          "effect": "每投入2点原版经验折算1点进化经验，零头可累计。各路线在5、10、15、20、30、40级各得1点。使魔在45级再得1点。雪狐、树妖、蝙蝠、豹猫、胡狼、蜘蛛和梅花鹿在25级与45级各多得1点。",
          "note": "进化等级上限为50级。50级再得1点，专用于选择终阶。树妖的终阶尚未开放，这一点会保留。"
        },
        "en_us": {
          "title": "Experience and evolution points",
          "trigger": "Enter Minecraft XP in the Custom field beside the evolution XP bar and click + to invest. Click Max to invest the full available amount.",
          "effect": "Every two Minecraft XP grant one evolution XP. Odd points carry over. All paths award a point at levels 5, 10, 15, 20, 30 and 40. Familiar earns another at 45. Snow Fox, Bough, Bat, Ocelot, Jackal, Spider and Sika Deer earn extra points at 25 and 45.",
          "note": "Evolution caps at level 50. The last point at level 50 is for choosing a final form. Bough keeps this point in reserve until its final forms open."
        }
      },
      "media": "shared/invest",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "evolution",
      "kind": "TRAIT",
      "node": "",
      "icon": "evolution.png",
      "text": {
        "zh_cn": {
          "title": "通过加点成长",
          "trigger": "打开幻形者之书中的 SSCA 加点页。",
          "effect": "沿连线逐项投入进化点。两条线汇入同一节点时，先把两边的前置能力都学会。",
          "note": "未解锁的技能不会响应。点击节点即可查看前置能力。"
        },
        "en_us": {
          "title": "Grow through evolution",
          "trigger": "Open the SSCA evolution page in your codex.",
          "effect": "Spend points along the connecting lines. When two lines meet, learn both prerequisites to unlock the next talent.",
          "note": "Locked skills do not respond. Select a node to see its prerequisites."
        }
      },
      "media": "shared/evolve-ocelot",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "ocelot_base",
      "kind": "TRAIT",
      "node": "ocelot_base",
      "icon": "ocelot_base.png",
      "text": {
        "zh_cn": {
          "title": "狩猎姿态",
          "trigger": "在干地上按住{sneak}潜行，保持至少6点饥饿值。",
          "effect": "你会伏低快跑。跳起时撞上生物可造成7点伤害。你有14点基础生命，不受摔落伤害。",
          "note": "SSC 主动技能6切换边缘保护。只穿头盔，准备生肉。"
        },
        "en_us": {
          "title": "Hunting Stance",
          "trigger": "Hold {sneak} on dry land with at least 6 food points.",
          "effect": "Run low. Colliding with a creature during a crouch jump can deal 7 damage. You start with 14 health and take no fall damage.",
          "note": "SSC active skill 6 toggles ledge protection. Pack raw meat and wear a helmet."
        }
      },
      "media": "shared/field-t4_low",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "先伏低身体再加速。跟拍时看位移读数，约 1 秒内前进了 10 格。",
        "en_us": "Watch the low stance before the run. The travel counter shows about 10 blocks covered in just over a second."
      }
    },
    {
      "id": "ocelot_silent",
      "kind": "PASSIVE",
      "node": "ocelot_silent",
      "icon": "ocelot_silent.png",
      "text": {
        "zh_cn": {
          "title": "软垫",
          "trigger": "从幽匿感测体旁走过。",
          "effect": "走路不发出脚步声，也不产生脚步振动。",
          "note": "开箱、挖掘等动作仍可能引发振动。"
        },
        "en_us": {
          "title": "Soft Paws",
          "trigger": "Walk past a sculk sensor.",
          "effect": "Walking makes no footstep sound or step vibrations.",
          "note": "Opening a chest or mining can still cause vibrations."
        }
      },
      "media": "shared/field-pairs_sensor",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "同走 6.26 格，旁边感测体的信号峰值在人形时为 8，变作进化豹猫后为 0。",
        "en_us": "Both walked 6.26 blocks past the sensor. Its peak signal was 8 for the human and 0 for the Evolved Ocelot."
      }
    },
    {
      "id": "ocelot_leap",
      "kind": "PASSIVE",
      "node": "ocelot_leap",
      "icon": "ocelot_leap.png",
      "text": {
        "zh_cn": {
          "title": "越涧",
          "trigger": "在干燥地面按住{sneak}，朝落脚处按{jump}。",
          "effect": "沿视线向前远跃。",
          "note": "饥饿值降到6点以下时，先补充食物。"
        },
        "en_us": {
          "title": "Long Leap",
          "trigger": "Hold {sneak} on dry land, look at the landing spot and press {jump}.",
          "effect": "Leap in the direction you face.",
          "note": "Eat first if you have fewer than 6 food points."
        }
      },
      "media": "4k/ocelot_stride",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "ocelot_climb",
      "kind": "PASSIVE",
      "node": "ocelot_climb",
      "icon": "ocelot_climb.png",
      "text": {
        "zh_cn": {
          "title": "攀壁",
          "trigger": "朝墙面移动，持续贴住墙面。",
          "effect": "可以顺着墙向上攀爬。",
          "note": "上到树顶后，找一处平地留下归林印。"
        },
        "en_us": {
          "title": "Wall Climb",
          "trigger": "Move into a wall and keep pressing forward.",
          "effect": "Climb up the surface.",
          "note": "Find solid ground in the canopy for your Return Mark."
        }
      },
      "media": "shared/field-t9_wall",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "持续向墙面移动，没有按跳跃键。高度从 0 升至 5 格。",
        "en_us": "Moving into the wall without pressing Jump took the height reading from 0 to 5 blocks."
      }
    },
    {
      "id": "ocelot_hiss",
      "kind": "PASSIVE",
      "node": "ocelot_hiss",
      "icon": "ocelot_hiss.png",
      "text": {
        "zh_cn": {
          "title": "威吓",
          "trigger": "接近苦力怕，或等幻翼俯冲。",
          "effect": "苦力怕会避开你，嘶声能吓退幻翼。",
          "note": "保持距离，已经引燃的苦力怕仍然危险。"
        },
        "en_us": {
          "title": "Hiss",
          "trigger": "Approach a creeper or wait for a phantom to dive.",
          "effect": "Creepers avoid you. Your hiss deters phantoms.",
          "note": "Keep your distance from an ignited creeper."
        }
      },
      "media": "shared/field-t4_hiss",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "苦力怕从 3 格外退到约 10.7 格外，全程没有锁定玩家。",
        "en_us": "The creeper backed away from 3 to about 10.7 blocks without targeting the player."
      }
    },
    {
      "id": "ocelot_return",
      "kind": "ACTIVE",
      "node": "ocelot_return",
      "icon": "ocelot_return.png",
      "text": {
        "zh_cn": {
          "title": "归林印",
          "trigger": "在安全地面使用副技能（{secondary}）留印，再次使用返回。",
          "effect": "印记持续6秒，半径32格内可穿墙返回。返回或到期后冷却10秒。",
          "note": "穿墙返回不会穿透领域屏障。超出范围或落点危险时会保留印记，可在到期前重试。"
        },
        "en_us": {
          "title": "Return Mark",
          "trigger": "Use your secondary skill ({secondary}) on safe ground. Use it again to return.",
          "effect": "The mark lasts 6 seconds. Return through walls from up to 32 blocks away. Cooldown 10 seconds after return or expiry.",
          "note": "Domain barriers still block teleportation. If the landing is unsafe or out of range, try again before the mark fades."
        }
      },
      "media": "4k/ocelot_return",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "ocelot_sweep",
      "kind": "PASSIVE",
      "node": "ocelot_sweep",
      "icon": "ocelot_sweep.png",
      "text": {
        "zh_cn": {
          "title": "钩爪",
          "trigger": "主手留空，等攻击冷却恢复，跳起后在下落时按{attack}打出暴击。",
          "effect": "暴击造成伤害后，只有被击中的目标获得1秒缓慢 I。",
          "note": "手持物品攻击或施放截风爪都不会触发钩爪。"
        },
        "en_us": {
          "title": "Hooked Claw",
          "trigger": "Empty your main hand and let your attack recharge. Jump and press {attack} on the way down to land a critical hit.",
          "effect": "If the hit deals damage, only the target you struck gets Slowness I for 1 second.",
          "note": "Attacking with an item in your main hand or using Crosswind Claw never triggers Hooked Claw."
        }
      },
      "media": "4k/ocelot_sweep",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "ocelot_crosswind",
      "kind": "ACTIVE",
      "node": "ocelot_crosswind",
      "icon": "ocelot_crosswind.png",
      "text": {
        "zh_cn": {
          "title": "截风爪",
          "trigger": "朝目标使用主技能（{primary}）。",
          "effect": "前方4格、100°内的目标受到9点伤害。冷却6秒。",
          "note": "先用副技能（{secondary}）留印，拉开2至32格，再回头挥爪。"
        },
        "en_us": {
          "title": "Crosswind Claw",
          "trigger": "Face your prey and use your primary skill ({primary}).",
          "effect": "Deal 9 damage in a 100° cone reaching 4 blocks. Cooldown 6 seconds.",
          "note": "Leave a mark with your secondary skill ({secondary}), move 2–32 blocks away and turn to strike."
        }
      },
      "media": "4k/ocelot_crosswind",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "ocelot_line",
      "kind": "ACTIVE",
      "node": "ocelot_crosswind",
      "icon": "ocelot_line.png",
      "text": {
        "zh_cn": {
          "title": "夹击",
          "trigger": "用{secondary}留印，走到印记6格外，让敌人站在你和印记之间，回头按{primary}。",
          "effect": "印记与自己之间没有遮挡时，沿线1.25格内也造成9点伤害。与正面爪击重叠时，一次造成15点伤害。",
          "note": "挥爪不会消耗印记。距离印记须在2至32格之间。"
        },
        "en_us": {
          "title": "Pincer Strike",
          "trigger": "Mark with {secondary}. Move 6 blocks away, keeping the enemy between you and the mark. Turn and press {primary}.",
          "effect": "The unobstructed line to your mark also deals 9 damage within 1.25 blocks. Targets caught in both strikes take a single 15-damage hit.",
          "note": "Stand 2–32 blocks from your mark. The attack leaves it available for your return."
        }
      },
      "media": "4k/ocelot_line",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "evolution_branches",
      "kind": "TRAIT",
      "node": "",
      "icon": "evolution_branches.png",
      "text": {
        "zh_cn": {
          "title": "最终进化分支",
          "trigger": "达到进化50级，并解锁本路线全部主干能力。",
          "effect": "50级获得最后1点。点完主干后，用它确认一个最终形态，另一条分支随即锁定。",
          "note": "选定后还需使用对应道具才会变身。月髓十字环要在诅咒之月夜使用，进化石不受月相限制。"
        },
        "en_us": {
          "title": "Final evolution branches",
          "trigger": "Reach evolution level 50 and unlock all main-route abilities.",
          "effect": "Level 50 grants the last point. Finish the main talents and spend that point on one final form. This locks the other branch.",
          "note": "Use the item for your chosen branch to transform. A Moon Essence Cross requires a cursed moon night. An Evolution Stone works in any moon phase."
        }
      },
      "media": "shared/evolve-ocelot",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "ocelot_final",
      "kind": "TRAIT",
      "node": "",
      "icon": "ocelot_final.png",
      "text": {
        "zh_cn": {
          "title": "豹猫的两条归途",
          "trigger": "确认终阶后，手持对应道具按住{use}。",
          "effect": "风灵需要在诅咒之月夜使用月髓十字环。朔望需要使用进化石。",
          "note": "选定风灵后，在错误时段使用也会消耗十字环。终阶有各自的技能。"
        },
        "en_us": {
          "title": "Final Forms",
          "trigger": "Once you choose your final form, hold {use} with its item.",
          "effect": "For Wind Spirit, use a Moon Essence Cross on a cursed moon night. For Nova, use an Evolution Stone.",
          "note": "After choosing Wind Spirit, using the cross at the wrong time still consumes it. Each final form has its own skills."
        }
      },
      "media": "shared/evolve-ocelot",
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
