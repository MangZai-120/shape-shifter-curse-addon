window.SSCA_TUTORIAL = {
  "form": "ssc_addon:progression",
  "kind": "research",
  "article": "sp_forms/skills",
  "title": {
    "zh_cn": "进化与换招",
    "en_us": "Evolution and skills"
  },
  "lessons": [
    {
      "id": "invest",
      "kind": "TRAIT",
      "text": {
        "zh_cn": {
          "title": "从经验到进化点",
          "trigger": "选择一条进化路线，在幻形者之书的加点页填入原版经验点数。点击「+」或「最多」。",
          "effect": "投入的每 2 点原版经验换 1 点进化经验。到达本路线的里程碑等级才会获得可用点数。",
          "note": "录像先升到 5 级，再升到 50 级。这里投入的是经验点数，经验条上的等级数字不能直接换算成进化点。"
        },
        "en_us": {
          "title": "From XP to evolution points",
          "trigger": "Choose a path. Enter vanilla XP on the evolution page of the Shape Shifter Book. Press + or Max.",
          "effect": "Each 2 vanilla XP buy 1 evolution XP. Spendable points arrive at the milestone levels for your path.",
          "note": "The example reaches level 5, then level 50. Enter XP points, not the level number over your hotbar."
        }
      },
      "media": "shared/invest",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "skills",
      "kind": "TRAIT",
      "text": {
        "zh_cn": {
          "title": "学习与装配引魂灯",
          "trigger": "变成灵界之主，脱战后手持月髓忆环，按{use}。在列表中选中引魂灯并确认。",
          "effect": "学习后选副技能槽，再选引魂灯。槽位从狐火吐息换成引魂灯，重新装配已经学会的招式不再消耗忆环。",
          "note": "学会和装上是两步。再次换招前，等当前招式和冷却结束，留意技能栏图标。"
        },
        "en_us": {
          "title": "Learn and equip Soul Lantern",
          "trigger": "As Spirit Realm Lord, leave combat and press {use} with the Moonmarrow Memory Ring. Choose Soul Lantern and confirm.",
          "effect": "Select the secondary slot, then Soul Lantern. It replaces Foxfire Breath. Equipping a known skill costs no additional ring.",
          "note": "Learning and equipping are separate steps. Check your skill icons and wait for active skills and cooldowns to end before swapping again."
        }
      },
      "media": "shared/skills",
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
