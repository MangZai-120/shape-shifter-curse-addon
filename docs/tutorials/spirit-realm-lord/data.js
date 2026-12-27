window.SSCA_TUTORIAL = {
  "form": "ssc_addon:familiar_fox_spirit_realm_lord",
  "article": "sp_forms/sp_familiar_fox",
  "title": {
    "zh_cn": "灵界之主",
    "en_us": "Spirit Realm Lord"
  },
  "lessons": [
    {
      "id": "blue_ring",
      "kind": "ACTIVE",
      "node": "",
      "icon": "blue_ring.png",
      "text": {
        "zh_cn": {
          "title": "苍蓝火环",
          "trigger": "默认至少有 99 点魔力时按 {primary} 开启，再按一次关闭。",
          "effect": "普通火环半径 6 格，每 0.2 秒消耗 1.7 点魔力。每 0.8 秒造成 4 点基础伤害，对敌方非玩家生物为 8 点，并附加 3 秒狐火灼烧。",
          "note": "关环后才开始 20 秒冷却。戴蓝火护符后半径缩为 3.6 格，基础伤害提高到 6 点，每 0.2 秒消耗 2.8 魔力，关环后冷却 28 秒。"
        },
        "en_us": {
          "title": "Azure fire ring",
          "trigger": "With at least 99 mana by default, press {primary} to activate the ring and press again to close it.",
          "effect": "The normal ring has a six-block radius and spends 1.7 mana every 0.2 s. Every 0.8 s it deals 4 base damage, or 8 against hostile mobs, and adds 3 s of Fox Fire Burn.",
          "note": "The 20 s cooldown starts when the ring closes. With the Blue Fire Amulet, radius falls to 3.6 blocks, base damage rises to 6, upkeep becomes 2.8 mana every 0.2 s and cooldown becomes 28 s."
        }
      },
      "media": "4k/blue_ring",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "fox_breath",
      "kind": "ACTIVE",
      "node": "",
      "icon": "fox_breath.png",
      "text": {
        "zh_cn": {
          "title": "狐火吐息",
          "trigger": "瞄准前方，按 {secondary}。",
          "effect": "消耗 15 点魔力，向前方 8 格喷出狐火。基础伤害 6 点，对敌方非玩家生物为 18 点。默认冷却 1 秒。",
          "note": "它是短程攻击。距离不够时先靠近，不要当作远程火球使用。"
        },
        "en_us": {
          "title": "Foxfire breath",
          "trigger": "Aim forward and press {secondary}.",
          "effect": "Spend 15 mana to breathe foxfire up to 8 blocks ahead. Base damage is 6, or 18 against hostile non-players. Default cooldown is 1 s.",
          "note": "This is short ranged. Move closer rather than treating it as a distant fireball."
        }
      },
      "media": "4k/fox_breath",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "kill_empower",
      "kind": "PASSIVE",
      "node": "",
      "icon": "kill_empower.png",
      "text": {
        "zh_cn": {
          "title": "击杀赋能",
          "trigger": "用正常火环或正常副技能击杀敌人。",
          "effect": "用普通火环或副技能击杀后，10 秒内可免费释放一次赋能主技能或副技能。两种技能共用这一次机会。",
          "note": "普通火环仍在运行时，先按一次关闭，再按一次开启赋能火环。也可把赋能留给副技能。"
        },
        "en_us": {
          "title": "Empower on a kill",
          "trigger": "Get a kill with a normal fire ring or secondary skill.",
          "effect": "A kill with the ordinary ring or secondary skill opens a 10 s window for one free empowered primary or secondary action. Both spend the same opportunity.",
          "note": "If the ordinary ring is active, press once to close it before activating an empowered ring. You can also spend the charge on your secondary skill."
        }
      },
      "media": "4k/kill_empower",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "familiar_absorb",
      "kind": "ACTIVE",
      "node": "",
      "icon": "familiar_absorb.png",
      "text": {
        "zh_cn": {
          "title": "魔力汲取",
          "trigger": "按住 {sneak}，对生物按 {use}。",
          "effect": "汲取普通目标可恢复 25 点形态魔力与一定饱食度，并伤害目标。部分敌对目标回馈较少，还会带来负面效果。",
          "note": "两次汲取间隔 3 秒。部分敌对目标只提供少量魔力，还会带来失明、缓慢和虚弱。受白名单保护的玩家不能成为汲取目标。"
        },
        "en_us": {
          "title": "Mana Absorption",
          "trigger": "Hold {sneak} and press {use} on a creature.",
          "effect": "Siphoning an ordinary target restores 25 form mana and some hunger while damaging it. Certain hostile targets give less mana and inflict penalties.",
          "note": "Wait 3 s between siphons. Some hostile targets grant little mana and inflict Blindness, Slowness and Weakness. Protected players cannot be siphoned."
        }
      },
      "media": "4k/familiar_absorb",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "familiar_reap",
      "kind": "PASSIVE",
      "node": "",
      "icon": "familiar_reap.png",
      "text": {
        "zh_cn": {
          "title": "灵魂收割",
          "trigger": "亲手击杀目标后自动触发。",
          "effect": "亲手击杀基础回复 10 点魔力。开启普通火环时，额外回复 5 点魔力并治疗 3 点生命，实际治疗量还受治疗修正与生命上限限制。",
          "note": "适合连续清怪。没有击杀时，仍须管理魔力消耗。"
        },
        "en_us": {
          "title": "Soul harvest",
          "trigger": "Kill a target.",
          "effect": "A personal kill restores 10 mana. With the ordinary ring active, gain 5 extra mana and a 3-point heal before healing modifiers and the health cap.",
          "note": "Good for consecutive kills. Manage mana when no kills are available."
        }
      },
      "media": "4k/kill_empower",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "familiar_regen",
      "kind": "PASSIVE",
      "node": "",
      "icon": "familiar_regen.png",
      "text": {
        "zh_cn": {
          "title": "魔力恢复",
          "trigger": "停止消耗魔力，并等待回复暂停结束。",
          "effect": "停止耗魔并等恢复暂停结束后，每 0.5 秒自然回复 1 点魔力。相关技能会重置约 6 秒的等待时间。",
          "note": "连续使用技能会打断恢复节奏。击杀和汲取是另一类补充来源。"
        },
        "en_us": {
          "title": "Mana recovery",
          "trigger": "Stop spending mana and wait out the recovery pause.",
          "effect": "When the recovery delay ends, regain 1 mana every 0.5 s. Relevant skills reset a roughly 6 s delay.",
          "note": "Repeated skill use delays recovery. Kills and draining provide other sources."
        }
      },
      "media": "shared/p-mana_recovery",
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
      "id": "familiar_shield",
      "kind": "PASSIVE",
      "node": "",
      "icon": "familiar_shield.png",
      "text": {
        "zh_cn": {
          "title": "魔力护体",
          "trigger": "保持足够高的魔力。",
          "effect": "至少有 50 点魔力时，受到的伤害降低 50%。魔力达到上限 80% 时还有一项独立的 20% 减伤，两项按乘法结算。",
          "note": "火环和技能耗魔会让防护失效。不要等魔力见底再撤退。"
        },
        "en_us": {
          "title": "Mana protection",
          "trigger": "Keep your mana above the protection threshold.",
          "effect": "At 50 or more mana, incoming damage is halved. At 80% of maximum mana, a separate 20% reduction applies. Both multiply when active together.",
          "note": "Skill and ring costs can disable this protection. Retreat before going empty."
        }
      },
      "media": "shared/p-starve",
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
      "id": "mana_starvation",
      "kind": "TRAIT",
      "node": "",
      "icon": "mana_starvation.png",
      "text": {
        "zh_cn": {
          "title": "低魔力虚弱",
          "trigger": "魔力降低到危险区间时自动出现。",
          "effect": "魔力不足上限的 10% 时，攻击、移动和挖掘受限。低于 3% 时惩罚加强，还会额外承受 20% 伤害。",
          "note": "停用持续耗魔技能，寻找安全的恢复或汲取机会。"
        },
        "en_us": {
          "title": "Low-mana weakness",
          "trigger": "Your mana enters a low reserve range.",
          "effect": "Below 10% of maximum mana, attacks, movement and mining weaken. Below 3%, penalties increase and incoming damage rises by 20%.",
          "note": "Stop continuous drains and find a safe chance to recover or feed."
        }
      },
      "media": "shared/p-starve",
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
      "id": "familiar_spirit_sight",
      "kind": "PASSIVE",
      "node": "",
      "icon": "familiar_spirit_sight.png",
      "text": {
        "zh_cn": {
          "title": "灵视描边",
          "trigger": "看向附近生物，也可以看向遮挡它们的墙壁。",
          "effect": "灵视范围由原版的 15 格扩大至 20 格，墙后的生物也有轮廓。",
          "note": "隔着墙也能看见范围内的轮廓，但发动需要视线的攻击时仍要绕开障碍。"
        },
        "en_us": {
          "title": "Spirit Sight",
          "trigger": "Look at nearby creatures, including those behind a wall.",
          "effect": "Spirit sight expands from the original 15 blocks to 20 and reveals outlines through walls.",
          "note": "Outlines can appear through walls. Move around cover before using attacks that require line of sight."
        }
      },
      "media": "shared/p-fox_sight",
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
      "id": "familiar_dark_vision",
      "kind": "PASSIVE",
      "node": "",
      "icon": "familiar_dark_vision.png",
      "text": {
        "zh_cn": {
          "title": "暗处视野",
          "trigger": "进入没有光照的地方。",
          "effect": "周围光照不足时仍能辨认地形和生物。",
          "note": "水下不提供这项视野加成。"
        },
        "en_us": {
          "title": "Dark Vision",
          "trigger": "Enter an unlit area.",
          "effect": "You can make out terrain and creatures in low light.",
          "note": "This vision bonus does not apply while submerged in water."
        }
      },
      "media": "shared/p-cat_sight",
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
      "id": "familiar_hidden_aura",
      "kind": "PASSIVE",
      "node": "",
      "icon": "familiar_hidden_aura.png",
      "text": {
        "zh_cn": {
          "title": "隐匿气息",
          "trigger": "不攻击怪物，从远处慢慢走近。",
          "effect": "怪物发现你的距离减少 33%，可在更近的位置保持未被发现。",
          "note": "已经锁定你的怪物不会因此立即放弃追击。"
        },
        "en_us": {
          "title": "Hidden Presence",
          "trigger": "Approach a monster from a distance without attacking it.",
          "effect": "Monsters detect you from 33% less distance, letting you approach more closely.",
          "note": "This does not immediately erase a monster's existing target."
        }
      },
      "media": "shared/world-familiar_hidden_aura",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "追踪距离设为 16 格。苦力怕在 13 格处就锁定人形，灵界之主和红分别走近到约 10.2 格和 9.8 格才被锁定。",
        "en_us": "With a 16-block follow range, the creeper targeted the human at 13 blocks. It first locked onto Spirit Realm Lord at 10.2 and Red at 9.8 in this run."
      }
    },
    {
      "id": "familiar_immunity",
      "kind": "PASSIVE",
      "node": "",
      "icon": "familiar_immunity.png",
      "text": {
        "zh_cn": {
          "title": "灵体状态免疫",
          "trigger": "受到缓慢、虚弱或挖掘疲劳等免疫列表中的效果时自动生效。",
          "effect": "在原版免疫基础上，新增缓慢、虚弱、挖掘疲劳等状态免疫。",
          "note": "药水仍会被喝掉，但被免疫的状态不会生效。"
        },
        "en_us": {
          "title": "Spirit Immunity",
          "trigger": "Applies automatically to effects on the immunity list, including Slowness, Weakness and Mining Fatigue.",
          "effect": "Immunity extends beyond the original form to Slowness, Weakness, Mining Fatigue and other effects.",
          "note": "The potion is consumed, but an immune status effect does not apply."
        }
      },
      "media": "shared/p-weakness",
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
      "id": "familiar_acceleration",
      "kind": "PASSIVE",
      "node": "",
      "icon": "familiar_acceleration.png",
      "text": {
        "zh_cn": {
          "title": "魔力加速施法",
          "trigger": "魔力足够时，开始施放法术。",
          "effect": "魔力充足时支付 10 点形态魔力，把可加速的前置蓄力缩短 25%，本次崩解增长提高 5%。",
          "note": "不可打断阶段保持原速。魔力不足时按普通时长施法。"
        },
        "en_us": {
          "title": "Mana-accelerated casting",
          "trigger": "Start a spell with enough native mana.",
          "effect": "Spend 10 form mana to shorten eligible preparation by 25%. The cast generates 5% more disintegration.",
          "note": "The locked release phase keeps its speed. Low mana gives normal preparation."
        }
      },
      "media": "shared/p-book_mana",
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
      "id": "familiar_affinity",
      "kind": "PASSIVE",
      "node": "",
      "icon": "familiar_affinity.png",
      "text": {
        "zh_cn": {
          "title": "使魔施法亲和",
          "trigger": "装备魔法书并施放其中的法术。",
          "effect": "各系书内法术的基础费用乘以 0.85。最终崩解增长还会受到法阵、熟练度和形态能力影响。",
          "note": "形态亲和调整书内法术费用。最终结算还取决于其它加成及法术条件。"
        },
        "en_us": {
          "title": "Familiar Spell Affinity",
          "trigger": "Equip a spellbook and cast from it.",
          "effect": "All schools use a 0.85 base cost multiplier when cast from a book. Formations, proficiency and form abilities also modify the final strain.",
          "note": "Form affinity modifies book spell costs; final costs also depend on other bonuses and spell conditions."
        }
      },
      "media": "shared/p-book_mana",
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
      "id": "soul_lantern",
      "kind": "ACTIVE",
      "text": {
        "zh_cn": {
          "title": "引魂灯",
          "trigger": "用月髓忆环学习并装配引魂灯。瞄准 16 格内方块的顶面，按装有这招的技能键。",
          "effect": "引诱12格内的战斗生物攻击灯体，持续15秒。净化可驱散。\n消耗12魔力，灯灭后冷却12秒。",
          "note": "演示中先对准落点，再看灯体出现的位置。战斗时可以把灯放在敌人侧后方。"
        },
        "en_us": {
          "title": "Soul Lantern",
          "trigger": "Learn Soul Lantern with a Moonmarrow Memory Ring and equip it. Aim at the top of a block within 16 blocks and press its assigned key.",
          "effect": "Draws combat mobs within 12 blocks for 15s. Purification dispels the lantern. Costs 12 mana. Its 12s cooldown starts when it vanishes.",
          "note": "Watch the placement point and where the lantern appears. In combat, place it to one side of a group."
        }
      },
      "icon": "soul_lantern.png",
      "media": "4k/soul_lantern",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "guardian_foxfire",
      "kind": "ACTIVE",
      "text": {
        "zh_cn": {
          "title": "护主狐火",
          "trigger": "用月髓忆环学习并装配护主狐火。点按装备它的技能键召出狐火，再瞄准敌人。",
          "effect": "召出三枚狐火。再次点按或按住，对准星 30° 内的敌人发射追踪狐火，每发 4 点法伤。18 魔力。耗尽后冷却 8 秒。",
          "note": "用完环绕的狐火再更换招式。目标离开准星范围时重新瞄准。"
        },
        "en_us": {
          "title": "Guardian Foxfire",
          "trigger": "Learn Guardian Foxfire with a Moonmarrow Memory Ring and equip it. Press its assigned key once to summon the flames, then aim at an enemy.",
          "effect": "Summon three flames. Tap again or hold to fire homing shots within 30° of the crosshair. 4 magic damage each. 18 mana; 8s cooldown after the last shot.",
          "note": "Spend any orbiting flames before changing skills. Re-aim if the target leaves the cone."
        }
      },
      "icon": "guardian_foxfire.png",
      "media": "4k/guardian_foxfire",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    }
  ]
};
