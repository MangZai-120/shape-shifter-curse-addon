window.SSCA_TUTORIAL = {
  "form": "ssc_addon:orcafis_baby",
  "article": "entities/orcafis_nest",
  "title": {
    "zh_cn": "蛇鲸龙巢穴与家庭",
    "en_us": "Orcafis Nests and Families"
  },
  "lessons": [
    {
      "id": "adoption",
      "kind": "ACTIVE",
      "node": "",
      "icon": "adoption.png",
      "text": {
        "zh_cn": {
          "title": "带 8 条鱼认妈妈",
          "trigger": "保持幼年蛇鲸龙形态，带上生鱼或熟鱼。靠近一只你没伤害过的守巢母龙，按 {use}。",
          "effect": "把 3 条生鳕鱼和 5 条熟鲑鱼放在背包里，够 8 条就能点「认她为母亲」。确认后才扣鱼。再次对她按 {use}，就能提出家庭请求。",
          "note": "守巢母龙亲自孵出的孩子自动认亲。已经有家的幼龙要等双亲都离去后才能重新认养。诱饵引来的普通成年龙不能认养你。"
        },
        "en_us": {
          "title": "Bring eight fish for adoption",
          "trigger": "As an Orcafis Calf, approach a nesting mother you have never hurt. Carry raw or cooked fish and press {use}.",
          "effect": "The eight fish here are 3 raw cod and 5 cooked salmon. Choose “Ask her to adopt you” to spend them. Press {use} again to open the family menu.",
          "note": "A calf hatched by a nesting mother already belongs to her family. You can seek adoption again after losing both parents. A wild adult attracted by bait cannot adopt you."
        }
      },
      "media": "4k/v92-adoption",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "development": "8.2.0-dev.90",
      "observation": {
        "zh_cn": "幼龙拿 3 条生鳕鱼和 5 条熟鲑鱼认亲。确认后背包里的鱼从 8 条变为 0，再次互动就能打开家庭面板。",
        "en_us": "The calf offered 3 raw cod and 5 cooked salmon. All 8 were consumed. Interacting with the mother again opened the family menu."
      }
    },
    {
      "id": "whitelist",
      "kind": "ACTIVE",
      "node": "",
      "icon": "whitelist.png",
      "text": {
        "zh_cn": {
          "title": "查看固定的父母白名单",
          "trigger": "认亲成功后，在聊天栏输入 /ssc_addon my_whitelist。打开「生物」标签页。",
          "effect": "列表显示「妈妈 · 蛇鲸龙」和「爸爸 · 蛇鲸龙」。两行右侧都写着「固定」，点击也不能删除。片中父亲还在海上，名单里已经有他。",
          "note": "这两项由家族关系维护，不需要使用友军标记。服务器需启用白名单。已故的父母不再占用固定项。"
        },
        "en_us": {
          "title": "Find your parents in the whitelist",
          "trigger": "After adoption, type /ssc_addon my_whitelist in chat and open the Mobs tab.",
          "effect": "“Mom · Orcafis” and “Dad · Orcafis” both show Fixed. Clicking those labels cannot remove the entries. Dad appears in this list even while he is at sea.",
          "note": "The family link adds these entries automatically when the server enables whitelists. No Ally Mark is needed. A parent who dies no longer has a fixed entry."
        }
      },
      "media": "4k/v92-whitelist",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "development": "8.2.0-dev.91",
      "observation": {
        "zh_cn": "认亲后输入 /ssc_addon my_whitelist，打开生物页。父母占 2 个固定项，父亲还在海上时也能看到，点击不能移除。",
        "en_us": "After adoption, run /ssc_addon my_whitelist and open the mob tab. Both parents are fixed entries even while the father is at sea. Neither can be removed."
      }
    },
    {
      "id": "requests",
      "kind": "ACTIVE",
      "node": "",
      "icon": "requests.png",
      "text": {
        "zh_cn": {
          "title": "喂鱼、请求保护与送她回去",
          "trigger": "靠近受伤的母亲，按 {use} 打开家庭面板，选择「妈！这个给你吃」。",
          "effect": "一条鱼让妈妈恢复 10 点生命，满血时不能喂。点「妈，我要保护」后她会跟着你。再次开面板点「妈，你可以回去了」，她会自己返巢。",
          "note": "累计拿到第 5 个进化点前，「妈，我饿了」让她出海捕猎。两分钟包括去程，游回来还要时间。她带回 4～12 条生鱼，不含河豚。之后这项会换成陪猎。"
        },
        "en_us": {
          "title": "Feed Mom and ask for protection",
          "trigger": "Stand near your injured mother and press {use} to open the family menu. Choose “Mom! This one’s for you”.",
          "effect": "One fish heals Mom for 10 HP. You can’t feed her at full health. Choose “Mom, protect me” to have her follow you. Reopen the menu and choose “Head home, Mom” to send her back alone.",
          "note": "Before you earn your fifth evolution point, “Mom, I’m hungry” sends her fishing. The two minutes include the outward trip. Swimming back takes extra time. She brings 4–12 raw fish, excluding pufferfish. The hunting lesson replaces this request at the fifth point."
        }
      },
      "media": "4k/v92-requests",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "development": "8.2.0-dev.90",
      "observation": {
        "zh_cn": "喂食消耗 1 条鱼，母亲的生命从 279 升到 289。选择保护后再次打开面板，可以请她回巢。",
        "en_us": "One fish raised the mother’s HP from 279 to 289. After asking for protection, open the menu again to send her home."
      }
    },
    {
      "id": "return_home",
      "kind": "ACTIVE",
      "node": "",
      "icon": "return_home.png",
      "media": "4k/v92-return_home",
      "view": "follow",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "development": "8.2.0-dev.92",
      "text": {
        "zh_cn": {
          "title": "让妈妈带你回巢",
          "trigger": "离巢心超过 32 格，靠近自己的母亲。在你或她触水时按 {use}，点击「妈，带我一起回巢吧」。你请她保护你时，在陆地上也能发起。",
          "effect": "镜头自动转向巢穴、拉远到第三人称。幼龙从靠近母亲的一侧跟游。距巢心 32 格内自动解除，按 {sneak} 也能提前退出。视角恢复后妈妈继续回巢。",
          "note": "「妈，你可以回去了」只让妈妈自己走。她护蛋、交战或在照顾别的孩子时不能带你回去。落后超过 12 格她会等你，相距超过 24 格会结束跟随。"
        },
        "en_us": {
          "title": "Ask Mom to take you home",
          "trigger": "More than 32 blocks from the nest center, get close to your mother with either of you touching water. Press {use} and choose “Mom, take me home”. When she is escorting you, you can also start on land.",
          "effect": "The camera turns toward home and pulls back into third person. Swim alongside Mom automatically until you reach 32 blocks from the nest center, or press {sneak} to leave early. Your previous camera mode returns and Mom continues home.",
          "note": "“Head home, Mom” sends her alone. Wait if she is fighting, tending an egg or helping another calf. She waits if you fall more than 12 blocks behind. Beyond 24 blocks, following ends."
        }
      },
      "observation": {
        "zh_cn": "首趟距巢心从 32.05 格降至 31.81 格，跟随自动结束。第二趟在约 58 格处按潜行，提前恢复控制。",
        "en_us": "The first trip ends automatically as the distance drops from 32.05 to 31.81 blocks. On the second, pressing Sneak about 58 blocks out gives control back early."
      },
      "meter": true
    },
    {
      "id": "hunt",
      "kind": "ACTIVE",
      "node": "",
      "icon": "hunt.png",
      "text": {
        "zh_cn": {
          "title": "跟母亲破浪学捕猎",
          "trigger": "累计拿到 5 个进化点后，对母亲按 {use}，选择「妈，陪我去捕猎吧」。已经花掉的点数也算。",
          "effect": "先下水等她游近。看到示范浪花和提示后，在她 24 格内按 {primary} 破浪。成功后打开背包，查看持续 10 分钟的「同游狩猎」。",
          "note": "从请求起 1 分钟内完成。水下游速提高 15%，撕咬水中非玩家目标额外造成 2 点伤害。找食与陪猎共用每天一次的机会。"
        },
        "en_us": {
          "title": "Follow Mom on a hunt",
          "trigger": "Earn five evolution points, including any you have already spent. Press {use} on your mother and choose “Mom, let’s hunt”.",
          "effect": "Get in the water and wait for Mom to swim close. When you see her wave and the prompt, press {primary} within 24 blocks of her. Check your inventory for the 10-minute Hunting Together effect.",
          "note": "Finish within a minute of asking. Swim 15% faster underwater and deal 2 extra bite damage to non-player targets in water. Food trips and hunting lessons share one daily use."
        }
      },
      "media": "4k/v92-hunt",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "development": "8.2.0-dev.90",
      "observation": {
        "zh_cn": "累计获得 5 个进化点后，跟母亲入水破浪。片中打开背包时，「同游狩猎」还剩 9 分 52 秒。",
        "en_us": "After earning five evolution points, follow Mom into the water and rush. The in-game inventory shows 9 minutes and 52 seconds of the hunting buff remaining."
      }
    },
    {
      "id": "basket",
      "kind": "ACTIVE",
      "node": "",
      "icon": "basket.png",
      "text": {
        "zh_cn": {
          "title": "父亲归巢后去查食篮",
          "trigger": "在巢边找到食篮，按 {use} 查看。听到父亲归巢的长鸣后，再打开一次。片中先看空篮，再从第一格取回鱼。",
          "effect": "同窝孩子共用 54 格食篮。通常每 3 至 5 个游戏日送来 28 至 52 条生鱼，不含河豚。另有 25% 的机会带回 1 至 3 种沉船物品。",
          "note": "满篮时多出的物品掉在篮旁。dev.95 起可以搬动食篮。父亲在巢心 24 格内找不到已加载的自家食篮时，物品会掉在巢心附近。紧急回援不额外送货。"
        },
        "en_us": {
          "title": "Check the basket after Dad returns",
          "trigger": "Find the basket by the nest and press {use}. Check it again after Dad’s homecoming call. The clip opens an empty basket, then shows how to take the first stack.",
          "effect": "The brood shares a 54-slot basket. Normal deliveries bring 28–52 raw fish every 3–5 in-game days, excluding pufferfish. There is also a 25% chance of 1–3 kinds of shipwreck loot.",
          "note": "Overflow drops beside the basket. From dev.95 you can move it. If Dad cannot find a loaded family basket within 24 blocks of the nest center, the delivery lands near the center. Emergency trips bring no extra supplies."
        }
      },
      "media": "4k/v92-basket",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "development": "8.2.0-dev.90",
      "observation": {
        "zh_cn": "把测试世界推进至第 6 天，父亲给空篮送来 15 条生鲑鱼、10 条生鳕鱼、11 条热带鱼，以及 5 个铁粒和 3 个铁锭。",
        "en_us": "We advanced the test world to day 6. Dad filled the empty basket with 15 raw salmon, 10 raw cod, 11 tropical fish, 5 iron nuggets and 3 iron ingots."
      }
    },
    {
      "id": "rescue",
      "kind": "ACTIVE",
      "node": "",
      "icon": "rescue.png",
      "text": {
        "zh_cn": {
          "title": "在母亲倒下后守护她",
          "trigger": "听见悲鸣后，带至少 8 条鱼靠近倒下的母亲，按 {use} 并选择「妈，撑住！」。从她倒下起算，必须在 30 秒内完成救援。",
          "effect": "守在她身边满 5 秒。成功时才扣 8 条鱼，她的生命从 1 点恢复到 90 点，正好是上限 300 的 30%。",
          "note": "父母每天各有一次濒死机会。同窝幼龙都可以救援。中途走远、切换形态或缺鱼会中断守护，倒计时结束前可以重试。"
        },
        "en_us": {
          "title": "Stand by a downed parent",
          "trigger": "Bring at least eight fish to your downed mother. Press {use} and choose “Hang on, Mom!”. Complete the rescue within 30 seconds of her collapse.",
          "effect": "Stay beside her for 5 seconds. Success consumes 8 fish and restores her from 1 to 90 HP, which is 30% of her maximum of 300.",
          "note": "Each parent can enter this state once per in-game day. Any calf in the family may help. Leaving, changing form or running out of fish interrupts the rescue. Retry while time remains."
        }
      },
      "media": "4k/v92-rescue",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "development": "8.2.0-dev.90",
      "observation": {
        "zh_cn": "母亲濒死时剩 1 点生命。带 8 条鱼发起救援，守在旁边满 5 秒才会扣鱼，成功后恢复到 90 / 300。",
        "en_us": "The mother was down to 1 HP. Guarding her for 5 seconds consumed 8 fish on success and restored her to 90 out of 300 HP."
      }
    },
    {
      "id": "revenge",
      "kind": "ACTIVE",
      "node": "",
      "icon": "revenge.png",
      "text": {
        "zh_cn": {
          "title": "看父母追击杀死幼龙的凶手",
          "trigger": "片中一只劫掠兽杀死已经认亲的幼龙。留意父母如何转身追击它，直至它倒下。",
          "effect": "父母会记住每一名凶手。孩子或父亲遇害后，母亲追击时速度提高 35%，出招间隔从 8 秒缩短到 5 秒。最后一名仇人被清算后，她才恢复平静。",
          "note": "同窝手足之间不会触发这项复仇。玩家凶手离开领地、下线或死于其他原因都不会清账。怪物死亡或自然消失后结束对它的追击。"
        },
        "en_us": {
          "title": "Watch both parents pursue the killer",
          "trigger": "A ravager kills an adopted calf. Watch both parents turn and pursue it until it falls.",
          "effect": "The parents remember each killer. After losing her calf or its father, the mother pursues 35% faster and attacks every 5 seconds instead of 8. She calms down after the last score is settled.",
          "note": "Siblings do not trigger this retaliation. A player cannot clear it by leaving the territory, logging out or dying elsewhere. A mob’s death or natural despawn ends its pursuit."
        }
      },
      "media": "4k/v92-revenge",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "development": "8.2.0-dev.90",
      "observation": {
        "zh_cn": "劫掠兽击杀幼龙后，父母一同追击，母亲的追击速度提高 35%。战斗结束后，父母不再追击。",
        "en_us": "A ravager kills the calf. Both parents pursue it, with a 35% speed boost for the mother. The pursuit ends when the ravager falls."
      }
    }
  ],
  "kind": "nest"
};
