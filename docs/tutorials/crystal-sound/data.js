window.SSCA_TUTORIAL = {
  "form": "ssc_addon:allay_crystal_sound",
  "article": "sp_forms/sp_allay",
  "title": {
    "zh_cn": "水晶之音",
    "en_us": "Crystal Sound"
  },
  "lessons": [
    {
      "id": "purify",
      "kind": "ACTIVE",
      "node": "",
      "icon": "purify.png",
      "text": {
        "zh_cn": {
          "title": "群体净化",
          "trigger": "按 {primary}，自动蓄力1.5秒。",
          "effect": "先清除自身与20格内未受白名单保护目标已有的全部增益、减益，再对敌方NPC施加虚弱II、缓慢I 15秒。成功冷却20秒。",
          "note": "可打断法术和群疗等蓄力，其他悦灵的净化蓄力除外。受伤打断后冷却 4 秒。再次按键可取消。敌方生物在清除后新获得的减益会保留。"
        },
        "en_us": {
          "title": "Group Purification",
          "trigger": "Press {primary} to charge automatically for 1.5 seconds.",
          "effect": "First clear every existing buff and debuff from yourself and unprotected targets within 20 blocks, then apply Weakness II and Slowness I to hostile NPCs for 15 seconds. Success cooldown is 20 seconds.",
          "note": "Interrupts casts and group healing, except another Allay’s cleanse charge. Damage interruption causes a 4 s cooldown. Press again to cancel. New debuffs applied to enemy mobs after the clear remain."
        }
      },
      "media": "4k/purify",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "group_heal",
      "kind": "ACTIVE",
      "node": "",
      "icon": "group_heal.png",
      "text": {
        "zh_cn": {
          "title": "群体治疗",
          "trigger": "至少100能量时按 {secondary}，蓄力3秒。",
          "effect": "成功后消耗全部能量，治疗20格内符合增益白名单规则的目标，回复其最大生命的75%。冷却15秒。",
          "note": "另获抗性提升 I 10 秒和吸收生命 30 秒。黄心按最大生命的 50% 折算，再按每档 4 点生命取整。例如最大生命 20 时获得 12 点，最大生命 10 时获得 4 点。"
        },
        "en_us": {
          "title": "Group Heal",
          "trigger": "With at least 100 energy, press {secondary} and charge for 3 seconds.",
          "effect": "On success, spend all energy and restore 75% of each eligible target’s maximum health within 20 blocks. Cooldown is 15 seconds.",
          "note": "Also gain Resistance I for 10 s and absorption for 30 s. Absorption starts at half of maximum health and rounds in steps of 4. A maximum of 20 gives 12 absorption, while 10 gives 4."
        }
      },
      "media": "4k/group_heal",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "solo_blessing",
      "kind": "PASSIVE",
      "node": "",
      "icon": "solo_blessing.png",
      "text": {
        "zh_cn": {
          "title": "独行祝福与打断反馈",
          "trigger": "范围内没有其他可治疗玩家时完成群疗。",
          "effect": "自身仍获得75%最大生命治疗与黄心，另有力量II、抗性提升II各20秒，投射物伤害增加30%持续20秒。",
          "note": "有其他符合规则的玩家，即使满血，也不触发独行祝福。群疗被伤害打断时只获得抗性提升I和速度I各10秒，失败冷却3秒。未完成的群疗不会扣光能量。"
        },
        "en_us": {
          "title": "Solo Blessing and Interruption",
          "trigger": "Complete Group Heal with no other eligible player in range.",
          "effect": "Receive the same 75%-maximum-health heal and absorption, plus Strength II, Resistance II and 30% projectile damage for 20 seconds.",
          "note": "Another eligible player prevents the solo bonus even at full health. A damage interruption instead grants Resistance I and Speed I for 10 seconds, with a 3-second failure cooldown, without spending all energy."
        }
      },
      "media": "4k/solo_blessing",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "allay_totem",
      "kind": "ACTIVE",
      "node": "",
      "icon": "allay_totem.png",
      "text": {
        "zh_cn": {
          "title": "图腾守护",
          "trigger": "手持不死图腾按 {use} 激活，再放回自己的背包。",
          "effect": "20格内符合增益规则的友方或自身受到致命伤害时，消耗这个激活图腾代为免死。",
          "note": "每次激活间隔 20 秒，同时只能持有一个激活图腾。图腾离开持有者的物品栏后失效。"
        },
        "en_us": {
          "title": "Totem Protection",
          "trigger": "Hold a Totem of Undying and press {use} to activate it, then keep it in your inventory.",
          "effect": "A lethal hit to yourself or an eligible ally within 20 blocks consumes the active totem to prevent death.",
          "note": "Activations are 20 s apart. Only one totem can be active at a time. It deactivates when it leaves the holder’s inventory."
        }
      },
      "media": "4k/allay_totem",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "portable_beacon",
      "kind": "ACTIVE",
      "node": "",
      "icon": "portable_beacon.png",
      "text": {
        "zh_cn": {
          "title": "便携信标",
          "trigger": "手持信标，不潜行按 {use} 开关。激活后留在自己的物品栏内。",
          "effect": "给自己和20格内符合增益规则的单位急迫II，每3秒消耗1能量。开启时暂停能量自动回复。",
          "note": "能量耗尽或信标离开物品栏时自动关闭。已经施加的急迫会保留到剩余时间结束。"
        },
        "en_us": {
          "title": "Portable Beacon",
          "trigger": "Hold a beacon and press {use} without sneaking to toggle it. Keep it in your inventory while active.",
          "effect": "Grant Haste II to yourself and eligible units within 20 blocks, spending 1 energy every 3 seconds. Automatic energy regeneration pauses while active.",
          "note": "The beacon turns off if your energy runs out or it leaves your inventory. Existing Haste lasts until its timer expires."
        }
      },
      "media": "4k/portable_beacon",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "allay_wand",
      "kind": "ACTIVE",
      "node": "",
      "icon": "allay_wand.png",
      "text": {
        "zh_cn": {
          "title": "治疗术（形态工具）",
          "trigger": "选择快捷栏第一格的治疗术，对准20格内友方按 {use}。",
          "effect": "每次消耗12能量，治疗目标8点生命，冷却2.5秒。需无遮挡并符合增益白名单规则。",
          "note": "治疗术是形态自动配发的工具。使用后暂停自然回能 3.5 秒。"
        },
        "en_us": {
          "title": "Healing Wand (Form Tool)",
          "trigger": "Select the automatically supplied first-slot wand, aim at an eligible ally within 20 blocks and press {use}.",
          "effect": "Spend 12 energy to restore 8 health, with a 2.5-second cooldown. A clear line of sight and buff-whitelist eligibility are required.",
          "note": "Your form supplies this tool automatically. Using it pauses natural energy recovery for 3.5 s."
        }
      },
      "media": "4k/allay_wand",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "allay_portable_music",
      "kind": "ACTIVE",
      "node": "",
      "icon": "allay_portable_music.png",
      "text": {
        "zh_cn": {
          "title": "专属唱片机（形态工具）",
          "trigger": "背包光标拿起唱片，对快捷栏第二格的唱片机右键充能。{sneak} 加 {use} 开关，普通 {use} 切换模式。",
          "effect": "每张唱片消耗后增加300充能，上限600。开启时每秒消耗1。20格内符合规则的单位获得移速加10%与急迫I，或每3秒回复1生命并持续获得抗性I与4点黄心。",
          "note": "初次开启时使用加速模式。两次切换模式之间需等待 1 秒。便携唱片机有独立的充能与开关。"
        },
        "en_us": {
          "title": "Portable Jukebox (Form Tool)",
          "trigger": "In inventory, pick up a music disc and right-click the supplied second-slot jukebox. Use {sneak} + {use} to toggle it, or {use} normally to switch mode.",
          "effect": "Consume a disc for 300 charge, up to 600. Active playback spends 1 each second. Eligible units within 20 blocks gain 10% movement speed and Haste I, or restore 1 health every 3 seconds with Resistance I and 4 absorption health.",
          "note": "It starts in speed mode. Wait 1 s between mode switches. The portable jukebox has its own charge and toggle."
        }
      },
      "media": "4k/allay_portable_music",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "allay_energy",
      "kind": "PASSIVE",
      "node": "",
      "icon": "allay_energy.png",
      "text": {
        "zh_cn": {
          "title": "水晶能量",
          "trigger": "能量未满且没有恢复限制时自动生效。",
          "effect": "能量上限200，符合恢复条件时每8刻回复3点。",
          "note": "净化完成后暂停恢复 3.5 秒。群疗与应急食品也会暂停恢复。携带开启的便携信标或为书内法术蓄力时，能量不会自然回复。"
        },
        "en_us": {
          "title": "Crystal Energy",
          "trigger": "Recovery starts automatically when energy is below its cap and regeneration is available.",
          "effect": "Maximum energy is 200; eligible regeneration restores 3 every 8 ticks.",
          "note": "Finishing a cleanse pauses recovery for 3.5 s. Group healing and emergency food also pause it. An active beacon or a spellbook channel prevents natural regeneration."
        }
      },
      "media": "shared/world-allay_energy",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "每 8 刻回复 3 点。净化后能量停在 92，约 3.5 秒后恢复增长，片末达到 101。",
        "en_us": "Energy rose by 3 every 8 ticks. Purify paused it at 92 for about 3.5 seconds. It reached 101 by the end."
      }
    },
    {
      "id": "allay_emergency",
      "kind": "PASSIVE",
      "node": "",
      "icon": "allay_emergency.png",
      "text": {
        "zh_cn": {
          "title": "应急食品",
          "trigger": "饱食度耗尽且至少有50能量时等待自动触发。",
          "effect": "消耗50能量，恢复1点饱食度。",
          "note": "每秒检查一次触发条件。生效后暂停能量恢复 3.5 秒。"
        },
        "en_us": {
          "title": "Emergency Food",
          "trigger": "Run out of hunger while carrying at least 50 energy.",
          "effect": "Automatically spend 50 energy to restore 1 hunger point.",
          "note": "Checks once per second. When triggered, it pauses energy regeneration for 3.5 s."
        }
      },
      "media": "shared/p-energy",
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
      "id": "allay_guard",
      "kind": "PASSIVE",
      "node": "",
      "icon": "allay_guard.png",
      "text": {
        "zh_cn": {
          "title": "水晶护佑",
          "trigger": "单次受到常规伤害时自动判定。",
          "effect": "常规单次伤害上限为自身最大生命的25%。",
          "note": "例如最大生命为 10 时，常规单次伤害最高 2.5 点。虚空和强制死亡不受此上限保护。"
        },
        "en_us": {
          "title": "Crystal Protection",
          "trigger": "Applies automatically to each ordinary hit.",
          "effect": "A normal individual hit is capped at 25% of the form’s maximum health.",
          "note": "At 10 maximum health, an ordinary hit is capped at 2.5 damage. Void damage and forced death bypass the cap."
        }
      },
      "media": "shared/p-ward",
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
      "id": "allay_ranged",
      "kind": "PASSIVE",
      "node": "",
      "icon": "allay_ranged.png",
      "text": {
        "zh_cn": {
          "title": "远程命中回复",
          "trigger": "用箭等远程攻击命中敌人。",
          "effect": "远程命中每3.5秒可恢复最大能量的8%，并回复1点生命。200能量上限时回复16。",
          "note": "两次命中回复之间有 3.5 秒间隔。自然回能另算，符合条件时每次回复 3 点。"
        },
        "en_us": {
          "title": "Ranged-hit Recovery",
          "trigger": "Hit an enemy with a ranged attack such as an arrow.",
          "effect": "Once every 3.5 seconds, a projectile hit restores 8% maximum energy and 1 health. At a 200-energy maximum, that is 16 energy.",
          "note": "Allow 3.5 s between on-hit restores. Natural regeneration is separate and grants 3 energy per eligible pulse."
        }
      },
      "media": "shared/spell-arrow_recovery",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "三次真实弓箭命中。第一次和间隔足够的第三次触发额外能量回复，紧接着的第二次没有。",
        "en_us": "The first and third arrows triggered extra energy recovery. The second landed inside the cooldown."
      }
    },
    {
      "id": "allay_sight",
      "kind": "PASSIVE",
      "node": "",
      "icon": "allay_sight.png",
      "text": {
        "zh_cn": {
          "title": "生命感知",
          "trigger": "观察20格内不同血量比例生物的轮廓。",
          "effect": "大于80%为绿色。大于40%且不超过80%为橙色。不超过40%为红色。",
          "note": "轮廓颜色表示目标当前生命占上限的比例。只要仍在范围内，隔着墙也能辨认。"
        },
        "en_us": {
          "title": "Health Perception",
          "trigger": "Observe creatures within 20 blocks at different health percentages.",
          "effect": "Above 80% is green; above 40% through 80% is orange; 40% or less is red.",
          "note": "Outline color tracks the percentage of maximum health remaining. You can see the outline through walls within range."
        }
      },
      "media": "shared/p-allay_sight",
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
      "id": "allay_melee",
      "kind": "TRAIT",
      "node": "",
      "icon": "allay_melee.png",
      "text": {
        "zh_cn": {
          "title": "高级武器近战惩罚",
          "trigger": "使用近战攻击命中目标时自动生效。",
          "effect": "主手武器采掘等级大于1时，近战伤害乘0.5。",
          "note": "铁、钻石等符合条件武器受到这一惩罚。这不是所有空手攻击统一减半。饮食与装备限制仍保留，缩放食物不再额外豁免。创造飞行下的采掘减速与其他乘区分别计算。"
        },
        "en_us": {
          "title": "Advanced-weapon Melee Penalty",
          "trigger": "Applies when a melee attack connects.",
          "effect": "A main-hand weapon above harvest level 1 multiplies melee damage by 0.5.",
          "note": "This affects eligible weapons such as iron and diamond; it does not universally halve unarmed attacks. Existing diet and equipment restrictions remain; morph-scaling food no longer adds a diet exemption, and creative-flight mining slowdown stacks multiplicatively."
        }
      },
      "media": "shared/spell-melee_test",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "同一把铁剑、同一类目标。人形造成 6 点伤害，水晶之音造成 3 点。",
        "en_us": "An iron sword dealt 6 damage as a human and 3 as Crystal Sound."
      }
    },
    {
      "id": "allay_trade",
      "kind": "PASSIVE",
      "node": "",
      "icon": "allay_trade.png",
      "text": {
        "zh_cn": {
          "title": "交易优惠",
          "trigger": "对村民按 {use} 打开交易界面。",
          "effect": "交互时获得短暂的村庄英雄II，用于本次交易优惠。",
          "note": "村庄英雄只在交易交互时短暂提供。付款前看清当前报价和物品数量。"
        },
        "en_us": {
          "title": "Trading Discount",
          "trigger": "Press {use} on a villager to open trading.",
          "effect": "The interaction grants a brief Hero of the Village II effect for the transaction discount.",
          "note": "Hero of the Village applies briefly during the interaction. Check the listed price and item count before trading."
        }
      },
      "media": "shared/world-allay_trade",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "同一农民原收 20 份小麦。水晶之音交互时获得村庄英雄 II，本次报价降至 13 份。",
        "en_us": "The farmer asked for 20 wheat. When Crystal Sound gained Hero of the Village II, the same offer dropped to 13."
      }
    },
    {
      "id": "allay_relay",
      "kind": "PASSIVE",
      "node": "",
      "icon": "allay_relay.png",
      "text": {
        "zh_cn": {
          "title": "伤害治疗联动",
          "trigger": "用书内法术使敌人损失生命，身边有符合条件的受伤友方玩家。",
          "effect": "敌人实际扣血的25%，平均治疗自身16格内受伤的白名单玩家，包含自己。每名玩家每次至少0.25生命，且不超过生命上限。",
          "note": "满血玩家、宠物和召唤物不占治疗份额。产生治疗时，整次施法额外增加一次已付崩解的 15%。自伤、友伤、吸收抵消的伤害及过量伤害不计入治疗。"
        },
        "en_us": {
          "title": "Damage-to-healing Link",
          "trigger": "Deal health damage with a spellbook spell near an eligible injured ally.",
          "effect": "Share 25% of actual health lost among injured whitelisted players within 16 blocks, including yourself. Each receives at least 0.25 health per event, capped at maximum health.",
          "note": "Full-health players, pets and summons take no share. A successful heal adds 15% of the paid disintegration once per cast. Self-damage, friendly fire, absorbed damage and overkill do not count."
        }
      },
      "media": "shared/world-allay_relay",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "只有自己受伤时，火球首击扣敌 5 点生命，联动回复 1.25 点。本次施法额外增加 2.25 点崩解。",
        "en_us": "Only the caster needed healing. The first hit dealt 5 damage, healing the caster for 1.25 and adding 2.25 disintegration."
      }
    },
    {
      "id": "crystal_summon_affinity",
      "kind": "PASSIVE",
      "node": "",
      "icon": "crystal_summon_affinity.png",
      "text": {
        "zh_cn": {
          "title": "召唤亲和",
          "trigger": "使用魔法书里的召唤系法术。",
          "effect": "召唤效果提高 1 级，最多 5 级且不超过法术自身上限。例如二级召唤月灵按三级效果召出 2 只。",
          "note": "卷轴等级保持不变，效果等级和计算费用用的等级分开结算。"
        },
        "en_us": {
          "title": "Summoning Affinity",
          "trigger": "Cast a summoning spell from your book.",
          "effect": "Gain one effective summoning level, up to the spell’s cap and at most level 5. A level 2 Summon Lunar Spirit therefore calls two spirits.",
          "note": "The scroll keeps its original level. Effect level and the level used to calculate cost are handled separately."
        }
      },
      "media": "shared/spell-moon_bonus",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "相同二级召唤月灵，人形召唤 1 只，水晶之音与寄生果蝠各召唤 2 只。",
        "en_us": "The level II scroll produced one spirit as a human and two each as Crystal Sound and Parasitic Fruit."
      }
    },
    {
      "id": "lunar_cooldown",
      "kind": "PASSIVE",
      "node": "",
      "icon": "lunar_cooldown.png",
      "text": {
        "zh_cn": {
          "title": "月辉冷却亲和",
          "trigger": "施放月华治愈等月辉系法术。",
          "effect": "月辉系法术冷却乘0.9。",
          "note": "一级月华治愈的基础冷却从 12 秒降至 10.8 秒。净化、群体治疗与图腾的冷却各自独立。"
        },
        "en_us": {
          "title": "Lunar Cooldown Affinity",
          "trigger": "Cast a lunar spell such as Lunar Mend.",
          "effect": "Lunar spell cooldown is multiplied by 0.9.",
          "note": "Level 1 Lunar Mend drops from 12 s to 10.8 s of base cooldown. Cleanse, group healing and totem activation each have independent cooldowns."
        }
      },
      "media": "shared/spell-cooldown_lunar",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "同级月华治愈的初始冷却，人形 12 秒，水晶之音 10.8 秒。",
        "en_us": "Lunar Mend started a 12 second cooldown for the human and 10.8 seconds for Crystal Sound."
      }
    }
  ]
};
