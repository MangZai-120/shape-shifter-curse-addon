window.SSCA_TUTORIAL = {
  "form": "ssc_addon:sika_deer_mistveil",
  "article": "sp_forms/sp_mistveil",
  "title": {
    "zh_cn": "雾踪鹿",
    "en_us": "Mistveil Deer"
  },
  "lessons": [
    {
      "id": "mist_alert",
      "kind": "TRAIT",
      "node": "",
      "icon": "mist_alert.png",
      "text": {
        "zh_cn": {
          "title": "惊觉",
          "trigger": "追兵靠近或有弹射物飞向你时，留意鹿角下的额纹。",
          "effect": "双耳竖起，额纹亮起。勇气低于50时获得迅捷 I，低于25时提升为迅捷 II。",
          "note": "雾踪鹿无法架角格挡，发现危险时先找好落脚点。"
        },
        "en_us": {
          "title": "On Alert",
          "trigger": "Watch your forehead when a pursuer closes in or a projectile approaches.",
          "effect": "Your ears lift and your markings glow. You gain Speed I below 50 courage and Speed II below 25.",
          "note": "Mistveil Deer cannot block with their antlers. Look for an open landing spot."
        }
      },
      "media": "4k/mist_alert",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "mist_leap",
      "kind": "ACTIVE",
      "node": "",
      "icon": "mist_leap.png",
      "text": {
        "zh_cn": {
          "title": "雾跃",
          "trigger": "在地面或水中，朝想引开追兵的方向看，移动时按{primary}。",
          "effect": "你朝移动方向跃出，幻象沿视线奔跑6.5秒。勇气越低，跃得越远。",
          "note": "图标旁的辅助条显示幻象还剩多久。再次雾跃会替换旧幻象。"
        },
        "en_us": {
          "title": "Mistbound",
          "trigger": "On the ground or in water, face the decoy’s route and press {primary} while moving.",
          "effect": "You leap in your movement direction. A decoy runs where you were looking for 6.5 seconds. Lower courage increases leap distance.",
          "note": "The small bar beside the icon tracks the decoy’s lifetime. Another leap replaces it."
        }
      },
      "media": "4k/mist_leap",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "mist_return",
      "kind": "ACTIVE",
      "node": "",
      "icon": "mist_return.png",
      "text": {
        "zh_cn": {
          "title": "归影",
          "trigger": "雾跃的幻象还在时按{secondary}。",
          "effect": "和同维度的幻象交换位置，每只幻象限一次。可以隔墙换位，没有距离上限。",
          "note": "落脚点容不下你时，等幻象跑到空地再试。换位失败不会消耗机会。"
        },
        "en_us": {
          "title": "Retrace",
          "trigger": "Press {secondary} while your Mistbound decoy is alive.",
          "effect": "Swap once per decoy across any distance in the same dimension, even through walls.",
          "note": "If you cannot fit, wait for the decoy to reach open ground. A failed swap preserves the opportunity."
        }
      },
      "media": "4k/mist_leap",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "mist_herd",
      "kind": "ACTIVE",
      "node": "",
      "icon": "mist_herd.png",
      "text": {
        "zh_cn": {
          "title": "百鹿夜行",
          "trigger": "至少有40点勇气时，面向敌群按{tertiary}。",
          "effect": "消耗40点勇气，召来至多七只雾鹿冲锋。你会短暂隐身并加速。",
          "note": "开阔的地方能容下更多雾鹿。每个目标只受一次冲撞。"
        },
        "en_us": {
          "title": "Midnight Herd",
          "trigger": "With at least 40 courage, face your targets and press {tertiary}.",
          "effect": "Spend 40 courage to call up to seven charging deer. You briefly turn invisible and move faster.",
          "note": "Open ground leaves room for more deer. Each target can be hit only once per charge."
        }
      },
      "media": "4k/mist_herd",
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
