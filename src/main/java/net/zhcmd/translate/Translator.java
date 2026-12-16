package net.zhcmd.translate;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import net.zhcmd.msg.Msg;

public final class Translator {

	private static final Pattern SELECTOR = Pattern.compile("@[aeprs](?:\\[[^\\]]*\\])?");
	private static final Pattern NUMBER = Pattern.compile(
			"(?<![0-9_])(\\d+(?:\\.\\d+)?|半|[零〇一二两俩仨三四五六七八九十百千万亿]+)(?![a-z0-9_])"
					+ "(个|颗|粒|把|块|瓶|支|张|本|件|组|堆|打|箱|份|叠|摞|沓|级|秒|分钟|分|小时|点|格|米|只|条|位|名)?");
	private static final Pattern COORD = Pattern.compile(
			"(?:x\\s*)?([~^](?:-?\\d+(?:\\.\\d+)?)?|-?\\d+(?:\\.\\d+)?)[ ,]+"
					+ "(?:y\\s*)?([~^](?:-?\\d+(?:\\.\\d+)?)?|-?\\d+(?:\\.\\d+)?)[ ,]+"
					+ "(?:z\\s*)?([~^](?:-?\\d+(?:\\.\\d+)?)?|-?\\d+(?:\\.\\d+)?)");
	private static final Pattern ENGLISH_NAME = Pattern.compile("[a-z0-9_]{3,16}");

	private static final int MAX_ENCHANT_LEVEL = 255;

	private static final String[] OP_ENCHANTS = {
			"sharpness", "smite", "bane_of_arthropods", "knockback", "fire_aspect",
			"looting", "sweeping_edge", "unbreaking", "mending", "protection",
			"thorns", "respiration"
	};

	private static final String[] GIVE_INTENT = {
			"给", "要", "来", "拿", "送", "买", "帮", "刷", "搞", "整", "弄", "掏", "变出", "复制",
			"有没有", "有么有", "能给我", "可以给", "给个", "赏", "赐", "递", "缺", "差", "借",
			"要个", "来个", "弄个", "搞个", "整个", "拿个", "麻烦给", "帮忙给"
	};

	private static final String[] FILLERS = {
			"麻烦", "拜托", "谢谢", "一下", "顺便", "帮我", "给我", "我要", "我想要", "想要",
			"能不能", "可不可以", "可以", "那个", "这个", "请", "吗", "吧", "呢", "啊", "呀",
			"呗", "嘛", "哦", "嗯", "了", "的"
	};

	private static final String[] QUESTION_WORDS = {
			"怎么", "怎样", "如何", "在哪", "哪里", "为什么", "干啥", "干什么", "有什么用", "合成",
			"获得", "制作", "挖", "找"
	};

	private static final Set<String> NOT_NAMES = Set.of(
			"tp", "teleport", "give", "summon", "kill", "gamemode", "time", "weather",
			"effect", "enchant", "clear", "seed", "spreadplayers", "minecraft", "help");

	private static boolean looksLikeName(String token) {
		if (token.length() < 3 || token.length() > 16) {
			return false;
		}
		boolean letter = false;
		for (int i = 0; i < token.length(); i++) {
			char c = token.charAt(i);
			if (c >= 'a' && c <= 'z') {
				letter = true;
			} else if (!(c >= '0' && c <= '9') && c != '_') {
				return false;
			}
		}
		return letter && !NOT_NAMES.contains(token);
	}

	private static final String[] SELF_WORDS = {"我自己", "自己", "本人", "我这里", "我这儿", "我", "过来", "这里", "这儿"};

	private static final String[][] TARGETS = sortByLength(new String[][]{
			{"所有玩家", "@a"}, {"全部玩家", "@a"}, {"全体玩家", "@a"}, {"每个玩家", "@a"},
			{"所有玩家们", "@a"}, {"所有人", "@a"}, {"全部人", "@a"}, {"全体人", "@a"}, {"大家", "@a"},
			{"随机玩家", "@r"}, {"随机的人", "@r"}, {"随机一个玩家", "@r"},
			{"最近的玩家", "@p"}, {"最近的人", "@p"}, {"附近的玩家", "@p"}, {"附近的人", "@p"},
			{"旁边的玩家", "@p"}, {"旁边的人", "@p"},
			{"我自己", "@s"}, {"自己", "@s"}, {"本人", "@s"}, {"我", "@s"}
	});

	private static String help() {
		return Msg.get("zhcmd.help");
	}

	private static String configHelp() {
		return Msg.get("zhcmd.help.config");
	}

	private record Sel(String selector, boolean explicit) {
	}

	private record Num(double value, String unit, int start, int end) {
	}

	private record Rule(String intent, String[] strong, String[] weak, String[] negative, int priority) {
	}

	private record Candidate(String intent, int score, int priority) {
	}

	private record Ench(String id, int level) {
	}

	private static final List<Rule> RULES = List.of(
			new Rule("help", words("帮助", "教程", "怎么用", "如何使用", "怎么玩", "用法", "指令列表", "说明",
					"会什么", "能做什么", "能干什么", "有哪些指令", "help"), words(), words(), 100),
			new Rule("seed", words("种子", "seed"), words(), words(), 95),
			new Rule("difficulty", words("难度"), words("和平", "简单", "普通", "困难"), words(), 90),
			new Rule("gamerule", words("死亡不掉落", "死亡不掉", "死了不掉", "不掉落", "不掉东西", "不掉物品",
					"保持物品", "保住物品", "物品不掉", "不掉经验", "刷怪", "生怪", "怪物生成", "苦力怕破坏",
					"生物破坏", "昼夜交替", "自然回血", "自然恢复", "火蔓延", "火焰蔓延",
					"天气循环"),
					words("打开", "开启", "关掉", "关闭", "取消", "设置", "允许", "禁止"), words(), 88),
			new Rule("weather", words("天气", "下雨", "下雪", "打雷", "雷雨", "雷暴", "晴天", "放晴", "别下",
				"停了", "雨停了", "停雨"),
					words("雨", "雪", "雷", "晴"), words(), 85),
			new Rule("time", words("时间", "几点", "时刻", "白天", "夜晚", "正午", "午夜", "日出", "日落",
					"清晨", "黄昏", "早上", "晚上", "中午", "天亮", "天黑"), words(), words(), 82),
			new Rule("gamemode", words("模式", "游戏模式", "创造", "生存", "旁观", "冒险", "极限"),
					words("切换", "切成", "切到", "调成", "调为", "变成", "换成"), words(), 78),
			new Rule("spawnpoint", words("出生点", "重生点", "复活点"), words("设置", "设为"), words(), 76),
			new Rule("effect", words("效果", "药水", "buff", "状态效果"),
					words("夜视", "隐身", "迅捷", "速度", "力量", "抗性", "生命恢复", "跳跃提升", "水下呼吸",
							"抗火", "防火", "急迫", "失明", "中毒", "发光", "飘浮", "虚弱", "反胃", "饥饿",
							"饱和", "伤害吸收", "生命提升", "缓降", "不祥之兆", "村庄英雄", "潮涌能量",
							"黑暗", "冰冻", "幸运", "跑快", "跑快点", "跑得飞快", "飞快", "跑快点", "加速跑",
							"跳得高", "跳更高"), words(), 74),
			new Rule("enchant", words("附魔", "魔咒", "经验修补", "锋利", "时运", "抢夺", "耐久", "精准采集",
					"水下速掘", "深海探索者", "冰霜行者", "灵魂疾行", "迅捷潜行", "穿刺", "忠诚", "引雷",
					"激流", "多重射击", "穿透", "快速装填", "节肢杀手", "亡灵杀手", "爆炸保护", "火焰保护",
					"摔落缓冲", "弹射物保护", "荆棘", "绑定诅咒", "消失诅咒", "破甲", "致密", "风爆",
					"饵钓", "海之眷顾", "横扫之刃", "力量", "无限", "突进"),
					words("保护", "效率", "击退", "冲击", "火矢", "火焰附加"), words(), 72),
			new Rule("summon", words("召唤", "生成", "刷出", "来一只", "来只", "来一个", "来几个", "放一只",
					"放只", "放个", "弄只", "搞只", "叫只", "一只", "两只", "三只", "几只", "一个", "两个",
					"几个", "来点"),
					words("只", "条"), words(), 70),
			new Rule("clear_inv", words("清空背包", "清除背包", "清空我的背包", "清除我的背包", "清空物品", "清除物品",
					"丢弃全部", "丢掉全部", "清空东西", "清空身上", "清空身上东西"), words("清空", "清除"), words(), 69),
			new Rule("kill", words("杀死", "杀掉", "击杀", "干掉", "宰了", "弄死", "自杀", "自尽", "杀", "杀了",
					"砍死", "砍了", "灭了", "解决掉", "做掉", "处死", "屠了", "打死", "清怪", "清了", "清一下",
					"掉落物", "掉落物品", "清除", "清理", "清掉"), words("死"), words(), 68),
			new Rule("tp", words("传送", "瞬移", "传送到", "传过去", "带我去", "带我到", "去坐标", "到坐标",
					"移动到", "走到", "回家", "传回家", "我家", "拽过来", "拉过来", "带过来", "弄过来", "叫过来",
					"挪过来", "拽到", "拉到"),
					words("传", "到", "去", "坐标", "移动", "家"), words("随机传送", "随机传", "到处传"), 64),
			new Rule("give", words("给", "送", "来", "拿", "发", "刷", "要", "想要", "需要", "获取", "添加",
					"弄点", "搞点", "整点", "来点", "来把", "来一个", "来几个", "整一个", "搞一个", "弄一个",
					"拿一个", "拿点", "给我", "送我", "帮我拿", "帮我给", "买", "换", "弄", "搞", "整", "掏",
					"变出", "复制", "有没有", "有么有", "能给我", "可以给", "给个", "赏", "赐", "递", "缺", "差",
					"借", "要个", "来个", "弄个", "搞个", "整个", "拿个", "给点"),
					words("个", "组", "把", "些", "点", "份", "根", "箱", "盒", "袋", "桶", "套", "枚", "片", "串"), words(), 62),
			new Rule("xp", words("经验", "等级", "升级"), words(), words("修补"), 60),
			new Rule("heal", words("治疗", "回血", "加血", "补血", "满血", "恢复生命", "血加满", "加满血",
					"血满", "血量回满", "回满", "满状态", "拉满血", "岩浆", "掉岩浆", "着火", "烧着",
					"快死了", "快挂了", "救命", "受伤了"), words("血"), words(), 58),
			new Rule("feed", words("饱食", "吃饱", "喂饱", "饥饿值", "满饥饿", "饥饿度", "饿了", "好饿",
					"饿死", "饿", "不饿了"), words(), words(), 56),
			new Rule("spread", words("随机传送", "随机传", "到处传"), words(), words(), 54)
	);

	private static final String[][] ITEM_ALIASES = {
			{"diamond_sword", "钻石宝剑", "宝剑", "长剑", "剑"},
			{"diamond_pickaxe", "钻石镐子", "镐子", "稿子", "镐"},
			{"diamond_axe", "斧头", "斧子"},
			{"diamond_shovel", "铁锹", "铲子", "锹"},
			{"diamond_helmet", "头盔", "帽子", "头甲", "头盔甲"},
			{"diamond_chestplate", "胸甲", "战甲", "护甲", "盔甲", "铠甲", "上衣", "衣服", "甲"},
			{"diamond_leggings", "护腿", "腿甲", "裤子"},
			{"diamond_boots", "靴子", "鞋子", "靴", "鞋"},
			{"bow", "弓箭", "弓"},
			{"crossbow", "十字弩", "弩", "枪"},
			{"arrow", "箭矢", "箭"},
			{"tnt", "炸弹", "炸药", "雷管"},
			{"elytra", "鞘翅", "翅膀", "滑翔翼", "飞行器"},
			{"potion", "药水", "药瓶", "药"},
			{"totem_of_undying", "不死图腾", "图腾", "复活牌"},
			{"command_block", "指令方块", "指令块", "命令块", "命令方块", "命令砖"},
			{"enchanted_book", "附魔书"},
			{"firework_rocket", "烟花火箭", "烟花"},
			{"shield", "盾牌", "盾"},
			{"ender_pearl", "末影珍珠", "珍珠"},
			{"water_bucket", "水桶"},
			{"flint_and_steel", "打火石", "火镰"},
			{"golden_apple", "金苹果"}
	};

	private static final String[][] DESCRIPTORS = {
			{"tnt", "会爆炸的方块", "能爆炸的方块", "会炸的方块", "会爆的方块", "会爆炸的东西", "能爆炸的东西",
					"爆炸方块", "会爆炸的", "能爆炸的"},
			{"command_block", "能执行指令的方块", "会执行指令的方块", "能跑指令的方块", "能跑指令的"},
			{"elytra", "会飞的翅膀", "能飞的翅膀", "会飞的东西", "能飞的东西", "会飞的"},
			{"glowstone", "会发光的方块", "能发光的方块", "发光方块"},
			{"flint_and_steel", "能打火的", "会打火的", "能点火的"},
			{"bow", "能射箭的东西", "能射箭的"},
			{"crossbow", "能连发的"},
			{"water_bucket", "能灭火的"},
			{"totem_of_undying", "能复活的", "不会死的"}
	};

	private static final String[][] ARMOR_MATERIALS = {
			{"netherite", "下界合金", "合金"},
			{"diamond", "钻石"},
			{"golden", "黄金", "金"},
			{"iron", "铁"},
			{"chainmail", "锁链", "锁子甲"},
			{"leather", "皮革", "皮"}
	};

	private static final String[][] GAMERULES = {
			{"keep_inventory", "死亡不掉落", "死亡不掉", "死了不掉", "死亡不掉东西", "不掉落", "不掉物品", "不掉东西",
					"物品不掉", "保持物品", "保住物品", "死亡保留物品"},
			{"spawn_mobs", "刷怪", "生怪", "怪物生成", "怪物刷新"},
			{"mob_griefing", "苦力怕破坏", "苦力怕炸", "生物破坏", "怪物破坏"},
			{"advance_time", "昼夜交替", "白天黑夜变化"},
			{"advance_weather", "天气循环", "天气变化"},
			{"natural_health_regeneration", "自然回血", "自然恢复", "自然回血速度"}
	};

	private static final String[] SET_WORDS = {"一整套", "整套", "全套", "一套", "一身", "一整套的", "整一套"};
	private static final String[] ARMOR_WORDS = {"装备", "套装", "护甲", "盔甲", "防具", "铠甲", "甲"};

	private static final long MAX_GIVE = 64;

	private final NameIndex index;
	private final VanillaCommands vanilla;

	public Translator(NameIndex index) {
		this.index = index;
		this.vanilla = new VanillaCommands(index);
	}

	public Translation translate(String input, Predicate<String> itemExists) {
		String norm = TextNormalizer.normalize(input);
		if (norm.isEmpty()) {
			return Translation.fail(Msg.get("zhcmd.msg.empty"));
		}

		Translation config = config(norm);
		if (config != null) {
			return config;
		}

		Translation position = askPosition(norm);
		if (position != null) {
			return position;
		}

		Translation located = locateNearby(norm);
		if (located != null) {
			return located;
		}

		Translation hint = clientHint(norm);
		if (hint != null) {
			return hint;
		}

		Translation clock = queryTime(norm);
		if (clock != null) {
			return clock;
		}
		Translation sky = queryWeather(norm);
		if (sky != null) {
			return sky;
		}

		Translation dimension = dimension(norm);
		if (dimension != null) {
			return dimension;
		}

		Translation around = aroundHint(norm);
		if (around != null) {
			return around;
		}

		Translation extra = vanilla.translate(norm, itemExists);
		if (extra != null) {
			return extra;
		}

		Translation set = equipmentSet(norm);
		if (set != null) {
			return set;
		}

		Translation item = itemRequest(norm, itemExists);
		if (item != null) {
			return item;
		}

		Translation summoned = summonWithTraits(norm, itemExists);
		if (summoned != null) {
			return summoned;
		}

		Translation levels = addLevels(norm);
		if (levels != null) {
			return levels;
		}

		for (Candidate candidate : candidates(norm)) {
			Translation result = build(candidate.intent(), new Ctx(norm, itemExists));
			if (result != null) {
				return result;
			}
		}

		Translation bare = bareItem(norm, itemExists);
		if (bare != null) {
			return bare;
		}

		Translation supply = categorySupply(norm);
		if (supply != null) {
			return supply;
		}
		return Translation.fail(unknown(norm));
	}

	private Translation bareItem(String norm, Predicate<String> itemExists) {
		Ctx c = new Ctx(norm, itemExists);
		NameIndex.Match item = itemMatch(c);
		if (item == null) {
			return null;
		}
		long count = count(c);
		String rest = c.mt.leftovers().replace(" ", "");
		for (String word : QUESTION_WORDS) {
			if (rest.contains(word)) {
				return null;
			}
		}
		if (count <= 1 && stripFillers(rest).length() > 2) {
			return null;
		}
		return Translation.command("give " + target(c, "@s") + " " + item.id() + " " + count);
	}

	private static String stripFillers(String text) {
		String result = text;
		for (String filler : FILLERS) {
			result = result.replace(filler, "");
		}
		return result;
	}

	private static final String[][] SUPPLY_CATEGORIES = {
			{"bread 16", "cooked_beef 16", "apple 8", "baked_potato 16", "mushroom_stew 1", "carrot 16"},
			{"oak_log 64", "oak_planks 128", "stick 64"},
			{"cobblestone 256", "stone 128", "dirt 128", "sand 64", "gravel 64"},
			{"stone_pickaxe 1", "stone_axe 1", "iron_pickaxe 1", "iron_shovel 1", "iron_hoe 1", "crafting_table 1", "furnace 1"},
			{"iron_sword 1", "bow 1", "arrow 64", "shield 1", "iron_chestplate 1", "iron_helmet 1"},
			{"coal 64", "redstone 64", "lapis_lazuli 64", "iron_ingot 64", "gold_ingot 32", "diamond 8", "emerald 8"},
			{"redstone 64", "torch 64", "glass 64", "string 32", "gunpowder 32"},
			{"oak_planks 256", "glass 128", "stone 256", "torch 64", "white_bed 1", "chest 4"},
			{"iron_ingot 64", "oak_log 64", "cobblestone 256", "dirt 128", "torch 64", "glass 64", "bread 16"},
			{"oak_log 64", "cobblestone 128", "iron_ingot 32", "bread 16", "torch 32", "water_bucket 1", "bow 1", "arrow 64"}
	};

	private static final String[][] SUPPLY_TRIGGERS = {
			words("食物", "吃的", "喝的", "粮食", "口粮", "饭菜", "吃的东西", "干粮"),
			words("木头", "木材", "木板", "原木", "木料"),
			words("石头", "石材", "圆石", "土", "泥土"),
			words("工具", "农具", "家伙事", "挖矿工具"),
			words("武器", "装备", "盔甲", "护甲", "防具"),
			words("矿石", "矿物", "矿"),
			words("红石", "红石材料"),
			words("建材", "建筑材料", "建房材料", "盖房子", "建房子", "造房子", "搭房子", "建家", "盖房"),
			words("资源", "材料", "物资", "基础", "必需品", "生存"),
			words("东西", "啥", "什么", "物资包", "生存包", "新手礼包", "开局", "全套")
	};

	private Translation categorySupply(String norm) {
		String compact = TextNormalizer.compact(norm);
		if (!hasGiveIntent(compact)) {
			return null;
		}
		for (String word : new String[]{"怎么", "怎样", "如何", "为什么", "合成", "指令", "命令"}) {
			if (compact.contains(word)) {
				return null;
			}
		}
		int pick = -1;
		for (int i = 0; i < SUPPLY_TRIGGERS.length; i++) {
			if (containsAny(compact, SUPPLY_TRIGGERS[i])) {
				pick = i;
				break;
			}
		}
		if (pick < 0) {
			return null;
		}
		String who = target(new Ctx(norm, id -> true), "@s");
		List<String> commands = new java.util.ArrayList<>();
		for (String entry : SUPPLY_CATEGORIES[pick]) {
			commands.add("give " + who + " " + entry);
		}
		return Translation.commands(commands);
	}

	private static Translation askPosition(String norm) {
		String compact = TextNormalizer.compact(norm);
		for (String move : new String[]{"传送", "瞬移", "带我", "过去", "移动到", "走去", "回家", "传我"}) {
			if (compact.contains(move)) {
				return null;
			}
		}
		for (String ask : new String[]{"我在哪", "我在那", "我站哪", "我在什么位置", "我的位置",
				"我的坐标", "我坐标", "坐标是多少", "坐标是几", "看下坐标", "看看坐标", "查坐标",
				"多少坐标", "当前位置", "所处位置", "我在什么地方"}) {
			if (compact.contains(ask)) {
				return Translation.position();
			}
		}
		return null;
	}

	private static Translation queryTime(String norm) {
		String compact = TextNormalizer.compact(norm);
		if (!containsAny(compact, new String[]{"几点", "什么时候", "什么时间", "现在时间", "时间是多少",
				"游戏时间", "天亮了吗", "是白天吗", "是晚上吗", "过了几天", "过了多少天", "多少天了",
				"第几天", "活了多少天"})) {
			return null;
		}

		if (containsAny(compact, new String[]{"调到", "设为", "设成", "改成", "变成", "快进", "推进",
				"加上", "增加", "加速", "往后"})) {
			return null;
		}
		return Translation.clock();
	}

	private static Translation queryWeather(String norm) {
		String compact = TextNormalizer.compact(norm);
		if (containsAny(compact, new String[]{"什么天气", "天气怎么样", "天气如何", "天气咋样", "天气好吗",
				"天气好不好", "在打雷吗", "下雨吗", "下不下雨", "下雪吗", "天晴吗", "是晴天吗"})) {
			return Translation.climate();
		}
		return null;
	}

	private static Translation dimension(String norm) {
		String compact = TextNormalizer.compact(norm);
		if (!containsAny(compact, new String[]{"去", "到", "进", "前往", "想去", "换到", "切到"})) {
			return null;
		}
		if (containsAny(compact, new String[]{"末地", "末影世界", "末界", "末路之地"})) {
			return Translation.command("execute in minecraft:the_end run tp @s 0 100 0");
		}
		if (containsAny(compact, new String[]{"下界", "地狱", "幽冥"})) {
			return Translation.command("execute in minecraft:the_nether run tp @s 0 64 0");
		}
		if (containsAny(compact, new String[]{"主世界", "地面世界", "人间"})) {
			return Translation.command("execute in minecraft:overworld run tp @s 0 100 0");
		}
		return null;
	}

	private Translation addLevels(String norm) {
		String compact = TextNormalizer.compact(norm);
		if (containsAny(compact, new String[]{"附魔", "魔咒", "锋利", "保护", "时运", "抢夺"})) {
			return null;
		}
		Matcher matcher = LEVEL_INTENT.matcher(compact);
		if (!matcher.find()) {
			return null;
		}
		double value = ChineseNumbers.parse(matcher.group(1));
		if (Double.isNaN(value) || value <= 0) {
			return null;
		}
		String who = target(new Ctx(norm, id -> true), "@s");
		return Translation.command("xp add " + who + " " + Math.round(value) + " levels");
	}

	private static final Pattern LEVEL_INTENT = Pattern.compile(
			"(?:给我|我要|要|来|加|升|刷|整)\\s*(\\d+|[零〇一二两俩仨三四五六七八九十百千万]+)\\s*级");

		private static Translation aroundHint(String norm) {
		String compact = TextNormalizer.compact(norm);
		if (!containsAny(compact, new String[]{"周围有", "附近有", "旁边有", "这里有"})) {
			return null;
		}
		if (!containsAny(compact, new String[]{"什么", "啥", "哪些", "吗"})) {
			return null;
		}
		return Translation.info(Msg.get("zhcmd.msg.around"));
	}

	private Translation equipmentSet(String norm) {
		String compact = TextNormalizer.compact(norm);
		boolean setWord = containsAny(compact, SET_WORDS);
		if (containsAny(compact, new String[]{"附魔书", "工具", "药水", "食物", "吃的", "指令", "命令",
				"tnt", "烟花", "矿车", "方块"})) {
			return null;
		}
		String material = null;
		for (String[] row : ARMOR_MATERIALS) {
			for (int i = 1; i < row.length; i++) {
				if (compact.contains(row[i])) {
					material = row[0];
					break;
				}
			}
			if (material != null) {
				break;
			}
		}
		boolean armor = containsAny(compact, ARMOR_WORDS);
		if (!setWord && !(material != null && armor)) {
			return null;
		}
		if (material == null && !armor) {
			return null;
		}
		if (material == null) {
			material = "iron";
		}
		String who = target(new Ctx(norm, id -> true), "@s");
		List<String> commands = new ArrayList<>();
		commands.add("give " + who + " " + material + "_helmet 1");
		commands.add("give " + who + " " + material + "_chestplate 1");
		commands.add("give " + who + " " + material + "_leggings 1");
		commands.add("give " + who + " " + material + "_boots 1");
		if (containsAny(compact, new String[]{"装备", "套装", "一套", "全套", "整身"})) {
			commands.add("give " + who + " " + material + "_sword 1");
			commands.add("give " + who + " " + material + "_pickaxe 1");
		}
		return Translation.commands(commands);
	}

	private static final String[][] STRUCTURES = sortByLength(new String[][]{
			{"#minecraft:village", "村庄", "村子", "村落", "乡村"},
			{"village_desert", "沙漠村庄", "沙漠村子"},
			{"village_snowy", "雪原村庄", "雪地村庄"},
			{"village_savanna", "草原村庄", "热带草原村庄"},
			{"village_plains", "平原村庄"},
			{"village_taiga", "针叶林村庄", "森林村庄"},
			{"stronghold", "要塞", "末地传送门框架", "地牢要塞"},
			{"mansion", "林地府邸", "府邸", "林地"},
			{"monument", "海底神殿", "海底"},
			{"shipwreck", "沉船", "沉船残骸"},
			{"ancient_city", "远古城市", "古城", "古城市"},
			{"trial_chambers", "试炼密室", "试炼场", "密室"},
			{"trail_ruins", "试炼遗迹", "遗迹"},
			{"fortress", "下界要塞", "地狱堡垒", "地狱要塞"},
			{"bastion_remnant", "堡垒遗迹", "下界堡垒"},
			{"end_city", "末地城", "末地船", "末影城"},
			{"desert_pyramid", "沙漠神殿", "沙漠金字塔"},
			{"jungle_pyramid", "丛林神庙", "丛林金字塔"},
			{"igloo", "雪屋", "冰屋"},
			{"swamp_hut", "沼泽小屋", "女巫塔", "小屋"},
			{"#minecraft:mineshaft", "废弃矿井", "矿井"},
			{"buried_treasure", "宝藏", "埋藏的宝贝"},
			{"pillager_outpost", "掠夺者前哨站", "前哨站", "哨塔"},
			{"ocean_ruin_cold", "海底废墟", "海洋废墟"},
			{"ruined_portal", "下界传送门遗迹", "废弃传送门"},
			{"nether_fossil", "下界化石", "化石"}
	});

	private static Translation locateNearby(String norm) {
		String compact = TextNormalizer.compact(norm);
		boolean asking = false;
		for (String cue : new String[]{"附近", "哪里", "在哪", "那儿", "最近", "找一个", "帮我找", "找找",
				"有什么", "有啥", "怎么走", "怎么去", "定位", "locate", "探索",
				"有没有", "有无", "找", "寻", "Seek"}) {
			if (compact.contains(cue)) {
				asking = true;
				break;
			}
		}
		if (!asking) {
			return null;
		}
		String best = null;
		int bestLength = 0;
		for (String[] entry : STRUCTURES) {
			for (int i = 1; i < entry.length; i++) {
				if (entry[i].length() > bestLength && compact.contains(entry[i])) {
					best = entry[0];
					bestLength = entry[i].length();
				}
			}
		}
		return best == null ? null : Translation.command("locate structure " + best);
	}

	private static Translation clientHint(String norm) {
		String compact = TextNormalizer.compact(norm);
		if (compact.contains("视角") || compact.contains("第一人称") || compact.contains("第三人称")) {
			return Translation.info(Msg.get("zhcmd.msg.view"));
		}
		if (compact.contains("全屏")) {
			return Translation.info(Msg.get("zhcmd.msg.fullscreen"));
		}
		if (containsAny(compact, new String[]{"让我飞", "我要飞", "怎么飞", "想飞起来", "让我飞起来"})) {
			return Translation.info(Msg.get("zhcmd.msg.fly"));
		}
		return null;
	}

	private Translation config(String norm) {
		String compact = TextNormalizer.compact(norm);
		String prompt = null;
		for (String marker : new String[]{"本地化指令", "localized"}) {
			if (compact.startsWith(marker)) {
				prompt = marker;
				break;
			}
		}
		if (prompt == null) {
			return null;
		}
		String rest = compact.substring(prompt.length());
		if (rest.isEmpty() || rest.contains("帮助") || rest.contains("用法")) {
			return Translation.help(configHelp());
		}
		if (rest.contains("状态")) {
			return Translation.config("status");
		}
		if (rest.contains("反馈")) {
			boolean off = rest.contains("关") || rest.contains("不") || rest.contains("off");
			return Translation.config(off ? "feedback_off" : "feedback_on");
		}
		if (rest.contains("关闭") || rest.contains("禁用") || rest.contains("关") || rest.equals("off")) {
			return Translation.config("off");
		}
		if (rest.contains("开启") || rest.contains("启用") || rest.contains("打开") || rest.contains("开") || rest.equals("on")) {
			return Translation.config("on");
		}
		return Translation.help(configHelp());
	}

	private List<Candidate> candidates(String norm) {
		String compact = TextNormalizer.compact(norm);
		List<Candidate> out = new ArrayList<>();
		for (Rule rule : RULES) {
			int score = 0;
			boolean blocked = false;
			for (String word : rule.negative()) {
				if (compact.contains(word)) {
					blocked = true;
					break;
				}
			}
			if (blocked) {
				continue;
			}
			for (String word : rule.strong()) {
				if (compact.contains(word)) {
					score += 4;
				}
			}
			for (String word : rule.weak()) {
				if (compact.contains(word)) {
					score += 1;
				}
			}
			if (score > 0) {
				out.add(new Candidate(rule.intent(), score, rule.priority()));
			}
		}
		out.sort(Comparator.comparingInt(Candidate::score).reversed()
				.thenComparing(Comparator.comparingInt(Candidate::priority).reversed()));
		return out;
	}

	private Translation build(String intent, Ctx c) {
		return switch (intent) {
			case "help" -> Translation.help(help());
			case "seed" -> Translation.command("seed");
			case "difficulty" -> difficulty(c);
			case "gamerule" -> gamerule(c);
			case "weather" -> weather(c);
			case "time" -> time(c);
			case "gamemode" -> gamemode(c);
			case "spawnpoint" -> spawnpoint(c);
			case "effect" -> effect(c);
			case "enchant" -> enchant(c);
			case "summon" -> summon(c);
			case "kill" -> kill(c);
			case "clear_inv" -> clearInventory(c);
			case "tp" -> teleport(c);
			case "give" -> give(c);
			case "xp" -> experience(c);
			case "heal" -> Translation.command("effect give " + target(c, "@s") + " instant_health 1 10");
			case "feed" -> feed(c);
			case "spread" -> Translation.command("spreadplayers ~ ~ 0 500 false " + target(c, "@s"));
			default -> null;
		};
	}

	private Translation difficulty(Ctx c) {
		String level;
		if (c.compact.contains("和平")) {
			level = "peaceful";
		} else if (c.compact.contains("简单")) {
			level = "easy";
		} else if (c.compact.contains("普通") || c.compact.contains("一般")) {
			level = "normal";
		} else if (c.compact.contains("困难")) {
			level = "hard";
		} else {
			return Translation.fail(Msg.get("zhcmd.msg.ask_difficulty"));
		}
		return Translation.command("difficulty " + level);
	}

	private Translation gamerule(Ctx c) {
		String id = null;
		int bestLength = 0;
		for (String[] row : GAMERULES) {
			for (int i = 1; i < row.length; i++) {
				if (row[i].length() > bestLength && c.compact.contains(row[i])) {
					id = row[0];
					bestLength = row[i].length();
				}
			}
		}
		if (id == null) {
			return Translation.fail(Msg.get("zhcmd.msg.ask_gamerule"));
		}
		boolean off = containsAny(c.compact, new String[]{"关闭", "关掉", "关", "取消", "禁用", "禁止", "别", "不要",
				"false", "off"});
		boolean on = containsAny(c.compact, new String[]{"打开", "开启", "开", "启用", "允许", "true", "on"});
		boolean value = on || !off;
		return Translation.command("gamerule " + id + " " + value);
	}

	private Translation weather(Ctx c) {
		String type;
		boolean stop = c.compact.contains("停") || c.compact.contains("别下") || c.compact.contains("不下")
				|| c.compact.contains("没下") || c.compact.contains("收雨") || c.compact.contains("放晴");
		if (stop && (c.compact.contains("雨") || c.compact.contains("雪") || c.compact.contains("雷")
				|| c.compact.contains("别下") || c.compact.contains("停了") || c.compact.contains("别下雪"))) {
			type = "clear";
		} else if (c.compact.contains("雷") || c.compact.contains("打雷")) {
			type = "thunder";
		} else if (c.compact.contains("雨")) {
			type = "rain";
		} else if (c.compact.contains("雪")) {
			type = "rain";
		} else if (c.compact.contains("晴") || c.compact.contains("不下雨")) {
			type = "clear";
		} else {
			return Translation.fail(Msg.get("zhcmd.msg.ask_weather"));
		}
		int seconds = duration(c, -1);
		return Translation.command("weather " + type + (seconds > 0 ? " " + seconds : ""));
	}

	private Translation time(Ctx c) {
		boolean add = c.compact.contains("加快") || c.compact.contains("加速") || c.compact.contains("增加")
				|| c.compact.contains("快进") || c.compact.contains("推进") || c.compact.contains("流逝")
				|| c.compact.contains("加");
		String value = null;
		if (c.compact.contains("正午") || c.compact.contains("中午")) {
			value = "6000";
		} else if (c.compact.contains("午夜") || c.compact.contains("半夜")) {
			value = "18000";
		} else if (c.compact.contains("日出") || c.compact.contains("清晨") || c.compact.contains("早晨")
				|| c.compact.contains("天亮")) {
			value = "23000";
		} else if (c.compact.contains("日落") || c.compact.contains("黄昏") || c.compact.contains("傍晚")) {
			value = "12000";
		} else if (c.compact.contains("白天") || c.compact.contains("早上")) {
			value = "1000";
		} else if (c.compact.contains("夜晚") || c.compact.contains("晚上") || c.compact.contains("黑夜")
				|| c.compact.contains("天黑")) {
			value = "13000";
		}
		if (add) {
			for (Num n : numbers(c)) {
				if (value == null || n.unit() == null) {
					return Translation.command("time add " + Math.max(1, Math.round(n.value())));
				}
			}
			return Translation.fail(Msg.get("zhcmd.msg.ask_time_add"));
		}
		if (value == null) {
			for (Num n : numbers(c)) {
				return Translation.command("time set " + Math.max(0, Math.round(n.value())));
			}
			return Translation.fail(Msg.get("zhcmd.msg.ask_time"));
		}
		return Translation.command("time set " + value);
	}

	private Translation gamemode(Ctx c) {

		if (containsAny(c.compact, new String[]{"和平", "简单", "困难"})
				&& !containsAny(c.compact, new String[]{"创造", "生存", "旁观", "冒险", "极限"})) {
			return null;
		}
		String mode;
		if (c.compact.contains("创造")) {
			mode = "creative";
		} else if (c.compact.contains("生存")) {
			mode = "survival";
		} else if (c.compact.contains("冒险")) {
			mode = "adventure";
		} else if (c.compact.contains("旁观") || c.compact.contains("观察")) {
			mode = "spectator";
		} else {
			return Translation.fail(Msg.get("zhcmd.msg.ask_gamemode"));
		}
		String extra = explicitTarget(c);
		return Translation.command("gamemode " + mode + " " + (extra == null ? "@s" : extra));
	}

	private Translation spawnpoint(Ctx c) {
		String coords = coords(c);
		String who = explicitTarget(c);
		StringBuilder command = new StringBuilder("spawnpoint");
		if (who != null) {
			command.append(' ').append(who);
		}
		if (coords != null) {
			command.append(' ').append(coords);
		}
		return Translation.command(command.toString());
	}

	private Translation effect(Ctx c) {
		NameIndex.Match match = effectMatch(c);
		boolean clear = c.compact.contains("清除") || c.compact.contains("清空") || c.compact.contains("移除")
				|| c.compact.contains("去掉") || c.compact.contains("取消") || c.compact.contains("解除")
				|| c.compact.contains("停止");
		boolean mentionsEffect = c.compact.contains("效果") || c.compact.contains("药水")
				|| c.compact.contains("状态") || c.compact.contains("buff");
		if (match == null) {
			if (clear && mentionsEffect) {
				return Translation.command("effect clear " + target(c, "@s"));
			}
			return null;
		}
		String who = target(c, "@s");
		if (clear) {
			return Translation.command("effect clear " + who);
		}
		int seconds = 30;
		int amplifier = 0;
		for (Num n : numbers(c)) {
			String unit = n.unit();
			if ("级".equals(unit)) {
				amplifier = (int) clamp(Math.round(n.value()) - 1, 0, 255);
			} else if ("秒".equals(unit)) {
				seconds = (int) clamp(Math.round(n.value()), 1, 1_000_000);
			} else if ("分钟".equals(unit) || "分".equals(unit)) {
				seconds = (int) clamp(Math.round(n.value() * 60), 1, 1_000_000);
			} else if ("小时".equals(unit)) {
				seconds = (int) clamp(Math.round(n.value() * 3600), 1, 1_000_000);
			}
		}
		return Translation.command("effect give " + who + " " + match.id() + " " + seconds + " " + amplifier);
	}

	private Translation enchant(Ctx c) {
		NameIndex.Match match = enchantMatch(c);
		if (match == null) {
			return null;
		}
		String who = target(c, "@s");
		int level = 1;
		for (Num n : numbers(c)) {
			if ("级".equals(n.unit())) {
				level = (int) clamp(Math.round(n.value()), 1, 255);
				break;
			}
			if (n.unit() == null) {
				level = (int) clamp(Math.round(n.value()), 1, 255);
				break;
			}
		}
		return Translation.command("enchant " + who + " " + match.id() + " " + level);
	}

	private Translation summon(Ctx c) {
		NameIndex.Match match = entityMatch(c);
		if (match == null) {
			return null;
		}
		return summonCommand(c, match);
	}

	private static final String[][] SUMMON_FLAGS = {
			{"NoAI:1b", "没有ai", "没ai", "无ai", "不带ai", "不会动", "不会走", "不能动", "站桩", "木头人"},
			{"Invulnerable:1b", "无敌", "免疫伤害", "不会受伤", "不掉血", "打不死", "免伤"},
			{"Glowing:1b", "发光", "高亮"},
			{"Silent:1b", "静音", "不出声", "不叫", "无声"},
			{"NoGravity:1b", "无重力", "没有重力", "不受重力", "悬空"},
			{"IsBaby:1b", "幼年", "宝宝", "婴儿", "迷你"}
	};

	private record Trait(String attribute, String[] words, boolean health) {
	}

	private static final Trait[] SUMMON_ATTRIBUTES = {
			new Trait("max_health", new String[]{"生命上限", "最大生命", "血量", "生命值", "生命", "血"}, true),
			new Trait("attack_damage", new String[]{"攻击力", "攻击伤害", "攻击", "伤害"}, false),
			new Trait("armor", new String[]{"护甲值", "护甲", "防御力", "防御"}, false),
			new Trait("movement_speed", new String[]{"移动速度", "移速", "速度"}, false),
			new Trait("knockback_resistance", new String[]{"击退抗性", "抗击退"}, false)
	};

	private Translation summonCommand(Ctx c, NameIndex.Match match) {
		List<String> tags = new ArrayList<>();
		String customName = takeCustomName(c);
		if (customName != null) {
			tags.add("CustomName:'" + snbt(customName) + "'");
		}
		for (String[] flag : SUMMON_FLAGS) {
			if (takeAnyFree(c, flag, 1)) {
				tags.add(flag[0]);
			}
		}
		List<String> attributes = new ArrayList<>();
		Double health = null;
		for (Trait trait : SUMMON_ATTRIBUTES) {
			Double value = takeTraitValue(c, trait);
			if (value == null) {
				continue;
			}
			attributes.add("{id:\"minecraft:" + trait.attribute() + "\",base:" + decimal(value) + "}");
			if (trait.health()) {
				health = value;
			}
		}
		if (health != null) {
			tags.add("Health:" + decimal(health) + "f");
		}

		String coords = coords(c);
		long count = 0;
		for (Num n : numbers(c)) {
			if (n.unit() == null || "只".equals(n.unit()) || "个".equals(n.unit())
					|| "群".equals(n.unit()) || "批".equals(n.unit())) {
				count = Math.max(0, Math.round(n.value()));
				break;
			}
		}
		if (count <= 1 && c.compact.contains("一群")) {
			count = 5;
		}

		StringBuilder command = new StringBuilder("summon ").append(match.id());
		if (coords != null) {
			command.append(' ').append(coords);
		} else if (!tags.isEmpty() || !attributes.isEmpty()) {
			command.append(" ~ ~ ~");
		}
		if (!tags.isEmpty() || !attributes.isEmpty()) {
			List<String> parts = new ArrayList<>(tags);
			if (!attributes.isEmpty()) {
				parts.add("attributes:[" + String.join(",", attributes) + "]");
			}
			command.append(" {").append(String.join(",", parts)).append('}');
		}
		if (count > 1) {
			long times = clamp(count, 1, 64);
			List<String> batch = new ArrayList<>((int) times);
			for (long i = 0; i < times; i++) {
				batch.add(command.toString());
			}
			return Translation.commands(batch);
		}
		return Translation.command(command.toString());
	}

	private Translation summonWithTraits(String norm, Predicate<String> itemExists) {
		String compact = TextNormalizer.compact(norm);
		for (String word : new String[]{"杀死", "杀掉", "击杀", "干掉", "宰了", "弄死", "砍死", "灭了",
				"做掉", "处死", "屠了", "打死", "清怪", "清除", "清空", "清理", "掉落物"}) {
			if (compact.contains(word)) {
				return null;
			}
		}
		boolean verb = false;
		for (String word : new String[]{"召唤", "生成", "刷出", "来一只", "来只", "来一个", "来几个",
				"放一只", "放只", "放个", "弄只", "搞只", "叫只", "一只", "两只", "三只", "几只",
				"弄个", "搞个", "整个", "来个", "弄一只", "搞一只", "整只", "搞个", "弄个"}) {
			if (compact.contains(word)) {
				verb = true;
				break;
			}
		}
		if (!verb) {
			return null;
		}
		Ctx c = new Ctx(norm, itemExists);
		NameIndex.Match entity = entityMatch(c);
		if (entity == null) {
			return null;
		}
		boolean trait = hasAnyFree(c, SUMMON_FLAGS, 1);
		if (!trait) {
			for (Trait t : SUMMON_ATTRIBUTES) {
				for (String word : t.words()) {
					if (c.mt.indexOfFree(word) >= 0) {
						trait = true;
						break;
					}
				}
			}
		}
		return trait ? summonCommand(c, entity) : null;
	}

	private Double takeTraitValue(Ctx c, Trait trait) {
		for (String word : trait.words()) {
			int at = c.mt.indexOfFree(word);
			if (at < 0) {
				continue;
			}
			c.mt.mask(at, at + word.length());
			int end = at + word.length();
			Num found = freeNumber(c, end, Math.min(c.mt.text.length(), end + 12), false, Translator::traitUnit);
			if (found == null) {
				found = freeNumber(c, Math.max(0, at - 12), at, true, Translator::traitUnit);
			}
			if (found == null) {
				return null;
			}
			return traitValue(trait.attribute(), found);
		}
		return null;
	}

	private static double traitValue(String attribute, Num num) {
		double value = num.value();
		if ("movement_speed".equals(attribute)) {

			value = "倍".equals(num.unit()) ? 0.23 * value : value;
			return clampDouble(value, 0.01, 10);
		}
		if ("knockback_resistance".equals(attribute)) {
			return clampDouble(value > 1 ? value / 100 : value, 0, 1);
		}
		if ("armor".equals(attribute)) {
			return clampDouble(value, 0, 100);
		}
		if ("max_health".equals(attribute)) {
			return clampDouble(value, 1, 1024);
		}
		return clampDouble(value, 0, 2048);
	}

	private static boolean traitUnit(String unit) {
		return unit == null || "点".equals(unit) || "滴".equals(unit) || "倍".equals(unit) || "格".equals(unit);
	}

	private Translation feed(Ctx c) {
		if (containsAny(c.compact, new String[]{"吃的", "食物", "口粮", "干粮", "东西", "啥"})) {
			return null;
		}
		return Translation.command("effect give " + target(c, "@s") + " saturation 1 10");
	}

	private Translation kill(Ctx c) {

		if (containsAny(c.compact, new String[]{"别杀我", "不要杀我", "不想被杀", "别打死我", "不要打死我",
				"别弄死我", "不想死", "不想被怪", "别杀我啊"})) {
			return Translation.info(Msg.get("zhcmd.msg.protect"));
		}

		if (c.compact.contains("饿死")) {
			return null;
		}

		if (c.compact.contains("效果") && containsAny(c.compact, new String[]{"清", "删", "去掉", "移除", "取消"})) {
			return Translation.command("effect clear " + target(c, "@s"));
		}

		if (!containsAny(c.compact, new String[]{"刷怪笼", "刷怪蛋"})
				&& containsAny(c.compact, new String[]{"杀怪", "清怪", "打怪", "怪物", "小怪", "野怪",
						"这些怪", "那些怪", "周围的怪", "附近的怪", "周围怪", "周边怪", "身边的怪",
						"一堆怪", "一群怪"})) {
			return Translation.command("kill @e[type=!player,type=!item,distance=..30]");
		}
		if (!containsAny(c.compact, new String[]{"刷怪笼", "刷怪蛋", "召唤", "生成"})
				&& c.compact.contains("怪")
				&& containsAny(c.compact, new String[]{"清", "杀", "打", "灭", "干", "弄", "搞"})) {
			return Translation.command("kill @e[type=!player,type=!item,distance=..30]");
		}
		if (c.compact.contains("掉落物") || c.compact.contains("掉落物品") || c.compact.contains("地上的物品")
				|| c.compact.contains("垃圾") || c.compact.contains("地上的东西") || c.compact.contains("地上东西")
				|| c.compact.contains("掉落的东西") || c.compact.contains("掉的东西")
				|| c.compact.contains("地上的掉落")) {
			return Translation.command("kill @e[type=item]");
		}
		NameIndex.Match entity = entityMatch(c);
		if (entity != null) {
			return Translation.command("kill @e[type=" + entity.id() + ",distance=..30]");
		}
		if (c.compact.contains("自杀") || c.compact.contains("自尽")) {
			return Translation.command("kill @s");
		}
		String who = explicitTarget(c);
		if (who == null) {
			who = playerName(c);
		}
		if (who == null) {
			return Translation.fail(Msg.get("zhcmd.msg.ask_kill"));
		}
		return Translation.command("kill " + who);
	}

	private Translation clearInventory(Ctx c) {
		String who = explicitTarget(c);
		if (who == null) {
			who = playerName(c);
		}
		return Translation.command(who == null ? "clear" : "clear " + who);
	}

	private Translation teleport(Ctx c) {
		String coords = coords(c);
		int ba = indexOfAny(c.compact, "把", "将", "让");
		int split = indexOfAny(c.compact, "到", "去", "往");

		if (coords != null) {
			String who = null;
			if (ba >= 0) {
				who = resolveSide(c.compact.substring(ba + 1));
			} else {
				who = explicitTarget(c);
			}
			if (who == null) {
				who = "@s";
			}
			return Translation.command("teleport " + who + " " + coords);
		}

		String mover = null;
		String dest = null;
		if (ba >= 0 && split > ba) {
			mover = resolveSide(c.compact.substring(ba + 1, split));
			dest = resolveSide(c.compact.substring(split + 1));
		} else if (ba >= 0) {
			String raw = c.compact.substring(ba + 1);
			String tailHit = null;
			for (String tail : new String[]{"到这里", "过来这里", "过来这", "来这里", "来我这", "到我这",
					"过来", "来这"}) {
				if (raw.endsWith(tail)) {
					tailHit = tail;
					break;
				}
			}
			if (tailHit != null) {
				String who = resolveSide(raw.substring(0, raw.length() - tailHit.length()));
				return Translation.command("teleport " + (who == null ? "@s" : who) + " @s");
			}
			mover = resolveSide(raw);
		} else if (split >= 0) {
			mover = resolveSide(stripMoveVerb(c.compact.substring(0, split)));
			dest = resolveSide(c.compact.substring(split + 1));
			if ("@s".equals(mover)) {
				mover = null;
			}
		} else {
			dest = resolveSide(c.compact);
		}

		if (mover == null && dest == null) {
			return Translation.fail(Msg.get("zhcmd.msg.ask_tp"));
		}
		if (mover == null) {
			if ("@s".equals(dest)) {
				return homeOrAsk(c);
			}
			return Translation.command("teleport @s " + dest);
		}
		if (dest == null) {
			if ("@s".equals(mover)) {
				return homeOrAsk(c);
			}
			return Translation.command("teleport @s " + mover);
		}
		if (mover.equals(dest)) {
			return Translation.fail(Msg.get("zhcmd.msg.tp_same"));
		}
		return Translation.command("teleport " + mover + " " + dest);
	}

	private static String stripMoveVerb(String text) {
		String result = text;
		for (String verb : new String[]{"传送", "瞬移", "传", "送", "带", "把", "将", "让", "帮我", "给我"}) {
			result = result.replace(verb, "");
		}
		return result;
	}

	private static Translation goHome() {
		return Translation.fail(Msg.get("zhcmd.msg.home"));
	}

	private static Translation homeOrAsk(Ctx c) {
		if (c.compact.contains("家")) {
			return goHome();
		}
		return Translation.fail(Msg.get("zhcmd.msg.ask_tp_with_home"));
	}

	private Translation itemRequest(String norm, Predicate<String> itemExists) {
		Ctx c = new Ctx(norm, itemExists);

		String command = takeCommand(c);
		String lore = takeLore(c);
		String name = takeCustomName(c);
		boolean extras = name != null || lore != null || command != null;

		NameIndex.Match item = itemExact(c);
		if (item == null) {
			if (!extras && !hasGiveIntent(c.compact)) {
				return null;
			}
			item = itemMatch(c);
			if (item == null) {
				return null;
			}
		}
		if (command == null && item.id().contains("command_block")) {

			command = commandBlockTail(c);
			if (command == null) {

				command = selfTranslateCommand(c);
			}
			extras = extras || command != null;
		}
		boolean preset = take32k(c) || wantsMaxEnchants(c);
		boolean lots = wantsAllEnchants(c);
		boolean explicit = !rejectEnchant(c)
				&& (preset || lots || (isEnchantedWord(c) && !item.id().startsWith("enchanted_")));
		List<Ench> parsed = enchantments(c, explicit);
		if (!explicit && parsed.isEmpty() && !extras) {
			return null;
		}
		if (explicit && !preset && parsed.isEmpty()) {

			parsed = defaultEnchants(item.id(), lots);
			if (parsed.isEmpty()) {
				return Translation.fail(Msg.get("zhcmd.msg.ask_enchant"));
			}
		}
		long count = count(c);
		String who = target(c, "@s");
		Extras extra = new Extras(name, lore,
				command != null && item.id().contains("command_block") ? command : null);
		return giveResult(who, item.id(), parsed, preset, count, extra);
	}

	private static Translation giveResult(String who, String itemId, List<Ench> parsed, boolean preset,
			long count, Extras extras) {
		if (count <= MAX_GIVE) {
			return Translation.command(giveCommand(who, itemId, parsed, preset, count, extras));
		}
		List<String> commands = new ArrayList<>();
		long left = count;
		while (left > 0) {
			long part = Math.min(MAX_GIVE, left);
			commands.add(giveCommand(who, itemId, parsed, preset, part, extras));
			left -= part;
		}
		return Translation.commands(commands);
	}

	private static boolean wantsAllEnchants(Ctx c) {
		for (String word : new String[]{"一堆附魔", "一堆魔咒", "全部附魔", "所有附魔", "各种附魔",
				"很多附魔", "一整套附魔", "成套附魔"}) {
			if (c.compact.contains(word)) {
				return true;
			}
		}
		return false;
	}

	private static boolean wantsMaxEnchants(Ctx c) {
		for (String word : new String[]{"满附魔", "附魔满", "满级附魔", "无限附魔", "附魔拉满", "拉满附魔",
				"最强附魔", "顶级附魔"}) {
			if (c.compact.contains(word)) {
				return true;
			}
		}
		return false;
	}

	private static boolean rejectEnchant(Ctx c) {
		for (String word : new String[]{"不要附魔", "不附魔", "别附魔", "没附魔", "无附魔", "不要魔咒"}) {
			if (c.compact.contains(word)) {
				return true;
			}
		}
		return false;
	}

	private static List<Ench> defaultEnchants(String itemId, boolean lots) {
		List<Ench> out = new ArrayList<>();
		if (itemId.endsWith("_sword") || itemId.endsWith("_axe")) {
			out.add(new Ench("sharpness", 5));
			if (lots) {
				out.add(new Ench("unbreaking", 3));
				out.add(new Ench("mending", 1));
			}
		} else if (itemId.endsWith("_pickaxe") || itemId.endsWith("_shovel") || itemId.endsWith("_hoe")) {
			out.add(new Ench("efficiency", 5));
			if (lots) {
				out.add(new Ench("unbreaking", 3));
				out.add(new Ench("mending", 1));
			}
		} else if (itemId.endsWith("_helmet") || itemId.endsWith("_chestplate")
				|| itemId.endsWith("_leggings") || itemId.endsWith("_boots")) {
			out.add(new Ench("protection", 4));
			if (lots) {
				out.add(new Ench("unbreaking", 3));
				out.add(new Ench("mending", 1));
			}
		} else if (itemId.endsWith("_bow")) {
			out.add(new Ench("power", 5));
			if (lots) {
				out.add(new Ench("infinity", 1));
				out.add(new Ench("unbreaking", 3));
			}
		} else if (itemId.endsWith("_crossbow")) {
			out.add(new Ench("multishot", 1));
		} else if (itemId.equals("fishing_rod")) {
			out.add(new Ench("luck_of_the_sea", 3));
		}
		return out;
	}

	private Translation give(Ctx c) {
		NameIndex.Match item = itemMatch(c);
		if (item == null) {
			return null;
		}
		boolean preset = take32k(c);
		boolean explicit = preset || (isEnchantedWord(c) && !item.id().startsWith("enchanted_"));
		List<Ench> parsed = enchantments(c, explicit);
		long count = count(c);
		String who = target(c, "@s");
		return giveResult(who, item.id(), parsed, preset, count, Extras.NONE);
	}

	private static boolean isEnchantedWord(Ctx c) {
		return c.compact.contains("附魔") || c.compact.contains("魔咒");
	}

	private record Extras(String name, String lore, String command) {
		static final Extras NONE = new Extras(null, null, null);
	}

	private String takeCustomName(Ctx c) {
		for (String keyword : new String[]{"名字叫做", "名字叫", "名字是", "名字为", "名字带", "名字有", "名字",
				"叫作", "就叫", "显示名叫做", "显示名叫", "显示名是", "显示名", "外号叫做", "外号叫", "外号是", "外号",
				"别名叫做", "别名叫", "别名是", "别名",
				"取名叫做", "取名叫", "取名", "取个名字叫", "起名叫", "起名", "命名为", "命名成", "命名",
				"改名叫", "改名成", "改名为", "改名", "重命名", "叫做", "叫"}) {
			int at = c.mt.indexOfFree(keyword);
			if (at < 0) {
				continue;
			}
			int start = at + keyword.length();
			int end = phraseEnd(c, start);
			String name = cleanPhrase(c.mt.text.substring(start, end));
			c.mt.mask(at, end);
			if (!name.isEmpty()) {
				return name;
			}
		}
		return null;
	}

	private String takeLore(Ctx c) {
		for (String keyword : new String[]{"描述是", "描述叫", "描述为", "描述", "lore是", "lore为", "lore",
				"说明是", "说明叫", "说明为", "介绍是", "介绍叫", "备注是", "标签是", "标签叫", "标签为",
				"附言是", "底下写", "下面写", "上写", "上面写", "写着", "写上"}) {
			int at = c.mt.indexOfFree(keyword);
			if (at < 0) {
				continue;
			}
			int start = at + keyword.length();
			int end = phraseEnd(c, start);
			String lore = cleanPhrase(c.mt.text.substring(start, end));
			c.mt.mask(at, end);
			if (!lore.isEmpty() && !isVagueLore(lore)) {
				return lore;
			}
		}

		int tag = c.mt.indexOfFree("标签");
		if (tag > 0) {
			int dai = c.mt.text.lastIndexOf('带', tag);
			if (dai >= 0 && tag - dai > 1) {
				String lore = cleanPhrase(c.mt.text.substring(dai + 1, tag));
				if (!lore.isEmpty()) {
					c.mt.mask(dai, tag + 2);
					return lore;
				}
			}
		}

		for (String marker : new String[]{"文字", "字样", "文本"}) {
			int at = c.mt.indexOfFree(marker);
			if (at <= 0) {
				continue;
			}
			int cue = -1;
			for (char verb : new char[]{'带', '写', '加', '贴', '挂'}) {
				int v = c.mt.text.lastIndexOf(verb, at - 1);
				if (v >= 0 && (cue < 0 || v > cue)) {
					cue = v;
				}
			}
			if (cue < 0 || at - cue < 2) {
				continue;
			}
			if (!c.mt.isFree(cue, at + marker.length())) {
				continue;
			}

			String lore = c.mt.text.substring(cue + 1, at).trim();
			while (lore.endsWith("的")) {
				lore = lore.substring(0, lore.length() - 1).trim();
			}
			if (lore.isEmpty() || isVagueLore(lore)) {
				continue;
			}
			c.mt.mask(cue, at + marker.length());
			return lore;
		}
		return null;
	}

	private String takeCommand(Ctx c) {
		for (String keyword : new String[]{"指令是", "指令叫", "指令为", "指令内容", "命令是", "命令叫", "命令为",
				"里面写", "里面放", "里面装", "里面是", "内容写", "内容是", "写一条", "输一条", "打的指令",
				"输入的指令", "要执行的指令", "执行的指令"}) {
			int at = c.mt.indexOfFree(keyword);
			if (at < 0) {
				continue;
			}
			int start = at + keyword.length();
			int end = phraseEnd(c, start);
			String command = cleanCommand(c.mt.text.substring(start, end));
			c.mt.mask(at, end);
			if (!command.isEmpty()) {
				return command;
			}
		}
		for (String keyword : new String[]{"带有", "带着", "带上", "会执行", "能执行", "要执行", "带"}) {
			int at = c.mt.indexOfFree(keyword);
			if (at < 0) {
				continue;
			}
			int start = at + keyword.length();
			int stop = -1;
			for (String tail : new String[]{"指令", "命令"}) {
				int t = c.mt.text.indexOf(tail, start);
				while (t >= 0 && tail.equals("命令") && c.mt.text.startsWith("命令方块", t)) {
					t = c.mt.text.indexOf(tail, t + 2);
				}
				if (t >= 0 && (stop < 0 || t < stop)) {
					stop = t;
				}
			}
			if (stop < 0) {
				int of = c.mt.text.indexOf("的", start);
				boolean block = c.mt.text.contains("命令方块") || c.mt.text.contains("指令方块")
						|| c.mt.text.contains("命令块") || c.mt.text.contains("指令块");
				if (!block || of < 0 || of <= start) {
					continue;
				}
				String bare = cleanCommand(c.mt.text.substring(start, of));
				c.mt.mask(at, of + 1);
				if (!bare.isEmpty()) {
					return bare;
				}
				continue;
			}
			String command = cleanCommand(c.mt.text.substring(start, stop));
			c.mt.mask(at, stop + 2);
			if (!command.isEmpty()) {
				return command;
			}
		}
		return null;
	}

	private static String commandBlockTail(Ctx c) {
		for (String keyword : new String[]{"执行", "跑一条", "跑个", "用来", "里面输", "输入"}) {
			int at = c.mt.indexOfFree(keyword);
			if (at < 0) {
				continue;
			}
			int start = at + keyword.length();
			int end = c.mt.text.length();
			int masked = c.mt.firstMasked(start);
			if (masked >= start && masked < end) {
				end = masked;
			}
			String command = cleanCommand(c.mt.text.substring(start, end));
			if (command.isEmpty() || command.contains("指令") || command.contains("命令")
					|| command.contains("东西")) {
				continue;
			}
			c.mt.mask(at, end);
			return command;
		}
		return null;
	}

	private String selfTranslateCommand(Ctx c) {
		String rest = c.mt.leftovers();
		if (rest.length() < 3) {
			return null;
		}
		for (String verb : new String[]{"杀死", "杀掉", "干掉", "杀", "清怪", "清了", "召唤", "生成", "给", "传送",
				"清空", "清除", "时间", "天气", "难度", "经验", "效果", "附魔", "模式"}) {
			if (rest.contains(verb)) {
				Translation inner = translate(rest, c.valid);
				if (inner != null && inner.kind() == Translation.Kind.COMMAND) {
					return inner.command();
				}
				return null;
			}
		}
		return null;
	}

	private static int phraseEnd(Ctx c, int start) {
		int end = c.mt.text.length();
		int de = indexOfAny(c.mt.text, start, end, '的', '，', ',', '。', '！', '？', '、', '；', ';');
		if (de >= 0) {
			end = de;
		}
		int masked = c.mt.firstMasked(start);
		if (masked >= start && masked < end) {
			end = masked;
		}
		return end;
	}

	private static int indexOfAny(String text, int from, int to, char... chars) {
		for (int i = from; i < to && i < text.length(); i++) {
			for (char ch : chars) {
				if (text.charAt(i) == ch) {
					return i;
				}
			}
		}
		return -1;
	}

	private static final char[] PHRASE_HEAD_NOISE = {'是', '为', '叫', '做', '着', '了', '过', '在', '把', '出', '有', '的', '就', '都'};

	private static final String[] VAGUE_LORE = {"话", "一段话", "一些话", "一句话", "字", "一行字", "一段字", "一些字",
			"几个字", "文字", "内容", "什么东西", "什么", "啥", "任意", "随便"};

	private static boolean isVagueLore(String lore) {
		for (String vague : VAGUE_LORE) {
			if (vague.equals(lore)) {
				return true;
			}
		}
		return lore.matches("[0-9一二三四五六七八九十百]*[行段篇张个]?(字|话|文字|内容)");
	}

	private static String cleanPhrase(String text) {
		String phrase = text.trim();
		boolean changed = true;
		while (changed && !phrase.isEmpty()) {
			changed = false;
			for (char noise : PHRASE_HEAD_NOISE) {
				if (phrase.charAt(0) == noise) {
					phrase = phrase.substring(1).trim();
					changed = true;
				}
			}
			while (phrase.endsWith("的") || phrase.endsWith("了")) {
				phrase = phrase.substring(0, phrase.length() - 1).trim();
				changed = true;
			}
		}
		phrase = stripPair(phrase, '"', '"');
		phrase = stripPair(phrase, '\'', '\'');
		phrase = stripPair(phrase, '「', '」');
		phrase = stripPair(phrase, '\u201c', '\u201d');
		phrase = stripPair(phrase, '\u2018', '\u2019');
		return phrase.trim();
	}

	private static String stripPair(String text, char open, char close) {
		if (text.length() >= 2 && text.charAt(0) == open && text.charAt(text.length() - 1) == close) {
			return text.substring(1, text.length() - 1).trim();
		}
		return text;
	}

	private static String cleanCommand(String text) {
		String command = text.trim();
		while (command.startsWith("/")) {
			command = command.substring(1).trim();
		}
		return command;
	}

	private static String giveCommand(String who, String itemId, List<Ench> parsed, boolean preset,
			long count, Extras extras) {
		Map<String, Integer> levels = new LinkedHashMap<>();
		if (preset) {
			for (String id : OP_ENCHANTS) {
				levels.put(id, MAX_ENCHANT_LEVEL);
			}
		}
		for (Ench enchant : parsed) {
			levels.put(enchant.id(), enchant.level());
		}
		List<String> components = new ArrayList<>();
		if (!levels.isEmpty()) {
			StringBuilder enchantments = new StringBuilder("enchantments={");
			boolean first = true;
			for (Map.Entry<String, Integer> entry : levels.entrySet()) {
				if (!first) {
					enchantments.append(',');
				}
				enchantments.append(entry.getKey()).append(':').append(entry.getValue());
				first = false;
			}
			enchantments.append('}');
			components.add(enchantments.toString());
		}
		if (extras.name() != null) {
			components.add("custom_name='" + snbt(extras.name()) + "'");
		}
		if (extras.lore() != null) {
			components.add("lore=['" + snbt(extras.lore()) + "']");
		}
		if (extras.command() != null) {
			components.add("block_entity_data={id:\"minecraft:" + itemId
					+ "\",Command:\"" + escape(extras.command()) + "\"}");
		}
		StringBuilder item = new StringBuilder(itemId);
		if (!components.isEmpty()) {
			item.append('[').append(String.join(",", components)).append(']');
		}
		return "give " + who + " " + item + " " + count;
	}

	private static String snbt(String text) {
		return text.replace("\\", "\\\\").replace("'", "\\'");
	}

	private static String escape(String text) {
		return text.replace("\\", "\\\\").replace("\"", "\\\"");
	}

	private static boolean hasGiveIntent(String compact) {
		for (String word : GIVE_INTENT) {
			if (compact.contains(word)) {
				return true;
			}
		}
		return false;
	}

	private boolean take32k(Ctx c) {
		boolean found = false;
		for (String marker : new String[]{"32k", "32767", "三十二k"}) {
			int at;
			while ((at = c.mt.indexOfFree(marker)) >= 0) {
				c.mt.mask(at, at + marker.length());
				found = true;
			}
		}
		if (found) {
			c.numbers = null;
		}
		return found;
	}

	private List<Ench> enchantments(Ctx c, boolean loose) {
		Map<String, Ench> found = new LinkedHashMap<>();
		Map<String, Integer> positions = new LinkedHashMap<>();
		for (int guard = 0; guard < 12; guard++) {
			NameIndex.Match match = loose ? enchantMatch(c) : enchantMatchExact(c);
			if (match == null) {
				break;
			}
			found.put(match.id(), new Ench(match.id(), takeEnchantLevel(c, match)));
			if (match.start() >= 0) {
				positions.putIfAbsent(match.id(), match.start());
			}
		}
		List<Ench> out = new ArrayList<>(found.values());
		out.sort(Comparator.comparingInt(e -> positions.getOrDefault(e.id(), Integer.MAX_VALUE)));
		return out;
	}

	private static final String[][] COMMON_LEVELS = {
			{"sharpness", "5"}, {"smite", "5"}, {"bane_of_arthropods", "5"}, {"efficiency", "5"},
			{"fortune", "3"}, {"unbreaking", "3"}, {"protection", "4"}, {"feather_falling", "4"},
			{"blast_protection", "4"}, {"fire_protection", "4"}, {"projectile_protection", "4"},
			{"thorns", "3"}, {"respiration", "3"}, {"depth_strider", "3"}, {"aqua_affinity", "1"},
			{"knockback", "2"}, {"fire_aspect", "2"}, {"looting", "3"}, {"sweeping_edge", "3"},
			{"power", "5"}, {"punch", "2"}, {"flame", "1"}, {"infinity", "1"}, {"luck_of_the_sea", "3"},
			{"lure", "3"}, {"frost_walker", "2"}, {"mending", "1"}, {"soul_speed", "3"},
			{"swift_sneak", "3"}, {"riptide", "3"}, {"loyalty", "3"}, {"channeling", "1"},
			{"impaling", "5"}, {"density", "5"}, {"breach", "5"}, {"wind_burst", "3"},
			{"piercing", "4"}, {"quick_charge", "3"}, {"multishot", "1"}
	};

	private static int commonLevel(String enchantId) {
		for (String[] entry : COMMON_LEVELS) {
			if (entry[0].equals(enchantId)) {
				return Integer.parseInt(entry[1]);
			}
		}
		return 1;
	}

	private int takeEnchantLevel(Ctx c, NameIndex.Match match) {
		if (c.compact.contains("满级") || c.compact.contains("拉满")) {
			maskWords(c, "满级", "拉满");
			return MAX_ENCHANT_LEVEL;
		}
		if (match.start() >= 0) {
			Num after = freeNumber(c, match.end(),
					Math.min(c.mt.text.length(), match.end() + 10), false,
					unit -> unit == null || "级".equals(unit));
			if (after != null) {
				return level(after.value());
			}
			Num before = freeNumber(c, Math.max(0, match.start() - 8), match.start(), true,
					unit -> unit == null || "级".equals(unit));
			if (before != null) {
				return level(before.value());
			}
		}
		return commonLevel(match.id());
	}

	private static int level(double value) {
		return (int) clamp(Math.round(value), 1, MAX_ENCHANT_LEVEL);
	}

	private Translation experience(Ctx c) {
		Num amount = null;
		boolean levels = false;
		for (Num n : numbers(c)) {
			if (amount == null) {
				amount = n;
			}
			if ("级".equals(n.unit())) {
				amount = n;
				levels = true;
				break;
			}
		}
		String who = target(c, "@s");
		if (amount == null) {
			return Translation.fail(Msg.get("zhcmd.msg.ask_xp"));
		}
		long value = Math.max(1, Math.round(amount.value()));
		return Translation.command("xp add " + who + " " + value + (levels ? " levels" : " points"));
	}

	private String target(Ctx c, String fallback) {
		Sel sel = takeTarget(c);
		if (sel != null) {
			return sel.selector();
		}
		String name = playerName(c);
		return name != null ? name : fallback;
	}

	private String explicitTarget(Ctx c) {
		Sel sel = takeTarget(c);
		if (sel != null) {
			return sel.selector();
		}
		return null;
	}

	private Sel takeTarget(Ctx c) {
		Matcher matcher = SELECTOR.matcher(c.mt.text);
		while (matcher.find()) {
			if (c.mt.isFree(matcher.start(), matcher.end())) {
				c.mt.mask(matcher.start(), matcher.end());
				return new Sel(matcher.group(), true);
			}
		}
		for (String[] pair : TARGETS) {
			int at = c.mt.indexOfFree(pair[0]);
			if (at >= 0) {
				c.mt.mask(at, at + pair[0].length());
				return new Sel(pair[1], true);
			}
		}
		return null;
	}

	private String playerName(Ctx c) {
		String left = c.mt.leftovers();
		Matcher matcher = ENGLISH_NAME.matcher(left);
		while (matcher.find()) {
			String token = matcher.group();
			if (!looksLikeName(token) || index.isKnownId(token)) {
				continue;
			}
			return token;
		}
		return null;
	}

	private String resolveSide(String side) {
		String text = side.replace(" ", "");
		Matcher matcher = SELECTOR.matcher(text);
		if (matcher.find()) {
			return matcher.group();
		}
		Matcher english = ENGLISH_NAME.matcher(text);
		while (english.find()) {
			String token = english.group();
			if (looksLikeName(token) && !index.isKnownId(token)) {
				return token;
			}
		}
		for (String[] target : TARGETS) {
			if (text.contains(target[0])) {
				return target[1];
			}
		}
		for (String word : SELF_WORDS) {
			if (text.contains(word)) {
				return "@s";
			}
		}
		return null;
	}

	private String coords(Ctx c) {
		Matcher matcher = COORD.matcher(c.mt.text);
		while (matcher.find()) {
			if (c.mt.isFree(matcher.start(), matcher.end())) {
				c.mt.mask(matcher.start(), matcher.end());
				return matcher.group(1) + " " + matcher.group(2) + " " + matcher.group(3);
			}
		}
		return null;
	}

	private List<Num> numbers(Ctx c) {
		if (c.numbers != null) {
			return c.numbers;
		}
		List<Num> out = new ArrayList<>();
		Matcher matcher = NUMBER.matcher(c.mt.text);
		while (matcher.find()) {
			if (!c.mt.isFree(matcher.start(), matcher.end())) {
				continue;
			}
			int begin = matcher.start(1);
			String digits = matcher.group(1);
			if (begin > 0 && c.mt.text.charAt(begin - 1) < 128
					&& Character.isLetterOrDigit(c.mt.text.charAt(begin - 1))
					&& Character.isDigit(digits.charAt(0))) {
				continue;
			}
			double value = ChineseNumbers.parse(matcher.group(1));
			if (Double.isNaN(value)) {
				continue;
			}
			out.add(new Num(value, matcher.group(2), matcher.start(), matcher.end()));
			c.mt.mask(matcher.start(), matcher.end());
		}
		c.numbers = out;
		return out;
	}

	private long count(Ctx c) {
		long value = rawCount(c);
		for (String word : new String[]{"stack", "垛"}) {
			if (c.compact.contains(word)) {
				for (Num n : numbers(c)) {
					if (n.unit() == null) {
						value = Math.round(n.value()) * 64L;
					}
				}
				break;
			}
		}

		if (c.compact.contains("组半") || c.compact.contains("叠半")) {
			value += 32;
		}

		boolean counted = false;
		for (Num n : numbers(c)) {
			if ("箱".equals(n.unit())) {
				counted = true;
				break;
			}
		}
		boolean boxAsUnit = c.boxUnit && !counted;
		if (boxAsUnit) {
			value = Math.max(1, value) * 1728;
		}
		return clamp(value, 1, MAX_COUNT);
	}

	private static final long MAX_COUNT = 2304;

	private long rawCount(Ctx c) {
		for (Num n : numbers(c)) {
			if (isCountUnit(n.unit())) {
				return Math.max(1, Math.round(n.value() * multiplier(n.unit())));
			}
		}
		for (Num n : numbers(c)) {
			if (n.unit() == null) {
				return Math.max(1, Math.round(n.value()));
			}
		}

		if (c.compact.contains("点") || c.compact.contains("些") || c.compact.contains("几")) {
			if (containsAny(c.compact, MANY_WORDS)) {
				return 64;
			}
			return 16;
		}

		if (containsAny(c.compact, MANY_WORDS)) {
			return 64;
		}
		if (c.compact.contains("若干")) {
			return 32;
		}
		return 1;
	}

	private static final String[] MANY_WORDS = {"很多", "好多", "大量", "许多", "不少", "成堆", "一堆", "若干"};

	private static boolean containsAny(String text, String[] words) {
		for (String word : words) {
			if (text.contains(word)) {
				return true;
			}
		}
		return false;
	}

	private static boolean isCountUnit(String unit) {
		if (unit == null) {
			return false;
		}
		return switch (unit) {
			case "个", "颗", "粒", "把", "块", "瓶", "支", "张", "本", "件", "组", "堆", "打", "箱", "格", "份",
					"叠", "摞", "沓" -> true;
			default -> false;
		};
	}

	private static long multiplier(String unit) {
		if (unit == null) {
			return 1;
		}
		return switch (unit) {
			case "组", "堆", "叠", "摞", "沓" -> 64;
			case "打" -> 12;
			case "箱" -> 1728;
			case "格" -> 64;
			case "份" -> 16;
			default -> 1;
		};
	}

	private int duration(Ctx c, int fallback) {
		for (Num n : numbers(c)) {
			String unit = n.unit();
			if (unit == null) {
				continue;
			}
			return switch (unit) {
				case "秒" -> (int) clamp(Math.round(n.value()), 1, 1_000_000);
				case "分钟", "分" -> (int) clamp(Math.round(n.value() * 60), 1, 1_000_000);
				case "小时" -> (int) clamp(Math.round(n.value() * 3600), 1, 1_000_000);
				default -> fallback;
			};
		}
		return fallback;
	}

	private NameIndex.Match itemMatch(Ctx c) {
		maskContainerUnit(c);
		NameIndex.Match best = descriptorMatch(c);
		if (best == null) {
			best = longestKnown(c);
		}
		if (best == null) {
			best = aliasMatch(c);
		}
		if (best == null) {
			best = index.findFuzzy(NameIndex.Category.ITEM, c.mt, id -> true, 0.62);
		}
		if (best == null) {
			best = index.findFuzzy(NameIndex.Category.BLOCK, c.mt, c.valid, 0.62);
		}
		if (best == null) {
			String english = index.findEnglish(NameIndex.Category.BLOCK, c.mt.leftovers());
			if (english == null) {
				english = index.findEnglish(NameIndex.Category.ITEM, c.mt.leftovers());
			}
			if (english != null) {
				best = new NameIndex.Match(NameIndex.Category.ITEM, english, english, -1, -1);
			}
		}
		if (best != null && best.start() >= 0) {
			c.mt.mask(best.start(), best.end());
		}
		return best;
	}

	private NameIndex.Match itemExact(Ctx c) {
		maskContainerUnit(c);
		NameIndex.Match best = longestKnown(c);
		if (best != null && best.start() >= 0) {
			c.mt.mask(best.start(), best.end());
		}
		return best;
	}

	private static NameIndex.Match descriptorMatch(Ctx c) {
		NameIndex.Match best = null;
		for (String[] row : DESCRIPTORS) {
			for (int i = 1; i < row.length; i++) {
				int at = c.mt.indexOfFree(row[i]);
				if (at < 0) {
					continue;
				}
				if (best == null || row[i].length() > best.name().length()) {
					best = new NameIndex.Match(NameIndex.Category.ITEM, row[0], row[i], at,
							at + row[i].length());
				}
			}
		}
		if (best != null) {
			c.mt.mask(best.start(), best.end());
		}
		return best;
	}

	private static NameIndex.Match aliasMatch(Ctx c) {
		NameIndex.Match best = null;
		for (String[] row : ITEM_ALIASES) {
			for (int i = 1; i < row.length; i++) {
				int at = c.mt.indexOfFree(row[i]);
				if (at < 0) {
					continue;
				}
				if (best == null || row[i].length() > best.name().length()) {
					best = new NameIndex.Match(NameIndex.Category.ITEM, row[0], row[i], at,
							at + row[i].length());
				}
			}
		}
		if (best != null) {
			c.mt.mask(best.start(), best.end());
		}
		return best;
	}

	private static void maskContainerUnit(Ctx c) {
		if (c.boxUnit) {
			return;
		}
		Matcher matcher = BOX_UNIT.matcher(c.mt.text);
		while (matcher.find()) {
			int start = matcher.start(1);
			int end = matcher.end(1);
			if (!c.mt.isFree(start, end)) {
				continue;
			}
			c.mt.mask(start, end);
			c.boxUnit = true;
		}
	}

	private static final Pattern BOX_UNIT = Pattern.compile(
			"(?:[0-9零〇一二两俩仨三四五六七八九十百千万]+)(?:整个|整|满满|满|大|小)?(箱子|箱)(?=的|[\\u4e00-\\u9fff])");

	private NameIndex.Match longestKnown(Ctx c) {
		NameIndex.Match item = index.find(NameIndex.Category.ITEM, c.mt, c.valid);
		NameIndex.Match block = index.find(NameIndex.Category.BLOCK, c.mt, c.valid);
		return longer(item, block);
	}

	private static NameIndex.Match longer(NameIndex.Match a, NameIndex.Match b) {
		if (a == null) {
			return b;
		}
		if (b == null) {
			return a;
		}
		return b.name().length() > a.name().length() ? b : a;
	}

	private NameIndex.Match entityMatch(Ctx c) {
		NameIndex.Match match = index.find(NameIndex.Category.ENTITY, c.mt, id -> true);
		if (match == null) {
			match = index.findFuzzy(NameIndex.Category.ENTITY, c.mt, id -> true, 0.66);
		}
		if (match != null && match.start() >= 0) {
			c.mt.mask(match.start(), match.end());
		}
		return match;
	}

	private NameIndex.Match effectMatch(Ctx c) {
		NameIndex.Match match = index.find(NameIndex.Category.EFFECT, c.mt, id -> true);
		if (match == null) {
			match = index.findFuzzy(NameIndex.Category.EFFECT, c.mt, id -> true, 0.62);
		}
		if (match != null && match.start() >= 0) {
			c.mt.mask(match.start(), match.end());
		}
		if (match == null && containsAny(c.compact, new String[]{"跑快", "跑得飞快", "加速跑", "飞快", "跑起来",
				"跑得比谁都快"})) {
			match = new NameIndex.Match(NameIndex.Category.EFFECT, "speed", "速度", -1, -1);
		}
		return match;
	}

	private NameIndex.Match enchantMatch(Ctx c) {
		NameIndex.Match match = index.find(NameIndex.Category.ENCHANTMENT, c.mt, id -> true);
		if (match == null) {
			match = index.findFuzzy(NameIndex.Category.ENCHANTMENT, c.mt, id -> true, 0.66);
		}
		if (match != null && match.start() >= 0) {
			c.mt.mask(match.start(), match.end());
		}
		return match;
	}

	private NameIndex.Match enchantMatchExact(Ctx c) {
		NameIndex.Match match = index.find(NameIndex.Category.ENCHANTMENT, c.mt, id -> true);
		if (match != null && match.start() >= 0) {
			c.mt.mask(match.start(), match.end());
		}
		return match;
	}

	private String unknown(String norm) {
		String compact = TextNormalizer.compact(norm);
		List<String> hints = new ArrayList<>();
		hints.addAll(index.suggest(NameIndex.Category.ITEM, norm, 3));
		hints.addAll(index.suggest(NameIndex.Category.EFFECT, norm, 2));
		hints.addAll(index.suggest(NameIndex.Category.ENTITY, norm, 2));

		StringBuilder message = new StringBuilder(Msg.get("zhcmd.msg.unknown", compact));
		if (compact.contains("附魔") || compact.contains("魔咒") || compact.contains("32k")
				|| compact.contains("锋利")) {
			hints.addAll(index.suggest(NameIndex.Category.ENCHANTMENT, norm, 2));
		}
		if (!hints.isEmpty()) {
			message.append("\n").append(Msg.get("zhcmd.msg.similar", String.join("、", hints)));
		}
		message.append("\n").append(Msg.get("zhcmd.msg.unknown_tips"));
		
		return message.toString();
	}

	private static class Ctx {
		final String norm;
		final String compact;
		final MaskedText mt;
		final Predicate<String> valid;
		List<Num> numbers;

		boolean boxUnit;

		Ctx(String norm, Predicate<String> valid) {
			this.norm = norm;
			this.compact = TextNormalizer.compact(norm);
			this.mt = new MaskedText(norm);
			this.valid = valid;
		}
	}

	private static int indexOfAny(String text, String... needles) {
		int best = -1;
		for (String needle : needles) {
			int at = text.indexOf(needle);
			if (at >= 0 && (best < 0 || at < best)) {
				best = at;
			}
		}
		return best;
	}

	private static long clamp(long value, long min, long max) {
		return Math.max(min, Math.min(max, value));
	}

	private static double clampDouble(double value, double min, double max) {
		return Math.max(min, Math.min(max, value));
	}

	private static String decimal(double value) {
		if (value == Math.rint(value) && Math.abs(value) < 1.0E9) {
			return (long) value + ".0";
		}
		return String.valueOf(value);
	}

	private Num freeNumber(Ctx c, int from, int to, boolean backward, Predicate<String> unitOk) {
		int length = c.mt.text.length();
		int start = Math.max(0, Math.min(length, from));
		int end = Math.max(start, Math.min(length, to));
		Matcher matcher = NUMBER.matcher(c.mt.text);
		matcher.useTransparentBounds(true);
		matcher.useAnchoringBounds(false);
		matcher.region(start, end);
		Num found = null;
		while (matcher.find()) {
			if (!c.mt.isFree(matcher.start(), matcher.end())) {
				continue;
			}
			double value = ChineseNumbers.parse(matcher.group(1));
			if (Double.isNaN(value)) {
				continue;
			}
			String unit = matcher.group(2);
			if (!unitOk.test(unit)) {
				continue;
			}
			found = new Num(value, unit, matcher.start(), matcher.end());
			if (!backward) {
				break;
			}
		}
		if (found != null) {
			c.mt.mask(found.start(), found.end());
			c.numbers = null;
		}
		return found;
	}

	private static void maskWords(Ctx c, String... words) {
		for (String word : words) {
			int at;
			while ((at = c.mt.indexOfFree(word)) >= 0) {
				c.mt.mask(at, at + word.length());
			}
		}
	}

	private static boolean takeAnyFree(Ctx c, String[] flags, int from) {
		for (int i = from; i < flags.length; i++) {
			int at = c.mt.indexOfFree(flags[i]);
			if (at >= 0) {
				c.mt.mask(at, at + flags[i].length());
				return true;
			}
		}
		return false;
	}

	private static boolean hasAnyFree(Ctx c, String[][] flags, int from) {
		for (String[] flag : flags) {
			for (int i = from; i < flag.length; i++) {
				if (c.mt.indexOfFree(flag[i]) >= 0) {
					return true;
				}
			}
		}
		return false;
	}

	private static String[] words(String... words) {
		return words;
	}

	private static String[][] sortByLength(String[][] table) {
		List<String[]> list = new ArrayList<>(List.of(table));
		list.sort(Comparator.comparingInt((String[] row) -> row[0].length()).reversed());
		return list.toArray(new String[0][]);
	}
}
