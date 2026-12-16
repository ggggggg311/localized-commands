package net.zhcmd.translate;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TranslatorTest {

	private static Translator translator;

	@BeforeAll
	static void setUp() {
		Map<NameIndex.Category, Map<String, String>> maps = new EnumMap<>(NameIndex.Category.class);
		maps.put(NameIndex.Category.ITEM, Map.ofEntries(
				Map.entry("钻石剑", "diamond_sword"),
				Map.entry("钻石", "diamond"),
				Map.entry("金苹果", "golden_apple"),
				Map.entry("苹果", "apple"),
				Map.entry("面包", "bread"),
				Map.entry("铁镐", "iron_pickaxe"),
				Map.entry("末影珍珠", "ender_pearl"),
				Map.entry("附魔书", "enchanted_book"),
				Map.entry("附魔金苹果", "enchanted_golden_apple"),
				Map.entry("木剑", "wooden_sword"),
				Map.entry("下界合金剑", "netherite_sword"),
				Map.entry("命令方块", "command_block"),
				Map.entry("三叉戟", "trident")));
		maps.put(NameIndex.Category.BLOCK, Map.of(
				"钻石矿石", "diamond_ore",
				"石头", "stone"));
		maps.put(NameIndex.Category.ENTITY, Map.of(
				"僵尸", "zombie",
				"苦力怕", "creeper",
				"凋灵", "wither"));
		maps.put(NameIndex.Category.EFFECT, Map.of(
				"速度", "speed",
				"迅捷", "speed",
				"夜视", "night_vision",
				"力量", "strength"));
		maps.put(NameIndex.Category.ENCHANTMENT, Map.of(
				"锋利", "sharpness",
				"经验修补", "mending",
				"保护", "protection"));
		translator = new Translator(new NameIndex(maps));
	}

	private static String run(String input) {
		Translation result = translator.translate(input, id -> true);
		assertEquals(Translation.Kind.COMMAND, result.kind(), "输入：" + input + " 结果：" + result);
		return result.command();
	}

	@Test
	void givesItems() {
		assertEquals("give @s diamond_sword 10", run("给10个钻石剑"));
		assertEquals("give @s diamond_sword 10", run("给我十个钻石剑"));
		assertEquals("give @s diamond_sword 10", run("钻石剑给我十个"));
		assertEquals("give steve golden_apple 64", run("给 Steve 64个金苹果"));
		assertEquals("give @a bread 5", run("给所有人5个面包"));
		assertEquals("give @s diamond_ore 10", run("给我10个钻石矿石"));
		assertEquals("give @s diamond 64", run("给我一组钻石"));
		assertEquals("give @s apple 1", run("给我一个苹果"));
		assertEquals("give @s diamond_sword 10", run("给我10个钻剑"));
		assertEquals("give @s diamond_sword 10", run("给 diamond_sword 10"));
	}

	@Test
	void understandsCasualWording() {

		assertEquals("give @s diamond_sword 1", run("我要一个钻石剑"));
		assertEquals("give @s diamond_sword 1", run("给我一个钻石剑"));
		assertEquals("give @s diamond_sword 1", run("我想要一把钻石剑"));
		assertEquals("give @s diamond_sword 1", run("帮我拿个钻石剑"));
		assertEquals("give @s diamond_sword 1", run("来个钻石剑"));
		assertEquals("give @s apple 10", run("苹果给我十个"));
		assertEquals("give @s bread 5", run("能不能给我5个面包"));
		assertEquals("give @s apple 16", run("给我来点苹果"));
		assertEquals("give @s diamond 16", run("给我点钻石"));
		assertEquals("give @s diamond_sword 10", run("给我来十个钻石剑"));
		assertEquals("give @s diamond_sword 2", run("我要两把钻石剑吧"));
		assertEquals("give @s diamond_sword 1", run("搞个钻石剑"));
		assertEquals("give @s diamond_sword 1", run("整一个钻石剑"));
		assertEquals("give @s diamond_sword 1", run("钻石剑来一把"));

		assertEquals("give @s diamond_sword 1", run("钻石剑"));
		assertEquals("give @s apple 10", run("苹果十个"));

		assertEquals("summon zombie", run("我要一个僵尸"));
		assertEquals("kill @e[type=zombie,distance=..30]", run("把僵尸杀了"));
		assertEquals("kill @e[type=zombie,distance=..30]", run("杀光僵尸"));
		assertEquals("clear", run("清除背包"));
		assertEquals("time set 1000", run("把时间调到白天"));
		assertEquals("time set 13000", run("天黑了"));
		assertEquals("weather rain", run("下点雨吧"));
		assertEquals("gamemode creative @s", run("切到创造"));
		assertEquals("teleport @s 100 64 100", run("我要去 100 64 100"));
		assertEquals("teleport steve @s", run("把 Steve 传到我这里"));
	}

	@Test
	void teleports() {
		assertEquals("teleport @s steve", run("传送到Steve"));
		assertEquals("teleport @s steve", run("把我传送到Steve"));
		assertEquals("teleport steve @s", run("把Steve传送到我"));
		assertEquals("teleport @s 100 64 100", run("传送到100 64 100"));
		assertEquals("teleport @s 100 64 -200", run("把我传送到100 64 -200"));
		assertEquals("teleport steve @s", run("传送Steve到我"));
	}

	@Test
	void changesModeTimeAndWeather() {
		assertEquals("gamemode creative @s", run("创造模式"));
		assertEquals("gamemode survival @s", run("切换到生存模式"));
		assertEquals("gamemode creative @a", run("给所有人创造模式"));
		assertEquals("time set 1000", run("时间 白天"));
		assertEquals("time set 6000", run("把时间设为正午"));
		assertEquals("time add 1000", run("时间 加 1000"));
		assertEquals("weather rain", run("下雨"));
		assertEquals("weather thunder", run("天气 雷雨"));
		assertEquals("weather clear", run("放晴"));
		assertEquals("difficulty hard", run("难度 困难"));
	}

	@Test
	void summonsAndKills() {
		assertEquals("summon zombie", run("召唤僵尸"));
		assertEquals("summon creeper\nsummon creeper\nsummon creeper\nsummon creeper\nsummon creeper",
				run("召唤5只苦力怕"));
		assertEquals("kill steve", run("杀死Steve"));
		assertEquals("kill @s", run("自杀"));
		assertEquals("kill @e[type=zombie,distance=..30]", run("杀死所有僵尸"));
		assertEquals("kill @e[type=item]", run("清除掉落物"));
	}

	@Test
	void effectsAndEnchants() {
		assertEquals("effect give @s speed 30 1", run("效果 速度 30秒 2级"));
		assertEquals("effect give @a night_vision 30 0", run("给所有人夜视"));
		assertEquals("effect clear @s", run("清除我的效果"));
		assertEquals("enchant @s sharpness 5", run("附魔锋利5"));
		assertEquals("enchant @s mending 1", run("经验修补"));
	}

	@Test
	void enchantedItems() {
		assertEquals("give @s diamond_sword[enchantments={sharpness:5}] 1", run("我要一个带锋利附魔的钻石剑"));
		assertEquals("give @s diamond_sword[enchantments={sharpness:5}] 1", run("我要一个带风利附魔的钻石剑"));
		assertEquals("give @s diamond_sword[enchantments={sharpness:5}] 1", run("给我一个锋利5的钻石剑"));
		assertEquals("give @s diamond_sword[enchantments={sharpness:5}] 1", run("给我一个锋利五级的钻石剑"));
		assertEquals("give @s diamond_sword[enchantments={sharpness:5}] 1", run("给我一个五级锋利的钻石剑"));
		assertEquals("give @s diamond_sword[enchantments={sharpness:255}] 1", run("来把满级锋利的钻石剑"));
		assertEquals("give @s diamond_sword[enchantments={sharpness:5,mending:3}] 1",
				run("给我一个锋利5经验修补3的钻石剑"));
		assertEquals("give steve diamond_sword[enchantments={protection:4}] 1",
				run("给 Steve 一个保护4的钻石剑"));

		assertEquals("enchant @s sharpness 5", run("附魔锋利5"));

		assertEquals("give @s enchanted_book 1", run("给我一本附魔书"));
		assertEquals("give @s enchanted_golden_apple 1", run("给我一个附魔金苹果"));

		Translation k32 = translator.translate("给我一个32k钻石剑", id -> true);
		assertEquals(Translation.Kind.COMMAND, k32.kind());
		assertTrue(k32.command().startsWith("give @s diamond_sword[enchantments={"), k32.command());
		assertTrue(k32.command().contains("sharpness:255"), k32.command());
		assertTrue(k32.command().contains("mending:255"), k32.command());
		assertTrue(k32.command().endsWith("}] 1"), k32.command());

		assertTrue(translator.translate("给我一个32k锋利1的钻石剑", id -> true).command()
				.contains("sharpness:1,"), "sharpness 应被覆盖成 1");
	}

	@Test
	void summonsWithTraits() {
		assertEquals("summon zombie ~ ~ ~ {NoAI:1b}", run("召唤一个没有AI的僵尸"));
		assertEquals("summon zombie ~ ~ ~ {Invulnerable:1b}", run("召唤一个无敌的僵尸"));
		assertEquals("summon zombie ~ ~ ~ {Glowing:1b}", run("生成一个发光的僵尸"));
		assertEquals("summon zombie ~ ~ ~ {Silent:1b}", run("召唤一只静音的僵尸"));
		assertEquals("summon zombie ~ ~ ~ {NoGravity:1b}", run("召唤一个无重力的僵尸"));
		assertEquals("summon zombie ~ ~ ~ {IsBaby:1b}", run("召唤一个幼年的僵尸"));
		assertEquals("summon zombie ~ ~ ~ {Health:100.0f,attributes:[{id:\"minecraft:max_health\",base:100.0}]}",
				run("召唤一个血量100的僵尸"));
		assertEquals("summon zombie ~ ~ ~ {Health:50.0f,attributes:[{id:\"minecraft:max_health\",base:50.0},"
						+ "{id:\"minecraft:attack_damage\",base:10.0}]}",
				run("召唤一个攻击力10血量50的僵尸"));
		assertEquals("summon zombie 100 64 100 {NoAI:1b}", run("召唤一个没有AI的僵尸 100 64 100"));

		assertEquals("kill @e[type=zombie,distance=..30]", run("杀死无敌的僵尸"));
	}

	@Test
	void customNamesLoreAndCommandBlocks() {

		assertEquals("give @s wooden_sword[custom_name='下界合金剑'] 1",
				run("名字叫下界合金剑的木剑"));
		assertEquals("give @s diamond_sword[custom_name='小明'] 1",
				run("我要一个名字叫小明的钻石剑"));
		assertEquals("give @s diamond_sword[custom_name='屠龙刀'] 1",
				run("给我一把钻石剑，名字叫屠龙刀"));

		String named32k = translator.translate("给我一把名字叫屠龙的32k钻石剑", id -> true).command();
		assertTrue(named32k.contains("sharpness:255"), named32k);
		assertTrue(named32k.contains("custom_name='屠龙'"), named32k);

		assertEquals("give @s apple[lore=['新手礼包']] 1",
				run("给我一个描述是新手礼包的苹果"));
		assertEquals("give @s apple[lore=['绝版']] 1",
				run("给我一个标签是绝版的苹果"));
		assertEquals("give @s apple[lore=['新手']] 1",
				run("给我一个带新手标签的苹果"));

		assertEquals("give @s command_block[block_entity_data={id:\"minecraft:command_block\",Command:\"say hi\"}] 1",
				run("我要一个带有 say hi 指令的命令方块"));
		assertEquals("give @s command_block[block_entity_data={id:\"minecraft:command_block\",Command:\"time set day\"}] 1",
				run("给我一个指令是 time set day 的命令方块"));
		assertEquals("give @s command_block[block_entity_data={id:\"minecraft:command_block\",Command:\"say hi\"}] 1",
				run("给我一个带 say hi 指令的命令方块"));
		assertEquals("give @s command_block[block_entity_data={id:\"minecraft:command_block\",Command:\"say hi\"}] 1",
				run("指令叫 say hi 的命令方块"));

		assertEquals("give @s apple 1", run("给我一个指令是 say hi 的苹果"));

		assertEquals("summon zombie ~ ~ ~ {CustomName:'小明'}",
				run("召唤一个名字叫小明的僵尸"));
	}

	@Test
	void understandsEvenMoreCasualWording() {
		assertEquals("give @s diamond_sword 1", run("有没有钻石剑"));
		assertEquals("give @s diamond_sword 1", run("我缺把钻石剑"));
		assertEquals("give @s diamond_sword 1", run("能给我把钻石剑吗"));
		assertEquals("give @s diamond_sword 1", run("麻烦给我一个钻石剑，谢谢"));
		assertEquals("give @s diamond 16", run("给我几个钻石"));
		assertEquals("give @s diamond_sword 1", run("弄把钻石剑"));
		assertEquals("give @s diamond_sword 1", run("整一个钻石剑"));
		assertEquals("give @s apple 1", run("搞个苹果"));
		assertEquals("give @s iron_pickaxe 1", run("帮我弄一个铁镐"));
		assertEquals("give @s diamond 16", run("随便给点钻石"));
		assertEquals("give @s diamond 16", run("能不能给我来点钻石"));

		assertEquals(Translation.Kind.FAIL, translator.translate("钻石剑怎么做", id -> true).kind());
	}

	@Test
	void otherCommands() {
		assertEquals("xp add @s 30 levels", run("给我30级经验"));
		assertEquals("xp add @s 1000 points", run("经验1000点"));
		assertEquals("clear", run("清空背包"));
		assertEquals("clear steve", run("清空Steve的背包"));
		assertEquals("effect give @s instant_health 1 10", run("治疗"));
		assertEquals("effect give @s saturation 1 10", run("饱食"));
		assertEquals("seed", run("种子"));
		assertEquals("spreadplayers ~ ~ 0 500 false @s", run("随机传送"));
	}

	@Test
	void helpAndConfig() {
		assertEquals(Translation.Kind.HELP, translator.translate("帮助", id -> true).kind());
		Translation config = translator.translate("本地化指令 关闭", id -> true);
		assertEquals(Translation.Kind.CONFIG, config.kind());
		assertEquals("off", config.configAction());
		assertEquals("status", translator.translate("本地化指令 状态", id -> true).configAction());
	}

	@Test
	void unknownIsReported() {
		Translation result = translator.translate("飞上天", id -> true);
		assertEquals(Translation.Kind.FAIL, result.kind());
		assertTrue(result.message().contains("没听懂"));
	}

	@Test
	void gamerulesWork() {
		assertEquals("gamerule keep_inventory true", run("打开死亡不掉落"));
		assertEquals("gamerule keep_inventory true", run("开启死亡不掉落"));
		assertEquals("gamerule keep_inventory false", run("关闭死亡不掉落"));
		assertEquals("gamerule keep_inventory false", run("取消死亡不掉落"));
		assertEquals("gamerule keep_inventory true", run("死亡不掉落"));
		assertEquals("gamerule spawn_mobs false", run("关掉刷怪"));
		assertEquals("gamerule mob_griefing false", run("禁止苦力怕破坏"));
	}

	@Test
	void chineseNumbersWork() {
		assertEquals(10.0, ChineseNumbers.parse("十"), 0.0001);
		assertEquals(15.0, ChineseNumbers.parse("十五"), 0.0001);
		assertEquals(123.0, ChineseNumbers.parse("一百二十三"), 0.0001);
		assertEquals(2000.0, ChineseNumbers.parse("两千"), 0.0001);
		assertEquals(0.5, ChineseNumbers.parse("半"), 0.0001);
		assertEquals(64.0, ChineseNumbers.parse("64"), 0.0001);
		assertTrue(Double.isNaN(ChineseNumbers.parse("哈哈")));
	}
}
