package net.zhcmd.translate;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EnglishTranslatorTest {

	private static EnglishTranslator translator;

	@BeforeAll
	static void setUp() {
		translator = new EnglishTranslator();
	}

	private static String say(String input) {
		Translation result = translator.translate(input, id -> true);
		assertNotNull(result, "没听懂：" + input);
		if (result.kind() == Translation.Kind.COMMAND) {
			return result.command().replace("\n", " ; ");
		}
		return result.kind().name() + "|" + result.message().replace("\n", " ; ");
	}

	@Test
	void gives() {
		assertEquals("give @s diamond_sword 10", say("give 10 diamond swords"));
		assertEquals("give @s diamond_sword 1", say("give me a diamond sword"));
		assertEquals("give @s apple 5", say("gimme 5 apples"));
		assertEquals("give @s bread 3", say("can i have 3 bread"));
		assertEquals("give @s diamond_sword 1", say("give me a sword"));
		assertEquals("give @s crossbow 1", say("a gun"));
		assertEquals("give @s diamond_chestplate 1", say("some armor please"));
		assertEquals("give @s oak_boat 1", say("drop me a boat"));
		assertEquals("give @s water_bucket 1", say("i wanna a bucket of water"));
	}

	@Test
	void amounts() {
		assertEquals("give @s diamond 64", say("a stack of diamonds"));
		assertEquals("give @s bread 32", say("half a stack of bread"));
		assertEquals("give @s apple 2", say("a couple apples"));
		assertEquals("give @s egg 12", say("a dozen eggs"));
		assertEquals("give @s stone 64", say("lots of stone"));
		assertEquals(27, say("a chest of diamonds").split(" ; ").length);
	}

	@Test
	void customItems() {
		assertEquals("give @s wooden_sword[custom_name='netherite sword'] 1",
				say("a wooden sword named Netherite Sword"));
		assertEquals("give @s apple[lore=['starter kit']] 1", say("an apple with description starter kit"));
		assertEquals("give @s diamond_sword[enchantments={sharpness:5}] 1",
				say("a diamond sword with sharpness 5"));
		assertEquals("give @s diamond_helmet[enchantments={unbreaking:3,protection:4}] 1",
				say("a helmet with protection 4 and unbreaking 3"));
		assertEquals("give @s diamond_pickaxe[enchantments={efficiency:5},custom_name='digger'] 1",
				say("a pickaxe named digger with efficiency 5"));
	}

	@Test
	void commandBlocks() {
		assertEquals("give @s command_block[block_entity_data={id:\"minecraft:command_block\",Command:\"say hi\"}] 1",
				say("a command block with command say hi"));
		assertEquals("give @s command_block[block_entity_data={id:\"minecraft:command_block\",Command:\"say hello\"}] 1",
				say("a command block that says hello"));
		assertEquals("give @s command_block[block_entity_data={id:\"minecraft:command_block\","
						+ "Command:\"kill @e[type=!player,type=!item,distance=..30]\"}] 1",
				say("a command block that kills mobs"));
	}

	@Test
	void sets() {
		assertEquals(4, say("a full set of diamond armor").split(" ; ").length);
		assertEquals(6, say("netherite gear").split(" ; ").length);
		assertEquals(6, say("i want everything diamond").split(" ; ").length);
		assertEquals(4, say("full iron armor").split(" ; ").length);
	}

	@Test
	void movement() {
		assertEquals("teleport @s 100 64 100", say("teleport me to 100 64 100"));
		assertEquals("teleport @s 100 70 100", say("beam me to 100 70 100"));
		assertEquals("teleport @s steve", say("teleport Steve"));
		assertEquals("teleport steve @s", say("teleport Steve to me"));
		assertEquals("teleport @a @s", say("teleport everyone to me"));
		assertEquals("spreadplayers ~ ~ 0 500 false @s", say("random teleport"));
		assertEquals("execute in minecraft:the_nether run tp @s 0 64 0", say("send me to the nether"));
		assertEquals("execute in minecraft:the_end run tp @s 0 100 0", say("go to the end"));
	}

	@Test
	void world() {
		assertEquals("time set 1000", say("time day"));
		assertEquals("time set 13000", say("turn it to night"));
		assertEquals("time add 1000", say("time add 1000"));
		assertEquals("weather clear", say("stop the rain already"));
		assertEquals("weather rain", say("make it rain"));
		assertEquals("gamemode creative @s", say("put me in creative"));
		assertEquals("gamemode survival @s", say("survival please"));
		assertEquals("difficulty peaceful", say("set it to peaceful"));
	}

	@Test
	void summons() {
		assertEquals("summon zombie", say("summon a zombie"));
		assertEquals("summon zombie ~ ~ ~ {CustomName:'bob'}", say("summon a zombie named bob"));
		assertEquals("summon zombie ~ ~ ~ {Health:100.0f,attributes:[{id:\"minecraft:max_health\",base:100.0}]}",
				say("summon a zombie with 100 health"));
		assertEquals("summon zombified_piglin ~ ~ ~ {CustomName:'boss'}", say("a zombified pigman named boss"));
		assertEquals(3, say("3 pigs").split(" ; ").length);
	}

	@Test
	void combat() {
		assertEquals("kill @e[type=zombie,distance=..30]", say("kill that zombie"));
		assertEquals("kill @e[type=creeper,distance=..30]", say("slay all the creepers"));
		assertEquals("kill @e[type=item]", say("get rid of all the items on the ground"));
		assertEquals("kill @e[type=!player,type=!item,distance=..30]", say("wipe out every mob nearby"));
		assertEquals("effect give @s speed 30 1", say("give me speed 2 for 30 seconds"));
		assertEquals("effect give @s night_vision 999999 0", say("give me infinite night vision"));
		assertEquals("effect give @s resistance 30 0", say("can you make me invincible"));
		assertEquals("effect clear @s", say("remove all my effects"));
		assertEquals("effect give @s instant_health 1 10", say("i fell in lava help"));
		assertEquals("effect give @s saturation 1 10", say("im starving"));
	}

	@Test
	void queries() {
		assertEquals("POSITION|", say("where am i"));
		assertEquals("POSITION|", say("where the heck am i"));
		assertEquals("CLOCK|", say("what time is it"));
		assertEquals("CLIMATE|", say("is it raining"));
		assertEquals("time query time", say("how many days have passed"));
		assertEquals("locate structure #minecraft:village", say("is there a village nearby"));
		assertEquals("locate structure fortress", say("is there a fortess near me"));
		assertEquals("seed", say("whats my seed"));
	}

	@Test
	void levels() {
		assertEquals("xp add @s 30 levels", say("30 levels"));
		assertEquals("xp add @s 1000 points", say("1000 xp"));
		assertEquals("xp add @s 50 levels", say("give me 50 levels"));
	}

	@Test
	void gamerules() {
		assertEquals("gamerule keep_inventory true", say("turn on keep inventory"));
		assertEquals("gamerule keep_inventory true", say("keep items on death"));
		assertEquals("gamerule keep_inventory false", say("turn off keep inventory"));
		assertEquals("gamerule spawn_mobs false", say("stop mob spawning"));
	}

	@Test
	void configAndHelp() {
		assertEquals("CONFIG|", say("localized off"));
		assertEquals("CONFIG|", say("turn yourself off"));
		assertEquals(Translation.Kind.HELP, translator.translate("help", id -> true).kind());
	}

	@Test
	void vanillaCommandsAreLeftAlone() {
		for (String input : new String[]{"give @s diamond_sword 1", "teleport @s 0 64 0",
				"weather clear", "gamemode creative", "summon zombie ~ ~ ~ {NoAI:1b}", "minecraft:give @s apple"}) {
			assertTrue(translator.looksLikeVanillaCommand(input), "应该当成原版指令：" + input);
		}
		for (String input : new String[]{"give 10 diamond swords", "i want an apple", "gimme 5 apples"}) {
			assertFalse(translator.looksLikeVanillaCommand(input), "不应该当成原版指令：" + input);
		}
	}
}
