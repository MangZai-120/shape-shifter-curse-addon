window.SSCA_TUTORIAL = {
  "form": "ssc_addon:bat_upgrade",
  "article": "sp_forms/upgrade_bat",
  "title": {
    "zh_cn": "进化蝙蝠",
    "en_us": "Evolved Bat"
  },
  "lessons": [
    {
      "id": "bat_base",
      "kind": "TRAIT",
      "node": "bat_base",
      "icon": "bat_base.png",
      "text": {
        "zh_cn": {
          "title": "初学飞行",
          "trigger": "离地后在下落时按{jump}展开双翼。",
          "effect": "你能滑翔、缓降和在水外夜视。徒手就能快速采矿。",
          "note": "久晒会降低10点生命上限。带些素食，避开直射的阳光。"
        },
        "en_us": {
          "title": "First Flight",
          "trigger": "Press {jump} while falling to spread your wings.",
          "effect": "Glide, fall slowly and see in dim light outside water. Mine quickly with bare claws.",
          "note": "Prolonged sunlight costs 10 maximum health. Pack plant food and travel in shade."
        }
      },
      "media": "4k/bat_takeoff",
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
      "media": "shared/evolve-bat",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "bat_takeoff",
      "kind": "PASSIVE",
      "node": "bat_takeoff",
      "icon": "bat_takeoff.png",
      "text": {
        "zh_cn": {
          "title": "振翼起跳",
          "trigger": "按住{sprint}助跑，再按{jump}起跳。",
          "effect": "跳跃更高，疾跑起跳还会向前推进。",
          "note": "从宽阔的岩台试跳，先留出头顶空间。"
        },
        "en_us": {
          "title": "Wingbeat",
          "trigger": "Use {sprint} for a running start and press {jump}.",
          "effect": "Jump higher and gain forward momentum when sprinting.",
          "note": "Try a wide ledge with plenty of headroom."
        }
      },
      "media": "4k/bat_takeoff",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "bat_forage",
      "kind": "PASSIVE",
      "node": "bat_forage",
      "icon": "bat_forage.png",
      "text": {
        "zh_cn": {
          "title": "甘果",
          "trigger": "手持甜浆果或发光浆果，按住{use}吃完。",
          "effect": "额外恢复2点生命。",
          "note": "在饥饿时食用，留一些浆果带进洞里。"
        },
        "en_us": {
          "title": "Sweet Pulp",
          "trigger": "Hold {use} to finish eating sweet berries or glow berries.",
          "effect": "Restore 2 extra health.",
          "note": "Eat when hungry. Save a few berries for the caves."
        }
      },
      "media": "shared/field-t4_berries",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "吃完甜浆果，生命从 4 升到 6，饥饿值从 9 升到 13。",
        "en_us": "Sweet berries took health from 4 to 6 and food from 9 to 13."
      }
    },
    {
      "id": "bat_glide",
      "kind": "PASSIVE",
      "node": "bat_glide",
      "icon": "bat_glide.png",
      "text": {
        "zh_cn": {
          "title": "顺风",
          "trigger": "跳起后继续按住{sprint}，面向要去的平台。",
          "effect": "未展开滑翔时，在空中疾跑会向前加速。",
          "note": "入水后停止加速。跨过短沟时不必展开滑翔。"
        },
        "en_us": {
          "title": "Tailwind",
          "trigger": "Keep holding {sprint} in the air and face the next ledge.",
          "effect": "Sprinting in midair accelerates you forward before you start gliding.",
          "note": "Water stops the boost. Cross narrow gaps without opening your wings."
        }
      },
      "media": "4k/bat_takeoff",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "bat_claws",
      "kind": "PASSIVE",
      "node": "bat_claws",
      "icon": "bat_claws.png",
      "text": {
        "zh_cn": {
          "title": "凿岩爪",
          "trigger": "主手拿金刚石握爪，按{attack}挖掘或攻击。",
          "effect": "挖掘速度提高，伤害增加4点。",
          "note": "拿着握爪也能使用悬栖。"
        },
        "en_us": {
          "title": "Ore Claw",
          "trigger": "Hold a Diamond Mining Claw in your main hand and use {attack} to mine or strike.",
          "effect": "Mine faster and deal 4 more damage.",
          "note": "You can still roost while holding the claw."
        }
      },
      "media": "shared/field-t4_claw",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "夜间空手打出 7 点，换金刚石握爪打出 9 点。两击分别计数。右侧伤害读数包含命中加成。",
        "en_us": "At night an empty hand dealt 7, then the Diamond Mining Claw dealt 9. Damage resets between hits and includes on-hit bonuses."
      }
    },
    {
      "id": "bat_roost",
      "kind": "PASSIVE",
      "node": "bat_roost",
      "icon": "bat_roost.png",
      "text": {
        "zh_cn": {
          "title": "悬栖",
          "trigger": "离地后空手或持金刚石握爪，对准墙面或洞顶点按一次{use}。持续按住可能再次触发，导致松脱。",
          "effect": "你能攀附墙面。倒挂在洞顶时，每2秒恢复1点生命。",
          "note": "按{jump}离开。学会掠影折返后，还能直接从洞顶俯掠。"
        },
        "en_us": {
          "title": "Roost",
          "trigger": "While airborne, aim at a wall or ceiling with an empty hand or a Diamond Mining Claw. Tap {use} once. Holding it down can trigger another click and release the grip.",
          "effect": "Cling to walls or hang from ceilings. Hanging upside down heals 1 health every 2 seconds.",
          "note": "Press {jump} to let go. Once learned, Rebound Swoop can launch directly from a roost."
        }
      },
      "media": "shared/field-t7_rest0",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "空中对准天花板，点按一次使用键。倒挂时生命从 5 升至 6，再升至 7。",
        "en_us": "Look up and tap Use once while airborne. Hanging from the ceiling restored health from 5 to 6 and then 7."
      }
    },
    {
      "id": "bat_echo",
      "kind": "ACTIVE",
      "node": "bat_echo",
      "icon": "bat_echo.png",
      "text": {
        "zh_cn": {
          "title": "探洞回声",
          "trigger": "使用副技能（{secondary}）发出回声。",
          "effect": "18格内最近的8个可攻击目标会显出青色轮廓，只有你能看到。标记持续4秒，冷却10秒。",
          "note": "回声能穿过岩壁。找好入口再用掠影折返。"
        },
        "en_us": {
          "title": "Cave Echo",
          "trigger": "Use your secondary skill ({secondary}) to send out a pulse.",
          "effect": "See teal outlines on up to 8 nearby targets within 18 blocks for 4 seconds. Only you see them. Cooldown 10 seconds.",
          "note": "Sound passes through rock. Find an opening before you swoop."
        }
      },
      "media": "4k/bat_echo",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "bat_nightfall",
      "kind": "PASSIVE",
      "node": "bat_nightfall",
      "icon": "bat_nightfall.png",
      "text": {
        "zh_cn": {
          "title": "暗袭",
          "trigger": "避开阳光直射，按{attack}近战。",
          "effect": "攻击力提高1点。空手或主手未握武器时，再提高5点。",
          "note": "白天也能在阴影里发动。"
        },
        "en_us": {
          "title": "Ambush",
          "trigger": "Avoid direct sunlight and use {attack} in melee.",
          "effect": "Gain 1 attack damage and another 5 with an empty hand or a non-weapon in your main hand.",
          "note": "Shade works even during the day."
        }
      },
      "media": "shared/field-t4_claw",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "夜间空手打出 7 点，换金刚石握爪打出 9 点。两击分别计数。右侧伤害读数包含命中加成。",
        "en_us": "At night an empty hand dealt 7, then the Diamond Mining Claw dealt 9. Damage resets between hits and includes on-hit bonuses."
      }
    },
    {
      "id": "bat_swoop",
      "kind": "ACTIVE",
      "node": "bat_swoop",
      "icon": "bat_swoop.png",
      "text": {
        "zh_cn": {
          "title": "掠影折返",
          "trigger": "在空中、墙面或洞顶瞄准猎物，使用主技能（{primary}）。",
          "effect": "冲刺期间免伤，最长0.5秒。首个触碰的目标受到8点伤害。命中回声标记时改为12点并向上弹起。冷却6秒。",
          "note": "先用副技能「探洞回声」（{secondary}）标记目标。在地面上尝试俯掠不会消耗冷却。"
        },
        "en_us": {
          "title": "Rebound Swoop",
          "trigger": "Aim from the air, a wall or a ceiling and use your primary skill ({primary}).",
          "effect": "Take no damage during the swoop for up to 0.5 seconds. Deal 8 damage to the first target hit, or 12 and bounce upward if marked. Cooldown 6 seconds.",
          "note": "Mark targets with Cave Echo ({secondary}) first. Grounded attempts spend no cooldown."
        }
      },
      "media": "4k/bat_swoop",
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
      "media": "shared/evolve-bat",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "bat_final",
      "kind": "TRAIT",
      "node": "",
      "icon": "bat_final.png",
      "text": {
        "zh_cn": {
          "title": "蝙蝠的两条归途",
          "trigger": "在50级选定终阶后，手持对应道具按住{use}。",
          "effect": "选择吸血蝙蝠，在诅咒之月夜使用月髓十字环。选择寄生果蝠，使用进化石。",
          "note": "选定吸血蝙蝠后，用错时间也会消耗月髓十字环。进化后将换用终阶技能。"
        },
        "en_us": {
          "title": "Final Forms",
          "trigger": "After choosing a final form at level 50, hold {use} with its item.",
          "effect": "For Desmodus, use a Moon Essence Cross on a cursed moon night. For Parasitic Fruit Bat, use an Evolution Stone.",
          "note": "After choosing Desmodus, using the cross at the wrong time still consumes it. Each final form has its own skills."
        }
      },
      "media": "shared/evolve-bat",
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
