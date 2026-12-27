window.SSCA_TUTORIAL = {
  "form": "ssc_addon:sika_deer_upgrade",
  "article": "sp_forms/upgrade_sika_deer",
  "title": {
    "zh_cn": "进化梅花鹿",
    "en_us": "Evolved Sika Deer"
  },
  "lessons": [
    {
      "id": "sika_deer_base",
      "kind": "TRAIT",
      "node": "sika_deer_base",
      "icon": "sika_deer_base.png",
      "text": {
        "zh_cn": {
          "title": "进化梅花鹿",
          "trigger": "空手对花草或树叶按{use}，也可以直接吃手中的花叶。",
          "effect": "初始有10颗心。采食通常回复2点饥饿和1点饱和度。",
          "note": "铃兰和樱花树叶会让你中毒，凋零玫瑰会让你凋零。"
        },
        "en_us": {
          "title": "Evolved Sika Deer",
          "trigger": "With an empty hand, press {use} on plants or leaves. You can also eat them as items.",
          "effect": "You start with 10 hearts. Foraging usually restores 2 hunger and 1 saturation.",
          "note": "Lily of the valley and cherry leaves poison you. Wither roses inflict Wither."
        }
      },
      "media": "4k/sika_deer_base",
      "view": "self",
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
      "media": "shared/evolve-sika_deer",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "sika_deer_courage",
      "kind": "TRAIT",
      "node": "",
      "icon": "sika_deer_courage.png",
      "text": {
        "zh_cn": {
          "title": "勇气与应激",
          "trigger": "观察勇气条，留意追来的野狼、胡狼和北极熊。",
          "effect": "勇气上限100，通常每秒恢复5点。被追赶、惧暗或举角时暂停恢复。每只锁定你的捕食者每秒消耗5点。",
          "note": "勇气低于5就会应激，受到虚弱 II 和迅捷 I，暂时无法进食。"
        },
        "en_us": {
          "title": "Courage and Panic",
          "trigger": "Watch your courage bar when wolves, jackals or polar bears give chase.",
          "effect": "Courage caps at 100 and normally recovers by 5 per second. Pursuit, darkness and guarding halt recovery. Each nearby predator targeting you drains 5 per second.",
          "note": "Below 5 courage, panic gives Weakness II and Speed I and prevents eating."
        }
      },
      "media": "shared/field-t9_bravery",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "一只狼锁定幼鹿后，勇气从 100 开始，每秒减少 5 点，直到片末的 70。",
        "en_us": "Once the wolf targets the deer, courage falls by 5 per second from 100 to 70."
      }
    },
    {
      "id": "sika_deer_sprint",
      "kind": "PASSIVE",
      "node": "sika_deer_sprint",
      "icon": "sika_deer_sprint.png",
      "text": {
        "zh_cn": {
          "title": "渐入疾驰",
          "trigger": "第一点学会渐入疾驰。按住{sprint}向前跑。",
          "effect": "疾跑速度在2秒内从120%增至200%。停止疾跑后重新加速。",
          "note": "学会后开始计算额外伏击。此前自然生成的捕食者仍会追你。"
        },
        "en_us": {
          "title": "Gathering Speed",
          "trigger": "Spend your first point on Gathering Speed. Hold {sprint} and run forward.",
          "effect": "Sprint speed rises from 120% to 200% over 2 seconds. Stopping resets your speed.",
          "note": "This unlocks extra ambushes. Naturally spawned predators can hunt you from the start."
        }
      },
      "media": "4k/sika_deer_leap",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "sika_deer_hooves",
      "kind": "PASSIVE",
      "node": "sika_deer_hooves",
      "icon": "sika_deer_hooves.png",
      "text": {
        "zh_cn": {
          "title": "健蹄",
          "trigger": "第二点学会健蹄。试着走上一格高的台阶，或踏上岩浆块。",
          "effect": "不用跳就能跨上一格。站在岩浆块上不会烫伤。",
          "note": "健蹄不能保护你免受熔岩伤害。"
        },
        "en_us": {
          "title": "Sure Hooves",
          "trigger": "Spend your second point on Sure Hooves. Walk up a full block or step on a magma block.",
          "effect": "Step up a block without jumping. Magma blocks no longer hurt your feet.",
          "note": "Lava can still burn you."
        }
      },
      "media": "shared/field-t8_hoof",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "没有按跳跃键就跨上 1 格高的岩浆块。停在上面后，生命仍为 24。",
        "en_us": "The deer steps onto a magma block one block higher without jumping. Health stays at 24 even while standing on it."
      }
    },
    {
      "id": "sika_deer_night",
      "kind": "PASSIVE",
      "node": "sika_deer_night",
      "icon": "sika_deer_night.png",
      "text": {
        "zh_cn": {
          "title": "月下视野",
          "trigger": "夜里走到露天或只有树叶遮挡的地方。",
          "effect": "在月光下看得更清楚。进入或离开适合的环境后，视野需要5秒适应。",
          "note": "夜视无法抵消黑暗造成的勇气流失。"
        },
        "en_us": {
          "title": "Moonlit Sight",
          "trigger": "Step outside at night, in the open or under leaves.",
          "effect": "Your eyes adjust to the moonlight after 5 seconds and take as long to readjust.",
          "note": "Night vision does not prevent courage loss in darkness."
        }
      },
      "media": "shared/field-t5_moon",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "从木檐下走到露天，先看远处的树。等约 5 秒，夜视开启，林地变亮。",
        "en_us": "Watch the trees as the deer leaves the shelter. After about 5 seconds under the open sky, night vision brightens the grove."
      }
    },
    {
      "id": "sika_deer_scan",
      "kind": "ACTIVE",
      "node": "sika_deer_scan",
      "icon": "sika_deer_scan.png",
      "text": {
        "zh_cn": {
          "title": "扩散扫描",
          "trigger": "按能力键1（{primary}）开启扩散扫描，再按一次关闭。",
          "effect": "开启时立即扫描24格内的捕食者和特定生物，之后每3秒扫描一次。",
          "note": "隔着墙也能感知目标。关闭扫描后不再发出新一轮脉冲。"
        },
        "en_us": {
          "title": "Scan Pulse",
          "trigger": "Press Ability 1 ({primary}) to start scanning. Press again to stop.",
          "effect": "Detect predators and certain creatures within 24 blocks immediately, then every 3 seconds.",
          "note": "It works through walls. Switching it off stops new pulses."
        }
      },
      "media": "4k/sika_deer_scan",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "sika_deer_vitality",
      "kind": "PASSIVE",
      "node": "sika_deer_vitality",
      "icon": "sika_deer_vitality.png",
      "text": {
        "zh_cn": {
          "title": "强健鹿躯",
          "trigger": "解锁后查看生命条，受伤时观察自然回复。",
          "effect": "最大生命值增加4点。受伤时每75刻恢复1点生命值。",
          "note": "现在有12颗心，仍然无法穿上普通盔甲。"
        },
        "en_us": {
          "title": "Hardy Constitution",
          "trigger": "Check your hearts after unlocking this skill and watch them recover after a hit.",
          "effect": "Gain 4 maximum health. When injured, regain 1 health every 75 ticks.",
          "note": "You now have 12 hearts, but still cannot wear armor."
        }
      },
      "media": "shared/field-t4_regen",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "关闭普通饱食回复后，生命从 24 降到 19，随后分两次恢复到 21。",
        "en_us": "With ordinary food regeneration disabled, health drops from 24 to 19. Two healing ticks bring it back to 21."
      }
    },
    {
      "id": "sika_deer_guard",
      "kind": "ACTIVE",
      "node": "sika_deer_guard",
      "icon": "sika_deer_guard.png",
      "text": {
        "zh_cn": {
          "title": "鹿角格挡",
          "trigger": "勇气高于25时，停止使用物品，面向来袭方向按住能力键2（{secondary}）。",
          "effect": "每秒消耗8点勇气。挡下正面攻击恢复10点。",
          "note": "举角时移速降低75%，无法攻击、采掘或交互。松开按键即可收角。"
        },
        "en_us": {
          "title": "Antler Guard",
          "trigger": "With over 25 courage, stop using items and face the attack. Hold Ability 2 ({secondary}).",
          "effect": "Block frontal attacks for 8 courage per second. Each block restores 10 courage.",
          "note": "Guarding slows you by 75% and prevents attacks, mining and interaction. Release to lower your guard."
        }
      },
      "media": "4k/sika_deer_guard",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "sika_deer_leap",
      "kind": "PASSIVE",
      "node": "sika_deer_leap",
      "icon": "sika_deer_leap.png",
      "text": {
        "zh_cn": {
          "title": "腾跃",
          "trigger": "学会扩散扫描和鹿角格挡后解锁腾跃。疾跑中按{jump}跳过倒木。",
          "effect": "疾跑时跳跃高度翻倍。",
          "note": "腿骨依然脆弱，起跳前先看清落脚点。"
        },
        "en_us": {
          "title": "Bounding Leap",
          "trigger": "Learn Scan Pulse and Antler Guard to unlock Bounding Leap. Press {jump} while sprinting to clear a fallen log.",
          "effect": "Jump twice as high while sprinting.",
          "note": "Your legs are still fragile. Check the drop before you jump."
        }
      },
      "media": "4k/sika_deer_leap",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "sika_deer_kick",
      "kind": "PASSIVE",
      "node": "sika_deer_kick",
      "icon": "sika_deer_kick.png",
      "text": {
        "zh_cn": {
          "title": "奋蹄",
          "trigger": "学会腾跃后，用第8点解锁奋蹄。主手不拿武器或工具，按{attack}攻击。",
          "effect": "这种状态下攻速固定为1.0。勇气超过50时，近战额外造成10点伤害。",
          "note": "勇气降到50或更低时，加成消失，攻速限制仍在。"
        },
        "en_us": {
          "title": "Hoof Strike",
          "trigger": "After Bounding Leap, spend your eighth point on Hoof Strike. Press {attack} without a weapon or tool in your main hand.",
          "effect": "Attack speed is fixed at 1.0 in this stance. Hits deal 10 extra damage above 50 courage.",
          "note": "At 50 courage or less, the bonus ends but the attack speed limit remains."
        }
      },
      "media": "4k/sika_deer_kick",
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
      "media": "shared/evolve-sika_deer",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "sika_deer_final",
      "kind": "TRAIT",
      "node": "",
      "icon": "sika_deer_final.png",
      "text": {
        "zh_cn": {
          "title": "两条鹿径",
          "trigger": "学完8项本领，50级用最后1点选择终阶。",
          "effect": "雾踪鹿需要诅咒之月夜的月髓十字环，森冠鹿使用进化石。",
          "note": "使用对应道具前仍是进化梅花鹿。变身后换成所选形态的能力。"
        },
        "en_us": {
          "title": "Two Deer Trails",
          "trigger": "Finish all eight skills. Spend your last point at level 50 to choose a final form.",
          "effect": "For Mistveil Deer, use a Moon Essence Cross on a cursed moon night. For Crownwood Deer, use an Evolution Stone.",
          "note": "You stay in this form until you use the correct item. The new form has its own abilities."
        }
      },
      "media": "shared/evolve-sika_deer",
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
