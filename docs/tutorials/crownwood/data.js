window.SSCA_TUTORIAL = {
  "form": "ssc_addon:sika_deer_crownwood",
  "article": "sp_forms/sp_crownwood",
  "title": {
    "zh_cn": "森冠鹿",
    "en_us": "Crownwood Deer"
  },
  "lessons": [
    {
      "id": "crown_growth",
      "kind": "TRAIT",
      "node": "",
      "icon": "crown_growth.png",
      "text": {
        "zh_cn": {
          "title": "枯荣",
          "trigger": "观察勇气条和角上的枝叶。",
          "effect": "勇气达到30时抽叶并获得抗性提升 I。达到70时开花，获得抗性提升 II，并定期治疗自己和附近友方。",
          "note": "施展万物复苏时，枝冠会暂时枯萎。"
        },
        "en_us": {
          "title": "Seasonal Crown",
          "trigger": "Watch your courage and the leaves on your antlers.",
          "effect": "At 30 courage, leaves appear and grant Resistance I. At 70, flowers bloom, granting Resistance II and periodically healing you and nearby allies.",
          "note": "The crown withers temporarily during Grove of Renewal."
        }
      },
      "media": "4k/crown_growth",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "crown_roots",
      "kind": "ACTIVE",
      "node": "",
      "icon": "crown_roots.png",
      "text": {
        "zh_cn": {
          "title": "盘根",
          "trigger": "放下鹿角，靠近敌人后按{primary}。",
          "effect": "消耗15点勇气，对6格内看得见的敌人造成5点伤害，定身2.75秒。",
          "note": "先绕开遮挡视线的墙，再用盘根留住追兵。"
        },
        "en_us": {
          "title": "Entangle",
          "trigger": "Lower your guard, get close to enemies and press {primary}.",
          "effect": "Spend 15 courage to deal 5 damage to visible enemies within 6 blocks and root them for 2.75 seconds.",
          "note": "Move around walls to get a clear line of sight first."
        }
      },
      "media": "4k/crown_roots",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "crown_guard",
      "kind": "ACTIVE",
      "node": "",
      "icon": "crown_guard.png",
      "text": {
        "zh_cn": {
          "title": "森林之盾",
          "trigger": "勇气高于25时，面向来袭方向按住{secondary}。",
          "effect": "架角抵挡正面攻击，身后的同伴也受到5格宽屏障的保护。每秒消耗8点勇气，成功格挡恢复10点。",
          "note": "松开按键收起屏障后，才能使用盘根和万物复苏。"
        },
        "en_us": {
          "title": "Boughguard",
          "trigger": "With more than 25 courage, face the incoming attack and hold {secondary}.",
          "effect": "Block frontal hits and protect allies behind a 5-block-wide barrier. Guarding drains 8 courage per second. Each block restores 10.",
          "note": "Release the key before using Entangle or Grove of Renewal."
        }
      },
      "media": "4k/crown_guard",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "crown_grove",
      "kind": "ACTIVE",
      "node": "",
      "icon": "crown_grove.png",
      "text": {
        "zh_cn": {
          "title": "万物复苏",
          "trigger": "放下鹿角，站在同伴附近按{tertiary}。",
          "effect": "消耗65点勇气，在脚下生成半径7格的林地，持续8秒。",
          "note": "林地每秒为友方恢复2点生命，并使敌人受到缓慢 III。"
        },
        "en_us": {
          "title": "Grove of Renewal",
          "trigger": "Lower your guard, stand near allies and press {tertiary}.",
          "effect": "Spend 65 courage to create a grove with a radius of 7 blocks around your feet for 8 seconds.",
          "note": "The grove heals allies for 2 health per second and applies Slowness III to enemies."
        }
      },
      "media": "4k/crown_grove",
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
