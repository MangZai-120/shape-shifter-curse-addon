window.SSCA_TUTORIAL = {
  "form": "ssc_addon:bough",
  "article": "sp_forms/bough",
  "title": {
    "zh_cn": "树妖",
    "en_us": "Bough"
  },
  "lessons": [
    {
      "id": "bough_food",
      "kind": "TRAIT",
      "node": "",
      "icon": "bough_food.png",
      "text": {
        "zh_cn": {
          "title": "木食与树皮",
          "trigger": "手持木材或骨粉，对空按住{use}。",
          "effect": "原木补充8点饥饿，再添7点伤害吸收，最多24点。护盾没满时，吃饱也能啃原木。",
          "note": "木质身体怕火。出发前把原木放进快捷栏。"
        },
        "en_us": {
          "title": "A wooden diet",
          "trigger": "Hold {use} with wood or bone meal while looking at empty air.",
          "effect": "A log restores 8 hunger and grants 7 absorption, up to 24. You can eat at full hunger while below the cap.",
          "note": "Fire is especially dangerous. Keep spare logs on your hotbar."
        }
      },
      "media": "4k/bough_food",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "bough_stance",
      "kind": "ACTIVE",
      "node": "",
      "icon": "bough_stance.png",
      "text": {
        "zh_cn": {
          "title": "伏地与尾击",
          "trigger": "按{tertiary}伏地，瞄准敌人按{attack}。",
          "effect": "伏地后立刻能刺击。用剑、尾矛或空手时，等1.5秒再刺，提前出手则横劈。",
          "note": "优先使用腰带里的尾部武器。流星尾锤蓄满后砸地，需要脚下有落点。"
        },
        "en_us": {
          "title": "Stance and tail attacks",
          "trigger": "Press {tertiary} to drop onto all fours. Aim and press {attack}.",
          "effect": "Thrust immediately with a sword, tail spear or empty hand. Wait 1.5 seconds for the next thrust, or swing earlier for a sweep.",
          "note": "A tail weapon in the belt takes priority. A charged hammer needs ground for its slam."
        }
      },
      "media": "4k/bough_stance",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "bough_fruit",
      "kind": "TRAIT",
      "node": "",
      "icon": "bough_fruit.png",
      "text": {
        "zh_cn": {
          "title": "脑果与再生",
          "trigger": "对自己的脑果按{use}，放入原木或骨粉再进入。按{sneak}离开。",
          "effect": "进入时消耗一份食物，补6点生命、10点饥饿并获得伤害吸收。扎根时受到致命伤，15秒后在花苞中再生。",
          "note": "携带脑果时无法再生。保护好它，脑果被摧毁也会危及你的生命。"
        },
        "en_us": {
          "title": "Inside the Brain Fruit",
          "trigger": "Press {use} on your Brain Fruit. Stock a log or bone meal before entering. Press {sneak} to leave.",
          "effect": "Entering consumes one portion, restores 6 health and 10 hunger, and grants absorption. With it rooted, you return inside the bud 15 seconds after lethal damage.",
          "note": "You cannot regenerate while carrying it. Destroying the fruit also kills its owner."
        }
      },
      "media": "4k/bough_fruit",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "bough_growth",
      "kind": "TRAIT",
      "node": "",
      "icon": "bough_growth.png",
      "text": {
        "zh_cn": {
          "title": "投入经验",
          "trigger": "在进化加点页选择「投入经验」，确认要转入的原版经验点数。",
          "effect": "每2点换1点进化经验。5、10、15、20、25、30、40、45级各得1点，用来学主干能力。",
          "note": "50级的1点会保留。两条终阶分支目前都只能预览。"
        },
        "en_us": {
          "title": "Investing XP",
          "trigger": "Select Invest XP on the evolution page and choose the amount to spend.",
          "effect": "Every 2 vanilla XP give 1 evolution XP. Earn a point at levels 5, 10, 15, 20, 25, 30, 40 and 45.",
          "note": "Both final branches are previews. The level 50 point stays unspent."
        }
      },
      "media": "shared/evolve-bough",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "bough_root",
      "kind": "PASSIVE",
      "node": "bough_root",
      "icon": "bough_root.png",
      "text": {
        "zh_cn": {
          "title": "盘根",
          "trigger": "直立站在地面上，松开移动键。",
          "effect": "双脚站稳，树根向脚下蔓延。 直立时，静止站在方块上获得满额击退抗性。开始移动、离地或伏地时解除。",
          "note": "试着在下一次攻击前站稳。"
        },
        "en_us": {
          "title": "Take Root",
          "trigger": "Stand upright on solid ground and release the movement keys.",
          "effect": "Stand still on solid ground while upright for full knockback resistance. Moving, leaving the ground or dropping to all fours releases your roots.",
          "note": "Plant your feet before the next hit."
        }
      },
      "media": "shared/field-t2_root",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "meter": true,
      "observation": {
        "zh_cn": "站定时击退抗性为 100%。移动或离地后降至 0。",
        "en_us": "Knockback resistance reads 100% at rest and 0 when moving or airborne."
      }
    },
    {
      "id": "bough_pounce",
      "kind": "ACTIVE",
      "node": "bough_pounce",
      "icon": "bough_pounce.png",
      "text": {
        "zh_cn": {
          "title": "伏地前扑",
          "trigger": "直立时瞄准落点，按{tertiary}。",
          "effect": "从直立切换为伏地，沿视线前扑 5 格，随后靠惯性继续前移。抬头可以扑向高处。 前扑每 3 秒恢复一次。恢复期间仍可正常切换姿态。",
          "note": "留出惯性滑行的距离。"
        },
        "en_us": {
          "title": "Pounce",
          "trigger": "Aim from an upright stance and press {tertiary}.",
          "effect": "Drop to all fours to pounce 5 blocks in the direction you look. You keep some momentum at the end. Look up to climb. The 3-second cooldown never prevents a stance change.",
          "note": "Allow room to slide after landing."
        }
      },
      "media": "4k/bough_pounce",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "bough_bind",
      "kind": "PASSIVE",
      "node": "bough_bind",
      "icon": "bough_bind.png",
      "text": {
        "zh_cn": {
          "title": "缠身",
          "trigger": "直立时攻击正在移动的敌人。",
          "effect": "直立时命中敌人，唤出树根缠住对方，使其减速 35%，持续 5 秒。 再次命中会刷新时间。目标离地达到 3 格时，树根松开。",
          "note": "观察目标腿部的树根。"
        },
        "en_us": {
          "title": "Binding Roots",
          "trigger": "Hit a moving target while upright.",
          "effect": "Upright hits slow enemies by 35% for 5 seconds. Hits refresh the timer. Roots let go when the target rises 3 blocks above ground.",
          "note": "Watch for roots around the target’s feet."
        }
      },
      "media": "4k/bough_bind",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "bough_rise",
      "kind": "PASSIVE",
      "node": "bough_rise",
      "icon": "bough_rise.png",
      "text": {
        "zh_cn": {
          "title": "起身加速",
          "trigger": "伏地时按{tertiary}站起，继续向前。",
          "effect": "从伏地切换为直立时，借势起身，移速提高 40%，持续 3 秒。 再次伏地会提前结束加速。起身加速与前扑各自冷却 3 秒。",
          "note": "适合拉开距离后再次前扑。"
        },
        "en_us": {
          "title": "Rising Stride",
          "trigger": "Press {tertiary} on all fours and keep moving.",
          "effect": "Stand up to move 40% faster for 3 seconds. Dropping back down ends the boost. Pounce and Rising Stride have separate 3-second cooldowns.",
          "note": "Make space for another pounce."
        }
      },
      "media": "4k/bough_pounce",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "bough_parry",
      "kind": "PASSIVE",
      "node": "bough_parry",
      "icon": "bough_parry.png",
      "text": {
        "zh_cn": {
          "title": "尾刃格挡",
          "trigger": "伏地面向射手，先让尾刃收回。",
          "effect": "伏地时，尾刃会迎向飞来的箭矢，替你挡下能触及的飞行物。 挥尾攻击时无法格挡。等尾刃收回，再判断下一击。",
          "note": "留意被拦下的箭。"
        },
        "en_us": {
          "title": "Tail Parry",
          "trigger": "Face an archer on all fours and let your tail settle.",
          "effect": "On all fours your tail cuts incoming projectiles within reach. It cannot parry during a tail attack or its recovery.",
          "note": "Watch the arrow as it reaches the blade."
        }
      },
      "media": "4k/bough_parry",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "bough_gift",
      "kind": "PASSIVE",
      "node": "bough_gift",
      "icon": "bough_gift.png",
      "text": {
        "zh_cn": {
          "title": "生命树的恩赐",
          "trigger": "直立时用手中的武器攻击。",
          "effect": "直立时，手持武器或工具造成的伤害提高 20%。 弓弩射击和投出的三叉戟也能获得加成。",
          "note": "切换姿态时留意攻击方式。"
        },
        "en_us": {
          "title": "Life Tree’s Gift",
          "trigger": "Attack with a weapon while upright.",
          "effect": "While upright, weapons and tools deal 20% more damage. This applies to bows, crossbows and thrown tridents too.",
          "note": "Check your stance before striking."
        }
      },
      "media": "4k/bough_bind",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "bough_venom",
      "kind": "PASSIVE",
      "node": "bough_venom",
      "icon": "bough_venom.png",
      "text": {
        "zh_cn": {
          "title": "尾刃传毒",
          "trigger": "带着休眠的负面效果伏地，尾击命中目标。",
          "effect": "尾刺或横劈命中时，将体内休眠的负面效果传给敌人。 每种效果最多转出 15 秒，在本次命中的目标之间均分。",
          "note": "想集中转移时，尽量只命中一个目标。"
        },
        "en_us": {
          "title": "Toxic Edge",
          "trigger": "Strike with your tail while carrying a dormant harmful effect.",
          "effect": "Tail thrusts and sweeps pass dormant effects to enemies. Split up to 15 seconds of each effect among the targets hit.",
          "note": "Hit one enemy to focus the transfer."
        }
      },
      "media": "4k/bough_venom",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "bough_soul",
      "kind": "ACTIVE",
      "node": "bough_soul",
      "icon": "bough_soul.png",
      "text": {
        "zh_cn": {
          "title": "灵魂选点",
          "trigger": "解锁后，站在自己的脑果旁按{use}打开面板，选择「灵魂选点」。留在花苞外。",
          "effect": "在最远 48 格的选点视野内选择新位置。脑果沿地下通路迁移，抵达后冷却 3 分钟。",
          "note": "按{use}确认，Esc 取消。已经进入花苞时，先按{sneak}离开。"
        },
        "en_us": {
          "title": "Move Roots",
          "trigger": "Unlock the node. Stand next to your Brain Fruit and press {use} to open its panel. Choose the relocation option while outside the bud.",
          "effect": "Choose a new rooting spot within the 48-block view. The Brain Fruit travels underground. Its 3-minute cooldown begins on arrival.",
          "note": "Press {use} to confirm or Esc to cancel. If you are inside, exit with {sneak} first."
        }
      },
      "media": "4k/bough_soul",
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
