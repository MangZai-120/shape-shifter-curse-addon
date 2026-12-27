window.SSCA_TUTORIAL = {
  "form": "ssc_addon:anubis_wolf_upgrade",
  "article": "sp_forms/upgrade_anubis_wolf",
  "title": {
    "zh_cn": "进化胡狼",
    "en_us": "Evolved Jackal"
  },
  "lessons": [
    {
      "id": "anubis_wolf_brand",
      "kind": "ACTIVE",
      "node": "anubis_wolf_brand",
      "icon": "anubis_wolf_brand.png",
      "text": {
        "zh_cn": {
          "title": "烙魂",
          "trigger": "瞄准14格内的可见敌人，使用主技能（{primary}）。",
          "effect": "主技能。对准14格内一个可见敌人，造成5点法术伤害并施加凋零Ⅰ5秒。冷却6秒。",
          "note": "在凋零消失前靠近，接上「收魂」。"
        },
        "en_us": {
          "title": "Soul Brand",
          "trigger": "Aim at a visible enemy within 14 blocks and use your primary skill ({primary}).",
          "effect": "Primary skill. Deal 5 spell damage to one visible enemy within 14 blocks and inflict Wither I for 5 seconds. Cooldown 6 seconds.",
          "note": "Move close enough to use Soul Harvest before Wither fades."
        }
      },
      "media": "4k/anubis_wolf_brand",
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
      "media": "shared/evolve-anubis_wolf",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "anubis_wolf_base",
      "kind": "TRAIT",
      "node": "anubis_wolf_base",
      "icon": "anubis_wolf_base.png",
      "text": {
        "zh_cn": {
          "title": "进化胡狼",
          "trigger": "手持骨头按住{use}，或吃下腐肉。",
          "effect": "能吃骨头和腐肉。受击会陷入凋零Ⅱ，凋零期间生命上限提高6点。",
          "note": "凋零仍会伤到你。利用短暂提高的生命上限抓紧反击。"
        },
        "en_us": {
          "title": "Evolved Jackal",
          "trigger": "Hold {use} with a bone in hand, or eat rotten flesh.",
          "effect": "Eat bones and rotten flesh. Getting hit inflicts Wither II. Wither raises your maximum health by 6.",
          "note": "Wither still hurts. Use the temporary extra health to strike back."
        }
      },
      "media": "shared/field-t9_pack",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "受击后出现两只狼，生命上限从 20 升到 26。此时反击，目标获得凋零 III 和缓慢 II。",
        "en_us": "Two wolves appeared on taking damage and maximum health rose from 20 to 26. The counterattack inflicted Wither III and Slowness II."
      }
    },
    {
      "id": "anubis_wolf_fear",
      "kind": "PASSIVE",
      "node": "anubis_wolf_fear",
      "icon": "anubis_wolf_fear.png",
      "text": {
        "zh_cn": {
          "title": "慑骨",
          "trigger": "靠近一只还没有锁定你的骷髅。",
          "effect": "骷髅不会主动把你选为目标。靠近到 3 格内时，它还会尝试逃开。",
          "note": "已经离弦的箭仍能命中你。"
        },
        "en_us": {
          "title": "Bone Chill",
          "trigger": "Approach a skeleton that has yet to pick a target.",
          "effect": "Skeletons stop targeting you. When you approach within 3 blocks they also try to flee.",
          "note": "Arrows already in flight can still hit you."
        }
      },
      "media": "shared/field-t6_fear",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "从 3.55 格靠近到约 2.3 格后，骷髅主动退到 11 格外，始终没有锁定玩家。",
        "en_us": "Closing from 3.55 to about 2.3 blocks made the skeleton flee beyond 11 blocks without targeting the player."
      }
    },
    {
      "id": "anubis_wolf_speed",
      "kind": "PASSIVE",
      "node": "anubis_wolf_speed",
      "icon": "anubis_wolf_speed.png",
      "text": {
        "zh_cn": {
          "title": "魂速",
          "trigger": "踏上灵魂沙或灵魂土，按住{sprint}奔跑。",
          "effect": "在灵魂沙或灵魂土上获得灵魂疾行Ⅲ的速度加成。",
          "note": "换到普通地面后，速度加成随之消失。"
        },
        "en_us": {
          "title": "Soul Speed",
          "trigger": "Run over soul sand or soul soil with {sprint}.",
          "effect": "Gain Soul Speed III on soul sand and soul soil.",
          "note": "The bonus wears off on ordinary ground."
        }
      },
      "media": "shared/field-t4_speed",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "跑上灵魂沙前，草地步行的速度读数为 10。沙上疾跑为 21，停下后为 16.15。",
        "en_us": "The speed readout is 10 while walking on grass, 21 sprinting on soul sand and 16.15 after stopping there."
      }
    },
    {
      "id": "anubis_wolf_wither",
      "kind": "PASSIVE",
      "node": "anubis_wolf_wither",
      "icon": "anubis_wolf_wither.png",
      "text": {
        "zh_cn": {
          "title": "凋零爪",
          "trigger": "自身带有凋零时，用{attack}命中敌人。",
          "effect": "自身处于凋零时，攻击命中会施加凋零Ⅲ和缓慢Ⅱ，持续3秒。",
          "note": "凋零裹布能延长你反击的时间。"
        },
        "en_us": {
          "title": "Withering Claws",
          "trigger": "Hit an enemy with {attack} while you have Wither.",
          "effect": "While you have Wither, hits inflict Wither III and Slowness II for 3 seconds.",
          "note": "A Withered Bandage gives you more time to retaliate."
        }
      },
      "media": "shared/field-t9_pack",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "受击后出现两只狼，生命上限从 20 升到 26。此时反击，目标获得凋零 III 和缓慢 II。",
        "en_us": "Two wolves appeared on taking damage and maximum health rose from 20 to 26. The counterattack inflicted Wither III and Slowness II."
      }
    },
    {
      "id": "anubis_wolf_pack",
      "kind": "PASSIVE",
      "node": "anubis_wolf_pack",
      "icon": "anubis_wolf_pack.png",
      "text": {
        "zh_cn": {
          "title": "唤狼",
          "trigger": "用{attack}击中猎物，或在战斗中受到攻击。",
          "effect": "攻击命中或受到攻击时召唤狼群助战。此能力最多召出2只，冷却30秒。",
          "note": "主动进攻和受击召狼共用冷却。"
        },
        "en_us": {
          "title": "Pack Call",
          "trigger": "Hit prey with {attack} or take a hit in combat.",
          "effect": "Hitting a target or being attacked calls up to 2 wolves. Cooldown 30 seconds.",
          "note": "Attacking and taking a hit share the same summon cooldown."
        }
      },
      "media": "shared/field-t9_pack",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "受击后出现两只狼，生命上限从 20 升到 26。此时反击，目标获得凋零 III 和缓慢 II。",
        "en_us": "Two wolves appeared on taking damage and maximum health rose from 20 to 26. The counterattack inflicted Wither III and Slowness II."
      }
    },
    {
      "id": "anubis_wolf_drain",
      "kind": "PASSIVE",
      "node": "anubis_wolf_drain",
      "icon": "anubis_wolf_drain.png",
      "text": {
        "zh_cn": {
          "title": "噬生",
          "trigger": "趁自己还在凋零，用{attack}击中敌人。",
          "effect": "自身凋零时，单次命中伤害超过1点，恢复3点生命。",
          "note": "看自己的凋零状态。只给目标施加凋零无法触发噬生。"
        },
        "en_us": {
          "title": "Life Drain",
          "trigger": "Strike with {attack} while you still have Wither.",
          "effect": "While you have Wither, hits dealing more than 1 damage restore 3 health.",
          "note": "Watch your own Wither timer. Wither on your target alone will not trigger Life Drain."
        }
      },
      "media": "4k/anubis_wolf_reap",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "anubis_wolf_execute",
      "kind": "PASSIVE",
      "node": "anubis_wolf_execute",
      "icon": "anubis_wolf_execute.png",
      "text": {
        "zh_cn": {
          "title": "断命",
          "trigger": "让猎物陷入凋零，待其生命值低于10点时再按{attack}。",
          "effect": "命中生命值低于10点且正在凋零的目标时，追加一次10点伤害。",
          "note": "留意目标的生命值。恰好10点时尚未达到条件。"
        },
        "en_us": {
          "title": "Last Bite",
          "trigger": "Inflict Wither, wait until your prey has less than 10 health, then press {attack}.",
          "effect": "Hitting a target with Wither and less than 10 health triggers an extra 10-damage hit.",
          "note": "At exactly 10 health the target is still above the threshold."
        }
      },
      "media": "shared/field-t4_execute",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "尸壳起初有 9 点生命，凋零先扣 1 点，再近战终结。面板记录敌人实际损失，上限是它剩余的生命。",
        "en_us": "The husk started with 9 health. Wither took 1 before the finishing hit. The damage counter only counts health the target actually lost."
      }
    },
    {
      "id": "anubis_wolf_reap",
      "kind": "ACTIVE",
      "node": "anubis_wolf_reap",
      "icon": "anubis_wolf_reap.png",
      "text": {
        "zh_cn": {
          "title": "收魂",
          "trigger": "靠近正在凋零的敌人，使用副技能（{secondary}）。",
          "effect": "副技能。对6格内可见且正在凋零的敌人各造成6点法术伤害。每伤到一名敌人恢复2点生命，最多恢复6点。冷却12秒。",
          "note": "先用烙魂或凋零爪。伤到三名敌人就能达到本次回血上限。"
        },
        "en_us": {
          "title": "Soul Harvest",
          "trigger": "Approach enemies with Wither and use your secondary skill ({secondary}).",
          "effect": "Secondary skill. Deal 6 spell damage to each visible enemy with Wither within 6 blocks. Restore 2 health per enemy damaged, up to 6. Cooldown 12 seconds.",
          "note": "Start with Soul Brand or Withering Claws. Damaging three enemies reaches the healing cap."
        }
      },
      "media": "4k/anubis_wolf_reap",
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
      "media": "shared/evolve-anubis_wolf",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "anubis_wolf_final",
      "kind": "TRAIT",
      "node": "",
      "icon": "anubis_wolf_final.png",
      "text": {
        "zh_cn": {
          "title": "进化胡狼的终阶",
          "trigger": "选定最终形态后，手持对应道具按住{use}。",
          "effect": "选择冥裁者，在诅咒之月夜使用月髓十字环。选择金沙岚，使用进化石。",
          "note": "选定冥裁者后，用错时间也会消耗月髓十字环。进化后会换用终阶技能。"
        },
        "en_us": {
          "title": "Evolved Jackal Final Forms",
          "trigger": "After choosing a final form, hold {use} with its item.",
          "effect": "For Netherjudge, use a Moon Essence Cross on a cursed moon night. For Golden Sandstorm, use an Evolution Stone.",
          "note": "After choosing Netherjudge, using the cross at the wrong time still consumes it. Each final form has its own skills."
        }
      },
      "media": "shared/evolve-anubis_wolf",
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
