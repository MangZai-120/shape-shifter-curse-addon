window.SSCA_TUTORIAL = {
  "form": "ssc_addon:familiar_fox_mancianima",
  "article": "sp_forms/sp_familiar_fox_mancianima",
  "title": {
    "zh_cn": "契灵",
    "en_us": "Mancianima"
  },
  "lessons": [
    {
      "id": "contract_mark",
      "kind": "ACTIVE",
      "node": "",
      "icon": "contract_mark.png",
      "text": {
        "zh_cn": {
          "title": "三段契灵烙印",
          "trigger": "瞄准目标按 {primary}，阶段就绪后再次按键升红，再按一次开始伤害引导。",
          "effect": "首次标记消耗15魔力。24格内标记转为橙色，等待3秒可升红。再等3秒可启动2秒引导，成功结算伤害后回满魔力。",
          "note": "每阶段都要再次按键。红标持续 15 秒，距离超过 24 格会退回黄标。首次标记默认冷却 5 秒，成功完成伤害引导再追加 15 秒。"
        },
        "en_us": {
          "title": "Three-Stage Contract Mark",
          "trigger": "Aim and press {primary}. Press again when the stage is ready to turn it red, then press once more to channel damage.",
          "effect": "The initial mark costs 15 mana. Within 24 blocks it turns orange; after 3 seconds it can become red. Wait another 3 seconds to start a 2-second channel. Successful completion refills native mana.",
          "note": "Press again for each stage. A red mark lasts 15 s and falls back to yellow beyond 24 blocks. The initial mark has a 5 s cooldown. Completing the damage channel adds 15 s."
        }
      },
      "media": "4k/soul_teleport",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "soul_teleport",
      "kind": "ACTIVE",
      "node": "",
      "icon": "soul_teleport.png",
      "text": {
        "zh_cn": {
          "title": "魂跃：两种模式",
          "trigger": "直线模式按 {secondary}。平台模式按住预览、松开确认。",
          "effect": "默认消耗5魔力，最远8格，普通冷却3.5秒。平台模式会显示只有自己能看到的紫色落点。",
          "note": "在客户端设置中切换模式。没有可用平台时拒绝传送，不扣魔力、不进入冷却。不要把普通魂跃与红标追击的费用和冷却混为一项。"
        },
        "en_us": {
          "title": "Soul Leap: Two Modes",
          "trigger": "Press {secondary} in Raycast mode. In Platform mode, hold to preview and release to confirm.",
          "effect": "Default cost is 5 mana, maximum distance is 8 blocks and ordinary cooldown is 3.5 seconds. Platform mode shows a private purple landing preview.",
          "note": "Select the mode in client settings. Without a valid platform, no mana or cooldown is spent. Ordinary Soul Leap and red-mark pursuit have separate costs and cooldown rules."
        }
      },
      "media": "4k/soul_teleport",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "red_execution",
      "kind": "ACTIVE",
      "node": "",
      "icon": "red_execution.png",
      "text": {
        "zh_cn": {
          "title": "红标追击与击杀奖励",
          "trigger": "瞄准自己的有效红标目标，按 {secondary}。",
          "effect": "消耗20魔力，经过1秒引导后绕到目标后方，按目标已损失生命的50%计算伤害。追击实际击杀时，刷新主、副技能与联动冷却，并补满抗伤和魔力。",
          "note": "对非玩家目标的伤害计算上限默认74，对玩家为37，最终掉血还受伤害修正影响。联动有独立10秒冷却。普通传送仍按3.5秒冷却。仅给目标上标记或普通击杀不等于完成这次追击奖励。"
        },
        "en_us": {
          "title": "Red-Mark Pursuit and Kill Rewards",
          "trigger": "Aim at your own valid red-marked target and press {secondary}.",
          "effect": "Spend 20 mana and channel for 1 second to leap behind the target. Damage is based on 50% of its missing health. A kill from this pursuit resets primary, secondary and link cooldowns, and refills resistance and mana.",
          "note": "Default damage-calculation caps are 74 against NPCs and 37 against players, before further modifiers. The link has its own 10-second cooldown while ordinary teleport uses 3.5 seconds. Marking or an unrelated ordinary kill does not grant this pursuit reward."
        }
      },
      "media": "4k/contract_mark",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "contract_guard",
      "kind": "PASSIVE",
      "node": "",
      "icon": "contract_guard.png",
      "text": {
        "zh_cn": {
          "title": "抗伤层数与恢复",
          "trigger": "受到其他生物或玩家的有效攻击时自动触发。",
          "effect": "默认有2层抗伤，每层挡下一次生物攻击，并提供4刻短暂保护。未受击15秒后，可按15秒间隔恢复一层。",
          "note": "抗伤层数耗尽后会正常受伤。环境伤害无法被挡住，但会重置恢复等待。主动攻击敌人不会打断恢复。"
        },
        "en_us": {
          "title": "Resistance Charges and Recovery",
          "trigger": "An eligible attack from another creature or player triggers this automatically.",
          "effect": "Two default resistance charges each block a creature attack and grant 4 ticks of protection. After 15 seconds without being hit, one charge can return every 15 seconds.",
          "note": "Once your charges run out, attacks hurt normally. Environmental damage bypasses the guard and resets its recovery delay. Attacking an enemy does not interrupt recovery."
        }
      },
      "media": "shared/p-mguard",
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
      "id": "contract_duel",
      "kind": "PASSIVE",
      "node": "",
      "icon": "contract_duel.png",
      "text": {
        "zh_cn": {
          "title": "红标攻防修正",
          "trigger": "把同一个目标的烙印提升到红色后，与它交战。",
          "effect": "契灵对自己的红标目标伤害乘1.25。该目标对契灵的伤害乘0.75。",
          "note": "倍率只随你施加的有效红标生效。其他敌人的伤害不会一并降低，完全格挡仍单独判定。"
        },
        "en_us": {
          "title": "Red-Mark Damage Modifiers",
          "trigger": "Fight a target after raising its mark to red.",
          "effect": "Mancianima deals 1.25 times damage to its own red-marked target. That target deals 0.75 times damage to Mancianima.",
          "note": "These modifiers apply only against your active red mark. Other opponents keep their normal damage. A full block resolves separately."
        }
      },
      "media": "shared/battle-combat_contract_mark",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "抗伤层数为零。契灵红标生效前后，对同一敌人打出 3.2、4 点伤害，承受的伤害由 4 降至 3 点。准星指向目标时轮廓会变绿。",
        "en_us": "With no guard charges, damage dealt rose from 3.2 to 4 on the red mark. Incoming damage fell from 4 to 3. Aiming at the mob highlights it in green."
      }
    },
    {
      "id": "homing",
      "kind": "PASSIVE",
      "node": "",
      "icon": "homing.png",
      "text": {
        "zh_cn": {
          "title": "追踪投射物法术",
          "trigger": "准星附近有可见敌人时，施放投射物类书内法术。",
          "effect": "在法术射程内、准星周围15度范围中选择可见合法目标，优先靠近准星中心者。额外支付10点原生魔力，使投射物追踪目标。",
          "note": "锁到目标却魔力不足时拒绝起手。没有合法目标时正常直射，不扣追踪费。普通箭矢不因此获得追踪。投射物达到最大飞行距离后仍会消失。"
        },
        "en_us": {
          "title": "Homing Projectile Spells",
          "trigger": "Cast a projectile book spell with a visible enemy near the crosshair.",
          "effect": "Within the spell range and a 15-degree cone, choose a visible legal target closest to the crosshair centre. Pay 10 extra native mana for the projectile to follow it.",
          "note": "A locked target with insufficient mana prevents casting. With no legal target, fire straight without the homing payment. Ordinary arrows do not gain this spell behaviour. Maximum travel distance still applies."
        }
      },
      "media": "shared/field-t9_target",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "准星在尸壳左侧。施法时魔力从 87 降到 77，火球仍命中，随后出现灼烧伤害。",
        "en_us": "The crosshair sits left of the husk. Mana drops from 87 to 77. The fireball connects and the husk then takes burn damage."
      }
    },
    {
      "id": "mancianima_mana",
      "kind": "PASSIVE",
      "node": "",
      "icon": "mancianima_mana.png",
      "text": {
        "zh_cn": {
          "title": "魔力与劫掠者回馈",
          "trigger": "魔力未满时自动恢复，附近有劫掠者时还可获得额外回馈。",
          "effect": "契灵使用原生魔力驱动烙印、魂跃与追踪。附近10格每有一位劫掠者，每3秒额外回复1魔力，单次最多5点。",
          "note": "自然恢复、附近劫掠者的回馈与特定技能完成后的回满分别结算。刚变形时的当前魔力可能低于上限。"
        },
        "en_us": {
          "title": "Mana and Nearby Raider Recovery",
          "trigger": "Mana recovers while below the cap. Nearby raiders can supply an additional return.",
          "effect": "Native mana drives marks, Soul Leap and homing. Every 3 seconds, each raider within 10 blocks adds 1 mana, up to 5 per pulse.",
          "note": "Natural regeneration, nearby raider returns and full refills from specific abilities resolve separately. Starting mana may be below the cap after transforming."
        }
      },
      "media": "shared/p-mancianima_mana",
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
      "id": "contract_melee",
      "kind": "TRAIT",
      "node": "",
      "icon": "contract_melee.png",
      "text": {
        "zh_cn": {
          "title": "徒手与持械近战",
          "trigger": "空手或持械近战命中敌人。",
          "effect": "徒手使用固定绕甲伤害：默认对玩家基础2点，对非玩家生物基础4点。持械攻击伤害乘0.8。",
          "note": "目标带有你的红色烙印时，仍会额外结算红标对决的伤害修正。"
        },
        "en_us": {
          "title": "Unarmed and Held-Item Melee",
          "trigger": "Hit an enemy in melee with an empty hand or a weapon.",
          "effect": "Unarmed attacks use fixed armor-bypassing base damage: 2 against players and 4 against NPCs by default. Held-item attacks multiply damage by 0.8.",
          "note": "Against your own red mark, the duel damage modifier applies separately."
        }
      },
      "media": "shared/battle-combat_contract_attack",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "人形与契灵对无甲尸壳徒手打出 1、4 点。换木剑后分别为 4、3.2 点。两组都没有施加红标。",
        "en_us": "Unarmed hits dealt 1 as a human and 4 as Mancianima. With a wooden sword the figures were 4 and 3.2. No red mark was active."
      }
    },
    {
      "id": "contract_projectiles",
      "kind": "TRAIT",
      "node": "",
      "icon": "contract_projectiles.png",
      "text": {
        "zh_cn": {
          "title": "普通远程武器削弱",
          "trigger": "用弓、弩或三叉戟发动远程攻击。",
          "effect": "弓、弩和三叉戟类持久投射物，初速与伤害参数分别乘0.8。",
          "note": "弹速与伤害参数分别计算，落点速度、护甲也会改变实际扣血。这条规则与书内法术追踪分开。"
        },
        "en_us": {
          "title": "Ordinary Ranged-Weapon Penalty",
          "trigger": "Make a ranged attack with a bow, crossbow or trident.",
          "effect": "Persistent projectiles from bows, crossbows and tridents multiply both launch speed and the damage parameter by 0.8.",
          "note": "Speed and damage parameters change separately. Impact speed and armor also affect health lost. Spellbook homing follows its own rules."
        }
      },
      "media": "shared/battle-combat_contract_bow",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "两次满弓，首个飞行刻测得人形箭速 2.986、契灵 2.376 格/刻。伤害参数为 2 和 1.6，最终扣血还受弹速和暴击影响。",
        "en_us": "Two full draws. First-tick speed was 2.986 blocks/tick as a human and 2.376 as Mancianima. Damage parameters were 2 and 1.6. Impact speed and critical hits affect the final damage."
      }
    },
    {
      "id": "contract_immunity",
      "kind": "PASSIVE",
      "node": "",
      "icon": "contract_immunity.png",
      "text": {
        "zh_cn": {
          "title": "扩展状态免疫",
          "trigger": "受到可免疫的状态效果时自动生效。",
          "effect": "在原版使魔已有免疫之外，契灵还免疫缓慢、虚弱、挖掘疲劳等状态，以及部分附属状态。",
          "note": "免疫状态只阻止相应效果，施加状态的攻击仍可能造成直接伤害。天赋还可提供其他豁免。"
        },
        "en_us": {
          "title": "Additional Status Immunities",
          "trigger": "Applies automatically when an eligible effect reaches you.",
          "effect": "Beyond upstream familiar immunities, Mancianima also blocks Slowness, Weakness, Mining Fatigue and several addon statuses.",
          "note": "Immunity blocks the specified effect. The attack applying it may still deal direct damage. Perks can add other immunities."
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
      "id": "contract_sight",
      "kind": "PASSIVE",
      "node": "",
      "icon": "contract_sight.png",
      "text": {
        "zh_cn": {
          "title": "32格灵视与准星描边",
          "trigger": "附近有生物时，准星对准它或从它身上移开。",
          "effect": "附近32格的生物带专属轮廓。准星目标显示绿色，移开准星后可看清黄、橙、红烙印颜色。",
          "note": "轮廓只有你能看见。准星的绿色提示会暂时盖住标记颜色，移开准星即可查看原有烙印。"
        },
        "en_us": {
          "title": "32-Block Spirit Sight and Crosshair Outline",
          "trigger": "Aim at a nearby creature or move your crosshair away from it.",
          "effect": "Nearby creatures within 32 blocks have a private outline. Crosshair targets turn green; moving off them reveals the yellow, orange or red mark colour.",
          "note": "Only you see the outline. The green crosshair highlight can mask a mark’s color. Move your aim aside to read the mark."
        }
      },
      "media": "shared/p-soul_sight",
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
      "id": "contract_neutral",
      "kind": "PASSIVE",
      "node": "",
      "icon": "contract_neutral.png",
      "text": {
        "zh_cn": {
          "title": "生物中立与阵营保护",
          "trigger": "以契灵形态接近尚未被你激怒的怪物。",
          "effect": "普通怪物默认不主动锁定契灵，被成功攻击、激怒后可以反击。近战无法伤害劫掠阵营生物。",
          "note": "坚守者和铁傀儡不受这项默认中立限制。中立不等于免伤，也不表示所有技能都会自动保护同阵营目标。白名单仍需正确设置。"
        },
        "en_us": {
          "title": "Creature Neutrality and Raider Protection",
          "trigger": "Approach an unprovoked mob in Mancianima form.",
          "effect": "Ordinary monsters do not initially acquire Mancianima. A successful attack provokes retaliation. Melee attacks cannot damage raider-faction creatures.",
          "note": "Wardens and iron golems are exceptions to this initial neutrality. Neutrality is not damage immunity and does not guarantee every skill protects faction allies; configure your whitelist correctly."
        }
      },
      "media": "shared/world-contract_neutral",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "僵尸挨打失去 4 点生命后锁定契灵。契灵再向卫道士挥击两次，均未造成伤害，卫道士始终有 24 点生命。",
        "en_us": "The zombie targeted Mancianima after losing 4 HP. Both melee hits on the vindicator dealt 0 damage. It stayed at 24 HP."
      }
    },
    {
      "id": "raider_relations",
      "kind": "TRAIT",
      "node": "",
      "icon": "raider_relations.png",
      "text": {
        "zh_cn": {
          "title": "村民与商人关系",
          "trigger": "靠近村民、流浪商人，并尝试普通交易。",
          "effect": "村民和商人会退避，并受到移动速度修正。普通交易被拒绝。",
          "note": "村民和商人会尝试沿可通行的路径退避。潜行汲取与击杀掠夺有各自的触发条件。"
        },
        "en_us": {
          "title": "Villager and Trader Relations",
          "trigger": "Approach villagers and wandering traders and attempt ordinary trading.",
          "effect": "Merchants flee and receive a movement-speed modifier. Ordinary trading is refused.",
          "note": "Villagers and traders seek a path away from you. Sneak-draining and looting a kill trigger separately."
        }
      },
      "media": "shared/world-raider_relations",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "契灵发起交易，两次都没打开交易界面。农民从 2.45 格外退到 17.0 格，流浪商人从 2.45 格外退到 16.2 格。",
        "en_us": "Neither trader opened a trade with Mancianima. The farmer retreated from 2.45 to 17.0 blocks away and the wandering trader from 2.45 to 16.2."
      }
    },
    {
      "id": "contract_drain",
      "kind": "ACTIVE",
      "node": "",
      "icon": "contract_drain.png",
      "text": {
        "zh_cn": {
          "title": "村民汲取",
          "trigger": "主手空着，按住 {sneak} 对村民或流浪商人按 {use}。",
          "effect": "默认间隔3秒，每次恢复15魔力与3点饱食，并对非玩家目标造成6点基础伤害。",
          "note": "受白名单保护的目标会被跳过。商人汲取、普通交易与使魔原有的汲取各有触发条件。"
        },
        "en_us": {
          "title": "Merchant Drain",
          "trigger": "With an empty main hand, hold {sneak} and press {use} on a villager or wandering trader.",
          "effect": "Default interval is 3 seconds. Each use restores 15 mana and 3 hunger and deals 6 base damage to an NPC target.",
          "note": "Protected targets are skipped. Draining a merchant, trading and the familiar’s original siphon each have separate requirements."
        }
      },
      "media": "4k/contract_drain",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "contract_loot",
      "kind": "PASSIVE",
      "node": "",
      "icon": "contract_loot.png",
      "text": {
        "zh_cn": {
          "title": "村民掠夺",
          "trigger": "击杀有交易内容的村民或流浪商人，查看实际掉落。",
          "effect": "从其交易列表抽取最多两份售卖物品。没有可用交易时掉落基础食物。另有30%概率额外掉落1至3个绿宝石。",
          "note": "可获得的物品受商人的职业与交易列表影响。额外掉落独立抽取，不保证每次获得。"
        },
        "en_us": {
          "title": "Merchant Loot",
          "trigger": "Kill a villager or wandering trader with trade offers and inspect the actual drops.",
          "effect": "Choose up to two sale stacks from its offers. Without usable trades, basic food drops instead. A separate 30% roll can add 1 to 3 emeralds.",
          "note": "The merchant’s profession and offers determine the possible items. Extra drops use a separate chance roll."
        }
      },
      "media": "shared/world-contract_loot",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "这位农民预设两笔交易。契灵击杀后捡到 6 个面包和 4 个苹果。实际掉落取决于交易列表与随机结果。",
        "en_us": "This farmer had two preset offers. Mancianima collected 6 bread and 4 apples after the kill. Loot varies with the offers and the roll."
      }
    },
    {
      "id": "contract_evoker",
      "kind": "ACTIVE",
      "node": "",
      "icon": "contract_evoker.png",
      "text": {
        "zh_cn": {
          "title": "向唤魔者交换图腾",
          "trigger": "手持下界之星，对唤魔者按 {use}。",
          "effect": "消耗1个下界之星，获得2个不死图腾。",
          "note": "交换前先给奖励留出物品栏空间。放不下的不死图腾会掉在附近。"
        },
        "en_us": {
          "title": "Evoker Totem Exchange",
          "trigger": "Hold a Nether Star and press {use} on an evoker.",
          "effect": "Consume 1 Nether Star to receive 2 Totems of Undying.",
          "note": "Leave inventory room before trading. Totems you cannot carry drop nearby."
        }
      },
      "media": "4k/contract_evoker",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "bell_raid",
      "kind": "ACTIVE",
      "node": "",
      "icon": "bell_raid.png",
      "text": {
        "zh_cn": {
          "title": "敲钟袭击",
          "trigger": "在附近有村民或商人的区域敲钟。",
          "effect": "经过10秒准备后，劫掠军进场，附近铁傀儡会追击契灵。清除标记名单中的商人后，掉落2个绿宝石块和1个不死图腾。",
          "note": "成功完成后进入 1 个游戏日的冷却。离开区域会暂停，回来可继续。超过 1 个游戏日或离线时，本次袭击结束。"
        },
        "en_us": {
          "title": "Bell Assault",
          "trigger": "Ring a bell with villagers or merchants nearby.",
          "effect": "After 10 seconds of preparation, a raider force arrives and nearby iron golems pursue Mancianima. Clearing the marked merchant list drops 2 Emerald Blocks and 1 Totem of Undying.",
          "note": "A completed raid starts a one-day in-game cooldown. Leaving the area pauses the raid until you return. Logging out or reaching the one-day limit ends the session."
        }
      },
      "media": "4k/bell_start",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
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
    }
  ]
};
