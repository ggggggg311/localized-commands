# Localized Commands · 本地化指令

会说话就会用。让所有人都会用指令，中文英文都行。  
Talk like a person, not like a command. Anyone can use commands — Chinese or English.

让所有我的世界新手都可以轻松地使用指令。  
So every Minecraft newcomer can use commands with ease.

| 中文 | English |
| --- | --- |
| Minecraft Java **26.4** + Fabric，装在客户端就行 | Minecraft Java **26.4** + Fabric, client-side only |
| 单人、多人都能用 | Works in singleplayer and on servers |
| 说中文说英文都认，跟游戏语言无关 | Chinese and English both work, whatever your game language is |
| 提示跟着原版语言走 | Messages follow the vanilla language |
| 得是管理员，不然跟原版一样不给用 | Needs operator, otherwise vanilla "no permission" |
| 默认不多嘴，只显示原版那句结果 | Quiet by default: only the vanilla result |
| 倒装、漏字、错字、俗称都听得懂 | Word order, missing words, typos and slang are fine |
| 物品能顺手带附魔、名字、说明 | Items can carry enchantments, names and lore |
| 召唤能顺手加属性：没AI、无敌、血量一百 | Summon with traits: no ai, invincible, 100 health |

## 装一下 / Install

装个 Fabric Loader 0.20.1 以上，加上 Fabric API，然后把 `localized-commands-26.4-0.0.2.jar` 丢进 `.minecraft/mods`。

Grab Fabric Loader 0.20.1+ and Fabric API, then drop `localized-commands-26.4-0.0.2.jar` into `.minecraft/mods`.

进世界敲斜杠就能说话。记不住能说啥就发 `/帮助`，英文客户端发 `/help`。

Enter a world and start talking after a slash. Stuck? `/帮助` on a Chinese client, `/help` on an English one.

> 单人得开作弊才算管理员；服务器上得有 OP 或者对应权限。没权限它不执行，只跟你说一句没权限，跟原版一样。
>
> Singleplayer needs cheats on (that is what makes you operator). Servers need OP or the matching permission. Without it nothing runs and you get the vanilla no-permission message.

## 都听得懂啥 / What it understands

下面左中右三列：你怎么说、英文怎么说、它最后敲的指令。两种说法给的是同一条指令，混着说也行。

Three columns: how you say it in Chinese, in English, and the command it actually runs. Both phrasings run the same command, and you can mix them.

### 要东西 / Items

| 你这么说 | Or say this | 实际执行 / Runs |
| --- | --- | --- |
| /来十个钻石剑 | /gimme ten diamond swords | `/give @s diamond_sword 10` |
| /我要个钻石剑 | /i need a diamond sword real quick | `/give @s diamond_sword 1` |
| /能不能给我把剑 | /can you give me a sword please | `/give @s diamond_sword 1` |
| /给我整一组钻石 | /hook me up with a stack of diamonds | `/give @s diamond 64` |
| /塞我一箱钻石 | /i want a whole chest of diamonds | 27 条 `give`，一箱 1728 个 / 27 `give` calls, 1728 items |
| /给我俩苹果 | /gimme a couple apples | `/give @s apple 2` |
| /给我来 64 个金苹果 | /slide me 64 golden apples | `/give @s golden_apple 64` |
| /给 Steve 十个钻石剑 | /gimme Steve ten diamond swords | `/give Steve diamond_sword 10` |
| /给我10个钻剑（写错字也行） | /gimme 10 diamnd swords（typo ok） | `/give @s diamond_sword 10` |
| /给我个面包 | /gimme one bread | `/give @s bread 1` |
| /给我来点面包 | /can i get some bread | 「来点」给 16 个 / "a bit" means 16 |

一箱、一组半这种数量会自己拆成好几条 `give`，不会因为一条塞不下就报错。背包满了多出来的东西原版会丢你脚下。  
A chest or a stack and a half is split into several `give` calls instead of overflowing one. If your inventory is full, vanilla drops the rest at your feet.

### 说俗称、说用处 / Slang and "by what it does"

不用记官方名字，说人话就行，甚至描述它干嘛用也能听懂。  
You do not need the official name. Say the slang, or just describe what the thing does.

| 你这么说 | Or say this | 实际执行 / Runs |
| --- | --- | --- |
| /给我把枪 | /gimme a gun | `/give @s crossbow 1` |
| /来个会爆炸的方块 | /i want a block that explodes | `/give @s tnt 1` |
| /给我个能射箭的东西 | /something that shoots arrows please | `/give @s bow 1` |
| /我要个能飞的翅膀 | /give me wings that let me fly | `/give @s elytra 1` |
| /搞套钻石装备 | /gimme the whole set of diamond gear | 六件齐：头盔、胸甲、护腿、靴子、剑、镐 / all six: helmet, chestplate, leggings, boots, sword, pickaxe |
| /给我身铁甲 | /put some iron armor on me | 铁的四件套 / all four iron pieces |

### 带名字、带说明、带指令 / Names, lore and command blocks

| 你这么说 | Or say this | 实际执行 / Runs |
| --- | --- | --- |
| /给我个名字叫下界合金剑的木剑 | /gimme a wooden sword called netherite sword | 木剑改名叫「下界合金剑」 / a wooden sword renamed |
| /整个描述是新手礼包的苹果 | /an apple that says welcome gift | 苹果下面挂一行说明 / the apple carries a line of lore |
| /给我个带 say hi 的命令方块 | /hand me a command block that says hi | 方块里已经填好 `say hi` / the block already says hi |
| /我要个能杀怪的指令方块 | /a command block that kills everything | 方块里已经填好一条清怪指令 / the block already kills mobs |
| /给我个叫管理员工具 指令是 say 123 的命令方块 | /a command block named admin tool with command say 123 | 名字和指令一起写好 / both name and command written in |

### 顺手带附魔 / Enchanted

附魔名后面跟个数字就是等级，几样能连着说。写错一个字也认。  
The number after an enchantment is the level, and you can chain several. One typo will not break it.

| 你这么说 | Or say this | 实际执行 / Runs |
| --- | --- | --- |
| /我要个带锋利五的钻石剑 | /a diamond sword with sharpness five | 锋利 5 / sharpness 5 |
| /给我整把满级附魔的剑 | /make me a maxed out sword | 十二种战斗附魔全 255 / twelve combat enchantments at 255 |
| /给我把 32k 的剑 | /gimme a 32k sword | 同上，一键超神 / same as above, one-shot overpowered |
| /帮我给剑附个锋利5 | /enchant my sword with sharpness 5 | 直接递你一把锋利 5 的剑 / hands you a sharpness 5 sword |

> 26.4 里附魔组件最高就是 255 级，所以「32k」写的是这版本允许的最大值 255，不是云端那种几千级。  
> In 26.4 the enchantment component caps at 255, so "32k" means 255 — the highest this version allows.

### 到处跑 / Movement

| 你这么说 | Or say this | 实际执行 / Runs |
| --- | --- | --- |
| /把我扔到 100 64 100 | /get me to 100 64 100 | `/tp @s 100 64 100` |
| /把我送到 Steve 那 | /take me to steve | `/tp @s steve` |
| /把 Steve 拽过来 | /bring steve over here | `/tp steve @s` |
| /把所有人叫过来 | /bring everyone over here | `/tp @a @s` |
| /把我弄去下界 | /take me to the nether | 跨维度传送 / jumps to another dimension |
| /随便传一下 | /teleport me somewhere random | `/spreadplayers ~ ~ 0 500 false @s` |

### 改世界 / World

| 你这么说 | Or say this | 实际执行 / Runs |
| --- | --- | --- |
| /天黑了改成白天 | /i want it to be day | `/time set 1000` |
| /让它变晚上 | /make it night already | `/time set 13000` |
| /下雨吧 | /let it rain | `/weather rain` |
| /打雷吧 | /make it thunder | `/weather thunder` |
| /别下了 | /stop the rain | `/weather clear` |
| /切创造模式 | /put me in creative | `/gamemode creative @s` |
| /我要生存模式 | /put me in survival | `/gamemode survival @s` |
| /给我旁观 | /spectator mode please | `/gamemode spectator @s` |
| /难度调困难 | /hard mode please | `/difficulty hard` |
| /种子多少 | /whats the seed | `/seed` |
| /在这设重生点 | /set my spawn here | `/spawnpoint` |

### 改规则 / Game rules

| 你这么说 | Or say this | 实际执行 / Runs |
| --- | --- | --- |
| /打开死亡不掉落 | /keep inventory on | `/gamerule keep_inventory true` |
| /关闭死亡不掉落 | /turn off keep inventory | `/gamerule keep_inventory false` |
| /关掉刷怪 | /stop mob spawning | `/gamerule spawn_mobs false` |
| /禁止苦力怕破坏 | /stop creepers from breaking blocks | `/gamerule mob_griefing false` |
| /自然回血关掉 | /turn off natural healing | `/gamerule natural_health_regeneration false` |
| /把昼夜交替停了 | /stop the day night cycle | `/gamerule advance_time false` |

26.4 的规则名换成了小写下划线（`keep_inventory`），原版里敲 `keepInventory` 是不认的，模组按新名字发。  
26.4 renamed the rules to snake case (`keep_inventory`); the old camelCase name no longer works, and the mod sends the new one.

### 打怪和加状态 / Combat and status

| 你这么说 | Or say this | 实际执行 / Runs |
| --- | --- | --- |
| /召唤个没AI的僵尸 | /spawn me a zombie with no ai | 站着不动的僵尸 / a zombie that stands still |
| /弄个无敌的僵尸 | /gimme an invincible zombie | 打不死的僵尸 / a zombie that cannot die |
| /召唤个血量一百的僵尸 | /spawn a zombie that has 100 health | 血量设成 100 / max health 100 |
| /周围怪清一下 | /kill everything around me | 周围 30 格内的怪全清 / clears mobs within 30 blocks |
| /地上的东西清一下 | /get rid of all the drops | `/kill @e[type=item]` |
| /把附近的苦力怕清了 | /kill all the creepers near me | 只清苦力怕 / creepers only |
| /让我无敌 | /make me invincible | 抗性提升 / resistance |
| /给我回点血 | /i need health | 瞬间治疗 / instant health |
| /我饿了给我吃饱 | /im hungry feed me | 饱和 / saturation |
| /给我夜视 | /gimme night vision | 夜视 30 秒 / night vision for 30 seconds |
| /清一下我的效果 | /clear my effects | `/effect clear @s` |
| /给我三十级经验 | /give me 30 levels | `/xp add @s 30 levels` |
| /让我跑快点 30 秒 | /i want to be fast for 30 seconds | 速度 30 秒 / speed for 30 seconds |
| /我掉岩浆了救我 | /im stuck in lava help | 治疗 + 灭火 / heals you and puts the fire out |
| /清空背包 | /clear my inventory | `/clear` |

### 直接问你 / Queries（模组自己答，不发指令 / answered locally）

| 你这么说 | Or say this | 结果 / Result |
| --- | --- | --- |
| /我在哪呢 | /where am i | 当前坐标 / your coordinates |
| /现在几点了 | /what time is it | 第几天、几点、白天还是晚上 / day number, clock, day or night |
| /过了多少天了 | /how many days has it been | `/time query day` |
| /天气咋样 | /whats the weather like | 晴、雨、雷 / clear, rain or thunder |
| /附近有村庄没 | /is there a village around here | 帮你找最近的村庄 / finds the nearest village |

### 建造和占地 / Build

| 你这么说 | Or say this | 实际执行 / Runs |
| --- | --- | --- |
| /在 10 64 10 放个钻石块 | /put a diamond block at 10 64 10 | `/setblock 10 64 10 minecraft:diamond_block replace` |
| /放个火把 | /put a torch here | `/setblock ~ ~ ~ minecraft:torch replace` |
| /用石头填满 0 64 0 到 10 70 10 | /fill 0 64 0 to 10 70 10 with stone | `/fill 0 64 0 10 70 10 minecraft:stone replace` |
| /用玻璃铺满 0 64 0 到 10 64 10 空心 | /fill ... hollow | 最后一个词是模式：摧毁 / 保留 / 空心 / 轮廓 / 严格 |
| /复制 0 64 0 到 5 70 5 到 20 64 20 | /copy 0 64 0 to 5 70 5 to 20 64 20 | `/clone 0 64 0 5 70 5 20 64 20` |
| /群系 沙漠 0 64 0 到 10 70 10 | /biome desert 0 64 0 to 10 70 10 | `/fillbiome 0 64 0 10 70 10 minecraft:desert` |

### 说话 / Talk

| 你这么说 | Or say this | 实际执行 / Runs |
| --- | --- | --- |
| /广播 大家集合 | /broadcast gather up | `/say 大家集合` |
| /私聊 Steve 你好 | /whisper steve hello | `/msg Steve 你好` |
| /显示标题 欢迎 | /show title welcome | `/title @s title {"text":"欢迎"}` |
| /显示副标题 第一局 | /show subtitle round one | `/title @s subtitle ...` |
| /显示动作栏 你好 | /show it on the actionbar | `/title @s actionbar ...` |
| /清掉标题 | /clear the title | `/title @s clear` |
| /做个动作 挥手 | /do an emote waving | `/me 挥手` |
| /发消息给 @a 集合 | /tellraw @a gather up | `/tellraw @a {"text":"集合"}` |

### 队伍、标签和计分板 / Teams, tags and scoreboard

| 你这么说 | Or say this | 实际执行 / Runs |
| --- | --- | --- |
| /给 Steve 加标签 vip | /add tag vip to steve | `/tag steve add vip` |
| /移除标签 vip | /remove tag vip | `/tag @s remove vip` |
| /查看标签 | /list my tags | `/tag @s list` |
| /创建队伍 红队 | /create team red | `/team add red {"text":"红队"}` |
| /加入队伍 红队 | /join team red | `/team join red @s` |
| /退出队伍 | /leave my team | `/team leave @s` |
| /创建计分板 击杀数 | /scoreboard create kills | 建一个名为「击杀数」的计分板，显示名还是中文 |
| /显示计分板 击杀数 到侧边栏 | /show board kills on the sidebar | `/scoreboard objectives setdisplay sidebar ...` |
| /设置计分板 击杀数 5 | /set my kills to 5 | `/scoreboard players set @s ... 5` |

名字里只能是英文、数字、下划线（原版限制）；中文名字会自动换成稳定代号，中文显示名照旧保留。  
Names must be ASCII (a vanilla rule); Chinese names get a stable id while the Chinese display name is kept.

### 花样和高级 / Effects and advanced

| 你这么说 | Or say this | 实际执行 / Runs |
| --- | --- | --- |
| /粒子 火焰 | /particle flame | `/particle minecraft:flame ~ ~ ~ 0 0 0 1 10` |
| /在 10 64 10 放粒子 爱心 | /particle heart at 10 64 10 | 指定位置 / at that position |
| /播放声音 升级 | /play sound levelup | `/playsound minecraft:entity.player.levelup master @s ~ ~ ~ 1 1` |
| /世界边界 100 | /worldborder 100 | `/worldborder set 100` |
| /查看世界边界 | /how big is the border | `/worldborder get` |
| /世界边界 中心 0 0 | /worldborder center 0 0 | `/worldborder center 0 0` |
| /攻击力 设置 20 | /attack damage set 20 | `/attribute @s minecraft:attack_damage base set 20` |
| /骑上马 | /ride a horse | `/ride @s mount @e[type=horse,limit=1,sort=nearest]` |
| /随机数 1 到 100 | /random 1 to 100 | `/random value 1..100` |
| /给我所有成就 | /grant advancements | `/advancement grant @s everything` |
| /创建boss栏 血量 | /create a boss bar | `/bossbar add zhcmd:bar {"text":"血量"}` |
| /加载区块 0 0 | /keep chunk 0 0 loaded | `/forceload add 0 0` |
| /世界出生点 0 64 0 | /world spawn 0 64 0 | `/setworldspawn 0 64 0` |
| /默认模式 创造 | /default gamemode creative | `/defaultgamemode creative` |
| /旁观 僵尸 | /spectate that zombie | `/spectate @e[type=zombie,limit=1,sort=nearest] @s` |
| /冻结时间 | /freeze time | `/tick freeze` |
| /时间流速 20 | /tick rate 20 | `/tick rate 20` |
| /解锁所有配方 | /unlock all recipes | `/recipe give @s *` |
| /去掉滤镜 | /clear the post effect | `/posteffect clear @s` |
| /给 Steve 造成 5 点伤害 | /deal 5 damage to steve | `/damage steve 5` |
| /挥下手 | /swing my hand | `/swing @s mainhand` |
| /转向 90 0 | /turn to 90 0 | `/rotate @s 90 0` |
| /把大家分散到 200 以内 | /spread everyone within 200 | `/spreadplayers ~ ~ 0 200 false @a` |
| /停止声音 | /stop the sounds | `/stopsound @s` |
| /秒表 创建 round1 | /stopwatch create round1 | `/stopwatch create round1` |
| /把 Steve 踢出服务器 | /kick steve | `/kick steve 被踢出服务器` |
| /关闭对话框 | /close the dialog | `/dialog clear @s` |
| /主手换成钻石剑 | /put a diamond sword in my hand | `/item replace entity @s weapon.mainhand with minecraft:diamond_sword 1` |
| /玩家列表 | /player list | `/list` |
| /版本号 | /version | `/version` |
| /路径点 | /waypoints | `/waypoint list` |

这一版的规则：**翻译出来的每一条指令都拿游戏自己的指令树校验过**。校验不过的不会发出去，会直接告诉你「这个版本里没有这条指令」。  
Every command the mod builds is checked against the game's own command tree; anything that does not parse is blocked with a clear message instead of being sent.

### 开关和设置 / Help and settings

| 你这么说 | Or say this | 作用 / What it does |
| --- | --- | --- |
| `/帮助` | `/help` | 全部说法，按当前语言显示 / every phrase, in your game language |
| `/本地化指令 状态` | `/localized status` | 看现在是开着还是关着 / whether it is on or off |
| `/本地化指令 关闭`、`/本地化指令 开启` | `/localized off`、`/localized on` | 暂时关掉口语说法 / turns it off |
| `/本地化指令 反馈开`、`/本地化指令 反馈关` | `/localized feedback on`、`/localized feedback off` | 顺便把翻出来的指令也显示出来（默认关）/ also shows the command it ran (off by default) |

设置放在 `config/localized_commands.properties` / settings live in `config/localized_commands.properties`:

```properties
enabled=true  
feedback=false
```

## 谁能用 / Permissions

| 中文 | English |
| --- | --- |
| 服务器里的普通玩家：不执行，只回一句「你没有权限使用这条指令」 | Regular player on a server: nothing runs, just the vanilla no-permission line |
| 管理员（OP）：跟你自己手敲一模一样 | Operator: exactly like typing it yourself |
| 单人游戏：没开作弊也一样不给用 | Singleplayer: cheats off means no permission, same as vanilla |

判断方式跟原版一个逻辑：服务器只把你有权限的指令同步下来，模组照着这个表对。除此之外还会用同一张表校验语法：写得出来的才发，写不出来的当场拦下并说明原因。  
The check is the same one vanilla uses: a server only syncs the commands you are allowed to run. The same table is also used for syntax: only commands that actually parse are sent, the rest are blocked with a reason.

## 作者 / Author

orangeball

## 许可 / License

MIT

## AI 辅助 / AI assistance

这个模组在开发过程中用了 AI 辅助：口语解析、单元测试和这份文档都有大模型参与，最后由作者逐条实测、修改和定稿。

This mod was developed with AI assistance: the parsing, the tests and this document were partly written with large language models, then tested, fixed and finalised by hand.
