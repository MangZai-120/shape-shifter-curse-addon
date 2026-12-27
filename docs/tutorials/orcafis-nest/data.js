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
      "media": "4k/v91-adoption",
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
      "media": "4k/v91-whitelist",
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
          "title": "喂鱼、请求保护和返巢",
          "trigger": "靠近受伤的母亲，按 {use} 打开家庭面板，选择「妈！这个给你吃」。",
          "effect": "一条鱼帮母亲恢复 10 点生命，满血时无法喂食。点「妈，我要保护」让她跟随你。再次打开面板，点同一位置的「妈，你可以回去了」。",
          "note": "她守着蛋或正在忙时，部分请求暂时不可用。想找食物可选「妈，我饿了」。累计拿到第 5 个进化点后，这一项会换成陪猎。"
        },
        "en_us": {
          "title": "Feed Mom and ask for protection",
          "trigger": "Stand near your injured mother and press {use} to open the family menu. Choose “Mom! This one’s for you”.",
          "effect": "One fish heals 10 HP. At full health she needs no fish. Choose “Mom, protect me” to have her follow you. Reopen the menu and select “Head home, Mom” in the same spot.",
          "note": "Some requests are unavailable while she is busy or guarding an egg. “Mom, I’m hungry” changes to a hunting lesson after you earn your fifth evolution point."
        }
      },
      "media": "4k/v91-requests",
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
      "id": "hunt",
      "kind": "ACTIVE",
      "node": "",
      "icon": "hunt.png",
      "text": {
        "zh_cn": {
          "title": "跟母亲破浪学捕猎",
          "trigger": "累计拿到 5 个进化点后，对母亲按 {use}，选择「妈，陪我去捕猎吧」。已经花掉的点数也算。",
          "effect": "先下水等她游近。看见示范的浪花、收到提示后按 {primary} 破浪。成功后打开背包，查看持续 10 分钟的「同游狩猎」。",
          "note": "效果期间水下游速提高 15%，撕咬水中非玩家猎物额外造成 2 点伤害。找食与陪猎共用每天一次的机会。"
        },
        "en_us": {
          "title": "Follow Mom on a hunt",
          "trigger": "Earn five evolution points, including any you have already spent. Press {use} on your mother and choose “Mom, let’s hunt”.",
          "effect": "Enter the water and wait for her to swim over. When her demonstration and prompt appear, press {primary} to rush. Open your inventory to see the 10-minute hunting effect.",
          "note": "The effect grants 15% more underwater speed and 2 bonus bite damage against non-player prey in water. Food trips and hunting lessons share one daily use."
        }
      },
      "media": "4k/v91-hunt",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "development": "8.2.0-dev.90",
      "observation": {
        "zh_cn": "累计获得第 5 点进化点后请求陪猎。看到浪花提示，跟母亲入水破浪，状态栏出现持续 10 分钟的「同游狩猎」。",
        "en_us": "After earning the fifth evolution point, ask to hunt together. Rush in water near the mother when prompted to gain the 10-minute hunting buff."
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
          "effect": "同窝孩子共用 54 格食篮。本次把日期推进到第 6 天，父亲正常归巢后，空篮里多了 39 条鱼。",
          "note": "通常每隔 3 至 5 个游戏日送来 28 至 52 条鱼，还有 25% 的概率带回 1 至 3 种沉船物品。食篮装不下的物品掉在旁边。紧急回援不会额外送货。"
        },
        "en_us": {
          "title": "Check the basket after Dad returns",
          "trigger": "Find the basket by the nest and press {use}. Check it again after Dad’s homecoming call. The clip opens an empty basket, then shows how to take the first stack.",
          "effect": "The brood shares a 54-slot basket. We advanced the test world to day 6. The father returned and left 39 fish in the empty basket.",
          "note": "Normal deliveries bring 28 to 52 fish every 3 to 5 in-game days, with a 25% chance of 1 to 3 kinds of shipwreck loot. Overflow drops beside the basket. Emergency returns grant no extra delivery."
        }
      },
      "media": "4k/v91-basket",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "development": "8.2.0-dev.90",
      "observation": {
        "zh_cn": "同窝孩子共用 54 格食篮。本次把日期推进到第 6 天，父亲正常归巢后，空篮里多了 39 条鱼。",
        "en_us": "The brood shares a 54-slot basket. We advanced the test world to day 6. The father returned and left 39 fish in the empty basket."
      },
      "meter": true
    },
    {
      "id": "rescue",
      "kind": "ACTIVE",
      "node": "",
      "icon": "rescue.png",
      "text": {
        "zh_cn": {
          "title": "在母亲倒下后守护她",
          "trigger": "听见悲鸣后，带至少 8 条鱼在 30 秒内赶到。靠近倒地的母亲，按 {use}，选择「妈，撑住！」。",
          "effect": "守在她身边满 5 秒。成功时才扣 8 条鱼，她的生命从 1 点恢复到 90 点，正好是上限 300 的 30%。",
          "note": "父母每天各有一次濒死机会。同窝幼龙都可以救援。中途走远、切换形态或缺鱼会中断守护，倒计时结束前可以重试。"
        },
        "en_us": {
          "title": "Stand by a downed parent",
          "trigger": "Bring at least eight fish within 30 seconds of the distress call. Approach your downed mother, press {use} and choose “Hang on, Mom!”.",
          "effect": "Stay beside her for 5 seconds. Success consumes 8 fish and restores her from 1 to 90 HP, which is 30% of her maximum of 300.",
          "note": "Each parent can enter this state once per in-game day. Any calf in the family may help. Leaving, changing form or running out of fish interrupts the rescue. Retry while time remains."
        }
      },
      "media": "4k/v91-rescue",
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
          "trigger": "片中一只劫掠兽杀死了已经认亲的幼龙。留意父母如何转身并攻击它。片尾跳过等候时间，展示父亲重返海中时的体色变化。",
          "effect": "父母会记住每一名凶手。孩子或父亲遇害后，母亲追击时速度提高 35%，出招间隔从 8 秒缩短到 5 秒。最后一名仇人被清算后，她才恢复平静。",
          "note": "同窝手足之间不会触发这项复仇。玩家凶手离开领地、下线或死于其他原因都不会清账。怪物死亡或自然消失后结束对它的追击。"
        },
        "en_us": {
          "title": "Watch both parents pursue the killer",
          "trigger": "A ravager kills an adopted calf. Watch both adults turn and attack. The ending skips ahead to the father changing color as he returns to sea.",
          "effect": "The parents remember each killer. After losing her calf or its father, the mother pursues 35% faster and attacks every 5 seconds instead of 8. She calms down after the last score is settled.",
          "note": "Siblings do not trigger this retaliation. A player cannot clear it by leaving the territory, logging out or dying elsewhere. A mob’s death or natural despawn ends its pursuit."
        }
      },
      "media": "4k/v91-revenge",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "development": "8.2.0-dev.90",
      "observation": {
        "zh_cn": "劫掠兽杀死幼龙后，父母一同追击，母亲的追击速度提升 35%。片尾跳过等待，展示父亲入海时的体色变化。",
        "en_us": "Both parents pursued the ravager that killed the calf. Mom chased 35% faster. The ending skips ahead to Dad changing color as he returns to sea."
      },
      "meter": true
    }
  ],
  "kind": "nest"
};
