window.SSCA_TUTORIAL = {
  "form": "ssc_addon:orcafis_baby",
  "article": "sp_forms/orcafis_baby",
  "title": {
    "zh_cn": "幼年蛇鲸龙",
    "en_us": "Orcafis Calf"
  },
  "lessons": [
    {
      "id": "orca_rush",
      "kind": "ACTIVE",
      "node": "",
      "icon": "orca_rush.png",
      "text": {
        "zh_cn": {
          "title": "破浪",
          "trigger": "在水面或水下按{primary}破浪，再按一次收势。按{jump}上浮，按{sneak}下潜，松开后保持深度。",
          "effect": "沿朝向加速，可自由上浮、下潜，能撞碎船和竹筏。撞上蜘蛛网时会撞破它，短暂减速后继续破浪。有抗火效果时还能滑过熔岩。破浪持续7秒，学会顺潮后为10秒。起步时戴着逐浪指环可再延长2秒。",
          "note": "两只蛇鲸龙同时破浪迎头相撞时，双方都会弹开并结束破浪。高速时按后退减速可收紧弯道。结束后冷却四秒，抗火消失会立刻停止熔岩冲浪。"
        },
        "en_us": {
          "title": "Surf",
          "trigger": "Press {primary} on the surface or underwater to rush. Press again to stop. Hold {jump} to rise or {sneak} to dive. Release to hold depth.",
          "effect": "Build speed, dive or surface at will, and smash boats and rafts. You tear through cobwebs with a brief dip in speed. Fire Resistance lets you skim lava. Surf lasts 7s, or 10s with Riding the Tide. Wearing the Wavechaser Ring at launch adds 2s to either duration.",
          "note": "When two rushing Orcafis collide head-on, both bounce back and stop rushing. Hold Back to tighten turns at speed. Cooldown is four seconds after stopping. Losing Fire Resistance ends lava travel."
        }
      },
      "media": "4k/orca_rush",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "orca_growth",
      "kind": "TRAIT",
      "node": "",
      "icon": "orca_growth.png",
      "text": {
        "zh_cn": {
          "title": "经验与进化点",
          "trigger": "在进化页面经验条旁的「自定义」处填写原版经验点数，再点「+」投入。点「最多」可一次投入当前可用量。",
          "effect": "每 2 点原版经验换 1 点进化经验，零头可累计。达到 5、10、15、20、25、30、35、40、50 级各得 1 点。",
          "note": "dev.100 起，5 级可选左侧的锯齿，同时解锁凿岩。两路在覆浪鳞汇合。学会陆游和大甩尾后可学三连水枪，最后一点学顺潮。"
        },
        "en_us": {
          "title": "Experience and evolution points",
          "trigger": "Enter Minecraft XP in the Custom field beside the evolution XP bar and click + to invest. Click Max to invest the full available amount.",
          "effect": "Every 2 vanilla XP give 1 evolution XP, carrying over any remainder. Gain one point at levels 5, 10, 15, 20, 25, 30, 35, 40 and 50.",
          "note": "From dev.100, choose Serrated Teeth on the left at level 5 for Rockbreaker too. Both paths meet at Waveguard. Land Surf and Tail Spin unlock Triple Jet, then Riding the Tide."
        }
      },
      "media": "4k/v91-orca_growth",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "observation": {
        "zh_cn": "在自定义栏填入 1820，点击「+」。本次投入 1820 点原版经验，折合 910 点进化经验，累计获得 5 个进化点。",
        "en_us": "Enter 1820 and press +. Spending 1,820 vanilla XP gave 910 evolution XP and brought the total to 5 evolution points."
      }
    },
    {
      "id": "evolution",
      "kind": "TRAIT",
      "node": "",
      "icon": "evolution.png",
      "text": {
        "zh_cn": {
          "title": "通过加点成长",
          "trigger": "打开幻形者之书中的 SSCA 加点页。",
          "effect": "沿连线逐项投入进化点。两条线汇入同一节点时，先把两边的前置能力都学会。",
          "note": "未解锁的技能不会响应。点击节点即可查看前置能力。"
        },
        "en_us": {
          "title": "Grow through evolution",
          "trigger": "Open the SSCA evolution page in your codex.",
          "effect": "Spend points along the connecting lines. When two lines meet, learn both prerequisites to unlock the next talent.",
          "note": "Locked skills do not respond. Select a node to see its prerequisites."
        }
      },
      "media": "shared/evolve-orcafis_baby",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "orca_egg",
      "kind": "TRAIT",
      "node": "",
      "icon": "orca_egg.png",
      "text": {
        "zh_cn": {
          "title": "蛇鲸龙蛋",
          "trigger": "接触水时手持蛇鲸龙蛋，连续按住{use} 3 秒。先下坐骑，让乘客也下去。",
          "effect": "还未启用诅咒时可直接成为幼龙。已在其他 SSCA 起点形态时，累计获得至少 3 个进化点才能转职。蛋可代替灵能宝珠，仍扣 3 点，花过的点也算。",
          "note": "玩家击杀普通成年蛇鲸龙或守巢母龙会掉 1 枚蛋。父龙不掉蛋。直接用蛋变身后还要另行认亲。"
        },
        "en_us": {
          "title": "Orcafis Egg",
          "trigger": "Hold the egg and keep pressing {use} for 3 seconds while touching water. Dismount and let any passengers off first.",
          "effect": "Before enabling the curse you can start as a calf. Switching from another SSCA starting form requires 3 earned evolution points, including spent ones. The egg replaces the orb, but the switch still costs 3 points.",
          "note": "A player kill drops one egg from a wild adult or a nesting mother. Fathers drop none. Hatching the egg yourself does not establish a family bond."
        }
      },
      "media": "4k/v91-orca_egg",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "observation": {
        "zh_cn": "尚未选择形态时，在水中持续使用蛇鲸龙蛋 3 秒。生存模式消耗 1 枚蛋，变身完成后进入幼年蛇鲸龙路线。",
        "en_us": "With no starting form chosen, hold Use on an Orcafis egg in water for 3 seconds. This survival test consumed 1 egg and started the calf route."
      }
    },
    {
      "id": "orca_family",
      "kind": "TRAIT",
      "node": "",
      "icon": "orca_family.png",
      "text": {
        "zh_cn": {
          "title": "认妈妈",
          "trigger": "在巢里孵化，或带 8 条鱼对没被你伤过的守巢母龙按{use}。",
          "effect": "亲自孵出你的母龙会认得你。其他幼龙可以送鱼认亲，生熟能混搭。只有她的孩子看得见暗蓝条纹。",
          "note": "对妈妈按{use}请求保护。想跟她一起回巢，请选「妈，带我一起回巢吧」。选「妈，你可以回去了」只会让她独自回去。"
        },
        "en_us": {
          "title": "Meeting Mom",
          "trigger": "Hatch in a nest, or bring 8 fish and press {use} on a nesting mother you have never hurt.",
          "effect": "The mother who hatched you knows you. Other calves can offer any mix of raw and cooked fish. Only her calves see her dark blue stripes.",
          "note": "Press {use} on Mom to request protection. Choose “Mom, take me home” to follow her. “Head home, Mom” sends her back alone."
        }
      },
      "development": "8.2.0-dev.90",
      "media": "nest/v92-adoption",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "observation": {
        "zh_cn": "幼龙拿 3 条生鳕鱼和 5 条熟鲑鱼认亲。确认后背包里的鱼从 8 条变为 0，再次互动就能打开家庭面板。",
        "en_us": "The calf offered 3 raw cod and 5 cooked salmon. All 8 were consumed. Interacting with the mother again opened the family menu."
      }
    },
    {
      "id": "orca_care",
      "kind": "TRAIT",
      "node": "",
      "icon": "orca_care.png",
      "text": {
        "zh_cn": {
          "title": "一起捕猎",
          "trigger": "对妈妈按{use}。累计获得第 5 个进化点前选「妈，我饿了」，之后改选「妈，陪我去捕猎吧」。两种请求共用每天一次的机会。",
          "effect": "出海捕鱼约 2 分钟，返程另需时间。dev.92 起只带回 4～12 条生鱼，不含河豚。陪猎时先下水，看到示范浪花和提示后，在亲代 24 格内按{primary}破浪。",
          "note": "从请求起 1 分钟内完成陪猎。成功后「同游狩猎」持续 10 分钟。水下游速提高 15%，撕咬水中非玩家目标多造成 2 点伤害。"
        },
        "en_us": {
          "title": "Learning to Hunt",
          "trigger": "Press {use} on Mom. “Mom, I’m hungry” changes to “Mom, let’s hunt” after your fifth earned evolution point. Both share one daily request.",
          "effect": "Allow 2 minutes for fishing plus the swim back. From dev.92 the catch is 4–12 raw fish, excluding pufferfish. On a joint hunt, get in the water and wait for the wave and prompt. Press {primary} within 24 blocks of the parent to rush.",
          "note": "Finish within a minute of asking. Hunting Together lasts 10 minutes. Swim 15% faster underwater and deal 2 extra bite damage to non-player targets in water."
        }
      },
      "development": "8.2.0-dev.90",
      "media": "nest/v92-hunt",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "observation": {
        "zh_cn": "累计获得 5 个进化点后，跟母亲入水破浪。片中打开背包时，「同游狩猎」还剩 9 分 52 秒。",
        "en_us": "After earning five evolution points, follow Mom into the water and rush. The in-game inventory shows 9 minutes and 52 seconds of the hunting buff remaining."
      }
    },
    {
      "id": "orca_basket",
      "kind": "TRAIT",
      "node": "",
      "icon": "orca_basket.png",
      "text": {
        "zh_cn": {
          "title": "爸爸回来了",
          "trigger": "听见父亲归巢的长鸣，去巢里的食篮看看。",
          "effect": "每隔 3～5 个游戏日，爸爸会带回 28～52 条鱼。自 dev.92 起，只带生鱼，不含河豚。另有 25% 的机会带回 1～3 种沉船物品。",
          "note": "同窝幼龙共用 54 格。紧急回援不额外送货。dev.95 起可搬动食篮，仍归原家庭。若巢心 24 格内找不到已加载的自家食篮，去巢心附近捡取。"
        },
        "en_us": {
          "title": "Dad Is Home",
          "trigger": "Listen for Dad’s call and check the food basket in your nest.",
          "effect": "Dad delivers 28–52 fish every 3–5 game days. From dev.92 onward the catch contains only raw fish and excludes pufferfish. There is also a 25% chance of 1–3 kinds of shipwreck loot.",
          "note": "The brood shares 54 slots. Emergency trips bring no delivery. From dev.95, a moved basket keeps its family. If none is loaded within 24 blocks of the nest center, check the ground near the center."
        }
      },
      "development": "8.2.0-dev.90",
      "media": "nest/v92-basket",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "observation": {
        "zh_cn": "把测试世界推进至第 6 天，父亲给空篮送来 15 条生鲑鱼、10 条生鳕鱼、11 条热带鱼，以及 5 个铁粒和 3 个铁锭。",
        "en_us": "We advanced the test world to day 6. Dad filled the empty basket with 15 raw salmon, 10 raw cod, 11 tropical fish, 5 iron nuggets and 3 iron ingots."
      }
    },
    {
      "id": "orca_rescue",
      "kind": "TRAIT",
      "node": "",
      "icon": "orca_rescue.png",
      "text": {
        "zh_cn": {
          "title": "守在身边",
          "trigger": "父母倒下悲鸣时，带 8 条鱼靠近按{use}。",
          "effect": "在 30 秒内守在身边满 5 秒，能救回 30% 生命。父母各有每天一次获救机会，救成才扣鱼。",
          "note": "失去妈妈后，在同一维度的巢心 24 格内按 SSC 的叫声键，请爸爸接手捕鱼或陪猎。爸爸没有回巢按钮。双亲都离世后才能重新认亲。"
        },
        "en_us": {
          "title": "Stay Close",
          "trigger": "When a parent falls and cries out, bring 8 fish and press {use}.",
          "effect": "Stay beside them for 5 seconds within the 30-second window to restore 30% health. Each parent has one chance per day. Fish are spent only on success.",
          "note": "After losing Mom, use the SSC call key within 24 blocks of the nest center in the same dimension. Dad can fish or hunt with you, but cannot guide you home. Both parents must be gone before a new adoption."
        }
      },
      "development": "8.2.0-dev.90",
      "media": "nest/v92-rescue",
      "view": "self",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "observation": {
        "zh_cn": "母亲濒死时剩 1 点生命。带 8 条鱼发起救援，守在旁边满 5 秒才会扣鱼，成功后恢复到 90 / 300。",
        "en_us": "The mother was down to 1 HP. Guarding her for 5 seconds consumed 8 fish on success and restored her to 90 out of 300 HP."
      }
    },
    {
      "id": "orca_revenge",
      "kind": "TRAIT",
      "node": "",
      "icon": "orca_revenge.png",
      "text": {
        "zh_cn": {
          "title": "复仇的巨浪",
          "trigger": "家人遇袭，爸爸会赶来。孩子被杀，父母会记住每一个凶手。",
          "effect": "孩子或父亲遇害，母亲会加快追击和出招，直到最后一个仇人被清算。父母永远不会伤害同窝孩子。",
          "note": "仇人逃离领地不会被遗忘。被父母复仇击杀的玩家直接死亡，不会变成蛋。"
        },
        "en_us": {
          "title": "Vengeful Waves",
          "trigger": "Dad comes when family is attacked. The parents remember every killer of their calves.",
          "effect": "If a calf or Dad is killed, Mom moves and attacks faster until the last score is settled. Parents never hurt their own calves.",
          "note": "Escaping the territory does not erase a grudge. Players killed in revenge die without turning into eggs."
        }
      },
      "development": "8.2.0-dev.90",
      "media": "nest/v92-revenge",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "observation": {
        "zh_cn": "劫掠兽击杀幼龙后，父母一同追击，母亲的追击速度提高 35%。战斗结束后，父母不再追击。",
        "en_us": "A ravager kills the calf. Both parents pursue it, with a 35% speed boost for the mother. The pursuit ends when the ravager falls."
      }
    },
    {
      "id": "orca_seat",
      "kind": "TRAIT",
      "node": "",
      "icon": "orca_seat.png",
      "text": {
        "zh_cn": {
          "title": "背上的座位",
          "trigger": "按住{sneak}，让同伴空手对你按{use}。",
          "effect": "背上可坐一人。松开潜行后由你控制方向和技能。戴上同息螺坠，背上的同伴也能在水下呼吸。",
          "note": "乘客潜行即可下来。自己的冲撞和甩尾不会伤到乘客。"
        },
        "en_us": {
          "title": "Climb Aboard",
          "trigger": "Hold {sneak} while a friend presses {use} on you with an empty hand.",
          "effect": "Carry one rider. Release Sneak to set off. You control the course and skills. Wear the Tidebreath Pendant so your rider can breathe underwater too.",
          "note": "The rider can sneak to dismount. Your ram and tail cannot hurt your passenger."
        }
      },
      "media": "4k/orca_seat",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "alternate": "4k/ride_sea",
      "angle": "water"
    },
    {
      "id": "orca_fins",
      "kind": "PASSIVE",
      "node": "orca_fins",
      "icon": "orca_fins.png",
      "text": {
        "zh_cn": {
          "title": "分水鳍",
          "trigger": "学会后潜入水中。",
          "effect": "水下游得更快。你能在水下呼吸，吃生鱼更容易饱。",
          "note": "潜游速度仍比美西螈慢。松开升降键可以悬停，转向和停下时会滑行一小段。"
        },
        "en_us": {
          "title": "Strong Fins",
          "trigger": "Dive after unlocking Strong Fins.",
          "effect": "Swim faster underwater. You can breathe underwater and raw fish is especially filling.",
          "note": "An axolotl still outswims you. Release the vertical controls to hover. Allow room to turn and slow down."
        }
      },
      "media": "4k/orca_fins",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "orca_bite",
      "kind": "PASSIVE",
      "node": "orca_bite",
      "icon": "orca_bite.png",
      "text": {
        "zh_cn": {
          "title": "锯齿",
          "trigger": "空手对准近处目标按{attack}撕咬。dev.100 起，学会锯齿后也可主手持镐，瞄准中心方块按住{attack}。",
          "effect": "锯齿将撕咬伤害从 4 点提升到 7 点。dev.100 的凿岩会让用镐挖掘耗时增加 33%，从命中面向内挖两层，每层 3×3 格。",
          "note": "视频演示撕咬，合口前别转身。凿岩只连带挖掉镐能采收的方块。每次按实际挖掉的格数除以 2，向下取整。挖满 18 格消耗 9 点耐久。"
        },
        "en_us": {
          "title": "Serrated Teeth",
          "trigger": "Press {attack} empty-handed to bite a nearby target. From dev.100, learn Serrated Teeth and hold {attack} on the center block with a pickaxe in your main hand.",
          "effect": "Serrated Teeth raises bite damage from 4 to 7. In dev.100, Rockbreaker makes pickaxe mining take 33% longer and digs two 3×3 layers inward from the face you hit.",
          "note": "The clip shows biting. Keep facing your prey until the jaws close. Rockbreaker only adds blocks the pickaxe can harvest. Halve the number mined per swing and round down. All 18 cost 9 durability."
        }
      },
      "media": "4k/orca_bite",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "orca_climb",
      "kind": "PASSIVE",
      "node": "orca_climb",
      "icon": "orca_climb.png",
      "text": {
        "zh_cn": {
          "title": "攀岸",
          "trigger": "贴墙前进。",
          "effect": "借鳍攀住石壁，爬上陡岸。",
          "note": "先结束破浪，贴稳墙面再爬。"
        },
        "en_us": {
          "title": "Cliff Grip",
          "trigger": "Move forward against a wall.",
          "effect": "Grip the wall with your fins to climb steep banks.",
          "note": "End your rush and get close to the wall first."
        }
      },
      "media": "4k/v91-orca_climb",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "observation": {
        "zh_cn": "学会攀岸后，结束破浪并贴墙向前。本次只按前进键，幼龙从下方爬上高 5 格的石岸。",
        "en_us": "With Cliff Grip learned and the rush over, hold Forward against the wall. The calf climbed this 5-block bank without jumping."
      },
      "meter": true
    },
    {
      "id": "orca_ram",
      "kind": "PASSIVE",
      "node": "orca_ram",
      "icon": "orca_ram.png",
      "text": {
        "zh_cn": {
          "title": "冲撞",
          "trigger": "破浪时迎面撞向猎物，接触时立即造成伤害。",
          "effect": "伤害为 3 加上每刻水平移动格数的 9 倍，最高 12.45 点。在水里，上浮和下潜的速度也计入伤害。",
          "note": "持续接触时，同一目标的受伤保护结束后可以再次命中，通常间隔半秒。"
        },
        "en_us": {
          "title": "Ram",
          "trigger": "Rush into prey to deal damage on contact.",
          "effect": "Deal 3 damage plus 9 times your horizontal speed in blocks per tick, up to 12.45. In water, rising and diving also count toward speed.",
          "note": "Stay in contact to hit again when the target’s hurt immunity ends, normally after half a second."
        }
      },
      "media": "4k/orca_rush",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "orca_armor",
      "kind": "PASSIVE",
      "node": "orca_armor",
      "icon": "orca_armor.png",
      "text": {
        "zh_cn": {
          "title": "覆浪鳞",
          "trigger": "学会攀岸和冲撞后解锁，破浪时生效。",
          "effect": "破浪时受到的常规伤害降低 35%。陆游时正面伤害先减 12 点，再减 35%。",
          "note": "破浪结束后减伤消失。幼龙天生免疫击退，dev.92 起还免疫卡进方块时的墙内窒息伤害。实体挤压不在此列。"
        },
        "en_us": {
          "title": "Waveguard",
          "trigger": "Learn Cliff Grip and Ram, then unlock Waveguard and start a rush.",
          "effect": "Take 35% less ordinary damage during a rush. On land, frontal hits lose 12 damage before the 35% reduction.",
          "note": "Damage reduction ends with the rush. All calves resist knockback completely. Since dev.92 they also ignore in-wall suffocation. Damage from entity cramming still applies."
        }
      },
      "media": "4k/v91-orca_armor",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "observation": {
        "zh_cn": "同样的 16 点正面来袭，未破浪时实扣 16。覆浪鳞生效后，水中破浪扣 10.4，正面陆游只扣 2.6。",
        "en_us": "Against the same 16-point frontal hit, the calf lost 16 HP at rest, 10.4 while rushing in water and 2.6 while rushing on land with the armor talent."
      },
      "meter": true
    },
    {
      "id": "orca_land",
      "kind": "PASSIVE",
      "node": "orca_land",
      "icon": "orca_land.png",
      "text": {
        "zh_cn": {
          "title": "陆游",
          "trigger": "站在地面上按{primary}。",
          "effect": "能滑上一格高的台阶。正面 180° 的常规伤害先减 12 点，剩余伤害再降低 35%。12 点及以下不会触发受伤。",
          "note": "正面 20 点伤害会减至 5.2 点，背后仍减伤 35%。破浪结束后失去保护。"
        },
        "en_us": {
          "title": "Land Surf",
          "trigger": "Press {primary} on solid ground.",
          "effect": "Glide up one-block steps. Ordinary hits from the front 180° lose 12 damage, then 35% of the remainder. Hits of 12 or less cause no hurt reaction.",
          "note": "A frontal hit of 20 deals 5.2 damage. Hits from behind still lose 35%. Protection ends with the rush."
        }
      },
      "media": "4k/orca_land",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "orca_spin",
      "kind": "ACTIVE",
      "node": "orca_spin",
      "icon": "orca_spin.png",
      "text": {
        "zh_cn": {
          "title": "大甩尾",
          "trigger": "被包围时按{tertiary}。",
          "effect": "旋身扫尾，击退 3 格内的敌人，每个目标受到 9 点伤害。",
          "note": "尾巴从身后开始横扫。第三技能若未绑定，请先在控制设置中指定按键。"
        },
        "en_us": {
          "title": "Tail Spin",
          "trigger": "Press {tertiary} when surrounded.",
          "effect": "Spin to knock enemies within 3 blocks away, dealing 9 damage to each.",
          "note": "Your tail sweeps from behind. Bind skill 3 in Controls if it has no key."
        }
      },
      "media": "4k/orca_spin",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "orca_jet",
      "kind": "ACTIVE",
      "node": "orca_jet",
      "icon": "orca_jet.png",
      "text": {
        "zh_cn": {
          "title": "三连水枪",
          "trigger": "瞄准目标按{secondary}，发射时可以继续转向。",
          "effect": "向 18 格内连射三道水柱，每道造成 4 点伤害和击退。",
          "note": "水柱会被实心方块挡住，只击中最前面的敌人。"
        },
        "en_us": {
          "title": "Triple Jet",
          "trigger": "Aim and press {secondary}. Track your target as you fire.",
          "effect": "Fire three jets up to 18 blocks. Each deals 4 damage and pushes the target back.",
          "note": "Solid blocks stop the jet. Only the first enemy is hit."
        }
      },
      "media": "4k/orca_jet",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "orca_tide",
      "kind": "PASSIVE",
      "node": "orca_tide",
      "icon": "orca_tide.png",
      "text": {
        "zh_cn": {
          "title": "顺潮",
          "trigger": "掌握三连水枪后解锁。",
          "effect": "破浪提速 13%，持续十秒。每道水枪伤害升至 5，甩尾半径扩大到 3.75 格。",
          "note": "在水面追上猎物，甩尾后用水枪追击。"
        },
        "en_us": {
          "title": "Riding the Tide",
          "trigger": "Unlock after Triple Jet.",
          "effect": "Surf 13% faster for ten seconds. Each jet deals 5 damage. Tail Spin reaches 3.75 blocks.",
          "note": "Chase prey on the surface and follow a tail sweep with a jet."
        }
      },
      "media": "4k/v91-orca_tide",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      },
      "observation": {
        "zh_cn": "同一条直道上，学会顺潮前后，陆游前 3 秒分别前进 22.5 格和 25.9 格。未装备延时戒指。",
        "en_us": "On the same straight course, the first 3 seconds of a land rush covered 22.5 blocks before Tide and 25.9 after. No duration ring was equipped."
      },
      "meter": true
    },
    {
      "id": "orca_crush",
      "kind": "TRAIT",
      "node": "",
      "icon": "orca_crush.png",
      "text": {
        "zh_cn": {
          "title": "当心头顶",
          "trigger": "从至少五格高处落到敌人身旁。",
          "effect": "落地后若自己还活着，就像铁砧一样压伤脚边的敌人。",
          "note": "仍会受到摔落伤害。落进水里或熔岩里无法压击。"
        },
        "en_us": {
          "title": "Heads Up",
          "trigger": "Fall at least five blocks and land next to an enemy.",
          "effect": "If you survive landing, crush enemies at your feet like a falling anvil.",
          "note": "You still take fall damage. Landing in water or lava prevents the impact."
        }
      },
      "media": "4k/orca_crush",
      "view": "observer",
      "video": {
        "width": 3840,
        "height": 2160,
        "fps": 30,
        "audio": "game"
      }
    },
    {
      "id": "return_home",
      "kind": "TRAIT",
      "node": "",
      "icon": "orca_rush.png",
      "media": "nest/v92-return_home",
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
          "note": "「妈，你可以回去了」只让妈妈自己回去。她护蛋、战斗或在为其他幼龙忙碌时不能带你回家。先下坐骑，结束鞘翅滑翔或破浪再试。"
        },
        "en_us": {
          "title": "Ask Mom to take you home",
          "trigger": "More than 32 blocks from the nest center, get close to your mother with either of you touching water. Press {use} and choose “Mom, take me home”. When she is escorting you, you can also start on land.",
          "effect": "The camera turns toward home and pulls back into third person. Swim alongside Mom automatically until you reach 32 blocks from the nest center, or press {sneak} to leave early. Your previous camera mode returns and Mom continues home.",
          "note": "“Head home, Mom” sends her back alone. Wait if she is fighting, tending an egg or helping another calf. Dismount and stop gliding or rushing before asking."
        }
      },
      "observation": {
        "zh_cn": "首趟距巢心从 32.05 格降至 31.81 格，跟随自动结束。第二趟在约 58 格处按潜行，提前恢复控制。",
        "en_us": "The first trip ends automatically as the distance drops from 32.05 to 31.81 blocks. On the second, pressing Sneak about 58 blocks out gives control back early."
      },
      "meter": true
    }
  ]
};
