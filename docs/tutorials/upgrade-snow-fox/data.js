window.SSCA_TUTORIAL = {
  "form": "ssc_addon:snow_fox_upgrade",
  "article": "sp_forms/upgrade_snow_fox",
  "title": {
    "zh_cn": "进化雪狐",
    "en_us": "Evolved Snow Fox"
  },
  "lessons": [
    {
      "id": "running_jumps",
      "kind": "PASSIVE",
      "node": "running_jumps",
      "icon": "running_jumps.png",
      "text": {
        "zh_cn": {
          "title": "疾跑三段跳",
          "trigger": "保持{sprint}，每次落地都按{jump}。",
          "effect": "疾跑中连续从地面起跳三次，逐次跳得更高。",
          "note": "中途不要停步。"
        },
        "en_us": {
          "title": "Running Triple Jump",
          "trigger": "Hold {sprint} and press {jump} on each landing.",
          "effect": "Chain three ground jumps while sprinting to gain height.",
          "note": "Keep moving between jumps."
        }
      },
      "media": "4k/running_jumps",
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
      "media": "shared/evolve-snow_fox",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "snow_fox_base",
      "kind": "PASSIVE",
      "node": "snow_fox_base",
      "icon": "snow_fox_base.png",
      "text": {
        "zh_cn": {
          "title": "进化雪狐",
          "trigger": "走过细雪，饥饿时吃甜浆果。",
          "effect": "你能踏过细雪，从甜浆果里吃得更饱。厚毛容易着火，出门记得带水瓶。",
          "note": "不能穿护腿和靴子。"
        },
        "en_us": {
          "title": "Evolved Snow Fox",
          "trigger": "Walk across powder snow and eat sweet berries when hungry.",
          "effect": "Walk over powder snow and get more nourishment from sweet berries. Your thick coat catches fire easily. Carry a water bottle.",
          "note": "You cannot wear leggings or boots."
        }
      },
      "media": "shared/field-t2_powder",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "踩过细雪后吃下甜浆果，饥饿值从 6 升到 14。",
        "en_us": "After crossing powder snow, sweet berries took the hunger bar from 6 to 14."
      }
    },
    {
      "id": "air_control",
      "kind": "PASSIVE",
      "node": "air_control",
      "icon": "air_control.png",
      "text": {
        "zh_cn": {
          "title": "空中调姿",
          "trigger": "起跳后按左右移动键。",
          "effect": "恢复空中横移能力和较慢的下落速度。",
          "note": "在落地前调整方向。"
        },
        "en_us": {
          "title": "Air Control",
          "trigger": "Strafe after jumping.",
          "effect": "Steer in midair and descend more slowly.",
          "note": "Adjust your course before landing."
        }
      },
      "media": "4k/running_jumps",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "snowball_throw",
      "kind": "PASSIVE",
      "node": "snowball_throw",
      "icon": "snowball_throw.png",
      "text": {
        "zh_cn": {
          "title": "雪球投掷",
          "trigger": "拿起雪球对准目标，按{use}。",
          "effect": "强化投掷的雪球，可用瓶装暴雪发射雪球。",
          "note": "对准近处目标练习。"
        },
        "en_us": {
          "title": "Snowball Throw",
          "trigger": "Aim a snowball and press {use}.",
          "effect": "Empower snowball projectiles and use Bottled Snowfall.",
          "note": "Start with a nearby target."
        }
      },
      "media": "4k/snowball_freeze",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "ground_rebound",
      "kind": "ACTIVE",
      "node": "ground_rebound",
      "icon": "ground_rebound.png",
      "text": {
        "zh_cn": {
          "title": "借地反弹",
          "trigger": "下落时瞄准脚下方块顶面，按{use}。",
          "effect": "下落时对方块顶面按使用键弹起，并恢复摔落保护。",
          "note": "先在低处掌握时机。"
        },
        "en_us": {
          "title": "Ground Rebound",
          "trigger": "Look at the top of a block while falling and press {use}.",
          "effect": "Use the top of a block while falling to rebound. Restores fall protection.",
          "note": "Practice from a low ledge."
        }
      },
      "media": "4k/ground_rebound",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "falling_strike",
      "kind": "PASSIVE",
      "node": "falling_strike",
      "icon": "falling_strike.png",
      "text": {
        "zh_cn": {
          "title": "下落重击",
          "trigger": "落地前按{attack}打出近战暴击。",
          "effect": "普通下落近战暴击随下落距离强化。",
          "note": "注意和俯冲技能区分。"
        },
        "en_us": {
          "title": "Falling Strike",
          "trigger": "Press {attack} for a critical hit just before landing.",
          "effect": "Falling melee critical hits scale with fall distance.",
          "note": "This is a normal melee hit."
        }
      },
      "media": "4k/falling_strike",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "snowball_freeze",
      "kind": "PASSIVE",
      "node": "snowball_freeze",
      "icon": "snowball_freeze.png",
      "text": {
        "zh_cn": {
          "title": "雪球凝冰",
          "trigger": "向水面或岩浆面投出雪球。",
          "effect": "投出的雪球能冻结水、凝固岩浆。",
          "note": "先确认落脚处再跳。"
        },
        "en_us": {
          "title": "Freezing Snowballs",
          "trigger": "Throw a snowball at water or lava.",
          "effect": "Snowball projectiles freeze water and solidify lava.",
          "note": "Check your footing before jumping."
        }
      },
      "media": "4k/snowball_freeze",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "super_dive",
      "kind": "ACTIVE",
      "node": "super_dive",
      "icon": "super_dive.png",
      "text": {
        "zh_cn": {
          "title": "超级雪狐俯冲",
          "trigger": "跳到目标上方，在空中按{primary}。",
          "effect": "在空中凝霜0.5秒后垂直下砸。2格冲击波造成8点伤害，冰刺在1秒内推进到6格，造成6点伤害。冷却10秒。",
          "note": "先对准落点，落地后开始冷却。"
        },
        "en_us": {
          "title": "super foxdive",
          "trigger": "Jump above the target and press {primary} in midair.",
          "effect": "Charge in midair for 0.5 seconds, then slam down. A 2-block shockwave deals 8 damage; spikes spread 6 blocks in one second for 6 damage. Cooldown: 10 seconds.",
          "note": "Line up first. Cooldown starts on landing."
        }
      },
      "media": "4k/super_dive",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "rolling_charge",
      "kind": "ACTIVE",
      "node": "rolling_charge",
      "icon": "rolling_charge.png",
      "text": {
        "zh_cn": {
          "title": "滚动出击",
          "trigger": "留出至少1.5格宽的空间，按{secondary}，用移动键转向。",
          "effect": "化为可操控的雪球，初始质量10，上限50，最多宽5格。受击消耗质量，低于0时破壳。撞敌或撞墙在3格内造成6至18点伤害。再次使用可解除。冷却12秒。",
          "note": "每滚7格增加10质量，主动取消不会爆炸。"
        },
        "en_us": {
          "title": "Rolling Charge",
          "trigger": "Leave 1.5 blocks of space, press {secondary} and steer with movement keys.",
          "effect": "Steer a growing snowball. Begin with 10 mass and grow to 50. Incoming damage consumes mass. Crash to deal 6–18 damage in 3 blocks, or press again to exit. Cooldown: 12 seconds.",
          "note": "Gain 10 mass per 7 blocks. Cancelling does not cause an impact."
        }
      },
      "media": "4k/rolling_charge",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "alternate": "4k/roll_player",
      "angle": "self"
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
      "media": "shared/evolve-snow_fox",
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
