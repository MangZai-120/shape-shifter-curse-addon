window.SSCA_TUTORIAL = {
  "form": "ssc_addon:snow_fox_frostspine",
  "article": "sp_forms/sp_frostspine",
  "title": {
    "zh_cn": "寒棘狐",
    "en_us": "Frostspine"
  },
  "lessons": [
    {
      "id": "thorn_grow",
      "kind": "ACTIVE",
      "node": "",
      "icon": "thorn_grow.png",
      "text": {
        "zh_cn": {
          "title": "凝聚冰锥",
          "trigger": "任意配装下长按主要技能键超过0.25秒，松开停止凝聚。",
          "effect": "每1.2秒凝聚1根环绕冰锥，最多5根。满额继续凝聚会替换最旧一根。",
          "note": "每根存在 60 秒。默认凝聚间隔 1.2 秒，佩戴寒棘项圈时为 2.1 秒。点射使用独立的 0.2 秒间隔。"
        },
        "en_us": {
          "title": "Growing Ice Thorns",
          "trigger": "Hold the primary slot key for over 0.25s with any loadout. Release to stop.",
          "effect": "Grow one orbiting thorn every 1.2 seconds, up to 5. Continued growth replaces the oldest thorn.",
          "note": "Each thorn lasts 60 s. Formation takes 1.2 s by default or 2.1 s with a Frost Spine Collar. Single shots use a separate 0.2 s interval."
        }
      },
      "media": "4k/thorn_grow",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "thorn_fire",
      "kind": "ACTIVE",
      "node": "",
      "icon": "thorn_fire.png",
      "text": {
        "zh_cn": {
          "title": "发射与碎裂结冰",
          "trigger": "装备冰刺，准备环绕冰锥后点按冰刺所在槽的技能键。",
          "effect": "按最旧优先发射，间隔0.2秒。普通冰锥基础伤害8，初速每秒16格。",
          "note": "飞过 16 格后开始下坠，最远 128 格或 5 秒。碎裂点 1.5 格内，水变成冰、熔岩源变成黑曜石、流动熔岩变成圆石。"
        },
        "en_us": {
          "title": "Firing and Freezing Liquids",
          "trigger": "Equip Ice Spike and tap its slot key with orbiting thorns ready.",
          "effect": "Fire the oldest thorn first, with a 0.2-second interval. Normal thorns deal 8 base damage at an initial speed of 16 blocks per second.",
          "note": "The shot drops after 16 blocks and expires at 128 blocks or 5 s. Within 1.5 blocks of shattering, water freezes, lava sources become obsidian and flowing lava becomes cobblestone."
        }
      },
      "media": "4k/thorn_grow",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "frost_forge",
      "kind": "ACTIVE",
      "node": "",
      "icon": "frost_forge.png",
      "text": {
        "zh_cn": {
          "title": "凝棘",
          "trigger": "装备凝棘并准备好环绕冰锥。凝棘固定在副槽，长按 {secondary} 蓄力，松开发射。",
          "effect": "每秒消耗1根冰锥，最多5级。基础伤害为8×(1+消耗数)，满蓄力48。每级飞行速度增加50%。",
          "note": "蓄力时移速降为10%，不能同时凝聚普通冰锥。未消耗就松开会取消。强化冰锥无下坠，最长10秒，碎裂结冰范围随等级增大。"
        },
        "en_us": {
          "title": "Frost Forge",
          "trigger": "Equip Frost Forge and prepare orbiting thorns. It uses the secondary slot. Hold {secondary} to charge and release to fire.",
          "effect": "Consume one thorn per second, up to level 5. Base damage is 8 × (1 + consumed count), reaching 48; each level adds 50% flight speed.",
          "note": "Charging reduces movement speed to 10% and prevents normal thorn growth. Releasing before consuming a thorn cancels. The enhanced projectile has no gravity, lasts up to 10 seconds and freezes a larger area at higher levels."
        }
      },
      "media": "4k/frost_forge",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "frost_hunt_mark",
      "kind": "ACTIVE",
      "node": "",
      "icon": "frost_hunt_mark.png",
      "text": {
        "zh_cn": {
          "title": "猎印",
          "trigger": "用月髓忆环学习猎印，脱战装入任一槽。瞄准 32 格内可见敌人，点按 {primary}。",
          "effect": "标记持续6秒。手动发射的冰刺、凝棘和悬棘优先追向猎物，每发最多追踪3秒。成功标记后冷却12秒。",
          "note": "标记不耗冰锥，不会自动发射。急转可躲开追踪，冰锥碰墙碎裂。印记到期不影响已经射出的冰锥。"
        },
        "en_us": {
          "title": "Hunt Mark",
          "trigger": "Learn the mark with a Moonmarrow Memory Ring and equip it in either slot out of combat. Aim at a visible enemy within 32 blocks and tap {primary}.",
          "effect": "For 6s, your Ice Spike, Frost Forge and Suspended Thorn shots track the target for up to 3s each. A successful mark starts a 12s cooldown.",
          "note": "Marking costs no thorns. Fire manually. Sharp turns can evade a shot and walls stop it. Shots already in flight keep tracking after the mark expires."
        }
      },
      "media": "4k/frost_hunt_mark",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "suspended_thorn",
      "kind": "ACTIVE",
      "node": "",
      "icon": "suspended_thorn.png",
      "text": {
        "zh_cn": {
          "title": "悬棘",
          "trigger": "用月髓忆环学习悬棘，脱战装入任一槽。长按主技能键准备冰锥，点按 {secondary} 在准星前方 6 格布置悬棘，遇墙停在墙前。",
          "effect": "再按从悬点射向标记猎物或准星落点，前40格不下坠，基础伤害10点，对非玩家生物默认造成15点伤害，有环绕冰锥时冷却1秒，空仓6秒，补锥可缩短冷却。悬点与目标之间有墙时仍会被挡住。",
          "note": "取最旧的一根。悬棘图标旁的辅助条显示可发射的剩余时间，最长10秒，冰锥寿命不足时提前结束。离身后不护体或供能。未射出时保留余寿回收，满额或寿尽则消散，冷却1秒。"
        },
        "en_us": {
          "title": "Suspended Thorn",
          "trigger": "Learn Suspended Thorn with a Moonmarrow Memory Ring and equip it out of combat. Hold the main skill key to form thorns. Tap {secondary} to place one 6 blocks ahead or just before a wall.",
          "effect": "Tap again to shoot from the anchor toward your marked prey or crosshair. Deals 10 base damage (15 against mobs by default) with no drop for 40 blocks. Walls block the shot. Cooldown 1s with orbiting thorns, 6s without. Restoring a thorn shortens the cooldown.",
          "note": "Uses the oldest thorn. The bar beside Suspended Thorn counts down the shorter of 10s or the remaining thorn lifetime. Detached thorns grant no armor or spell discount. Unfired thorns return without refreshing their lifetime, or fade if full or expired. Cooldown 1s."
        }
      },
      "media": "4k/suspended_thorn",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "thorn_armor",
      "kind": "PASSIVE",
      "node": "",
      "icon": "thorn_armor.png",
      "text": {
        "zh_cn": {
          "title": "寒棘护体",
          "trigger": "身边有环绕冰锥时受到近战攻击。",
          "effect": "每根冰锥减少4%近战伤害，上限20%。",
          "note": "发射、消耗或失去冰锥后，保护按剩余根数下降。五根时可将 5 点近战伤害降至 4 点。"
        },
        "en_us": {
          "title": "Thorn Armor",
          "trigger": "Take a melee hit while you have orbiting thorns.",
          "effect": "Each thorn reduces melee damage by 4%, up to 20%.",
          "note": "Firing, spending or losing thorns reduces protection. With five thorns, a 5-point melee hit falls to 4."
        }
      },
      "media": "shared/p-thorn_guard",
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
      "id": "thorn_retaliation",
      "kind": "PASSIVE",
      "node": "",
      "icon": "thorn_retaliation.png",
      "text": {
        "zh_cn": {
          "title": "反刺与棘爆",
          "trigger": "让同一敌人连续三次近战命中，间隔至少0.5秒。",
          "effect": "前两次附加缓慢I。叠满3层触发棘爆，造成2点基础反伤并施加1秒霜冻，然后清零。",
          "note": "超过2.5秒未续层会清零。同一攻击者0.5秒内不会重复叠层。按白名单保护友方，非玩家伤害加成可能提高实际反伤。"
        },
        "en_us": {
          "title": "Retaliation and Thorn Burst",
          "trigger": "Take three melee hits from the same enemy, at least 0.5 seconds apart.",
          "effect": "The first two apply Slowness I. Three layers trigger a burst for 2 base retaliation damage and 1 second of Frost Freeze, then reset.",
          "note": "Layers expire after 2.5 seconds without renewal. The same attacker cannot add another layer within 0.5 seconds. Whitelist protection applies, and non-player damage bonuses can increase actual retaliation damage."
        }
      },
      "media": "shared/battle-combat_thorn_burst",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "同一只尸壳连续近战命中三次。前两击使它缓慢，第三击触发 1 秒霜冻，实扣 3 点生命，已包含对怪伤害加成。",
        "en_us": "Three melee hits from one husk. The first two slowed it. The third triggered Frost Freeze for 1 s and dealt 3 retaliation damage including the mob bonus."
      }
    },
    {
      "id": "thorn_catalysis",
      "kind": "PASSIVE",
      "node": "",
      "icon": "thorn_catalysis.png",
      "text": {
        "zh_cn": {
          "title": "冰锥催化",
          "trigger": "带着环绕冰锥，起手施放冰系法术。",
          "effect": "每根消耗18秒剩余寿命，本次崩解增长减少5%。5根合计减少25%。",
          "note": "剩余寿命不足 18 秒的冰锥也能提供完整减耗，随后碎裂结冰。起手时支付，中断不退还。"
        },
        "en_us": {
          "title": "Thorn Catalysis",
          "trigger": "Start an ice spell with orbiting thorns.",
          "effect": "Each thorn spends 18 seconds of remaining life and reduces this spell’s disintegration growth by 5%, up to 25% with five.",
          "note": "A thorn with under 18 s left still grants the full discount before shattering and freezing the area. The cost is paid at cast start and is not refunded on interruption."
        }
      },
      "media": "shared/battle-combat_thorn_catalyst",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "同等级冰锥法术，空仓时崩解度增加 15。带五根环绕冰锥时增加 11.25，每根冰锥额外消耗 18 秒寿命。",
        "en_us": "The same frost spell added 15 load with no orbiting thorns and 11.25 with five. Each thorn spent an extra 18 s of lifetime."
      }
    },
    {
      "id": "cold_healing",
      "kind": "PASSIVE",
      "node": "",
      "icon": "cold_healing.png",
      "text": {
        "zh_cn": {
          "title": "霜寒代谢",
          "trigger": "生命未满时进入寒冷群系或站到细雪上。",
          "effect": "群系温度低于0.2，或站在细雪上时，每3秒恢复1点生命。",
          "note": "主技能处在发射冷却时，这项恢复会暂停。饱食度提供的自然回血另算。"
        },
        "en_us": {
          "title": "Cold Metabolism",
          "trigger": "Enter a cold biome or stand on powder snow while injured.",
          "effect": "Restore 1 health every 3 seconds when biome temperature is below 0.2 or while standing on powder snow.",
          "note": "This recovery pauses during the primary firing cooldown. Hunger-based regeneration is separate."
        }
      },
      "media": "shared/p-crystal_heal",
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
      "id": "snow_stride",
      "kind": "PASSIVE",
      "node": "",
      "icon": "snow_stride.png",
      "text": {
        "zh_cn": {
          "title": "冰雪疾行",
          "trigger": "站在冰、雪或细雪上移动。",
          "effect": "站在冰、雪或细雪上时，移动速度增加15%。",
          "note": "移速加成和冰面惯性分别生效。准备转向时给自己留出刹车距离。"
        },
        "en_us": {
          "title": "Snow Stride",
          "trigger": "Move over ice, snow or powder snow.",
          "effect": "Movement speed increases by 15% on ice, snow or powder snow.",
          "note": "The speed bonus and ice sliding apply separately. Leave room to slow down before turning."
        }
      },
      "media": "shared/field-t2_snow",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "从草地踏上雪地时，速度读数由 10 提高到 11.5。",
        "en_us": "Moving onto snow raised the speed readout from 10 to 11.5."
      }
    },
    {
      "id": "frostspine_npc_damage",
      "kind": "PASSIVE",
      "node": "",
      "icon": "frostspine_npc_damage.png",
      "text": {
        "zh_cn": {
          "title": "对非玩家生物的伤害加成",
          "trigger": "攻击未受白名单保护的敌方生物。",
          "effect": "对敌方非玩家生物造成的伤害默认乘1.5。",
          "note": "对怪伤害倍率与书内寒霜法术的亲和加成分别结算。"
        },
        "en_us": {
          "title": "Damage to Non-player Creatures",
          "trigger": "Attack an enemy mob outside friendly protection.",
          "effect": "Damage to hostile non-player creatures is multiplied by 1.5 by default.",
          "note": "The bonus against mobs applies separately from frost affinity on spellbook casts."
        }
      },
      "media": "shared/battle-combat_thorn_damage",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "等木剑攻击冷却回满，再打无甲尸壳。人形造成 4 点伤害，寒棘狐造成 6 点。对玩家不适用这项倍率。",
        "en_us": "A fully charged wooden sword dealt 4 to an unarmored husk in human form and 6 as Frostspine. This bonus applies to enemy mobs."
      }
    },
    {
      "id": "frostspine_affinity",
      "kind": "PASSIVE",
      "node": "",
      "icon": "frostspine_affinity.png",
      "text": {
        "zh_cn": {
          "title": "冰系伤害亲和",
          "trigger": "用魔法书施放冰锥等寒霜法术。",
          "effect": "冰系法术伤害默认乘1.15，与对非玩家伤害的1.5倍乘区分别结算。",
          "note": "书内寒霜伤害亲和一直生效。消耗环绕冰锥获得的催化减耗需要身边还有可用冰锥。"
        },
        "en_us": {
          "title": "Ice Damage Affinity",
          "trigger": "Cast a frost spell such as Frost Spike from your book.",
          "effect": "Ice spell damage is multiplied by 1.15, separately from the 1.5 non-player damage multiplier.",
          "note": "Frost affinity applies to spellbook damage independently. The catalyst discount requires an available orbiting thorn."
        }
      },
      "media": "shared/spell-winter_spell",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "同级冰锥命中无甲生物，人形 6，寒霜之灵和寒棘狐均为 10.35。后两者同时受冰系亲和与生物伤害加成。",
        "en_us": "The same Ice Spike hit for 6 as a human and 10.35 as either fox. Both ice affinity and the non-player bonus apply."
      }
    }
  ]
};
