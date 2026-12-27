window.SSCA_TUTORIAL = {
  "form": "ssc_addon:spider_salticidae",
  "article": "sp_forms/sp_salticidae",
  "title": {
    "zh_cn": "跳蛛",
    "en_us": "Salticidae"
  },
  "lessons": [
    {
      "id": "jump_kill",
      "kind": "ACTIVE",
      "node": "",
      "icon": "jump_kill.png",
      "text": {
        "zh_cn": {
          "title": "蓄力跳杀与命中结算",
          "trigger": "按住 {primary} 蓄力，瞄准后松开扑出。",
          "effect": "默认蓄力3秒到顶，索敌从3格增至16格，蓄力移速减半。命中基础8点物理伤害，加中毒II 8秒及定身0.35秒。非玩家敌方生物的本体伤害和这两项时长翻倍。扑中冷却12秒，扑空8秒。",
          "note": "跳蛛的额外 2 点近战伤害也参与跳杀。无护甲且无其他修正时，直击玩家为 10 点，敌方生物为 18 点。后续毒伤与自动诅咒另算。"
        },
        "en_us": {
          "title": "Charged Pounce and Hit Results",
          "trigger": "Hold {primary}, aim, then release to pounce.",
          "effect": "Charge caps at three seconds, expanding acquisition from three to sixteen blocks while halving movement speed. Base impact is eight physical damage, Poison II for eight seconds and a 0.35-second root. Unprotected NPCs double that impact and both durations. Hit cooldown is twelve seconds; a miss is eight.",
          "note": "The leap includes Salticidae’s extra 2 melee damage. Against unarmored targets with no other modifiers, direct damage is 10 to players or 18 to enemy mobs. Poison and automatic curses resolve separately."
        }
      },
      "media": "4k/jump_kill",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "jump_lock",
      "kind": "ACTIVE",
      "node": "",
      "icon": "jump_lock.png",
      "text": {
        "zh_cn": {
          "title": "红边候选、绿边锁定与脱锁",
          "trigger": "蓄力中转动准星，松手时选定最终目标。",
          "effect": "可见候选显示红边，准星约12°锥内最接近中心的目标显示绿边，仅本人可见。白名单和被方块遮挡的目标不参与锁定。",
          "note": "飞行中会追踪目标的提前位置。目标偏离起跳锁定位置超过本次跳跃距离的40%时脱锁。没有合法目标也会沿准星方向扑出，能用于移动。实际停靠距离还受惯性和落地影响。"
        },
        "en_us": {
          "title": "Candidates, Locking and Losing Lock",
          "trigger": "Move the crosshair while charging; release selects the final target.",
          "effect": "Visible candidates gain red outlines; the target nearest the crosshair within roughly twelve degrees turns green, visible only to you. Protected and block-obscured targets are excluded.",
          "note": "Flight predicts the target’s motion. Moving farther than forty percent of the original jump distance from its initial locked position breaks tracking. Without a target, you still pounce along your view. Inertia and landing can affect where you finally stop."
        }
      },
      "media": "4k/jump_kill",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "safety_silk",
      "kind": "ACTIVE",
      "node": "",
      "icon": "safety_silk.png",
      "text": {
        "zh_cn": {
          "title": "安全丝拉回",
          "trigger": "贴近地面起跳，跳杀结束后再按 {primary}。",
          "effect": "跳杀结束后保留完整8秒拉回窗口。按主键可沿丝回到起跳锚点，即使主技能仍在冷却中也能使用。每次安全丝只能拉回一次，拉回结束消耗锚点。",
          "note": "拉回过程会碰到障碍，在锚点附近自动减速。落地后才开始计算 8 秒的回程时间。撞断或已经消耗的丝不会重新出现。"
        },
        "en_us": {
          "title": "Safety Silk Recall",
          "trigger": "Pounce near the ground, then press {primary} after the jump ends.",
          "effect": "A full eight-second recall window begins when the pounce ends. Recall works even during primary cooldown and returns along the silk toward the takeoff anchor. Each anchor permits one recall and is consumed afterward.",
          "note": "Recall follows a path with collision and slows near the anchor. The 8 s return window begins on landing. Broken or spent silk does not reappear."
        }
      },
      "media": "4k/safety_silk",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "silk_limits",
      "kind": "TRAIT",
      "node": "",
      "icon": "silk_limits.png",
      "text": {
        "zh_cn": {
          "title": "安全丝距离与断裂条件",
          "trigger": "留意脚下锚点、倒计时和拉回路径。",
          "effect": "安全丝最大有效距离48格，按玩家与地面锚点的三维直线距离计算。超过距离、有效期结束、实心遮挡过厚或拉回受阻时会失效。",
          "note": "需要在可站立表面附近起跳才能建立锚点。高空无支撑时不会留下回程丝。安全丝最长 48 格，满蓄力索敌范围为 16 格。"
        },
        "en_us": {
          "title": "Silk Reach and Break Conditions",
          "trigger": "Watch the ground anchor, timer and recall path.",
          "effect": "Maximum effective silk distance is forty-eight blocks, measured in a straight three-dimensional line to the ground anchor. Excess distance, expiry, thick solid obstruction or a stalled recall invalidates it.",
          "note": "Start near a standable surface to create an anchor. A leap high above the ground leaves no return line. Silk can reach 48 blocks, while fully charged target acquisition reaches 16."
        }
      },
      "media": "shared/field-t2_silk",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "观察起跳的位置和拉回时的移动方向。这次只演示近距离收丝。",
        "en_us": "Watch the takeoff point and the return path. This clip demonstrates a short recall."
      }
    },
    {
      "id": "venom",
      "kind": "ACTIVE",
      "node": "",
      "icon": "venom.png",
      "text": {
        "zh_cn": {
          "title": "基础毒液与友军保护",
          "trigger": "没有安全丝时朝目标按 {secondary}。",
          "effect": "前方3.5×3.5×3.5格区域造成4点基础魔法伤害并施加15秒中毒I。非玩家敌方生物伤害乘1.5，默认6点。冷却10秒。",
          "note": "毒液范围的中心随瞄准方向移动。先对准敌群中央再释放，白名单目标不受影响。"
        },
        "en_us": {
          "title": "Basic Venom and Friendly Protection",
          "trigger": "With no safety silk, aim and press {secondary}.",
          "effect": "A forward three-and-a-half-block cube deals four base magic damage and applies fifteen seconds of Poison I. Unprotected NPC damage is multiplied by 1.5, giving six by default. Cooldown is ten seconds.",
          "note": "The area follows your aim. Center it on the group before releasing. Protected targets are unaffected."
        }
      },
      "media": "4k/venom",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "venom_dash",
      "kind": "ACTIVE",
      "node": "",
      "icon": "venom_dash.png",
      "text": {
        "zh_cn": {
          "title": "丝线强化毒液冲刺",
          "trigger": "跳杀后仍有有效安全丝时，按 {secondary}。",
          "effect": "消耗安全丝，沿释放时朝向冲刺6格。撞到敌人造成2点基础魔法伤害并停下，随后以自身为中心4.5格毒爆，造成6点基础魔法伤害与中毒II 15秒。敌方生物伤害均乘1.5。",
          "note": "碰撞与毒爆独立结算：无护甲玩家共8点，敌方生物共12点直接伤害，后续中毒另算。修复仅让毒爆绕过本次碰撞产生的无敌帧。白名单保护保留，冲刺结束后的惯性不计入技能6格路程。"
        },
        "en_us": {
          "title": "Silk-enhanced Venom Dash",
          "trigger": "Press {secondary} while valid safety silk remains after a pounce.",
          "effect": "Consume the silk and dash six blocks along the release direction. Enemy collision deals two base magic damage and stops the dash. A four-and-a-half-block burst then deals six base magic damage and fifteen seconds of Poison II. Both damage inputs gain the 1.5 NPC multiplier.",
          "note": "Collision and burst settle separately: eight direct damage to unarmored players or twelve to NPCs, before later poison. The fix bypasses only this dash’s collision immunity. Whitelist protection remains; post-dash inertia is separate from the six-block skill distance."
        }
      },
      "media": "4k/safety_silk",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "stomp_leap",
      "kind": "ACTIVE",
      "node": "",
      "icon": "stomp_leap.png",
      "text": {
        "zh_cn": {
          "title": "踏跃",
          "trigger": "用进化忆石学习。地面、墙上或空中点按 {primary} 跃起6格，移动键调整落点。脚下亮圈标出能踩的敌人。再按一次，沿惯性减速0.5秒后垂直下砸，最多3秒。",
          "effect": "自然踩中造成6点物理伤害，主动下砸从按下时起算12点。踩头只打一个，随即再跃6格，可反复踩同一目标。自然落地无伤害。主动砸地对2格内造成12点、外至4格造成8点物理伤害，上下各2格，墙壁和楼板可遮挡。",
          "note": "原版受击免疫不妨碍再跳。减速和下砸期间不能起手其他招式，有效安全丝随时可拉回。落地、入水、超时或被打断后冷却10秒。"
        },
        "en_us": {
          "title": "Vaulting Stomp",
          "trigger": "Learn with an Evolution Memory Stone. Tap {primary} on the ground, a wall or in midair to leap 6 blocks. Steer toward the bright landing ring. Tap again to brake for 0.5s and drop straight down for up to 3s.",
          "effect": "Land on a head for 6 physical damage, or 12 from the moment you tap again. Hitting one foe launches you up 6 blocks, even repeatedly. A normal landing is harmless. A ground slam deals 12 within 2 blocks and 8 out to 4, up to 2 blocks vertically. Solid walls and floors block it.",
          "note": "Damage immunity still allows a bounce. Braking and diving block new attacks, but an active safety line can pull you back at any time. Landing, entering water, timing out or being interrupted starts a 10s cooldown."
        }
      },
      "media": "4k/stomp_leap",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "fang_volley",
      "kind": "ACTIVE",
      "node": "",
      "icon": "fang_volley.png",
      "text": {
        "zh_cn": {
          "title": "毒牙连掷",
          "trigger": "用进化忆石学习。地面或空中点按 {secondary}，从左到右每0.1秒掷一枚，0.4秒投完5枚。转动准星可以改变后续毒牙的方向。",
          "effect": "毒牙沿抛物线飞行，平视约8格落地。穿过友方，碰到敌人或方块消失。每发造成5点物理伤害，伤害生效才施加或刷新中毒Ⅰ 5秒。佩戴毒液腺体时改为中毒Ⅱ 3.5秒。",
          "note": "同一目标保留原版受击免疫。辅助条显示剩余毒牙，开始下砸也会投完本轮。最后一枚掷出后冷却8秒。"
        },
        "en_us": {
          "title": "Fang Volley",
          "trigger": "Learn with an Evolution Memory Stone. Tap {secondary} on the ground or in midair. Throw 5 fangs from left to right over 0.4s. Each fang follows your current aim.",
          "effect": "Fangs arc about 8 blocks when thrown level. They pass through allies and stop at an enemy or block. Each deals 5 physical damage. Only a damaging hit applies or refreshes Poison I for 5s, or Poison II for 3.5s with a Venom Gland.",
          "note": "Normal damage immunity applies. The side bar shows fangs left. Starting a stomp lets the volley finish. The 8s cooldown begins with the last throw."
        }
      },
      "media": "4k/fang_volley",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "venom_fang",
      "kind": "PASSIVE",
      "node": "",
      "icon": "venom_fang.png",
      "text": {
        "zh_cn": {
          "title": "毒牙",
          "trigger": "对非白名单生物造成有效伤害。",
          "effect": "符合条件的命中可施加 5 秒中毒 I。更强或更久的中毒仍按原版效果合并规则处理。",
          "note": "白名单目标不触发。部分原生技能也能触发毒牙，之后可能被技能自带的更强中毒覆盖。毒液腺体可提高等级并缩短时长。"
        },
        "en_us": {
          "title": "Venom Fangs",
          "trigger": "Deal a valid damaging hit to an unprotected living target.",
          "effect": "An eligible hit can apply Poison I for 5 s. Stronger or longer poison follows the normal effect-merging rules.",
          "note": "Protected targets are skipped. Some form skills can trigger the fang and then replace it with stronger poison. Venom Gland increases the amplifier and shortens duration."
        }
      },
      "media": "shared/field-t2_bite",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "空手近战先造成 3 点伤害。随后中毒 I 生效，累计伤害增至 5 点。",
        "en_us": "The unarmed strike deals 3 damage. Poison I then brings the total to 5 during this clip."
      }
    },
    {
      "id": "spider_melee",
      "kind": "PASSIVE",
      "node": "",
      "icon": "spider_melee.png",
      "text": {
        "zh_cn": {
          "title": "掠食者之力",
          "trigger": "近战类型攻击命中目标时自动生效。",
          "effect": "近战类型伤害额外增加 2 点。基础 4 点的攻击在无其他修正时可造成 6 点伤害。",
          "note": "此修正按伤害类型判断，跳杀的玩家近战伤害源同样受益。武器、护甲与其他乘区仍可能改变最终扣血。"
        },
        "en_us": {
          "title": "Predator Strength",
          "trigger": "Applies automatically on a melee-type hit.",
          "effect": "Add 2 melee damage. A base 4-point hit deals 6 before other modifiers.",
          "note": "The modifier checks damage type, so the pounce’s player-melee source also benefits. Weapons, armor and other multipliers can change final health loss."
        }
      },
      "media": "shared/field-t2_bite",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "空手近战先造成 3 点伤害。随后中毒 I 生效，累计伤害增至 5 点。",
        "en_us": "The unarmed strike deals 3 damage. Poison I then brings the total to 5 during this clip."
      }
    },
    {
      "id": "spider_jump",
      "kind": "ACTIVE",
      "node": "",
      "icon": "spider_jump.png",
      "text": {
        "zh_cn": {
          "title": "跳跃增强、二段跳与落地免伤",
          "trigger": "先按 {jump} 起跳，离地后松开再按一次。",
          "effect": "首跳初速度获得额外1.65倍修正，与继承的其他跳跃修正共同结算。一次滞空还能再跳一次，落地恢复次数。跳蛛把继承的摔落保护改为完全免疫摔落伤害。",
          "note": "一次滞空只能追加一次跳跃。1.65 倍修正作用于首跳初速度，最终高度还要考虑其他修正。二段跳使用独立的初速度。"
        },
        "en_us": {
          "title": "Jump Boost, Double Jump and Safe Landing",
          "trigger": "Press {jump} to take off. Release it in the air and press again.",
          "effect": "The first jump gains an extra 1.65 velocity multiplier alongside inherited jump modifiers. One air jump is available per airtime and resets on landing. Salticidae replaces inherited fall protection with complete fall-damage immunity.",
          "note": "You get one extra jump per airtime. The 1.65 multiplier applies to initial takeoff speed, while other modifiers also affect final height. The second jump uses a separate starting speed."
        }
      },
      "media": "4k/spider_jump",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "spider_health",
      "kind": "TRAIT",
      "node": "",
      "icon": "spider_health.png",
      "text": {
        "zh_cn": {
          "title": "固定基础生命上限",
          "trigger": "进入跳蛛形态后自动生效。",
          "effect": "基础生命上限16点，即8颗心。",
          "note": "昼夜变化不会改变这项基础值。装备、属性和其他模组仍可能改变最终上限。"
        },
        "en_us": {
          "title": "Base Maximum Health",
          "trigger": "Applies when entering Salticidae form.",
          "effect": "Base maximum health is sixteen, or eight hearts.",
          "note": "Day and night use the same base value. Equipment, attributes and other mods can change the final cap."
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
      "id": "spider_curse",
      "kind": "PASSIVE",
      "node": "",
      "icon": "spider_curse.png",
      "text": {
        "zh_cn": {
          "title": "跳杀自动诅咒与诅咒亲和",
          "trigger": "用跳杀对合法敌人造成实际伤害，并装备含诅咒法术的法术书。",
          "effect": "优先施放当前选中且可用的非红色诅咒。否则随机选择另一个可用的书内诅咒。自动施放只付正常崩解成本的20%，采用正常冷却的10%，不消耗卷轴次数。跳蛛的诅咒持续时间另加10%。",
          "note": "以一级恐惧低语为例，普通手动费用 18、冷却 20 秒，自动触发基础费用 3.6、冷却 2 秒。两种方式都保留诅咒亲和。跳杀伤害被拒绝时不触发。"
        },
        "en_us": {
          "title": "Automatic Pounce Curses and Affinity",
          "trigger": "Deal actual pounce damage to a legal enemy while carrying a curse in your equipped spellbook.",
          "effect": "Prefer the selected ready non-red curse, otherwise another ready non-red curse slot at random. The automatic cast pays twenty percent of normal collapse, uses ten percent of normal cooldown and consumes no scroll uses. Salticidae also increases curse duration ten percent.",
          "note": "Level 1 Dread Whisper normally costs 18 with a 20 s cooldown. Automatic casting starts at 3.6 and 2 s. Both retain curse affinity. A rejected leap hit cannot trigger a curse."
        }
      },
      "media": "shared/spell-leap_curse",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "手动与跳杀自动施放恐惧低语分别支付 18 和 3.6，初始冷却为 20 和 2 秒。无书时本次随机施放腐蚀之雾，支付为 0。",
        "en_us": "Manual and jump-triggered Dread Whisper cost 18 and 3.6 with cooldowns of 20 and 2 seconds. The bookless jump rolled Corrupt Mist for zero cost."
      }
    },
    {
      "id": "curse_fallback",
      "kind": "PASSIVE",
      "node": "",
      "icon": "curse_fallback.png",
      "text": {
        "zh_cn": {
          "title": "免费白色诅咒兜底",
          "trigger": "没有法术书，或书内没有可用的非红色诅咒时，跳杀命中。",
          "effect": "改为免费随机施放一个1级白色诅咒，不增加崩解，不生成或消耗卷轴物品。",
          "note": "原有共享冷却不会被缩短。背包里未装入书的卷轴不参与优先选择。自动触发投射型法术时，弹道仍然可能落空。"
        },
        "en_us": {
          "title": "Free White-curse Fallback",
          "trigger": "Land a pounce with no spellbook or no available non-red carried curse.",
          "effect": "Automatically cast a random level-one white curse for free, with no added collapse and no scroll item created or consumed.",
          "note": "Existing shared cooldowns are preserved. Loose scrolls in your inventory are excluded from book selection. Automatically cast projectiles can still miss."
        }
      },
      "media": "shared/spell-leap_curse",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "手动与跳杀自动施放恐惧低语分别支付 18 和 3.6，初始冷却为 20 和 2 秒。无书时本次随机施放腐蚀之雾，支付为 0。",
        "en_us": "Manual and jump-triggered Dread Whisper cost 18 and 3.6 with cooldowns of 20 and 2 seconds. The bookless jump rolled Corrupt Mist for zero cost."
      }
    },
    {
      "id": "salt_diet",
      "kind": "TRAIT",
      "node": "",
      "icon": "salt_diet.png",
      "text": {
        "zh_cn": {
          "title": "肉食补给与蛛丝资源取舍",
          "trigger": "持肉类食物按住 {use} 进食。",
          "effect": "跳蛛改用肉食补给，不继承三阶段蜘蛛的线与液茧食性，也不使用其蛛丝法力资源。",
          "note": "可以准备熟牛肉等肉类。跳杀、拉回和毒液有各自的冷却，不消耗月织蛛的织网法力。"
        },
        "en_us": {
          "title": "Meat Diet and Resource Tradeoff",
          "trigger": "Hold meat and hold {use} to eat.",
          "effect": "Salticidae uses a meat diet instead of the third-stage spider’s string and fluid-cocoon diet, and does not retain its web-mana resource.",
          "note": "Carry meat such as cooked beef. Leap, return and venom have their own cooldowns and use none of Moon Weaver’s web mana."
        }
      },
      "media": "shared/p-food_spider",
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
