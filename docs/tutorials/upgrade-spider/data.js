window.SSCA_TUTORIAL = {
  "form": "ssc_addon:spider_upgrade",
  "article": "sp_forms/upgrade_spider",
  "title": {
    "zh_cn": "进化蜘蛛",
    "en_us": "Evolved Spider"
  },
  "lessons": [
    {
      "id": "spider_climb",
      "kind": "PASSIVE",
      "node": "spider_climb",
      "icon": "spider_climb.png",
      "text": {
        "zh_cn": {
          "title": "攀壁",
          "trigger": "面朝墙壁，贴紧后继续前进。",
          "effect": "贴着墙面向前移动就能向上攀爬。",
          "note": "找一面没有突檐的墙练习。"
        },
        "en_us": {
          "title": "Wall Climb",
          "trigger": "Face a wall and keep moving against it.",
          "effect": "Move into a wall to climb it.",
          "note": "Practice on a wall without an overhang."
        }
      },
      "media": "4k/spider_climb",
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
      "media": "shared/evolve-spider",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "spider_base",
      "kind": "TRAIT",
      "node": "spider_base",
      "icon": "spider_base.png",
      "text": {
        "zh_cn": {
          "title": "进化蜘蛛",
          "trigger": "手持线按住{use}，观察丝量条。",
          "effect": "丝量上限100，每半秒恢复0.1点。吃一根线恢复10点，近战命中裹茧目标恢复8点，后者冷却1秒。",
          "note": "用流食囊补充饥饿值。攻击裹茧目标也能回丝。"
        },
        "en_us": {
          "title": "Evolved Spider",
          "trigger": "Hold {use} with string in hand and watch the silk bar.",
          "effect": "Your silk cap is 100. Recover 0.1 silk every half second, 10 per string eaten and 8 for a melee hit on cocooned prey. The last effect has a 1-second cooldown.",
          "note": "Eat Nutrient Sacs to restore food. Striking cocooned prey also restores silk."
        }
      },
      "media": "shared/field-t4_silk",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "一根线补回 10 点丝量，其余小数变化来自自然回复。",
        "en_us": "Eating one string restored 10 silk. Smaller increments are natural recovery."
      }
    },
    {
      "id": "spider_night",
      "kind": "PASSIVE",
      "node": "spider_night",
      "icon": "spider_night.png",
      "text": {
        "zh_cn": {
          "title": "夜视",
          "trigger": "走进昏暗的洞穴。",
          "effect": "离开水面后，即使在暗处也能看清周围。",
          "note": "潜入水中时，夜视会暂时失效。"
        },
        "en_us": {
          "title": "Night Sight",
          "trigger": "Enter a dim cave.",
          "effect": "See in the dark while your eyes are out of water.",
          "note": "Submerging your eyes suspends Night Sight."
        }
      },
      "media": "shared/field-t7_dark",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "潜下时浸水读数变为「是」，夜视关闭。露出水面后重新亮起。",
        "en_us": "Submerging turns night vision off. Watch the view brighten as the spider surfaces."
      }
    },
    {
      "id": "spider_climb_web",
      "kind": "PASSIVE",
      "node": "spider_climb_web",
      "icon": "spider_climb_web.png",
      "text": {
        "zh_cn": {
          "title": "循丝",
          "trigger": "进入蛛网，松开{sneak}后沿网攀爬。",
          "effect": "在网中攀爬，辨认陷在网里的非节肢生物。能更快拆除桥梁蛛丝。",
          "note": "需要选中蛛网方块时，按住{sneak}。"
        },
        "en_us": {
          "title": "Web Walker",
          "trigger": "Enter a cobweb and release {sneak} to climb it.",
          "effect": "Climb webs, spot trapped non-arthropods and break Bridge Cobwebs faster.",
          "note": "Hold {sneak} when you need to target a web block."
        }
      },
      "media": "shared/field-t9_web",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "沿着覆盖蛛网的墙面向上，注意高度从 0 上升至 4 格，最后爬上石台。",
        "en_us": "The spider climbs through the cobwebs. Height rises from 0 to 4 blocks as it reaches the stone ledge."
      }
    },
    {
      "id": "spider_venom",
      "kind": "PASSIVE",
      "node": "spider_venom",
      "icon": "spider_venom.png",
      "text": {
        "zh_cn": {
          "title": "抗毒",
          "trigger": "解锁后，遇到洞穴蜘蛛时留意状态栏。",
          "effect": "免疫中毒效果。",
          "note": "咬伤本身仍会造成伤害。"
        },
        "en_us": {
          "title": "Poison Immunity",
          "trigger": "Watch your effects when a cave spider bites after you unlock this talent.",
          "effect": "Gain immunity to Poison.",
          "note": "The bite itself still hurts."
        }
      },
      "media": "shared/field-pairs_venom",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "同样施加 6 秒中毒 I。人形出现中毒标记，生命从 20 降至 17。进化蜘蛛中毒等级为 0，生命仍为 20。",
        "en_us": "Both receive the same attempt to apply Poison I for 6 seconds. The human drops from 20 HP to 17. The spider stays at 20 HP with a poison level of 0."
      }
    },
    {
      "id": "spider_fall",
      "kind": "PASSIVE",
      "node": "spider_fall",
      "icon": "spider_fall.png",
      "text": {
        "zh_cn": {
          "title": "轻落",
          "trigger": "从一小段岩台上走下，观察落地后的生命值。",
          "effect": "结算摔落伤害时少计算4格下落距离。",
          "note": "从高处坠落仍会受伤，可以先沿墙爬低一些。"
        },
        "en_us": {
          "title": "Soft Landing",
          "trigger": "Step off a low ledge and check your health on landing.",
          "effect": "Fall damage treats your fall as 4 blocks shorter.",
          "note": "Long drops still hurt. Climb partway down the wall first."
        }
      },
      "media": "shared/field-pairs_step",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "从同一处 8 格高的平台走下。人形扣 5 点生命，进化蜘蛛只扣 1 点。",
        "en_us": "Both step off the same 8-block ledge. The human loses 5 health and the Evolved Spider loses 1."
      }
    },
    {
      "id": "spider_shot",
      "kind": "ACTIVE",
      "node": "spider_shot",
      "icon": "spider_shot.png",
      "text": {
        "zh_cn": {
          "title": "蛛丝弹",
          "trigger": "按住主技能（{primary}）蓄力，看丝量条的档位，至少到一档再松手。",
          "effect": "每秒升一档，最高三档。松手发射一枚，施加4、6或8秒的缓慢和虚弱，另加10、20或30秒缠身。冷却分别为1、2或3秒。",
          "note": "普通蛛丝弹没有直接伤害。射中方块能织网梯，装上箭毒纺锤可改为伤害猎物。"
        },
        "en_us": {
          "title": "Web Shot",
          "trigger": "Hold your primary skill ({primary}) to charge. Wait for the silk bar to show at least one tier before releasing.",
          "effect": "Charge one tier per second, up to three. Release one shot for 4, 6 or 8 seconds of Slowness and Weakness, plus 10, 20 or 30 seconds of Entangled. Cooldown 1, 2 or 3 seconds.",
          "note": "An ordinary shot deals no direct damage. Hit a block for a ladder, or equip a Venom Spindle to damage prey."
        }
      },
      "media": "4k/spider_shot",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "spider_silk",
      "kind": "TRAIT",
      "node": "spider_shot",
      "icon": "spider_silk.png",
      "text": {
        "zh_cn": {
          "title": "丝量与蓄力",
          "trigger": "按住{primary}或{secondary}，等提示音响起后松手。",
          "effect": "丝量至少有6点才能继续蓄力，每推进一刻消耗0.25点。丝量不足时停止推进，松手释放已完成的档位。",
          "note": "不足一档时松手不会发射。先吃几根线再试。"
        },
        "en_us": {
          "title": "Charging with Silk",
          "trigger": "Hold {primary} or {secondary} and release after the chime.",
          "effect": "Charging advances while you have at least 6 silk. Each charge tick costs 0.25 silk. If silk runs low, release to use the last completed tier.",
          "note": "Releasing before tier one produces no shot. Eat string to refill first."
        }
      },
      "media": "4k/spider_bridge",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "spider_cocoon",
      "kind": "PASSIVE",
      "node": "spider_shot",
      "icon": "spider_cocoon.png",
      "text": {
        "zh_cn": {
          "title": "裹茧",
          "trigger": "用{primary}连续命中同一个目标，也可以蓄满三档再射。",
          "effect": "缠身剩余时间累计到25秒时，目标被裹茧。普通目标持续15秒，玩家持续5秒。",
          "note": "用普通蛛丝弹或箭毒纺锤+。普通箭毒纺锤会移除缠身。"
        },
        "en_us": {
          "title": "Cocooning",
          "trigger": "Hit the same target repeatedly with {primary}, or fully charge one shot.",
          "effect": "When the remaining Entangled time reaches 25 seconds, the target is cocooned for 15 seconds, or 5 seconds for a player.",
          "note": "Use ordinary silk or Venom Spindle+. The standard Venom Spindle replaces Entangled."
        }
      },
      "media": "4k/spider_shot",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "spider_spindle",
      "kind": "TRAIT",
      "node": "spider_shot",
      "icon": "spider_spindle.png",
      "text": {
        "zh_cn": {
          "title": "箭毒纺锤",
          "trigger": "在额外手臂槽放入箭毒纺锤，用{primary}蓄力射击。",
          "effect": "按档位造成一次5、6或8点直接伤害，施加1、3或5秒中毒Ⅲ。保留虚弱，移除缓慢和缠身。",
          "note": "强化版箭毒纺锤+还会保留缠身，能将猎物裹茧。"
        },
        "en_us": {
          "title": "Venom Spindle",
          "trigger": "Equip a Venom Spindle in the extra hand slot and charge a shot with {primary}.",
          "effect": "Deal 5, 6 or 8 direct damage once and inflict Poison III for 1, 3 or 5 seconds. Weakness remains, while Slowness and Entangled are replaced.",
          "note": "Venom Spindle+ also keeps Entangled, so you can cocoon your prey."
        }
      },
      "media": "shared/field-t5_spindle",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "蓄到三档再松手。先打出 8 点直接伤害，随后中毒 III 持续扣血。",
        "en_us": "Releasing at tier III deals 8 damage immediately. Poison III then adds damage over time."
      }
    },
    {
      "id": "spider_hands",
      "kind": "PASSIVE",
      "node": "spider_hands",
      "icon": "spider_hands.png",
      "text": {
        "zh_cn": {
          "title": "辅肢",
          "trigger": "把副手工具、盾牌、不死图腾或流食囊放进额外手臂槽。",
          "effect": "副手剑增加1.2攻速。副手斧增加5点伤害，攻速降低40%。副手镐挖掘速度提高80%，伤害减少4点。流食囊每秒检查一次，饥饿值不高于13时消耗一个，补充7点。",
          "note": "副手斧提高伤害却降低攻速。副手镐加快挖掘却降低伤害。"
        },
        "en_us": {
          "title": "Extra Hands",
          "trigger": "Place an auxiliary tool, shield, Totem of Undying or Nutrient Sac in the extra hand slot.",
          "effect": "An Auxiliary Sword adds 1.2 attack speed. An Axe adds 5 damage and cuts attack speed by 40%. A Pickaxe speeds mining by 80% and cuts damage by 4. At 13 food or less, one Nutrient Sac restores 7 food once per second.",
          "note": "The Auxiliary Axe trades attack speed for damage. The Auxiliary Pickaxe trades damage for mining speed."
        }
      },
      "media": "4k/spider_hands",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "spider_bridge",
      "kind": "ACTIVE",
      "node": "spider_bridge",
      "icon": "spider_bridge.png",
      "text": {
        "zh_cn": {
          "title": "蛛丝桥",
          "trigger": "面向峡谷对岸，按住副技能（{secondary}）蓄力，至少到一档再松手。",
          "effect": "副技能。蓄力1、2或3秒后松手，水平织出10、14或22格长的临时网桥。三档宽3格。冷却1、2或3秒。",
          "note": "平时从脚下起桥。按住{sneak}释放可把起点抬高一格。网桥会消失，尽快通过。"
        },
        "en_us": {
          "title": "Silk Bridge",
          "trigger": "Face the far side of a gap. Hold your secondary skill ({secondary}) until you reach at least tier one, then release.",
          "effect": "Secondary skill. Charge for 1, 2 or 3 seconds and release to weave a temporary horizontal bridge 10, 14 or 22 blocks long. Tier three is 3 blocks wide. Cooldown 1, 2 or 3 seconds.",
          "note": "The bridge starts below your feet. Hold {sneak} on release to start one block higher. Cross before it disappears."
        }
      },
      "media": "4k/spider_bridge",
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
      "media": "shared/evolve-spider",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "spider_final",
      "kind": "TRAIT",
      "node": "",
      "icon": "spider_final.png",
      "text": {
        "zh_cn": {
          "title": "进化蜘蛛的终阶",
          "trigger": "选定最终形态后，手持对应道具按住{use}。",
          "effect": "选择月织蛛，在诅咒之月夜使用月髓十字环。选择跳蛛，使用进化石。",
          "note": "选定月织蛛后，用错时间也会消耗月髓十字环。进化后会换用终阶技能。"
        },
        "en_us": {
          "title": "Evolved Spider Final Forms",
          "trigger": "After choosing a final form, hold {use} with its item.",
          "effect": "For Moon Weaver, use a Moon Essence Cross on a cursed moon night. For Salticidae, use an Evolution Stone.",
          "note": "After choosing Moon Weaver, using the cross at the wrong time still consumes it. Each final form has its own skills."
        }
      },
      "media": "shared/evolve-spider",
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
