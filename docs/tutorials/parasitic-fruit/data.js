window.SSCA_TUTORIAL = {
  "form": "ssc_addon:bat_parasitic_fruit",
  "article": "sp_forms/sp_bat_parasitic_fruit",
  "title": {
    "zh_cn": "寄生果蝠",
    "en_us": "Parasitic Fruit Bat"
  },
  "lessons": [
    {
      "id": "parasitic_seed",
      "kind": "ACTIVE",
      "node": "",
      "icon": "parasitic_seed.png",
      "text": {
        "zh_cn": {
          "title": "灵果寄生：蓄力与选果",
          "trigger": "朝目标长按 {primary} 0.5～1.5秒后松手。蓄力越久射得越远，不足0.5秒取消。快速双击依次选择自动、缠藤、苦涩、腐熟、酸涩。",
          "effect": "成功投出消耗1点种子量，冷却1秒。双生种荚为2点、2秒。自动在命中时确定敌方果实，手动固定果实，友方始终自动辅助。目标身上所有施法者共用总计3层，第四层替换最早的一层。同种分别计层，不同果实并存，每层独立持续5秒（交战）或15秒（未交战）。",
          "note": "生根1秒后每1.25秒结果。同种状态取最高等级，治疗与黄心不随层数翻倍。未命中生成落地种子圈，不返还费用。小槽显示选择，主技能辅助条显示蓄力。选择重登与死亡重生保留，换形态重置自动。友方未交战时高于70%生命给急迫I，否则回复2生命。交战时高于80%给迅捷II，50%～80%给吸收I并回复2生命，低于50%给吸收II并回复4生命。"
        },
        "en_us": {
          "title": "Parasitic Seed: Charge and Select",
          "trigger": "Aim, hold {primary} for 0.5–1.5 seconds and release. Longer charges travel farther; shorter holds cancel. Double tap to cycle Automatic, Vine, Bitter, Rotten and Sour.",
          "effect": "A successful throw costs 1 seed with a 1-second cooldown; Twin Pod costs 2 with a 2-second cooldown. Automatic resolves enemy fruit on impact; manual mode fixes its kind. Allies always receive automatic support. All casters share 3 total layers on each target; a fourth replaces the oldest. Kinds coexist, with tiers counted per kind. Each layer lasts independently for 5 seconds in combat or 15 out of combat.",
          "note": "After 1 second of rooting, fruit pulses every 1.25 seconds. Equal effects use the strongest level; healing and absorption do not multiply with layers. Misses leave a ground seed field without refund. The small slot shows your selection and the primary side bar shows charge. Selection survives reconnects and respawns; changing form resets Automatic. Peaceful allies above 70% health gain Haste I, otherwise 2 health. In combat, above 80% grants Speed II, 50–80% grants Absorption I and 2 health, and below 50% grants Absorption II and 4 health."
        }
      },
      "media": "4k/parasitic_seed",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "fruit_ground",
      "kind": "ACTIVE",
      "node": "",
      "icon": "fruit_ground.png",
      "text": {
        "zh_cn": {
          "title": "落地灵果圈与拾取",
          "trigger": "朝地面投种，让玩家走进绿色种子圈。",
          "effect": "种子落地后留下半径 1 格的绿色圈，默认存在 12 秒。合格的玩家、动物和怪物都能触发，投种者自己要等落地 0.5 秒后才能拾取。",
          "note": "落空也消耗种子量并进入冷却。拾取时重新按宿主状态计时，交战中 5 秒，未交战 15 秒，与地面圈还剩多久无关。触发或到期后，圈会消失。"
        },
        "en_us": {
          "title": "Ground Seed Fields",
          "trigger": "Throw a seed at the ground. A player can collect it by stepping into the green circle.",
          "effect": "A grounded seed leaves a green circle with a 1-block radius for 12 s by default. Eligible players, animals and monsters can trigger it. The caster must wait 0.5 s after landing to collect it.",
          "note": "A miss still costs seeds and starts cooldown. Pickup starts a fresh timer based on the host’s state, 5 s in combat or 15 s outside combat, regardless of the circle’s remaining life. The circle disappears on pickup or expiry."
        }
      },
      "media": "4k/fruit_ground",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "fruit_limit",
      "kind": "PASSIVE",
      "node": "",
      "icon": "fruit_limit.png",
      "text": {
        "zh_cn": {
          "title": "独立计时与宿主上限",
          "trigger": "重复命中同一宿主，或依次命中多个目标。",
          "effect": "同一世界内，每个宿主由所有施法者共享 3 层。每层独立生根、独立到期。第 4 层替换最早的一层，不会给旧层续时。直接命中时，新层按宿主是否交战持续 5 秒或 15 秒。",
          "note": "每名果蝠可同时寄生 3 个宿主。寄生第 4 个时，只移除你在最早宿主上的层，其他施法者的层保留。满层描边按阵营着色，感染描边优先。"
        },
        "en_us": {
          "title": "Independent Timers and Host Limits",
          "trigger": "Hit the same host again or seed several different targets.",
          "effect": "In one world, all casters share three layers per host. Each layer roots and expires independently. The fourth replaces the oldest without extending earlier layers. A direct hit gives the new layer 5 s on a host in combat or 15 s out of combat.",
          "note": "Each bat can maintain three hosts. Adding a fourth removes only your layers from your oldest host. Other casters keep theirs. Infection outlines override the faction color at three layers."
        }
      },
      "media": "4k/fruit_limit",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "spore",
      "kind": "ACTIVE",
      "node": "",
      "icon": "spore.png",
      "text": {
        "zh_cn": {
          "title": "感染孢子弹",
          "trigger": "按 {secondary} 投出孢子弹。",
          "effect": "消耗1点种子量，冷却1秒。碰撞后4格内白名单目标获得10秒治疗孢子，每3秒回复1生命。其他生物感染10秒，周期受伤、短暂发光、无法通过饱食回血，输出伤害降低15%。",
          "note": "爆炸本身没有直接伤害。感染可传给1.5格内的非白名单目标，继承感染源剩余时间。对非玩家敌方生物，负面等级还受形态强化影响，周期伤害应以状态实际等级为准。 感染毒效按中毒节奏扣血，本身最低保留1点生命。"
        },
        "en_us": {
          "title": "Infection Spore Bomb",
          "trigger": "Press {secondary} to throw a spore bomb.",
          "effect": "Costs one seed energy with a one-second cooldown. On impact, whitelisted targets within four blocks receive ten seconds of healing spores, restoring one health every three seconds. Others become infected, take periodic damage, briefly glow, lose hunger healing and deal fifteen percent less damage.",
          "note": "The explosion itself deals no direct damage. Infection spreads to unprotected targets within 1.5 blocks using the source's remaining duration. Non-player enemies also receive enhanced harmful-effect levels, which can affect periodic damage. Infection poison follows poison ticks and cannot by itself reduce health below one."
        }
      },
      "media": "4k/spore",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "fruit_turret",
      "kind": "ACTIVE",
      "node": "",
      "icon": "fruit_turret.png",
      "text": {
        "zh_cn": {
          "title": "灵果炮台",
          "trigger": "用进化忆石学习。按住 {primary}，向五瓣轮盘上的任一方向移动鼠标，左键在脚下3格内的地面种下。指针移出轮盘仍可选。松开取消。",
          "effect": "连荚每0.75秒直射2点，投核每2秒高抛6点，爆莓每3秒追踪爆炸4点。蜜露每2秒为5格内友方各回复2点，甘果每1.5秒追踪治疗3点。",
          "note": "消耗2点种子，冷却3秒。幼苗有2点生命，5秒后长成10点满血，存续30秒。共限3株，新株替换最早的一株。只有自己能看到头侧计时条。"
        },
        "en_us": {
          "title": "Fruit Turret",
          "trigger": "Learn with an Evolution Memory Stone. Hold {primary}, point in a direction and left click to plant on ground within 3 blocks below. Release to cancel.",
          "effect": "Twin Pod fires for 2 every 0.75s. Nut Lobber deals 6 every 2s. Burst Berry blasts for 4 every 3s. Dew Bloom heals allies for 2 every 2s within 5 blocks. Honey Drop homes in to heal 3 every 1.5s.",
          "note": "Costs 2 seeds. Cooldown 3s. Seedlings grow from 2 to 10 health in 5s, then last 30s. A fourth plant replaces the oldest. Only you see their timers."
        }
      },
      "media": "4k/fruit_turret",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "grudge_vine",
      "kind": "ACTIVE",
      "node": "",
      "icon": "grudge_vine.png",
      "text": {
        "zh_cn": {
          "title": "缠怨藤",
          "trigger": "用进化忆石学习。点按 {secondary} 抛出藤种。碰非白名单生物直接爆裂，碰墙或白名单生物会落地埋伏，1秒后开始感应。",
          "effect": "半径3格内的敌人被困5秒，只能使用技能和法术。传送成功可脱困，伤害型范围技覆盖自身可自救。每条藤独立承伤2点，受困者照常计算护甲和减伤。",
          "note": "消耗2点种子，冷却8秒，最多埋伏两处，每处30秒。只有本人和白名单玩家能看见埋伏。首领免控。"
        },
        "en_us": {
          "title": "Grudge Vines",
          "trigger": "Learn with an Evolution Memory Stone. Tap {secondary} to throw a seed. It bursts on a non-ally and drops from walls and allies. Ground traps arm after 1s.",
          "effect": "Bind nearby foes within 3 blocks for 5s. Skills and spells remain usable. Teleport or cover yourself with a damaging area to escape. Vines take 2 damage before armor, independently of their victims.",
          "note": "Costs 2 seeds. Cooldown 8s. Keep up to two traps for 30s. Only you and whitelisted players can see them. Bosses are immune."
        }
      },
      "media": "4k/grudge_vine",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "fruit_cloud",
      "kind": "PASSIVE",
      "node": "",
      "icon": "fruit_cloud.png",
      "text": {
        "zh_cn": {
          "title": "滞留毒雾与净化",
          "trigger": "让孢子弹落在方块上，再让目标进入毒雾。",
          "effect": "落地额外留下半径2格、持续10秒的毒雾。每1.5秒检查范围内目标：敌方受到1点魔法伤害和短时缓慢，友方回复1生命并获得短时迅捷。离开后停止云内周期结算。",
          "note": "爆炸感染与落地毒雾分别结算。后来走进毒雾不会被补上爆炸感染。水晶之音的净化可清除感染并驱散附近毒雾。"
        },
        "en_us": {
          "title": "Lingering Clouds and Purification",
          "trigger": "Land a spore bomb on a block and let targets enter its cloud.",
          "effect": "A block impact also leaves a cloud two blocks in radius for ten seconds. Unprotected entrants become infected and protected entrants receive healing, using the cloud's remaining lifetime.",
          "note": "The explosion and its cloud resolve separately. Entering the cloud later cannot apply the initial infection. Crystal Sound’s cleanse removes infection and disperses nearby clouds."
        }
      },
      "media": "4k/spore",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "seed_energy",
      "kind": "PASSIVE",
      "node": "",
      "icon": "seed_energy.png",
      "text": {
        "zh_cn": {
          "title": "种子量与交战恢复",
          "trigger": "观察资源条，或在资源耗尽时尝试两个技能。",
          "effect": "种子量上限 10。普通投种与孢子弹各消耗 1，双生种荚投种消耗 2。脱战每 5 秒回复 1 点，交战时每 8 秒回复 1 点。",
          "note": "资源不足不会发射投掷物，也不会开始这次技能冷却。交战包括近期造成或受到伤害。仍在附近的攻击来源也可能让交战继续。"
        },
        "en_us": {
          "title": "Seed Energy and Combat Recovery",
          "trigger": "Watch seed energy, or try both skills while empty.",
          "effect": "Store up to 10 seeds. A regular seed throw or spore bomb costs 1. Twin Pod seed throws cost 2. Regain 1 every 5 s outside combat or every 8 s in combat.",
          "note": "Insufficient energy produces no projectile or new skill cooldown. Recent damage dealt or taken counts as combat, and a nearby attacker can keep combat active longer."
        }
      },
      "media": "shared/p-seed_growth",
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
      "id": "seed_food",
      "kind": "ACTIVE",
      "node": "",
      "icon": "seed_food.png",
      "text": {
        "zh_cn": {
          "title": "吃原版种子补给",
          "trigger": "主手持可食用的种子，按住 {sneak} 和 {use} 直到吃完。",
          "effect": "完成实际进食后，每颗补充1点种子量。支持小麦、甜菜、南瓜、西瓜、火把花种子与瓶子草荚果。",
          "note": "每 3 分钟最多通过进食补充 8 次。没吃完不会补给，期间仍可能自然回复种子量。"
        },
        "en_us": {
          "title": "Eating Vanilla Seeds",
          "trigger": "Hold an eligible seed in your main hand. Hold {sneak} and {use} until you finish eating.",
          "effect": "Finishing an actual eating action restores one seed energy. Wheat, beetroot, pumpkin, melon and torchflower seeds, plus pitcher pods, qualify.",
          "note": "You can replenish seeds by eating up to eight times in three minutes. Finish each bite for it to count. Natural recovery can continue while eating."
        }
      },
      "media": "4k/seed_food",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "crop_growth",
      "kind": "PASSIVE",
      "node": "",
      "icon": "crop_growth.png",
      "text": {
        "zh_cn": {
          "title": "灵果催生",
          "trigger": "靠近尚未成熟的作物。",
          "effect": "每秒检查5格内可生长植物，每株有5%概率获得额外生长机会。",
          "note": "植物逐株独立判定。靠近能增加生长机会，但每秒都可能没有任何一株生长。"
        },
        "en_us": {
          "title": "Plant Growth",
          "trigger": "Stand near plants that can still grow.",
          "effect": "Every second, plants within five blocks each have a five percent chance to receive an extra growth opportunity.",
          "note": "Each plant rolls separately. Nearby crops get extra chances, but a check can pass without any growth."
        }
      },
      "media": "shared/world-crop_growth",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "关闭自然随机刻，两组各 45 株小麦都差一级成熟。片末近排成熟 6 株，远排 0 株。每次结果会变。",
        "en_us": "Random ticks were off. Each group had 45 wheat plants one stage from ripe. This run ended with 6 ripe nearby and 0 farther away."
      }
    },
    {
      "id": "debuff_spread",
      "kind": "PASSIVE",
      "node": "",
      "icon": "debuff_spread.png",
      "text": {
        "zh_cn": {
          "title": "法术负面传染",
          "trigger": "用法术书施加可传染的负面状态，让其他敌人停留在宿主附近。",
          "effect": "符合条件的负面法术多消耗 25% 崩解值。游戏每 5 刻检查一次，连续待在宿主 3 格内至少 2.5 秒的敌人可继承剩余负面效果。每个宿主最多传给 2 个目标，最多传 3 代。",
          "note": "这是书内法术的独立联动，不代表灵果每次结果会向周围扩散。白名单保护仍生效。火焰、原生技能及已失效状态不会走这条法术传染链。"
        },
        "en_us": {
          "title": "Spell Debuff Transmission",
          "trigger": "Apply an eligible spellbook debuff and keep other enemies near its host.",
          "effect": "Eligible spells cost 25% more collapse. The game checks every 5 ticks. Enemies that have stayed within 3 blocks for at least 2.5 seconds can inherit the remaining effects. Each host infects up to 2 targets, for up to 3 generations.",
          "note": "This effect only spreads through the spellbook. Ordinary fruit pulses, fire, native skills and expired effects are excluded. Whitelisted allies are protected."
        }
      },
      "media": "shared/world-debuff_spread",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "人形只标记中央尸壳。寄生果蝠的崩解从 15 增至 18.75，本次约 2.8 秒后，距中央各 2 格的两只尸壳也获得 II 级印记。",
        "en_us": "In human form, only the center husk was marked. The bat paid 18.75 instead of 15. Both husks 2 blocks away inherited the level II mark after 2.8 s in this test."
      }
    },
    {
      "id": "fruit_npc_debuff",
      "kind": "PASSIVE",
      "node": "",
      "icon": "fruit_npc_debuff.png",
      "text": {
        "zh_cn": {
          "title": "敌方生物减益强化与抑疗",
          "trigger": "向非玩家敌方生物施加负面状态，或让敌方宿主受到治疗。",
          "effect": "寄生果蝠施加的负面状态对非玩家敌方生物默认额外提高1级。被敌方灵果寄生的宿主，受到的治疗减少50%。",
          "note": "叠层会继续提高相关果实效果等级。对宿主尝试8点治疗时，抑疗后只能获得4点。传染复制已有强化等级，避免每传一次再重复强化。"
        },
        "en_us": {
          "title": "NPC Debuff Boost and Healing Reduction",
          "trigger": "Apply harmful effects to enemy non-player living targets, or heal an enemy fruit host.",
          "effect": "Harmful effects gain one extra level against enemy non-player living targets by default. An enemy fruit host receives fifty percent less healing.",
          "note": "Stacks further raise applicable fruit levels. An eight-health heal only restores four while fruit healing reduction is active. Transmission copies the existing boosted level without repeatedly boosting each generation."
        }
      },
      "media": "shared/world-fruit_npc_debuff",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "向同一尸壳两次施加 8 点治疗。寄生前实回 8 点，苦涩果寄生 1 层后出现虚弱 II，实回 4 点。",
        "en_us": "The same husk received 8 HP from the first heal. With 1 bitter fruit layer and Weakness II, the same heal restored only 4 HP."
      }
    },
    {
      "id": "fruit_summon",
      "kind": "PASSIVE",
      "node": "",
      "icon": "fruit_summon.png",
      "text": {
        "zh_cn": {
          "title": "召唤系法术亲和",
          "trigger": "使用法术书里的召唤系法术。",
          "effect": "有效法术等级额外加1，最高5级。",
          "note": "例如二级召唤月灵按三级效果计算，可召出 2 只月灵。书中的卷轴仍是二级。"
        },
        "en_us": {
          "title": "Summoning Affinity",
          "trigger": "Cast a Summon-element spellbook spell.",
          "effect": "Effective spell level gains one, capped at five.",
          "note": "For example, a level 2 Summon Lunar Spirit produces the level 3 effect, giving two spirits. The scroll stays at level 2."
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
      "id": "fruit_health",
      "kind": "TRAIT",
      "node": "",
      "icon": "fruit_health.png",
      "text": {
        "zh_cn": {
          "title": "固定生命上限",
          "trigger": "变为寄生果蝠后自动生效。",
          "effect": "基础生命上限为16，替换普通蝙蝠按日晒变化的那项生命配置。",
          "note": "白天和夜晚使用相同的基础生命上限。装备、其他属性和模组仍可改变最终数值。"
        },
        "en_us": {
          "title": "Fixed Base Health",
          "trigger": "This applies automatically in Parasitic Fruit Bat form.",
          "effect": "Base maximum health is sixteen, replacing the inherited bat sunlight-dependent health configuration.",
          "note": "Day and night use the same base health cap. Equipment, other attributes and mods can still change the final value."
        }
      },
      "media": "shared/p-day_vitals",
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
      "id": "fruit_charge",
      "text": {
        "zh_cn": {
          "title": "长按蓄力：松手投掷",
          "trigger": "瞄准后长按 {primary}，至少蓄力0.5秒，再松手投出。",
          "effect": "0.5秒到1.5秒之间，蓄力越久初速度越高、射得越远。主技能辅助条显示蓄力。达到最低蓄力与满蓄力时各响一次提示音。满蓄力后可以继续按住，不会自动投出。",
          "note": "不足 0.5 秒松开、打开界面或被控制打断会取消。成功投出默认消耗 1 点种子量，冷却 1 秒。装备双生种荚时改为 2 点、2 秒。"
        },
        "en_us": {
          "title": "Hold, Charge, and Release",
          "trigger": "Aim, hold {primary} for at least half a second, then release to throw.",
          "effect": "Charging from 0.5 to 1.5 seconds increases launch speed and range. The primary auxiliary bar shows charge. A short cue sounds at minimum charge and another at full charge. A full charge can be held without automatically throwing.",
          "note": "Releasing before 0.5 s, opening a screen or being interrupted cancels the charge. A successful throw costs 1 seed with a 1 s cooldown, or 2 seeds and 2 s with Twin Pod."
        }
      },
      "kind": "ACTIVE",
      "icon": "parasitic_seed.png",
      "media": "4k/parasitic_seed",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "fruit_selection",
      "text": {
        "zh_cn": {
          "title": "双击选果与小槽图标",
          "trigger": "快速双击 {primary}，从技能栏下方的小槽确认当前果实。",
          "effect": "依次循环：自动 → 缠藤 → 苦涩 → 腐熟 → 酸涩 → 自动。两个短按必须足够快。单次短按不会发射种子。手动模式固定选择的敌方果实，自动模式在命中时按目标当时状态决定。",
          "note": "自动优先判断快速移动，再判断攻击状态，再判断高血量或高护甲，其余选酸涩。选果在重登、死亡重生后保留，切换到其他形态后恢复自动。友方仍按血量和交战状态动态获益。"
        },
        "en_us": {
          "title": "Double Tap to Choose Fruit",
          "trigger": "Double-tap {primary}. The small slot below your skills shows your selected fruit.",
          "effect": "Cycle Automatic → Vine → Bitter → Rotten → Sour → Automatic. Both taps must be short and close together. A single short tap does not throw. Manual modes fix the enemy fruit type; Automatic chooses from the target state on impact.",
          "note": "Automatic prioritizes fast movement, then attacking, then high health or armor; otherwise it chooses Sour. Selection survives reconnecting and respawning, and resets when changing to another form. Friendly support still follows health and combat state."
        }
      },
      "kind": "ACTIVE",
      "icon": "parasitic_seed.png",
      "media": "4k/fruit_selection",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "fruit_types",
      "text": {
        "zh_cn": {
          "title": "四种敌方灵果",
          "trigger": "选择所需果实，再长按并松开 {primary} 命中敌人。",
          "effect": "缠藤施加缓慢，并让空中目标减速下坠。苦涩施加虚弱与发光。腐熟对普通生物施加中毒，对亡灵改为缓慢与虚弱。酸涩施加缓慢与发光。",
          "note": "种子命中后先生根1秒，之后默认每1.25秒结果。选择决定敌方果实种类，层数决定适用减益的等级。非玩家敌方生物的负面等级另有额外强化。"
        },
        "en_us": {
          "title": "Four Hostile Fruit Types",
          "trigger": "Select a fruit, then hold and release {primary} to hit an enemy.",
          "effect": "Vine applies Slowness and pulls airborne hosts downward. Bitter applies Weakness and Glowing. Rotten poisons ordinary living hosts, but applies Slowness and Weakness to undead hosts. Sour applies Slowness and Glowing.",
          "note": "A seed roots for one second, then fruits every 1.25 seconds by default. Selection chooses the hostile fruit type; layers raise applicable debuff levels. Enemy non-player targets receive the additional NPC debuff boost."
        }
      },
      "kind": "ACTIVE",
      "icon": "parasitic_seed.png",
      "media": "4k/fruit_limit",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "fruit_layers",
      "text": {
        "zh_cn": {
          "title": "三层共享、混合果实与独立到期",
          "trigger": "向同一宿主重复投种。队友也能给这个宿主添加不同的果实。",
          "effect": "一个宿主上的所有施法者合计最多3层。同种果实分别计层，不同果实可以并存。第4层替换最早的一层。每层各自生根、计时和到期，新命中不会把旧层的剩余时间累加延长。",
          "note": "每次命中按当时交战状态建立本层时长：交战5秒、未交战15秒。相同状态取最高效果等级。友方治疗与黄心不会因为层数或施法者变多而翻倍。满层描边与感染描边存在显示优先级。"
        },
        "en_us": {
          "title": "Shared Layers, Mixed Fruit, and Expiry",
          "trigger": "Plant repeatedly on one host. Another Fruit Bat can add different fruits to that same host.",
          "effect": "All casters share a total cap of three layers on one host. Identical fruit types stack separately and different types coexist. A fourth layer replaces the oldest. Each layer roots and expires independently; another hit does not add lifetime to old layers.",
          "note": "Each hit gives that layer five seconds in combat or fifteen outside combat. Identical status effects use the highest applicable level. Friendly healing and absorption do not multiply with layers or caster count. Infection outlines take priority over the full-layer outline."
        }
      },
      "kind": "ACTIVE",
      "icon": "parasitic_seed.png",
      "media": "4k/fruit_limit",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "fruit_twin",
      "text": {
        "zh_cn": {
          "title": "双生种荚：双份投种与消耗",
          "trigger": "佩戴双生种荚，备好至少 2 点种子量再蓄力投种。",
          "effect": "一次成功投掷消耗2点种子量，主技能冷却变为2秒。命中后向4格内另一名有效目标额外播种。附近没有其他有效目标时，给原宿主再加一层。",
          "note": "额外种子沿用本次投掷的选果。宿主的共享3层上限仍然生效。资源不足2点时不会投出，也不会先扣除一半资源。"
        },
        "en_us": {
          "title": "Twin Pod: Extra Planting and Cost",
          "trigger": "Equip Twin Pod and have at least 2 seeds before charging a throw.",
          "effect": "A successful throw costs two seed energy and starts a two-second primary cooldown. Impact also plants on another valid target within four blocks; without another valid target, it plants an extra layer on the original host.",
          "note": "The extra seed uses this throw's fruit selection. The shared three-layer host cap still applies. With fewer than two seeds, nothing is thrown and no partial resource payment is taken."
        }
      },
      "kind": "ACTIVE",
      "icon": "parasitic_seed.png",
      "media": "4k/fruit_twin",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "alternate": "4k/pods_player",
      "angle": "self"
    }
  ]
};
