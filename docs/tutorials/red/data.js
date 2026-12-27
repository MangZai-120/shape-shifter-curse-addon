window.SSCA_TUTORIAL = {
  "form": "ssc_addon:familiar_fox_red",
  "article": "sp_forms/sp_familiar_fox_red",
  "title": {
    "zh_cn": "红",
    "en_us": "Red"
  },
  "lessons": [
    {
      "id": "red_ring",
      "kind": "ACTIVE",
      "node": "",
      "icon": "red_ring.png",
      "text": {
        "zh_cn": {
          "title": "普通火环",
          "trigger": "普通火环需要至少 99 点魔力，装备蓝火护符后需要 119 点。按 {primary} 开启，再按一次关闭。",
          "effect": "灼烧周围6格的敌人。默认每0.2秒消耗1.5魔力，每0.8秒结算5点基础伤害，并附加4秒狐火。对非玩家目标另有1.5倍伤害。",
          "note": "普通火环关闭后冷却 20 秒。蓝火护符把半径改为 3.6 格，基础伤害改为 8 点，维持消耗改为每 0.2 秒 2.7 点魔力，关环后冷却 28 秒。维持魔力不足会自动关闭。"
        },
        "en_us": {
          "title": "Normal Fire Ring",
          "trigger": "The normal ring requires at least 99 mana, or 119 with a Blue Fire Amulet. Press {primary} to open it and press again to close it.",
          "effect": "Burn enemies within 6 blocks. By default, spend 1.5 mana every 0.2 seconds and deal 5 base damage every 0.8 seconds, applying 4 seconds of foxfire. Non-player targets take a further 1.5 multiplier.",
          "note": "The normal ring starts a 20 s cooldown when closed. A Blue Fire Amulet changes the radius to 3.6 blocks, base damage to 8, upkeep to 2.7 mana every 0.2 s and cooldown to 28 s. Low mana closes it automatically."
        }
      },
      "media": "4k/red_ring",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "red_fireball",
      "kind": "ACTIVE",
      "node": "",
      "icon": "red_fireball.png",
      "text": {
        "zh_cn": {
          "title": "狐火火球",
          "trigger": "瞄准敌人，按 {secondary}。",
          "effect": "消耗20魔力，发射狐火火球。前12格可穿透生物。之后减速飞行，碰到生物或墙壁会爆炸。直接接触的目标还会产生腰部连锁火环。",
          "note": "默认冷却5秒。穿透、爆炸和连锁分别为8点魔法、6点物理、4点物理基础伤害，对非玩家目标另乘1.5。连锁范围2格，不再二次连锁。爆炸受到墙壁遮挡。"
        },
        "en_us": {
          "title": "Foxfire Fireball",
          "trigger": "Aim at enemies and press {secondary}.",
          "effect": "Spend 20 mana to launch a fireball. It pierces creatures within the first 12 blocks, then slows down and explodes on a creature or wall. Direct contacts also create waist-height chain rings.",
          "note": "Default cooldown is 5 seconds. Base pierce, blast and chain damage are 8 magic, 6 physical and 4 physical, with a further 1.5 multiplier against non-player targets. Chains reach 2 blocks without chaining again. Walls block blast damage."
        }
      },
      "media": "4k/red_fireball",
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
      "media": "shared/world-familiar_reap",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "普通击杀净回 10 点魔力。普通火环击杀回复 15 点，扣掉同刻消耗后净增 13.5 点，生命从 7 升到 10。",
        "en_us": "A normal kill restored 10 mana. Flame Ring restored 15, a net gain of 13.5 after that tick’s drain. Health rose from 7 to 10."
      }
    },
    {
      "id": "red_mana_regen",
      "kind": "PASSIVE",
      "node": "",
      "icon": "red_mana_regen.png",
      "text": {
        "zh_cn": {
          "title": "魔力上限与恢复",
          "trigger": "停用持续耗魔的技能，等待魔力自然恢复。",
          "effect": "附属额外增加20点魔力上限。红停止消耗并等待暂停结束后，每半秒自然恢复1.5点魔力。",
          "note": "相关技能会重置约 6 秒的恢复等待时间。汲取与击杀回魔另行结算。"
        },
        "en_us": {
          "title": "Mana Capacity and Recovery",
          "trigger": "Stop sustained mana use and wait for natural regeneration.",
          "effect": "The addon adds 20 maximum mana. Once spending stops and the recovery pause ends, Red naturally restores 1.5 mana every half-second.",
          "note": "Relevant skills reset a roughly 6 s recovery delay. Siphoning and kill rewards restore mana separately."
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
          "effect": "魔力低于 10 点时攻击、移动和挖掘能力下降。低于 5 点时惩罚进一步加强，还会额外承受 20% 伤害。",
          "note": "停用持续耗魔技能，寻找安全的恢复或汲取机会。"
        },
        "en_us": {
          "title": "Low-mana weakness",
          "trigger": "Your mana enters a low reserve range.",
          "effect": "Below 10 mana, attack, movement and mining weaken. Below 5 mana, the penalties grow stronger and incoming damage rises by 20%.",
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
      "id": "red_health",
      "kind": "TRAIT",
      "node": "",
      "icon": "red_health.png",
      "text": {
        "zh_cn": {
          "title": "生命上限修正",
          "trigger": "进入红形态后自动生效。",
          "effect": "相对人形基础值，生命上限减少 4 点。基础值为 20 时，红的上限为 16 点。",
          "note": "装备、属性和其他形态各有修正。判断差值时以人形基础生命为准。"
        },
        "en_us": {
          "title": "Maximum Health Adjustment",
          "trigger": "This applies automatically in Red form.",
          "effect": "Maximum health falls by 4 relative to the human base. A base of 20 leaves Red with 16.",
          "note": "Equipment, attributes and other forms apply their own modifiers. Use base human health as the reference."
        }
      },
      "media": "shared/p-fox_vitals",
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
      "id": "red_potion_bag",
      "kind": "ACTIVE",
      "node": "",
      "icon": "red_potion_bag.png",
      "text": {
        "zh_cn": {
          "title": "专属药水袋",
          "trigger": "第9快捷栏自动获得药水袋。按住 {sneak} 再按 {use} 打开，普通使用快捷栏药水。",
          "effect": "将药水放到袋内最左侧快捷投放栏，可直接饮用或投掷。普通投掷间隔5秒，饮用需要37刻，约1.85秒。",
          "note": "直接使用时只取最左侧快捷槽。离开红形态时药水包被回收，包内剩余物品会掉出来。"
        },
        "en_us": {
          "title": "Dedicated Potion Bag",
          "trigger": "The ninth hotbar slot gains a potion bag. Hold {sneak} and press {use} to open it; use normally to consume the quick-slot potion.",
          "effect": "Place a potion in the leftmost quick slot for direct drinking or throwing. Ordinary throws have a 5-second interval; drinking takes 37 ticks, about 1.85 seconds.",
          "note": "Direct use reads only the leftmost quick slot. When you leave Red form, the bag is removed and its remaining contents drop."
        }
      },
      "media": "4k/red_potion_bag",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "red_potion_throw",
      "kind": "PASSIVE",
      "node": "",
      "icon": "red_potion_throw.png",
      "text": {
        "zh_cn": {
          "title": "手持药水投掷增强",
          "trigger": "手持喷溅或滞留药水直接投掷。",
          "effect": "手持投掷药水的出手速度提高50%。",
          "note": "落点仍受出手高度和抛物线影响。通过药水包投掷时使用包内的独立弹道。"
        },
        "en_us": {
          "title": "Faster Hand-Thrown Potions",
          "trigger": "Throw a splash or lingering potion directly from your hand.",
          "effect": "Hand-thrown potion launch speed increases by 50%.",
          "note": "Release height and the arc still affect landing. Potions thrown from the bag follow a separate trajectory."
        }
      },
      "media": "4k/red_potion_throw",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "red_food",
      "kind": "TRAIT",
      "node": "",
      "icon": "red_food.png",
      "text": {
        "zh_cn": {
          "title": "食物收益降低",
          "trigger": "食用普通食物时自动生效。",
          "effect": "红的普通食物饱食与饱和收益默认降低80%，比原版三阶段使魔的限制更严格。",
          "note": "整点饱食结算会有取整。汲取给予的饱食度属于另一类补充，不能只依赖普通食物的恢复节奏。"
        },
        "en_us": {
          "title": "Reduced Food Benefits",
          "trigger": "This applies when eating ordinary food.",
          "effect": "Red reduces ordinary food and saturation gains by 80%, a stricter limit than the upstream stage-three familiar.",
          "note": "Integer hunger values can round. Absorption grants hunger separately, providing another source alongside ordinary food."
        }
      },
      "media": "shared/p-food_red",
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
