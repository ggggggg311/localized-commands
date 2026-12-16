package net.zhcmd.test;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

public class ChineseCommandsClientGameTest implements FabricClientGameTest {

	private static final Logger LOGGER = LoggerFactory.getLogger("zhcmd-test");

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext sp = context.worldBuilder().create()) {

			sp.getServer().runOnServer(server ->
					server.getPlayerList().getPlayers().forEach(player ->
							server.getPlayerList().op(player.nameAndId())));
			sp.getServer().runCommand("gamemode survival @a");
			sp.getServer().runCommand("time set midnight");
			sp.getServer().runCommand("weather clear");
			sp.getServer().runCommand("clear @a");
			context.waitTicks(20);
			sp.getConnection().waitForChunksRender();

			context.computeOnClient(client -> {
				TranslationCoverage.run();
				return null;
			});

			send(context, "/本地化指令 反馈关", null);
			expect(chatLog(context).stream().noneMatch(line -> line.contains("查看中文命令")),
					"进入世界时不应该再显示中文提示");

			type(context, "/给 10个钻石剑");
			context.waitTicks(5);
			expect(commandUsage(context).isEmpty(), "输入中文指令时不应该再显示原版红字报错预览");
			context.takeScreenshot("01-typed");
			submit(context, "/给 10个钻石剑");
			expect(countItems(sp, Items.DIAMOND_SWORD) == 10,
					"/给 10个钻石剑 应该给 10 把钻石剑，实际 " + countItems(sp, Items.DIAMOND_SWORD));
			context.waitTicks(5);
			expect(chatLog(context).stream().noneMatch(line -> line.contains("→ /give")),
					"默认不应该再显示翻译出来的英文指令");

			send(context, "/我要一个钻石剑", null);
			expect(countItems(sp, Items.DIAMOND_SWORD) == 11,
					"我要一个钻石剑 应该再给 1 把，实际 " + countItems(sp, Items.DIAMOND_SWORD));
			context.takeScreenshot("02-casual");

			send(context, "/钻石剑给我十个", null);
			expect(countItems(sp, Items.DIAMOND_SWORD) == 21,
					"倒装句应该再给 10 把，实际 " + countItems(sp, Items.DIAMOND_SWORD));

			send(context, "/给 diamond_sword 5 个", null);
			expect(countItems(sp, Items.DIAMOND_SWORD) == 26,
					"英文名应该再给 5 把，实际 " + countItems(sp, Items.DIAMOND_SWORD));

			send(context, "/给我一个锋利5的钻石剑", "04b-enchanted");
			expect(bestEnchant(sp, Items.DIAMOND_SWORD, Enchantments.SHARPNESS) == 5,
					"锋利5 的钻石剑应该带 5 级锋利，实际 " + bestEnchant(sp, Items.DIAMOND_SWORD, Enchantments.SHARPNESS));
			expect(countItems(sp, Items.DIAMOND_SWORD) == 27,
					"附魔钻石剑应该只给 1 把，实际 " + countItems(sp, Items.DIAMOND_SWORD));

			send(context, "/给我一个32k钻石剑", null);
			expect(bestEnchant(sp, Items.DIAMOND_SWORD, Enchantments.SHARPNESS) == 255,
					"32k 钻石剑的锋利应该是 255，实际 " + bestEnchant(sp, Items.DIAMOND_SWORD, Enchantments.SHARPNESS));
			expect(bestEnchant(sp, Items.DIAMOND_SWORD, Enchantments.MENDING) == 255,
					"32k 钻石剑应该带 255 级经验修补，实际 " + bestEnchant(sp, Items.DIAMOND_SWORD, Enchantments.MENDING));

			send(context, "/名字叫下界合金剑的木剑", "04c-custom-name");
			expect(anyItemNamed(sp, Items.WOODEN_SWORD, "下界合金剑"),
					"木剑应该显示成「下界合金剑」");

			send(context, "/给我一个描述是新手礼包的苹果", null);
			expect(anyItemLore(sp, Items.APPLE, "新手礼包"), "苹果下面应该有一行「新手礼包」");

			send(context, "/我要一个带 say hi 指令的命令方块", "04d-command-block");
			expect(anyCommandBlock(sp, "say hi"), "命令方块里应该已经填好 say hi");

			send(context, "/我要一个会爆炸的方块", null);
			expect(countItems(sp, Items.TNT) == 1,
					"「会爆炸的方块」应该给 TNT，实际 " + countItems(sp, Items.TNT));

			type(context, "/gimme a stack of diamonds");
			context.waitTicks(5);
			expect(commandUsage(context).isEmpty(), "输入英文口语时也不应该出现红字报错预览");
			submit(context, "/gimme a stack of diamonds");
			expect(countItems(sp, Items.DIAMOND) == 64,
					"英文 gimme a stack of diamonds 应该给 64 个钻石，实际 " + countItems(sp, Items.DIAMOND));
			context.takeScreenshot("04e-english");

			send(context, "/打开死亡不掉落", "05-gamerule");
			expect(sp.getServer().computeOnServer(server -> server.getGameRules().get(GameRules.KEEP_INVENTORY)),
					"「打开死亡不掉落」应该把 keepInventory 打开");

			send(context, "/关闭死亡不掉落", null);
			expect(!sp.getServer().computeOnServer(server -> server.getGameRules().get(GameRules.KEEP_INVENTORY)),
					"「关闭死亡不掉落」应该把 keepInventory 关掉");

			type(context, "/give @s not_a_real_item");
			context.waitTicks(5);
			expect(!commandUsage(context).isEmpty(), "原版指令写错时应该照旧显示红字报错");
			submit(context, "/give @s not_a_real_item");
			context.waitTicks(5);

			sp.getServer().runCommand("gamemode creative @a");
			send(context, "/tp me to 200 70 200", null);
			context.waitTicks(20);
			double ex = player(sp).getX();
			expect(Math.abs(ex - 200.5) < 8, "英文 /tp me to 200 70 200 应该传送过去，实际 " + ex);

			send(context, "/can you make me invincible", null);
			expect(anyEffect(sp, MobEffects.RESISTANCE), "英文 invincible 应该给抗性提升效果");

			send(context, "/summon a zombie with 100 health and no ai", null);
			expect(maxZombieHealth(sp) >= 100.0F,
					"英文召唤应该带 100 血量，实际 " + maxZombieHealth(sp));
			sp.getServer().runCommand("clear @a minecraft:diamond");
			sp.getServer().runCommand("gamemode survival @a");

			send(context, "/给我一整套钻石装备", null);
			expect(countItems(sp, Items.DIAMOND_HELMET) == 1 && countItems(sp, Items.DIAMOND_CHESTPLATE) == 1
							&& countItems(sp, Items.DIAMOND_LEGGINGS) == 1 && countItems(sp, Items.DIAMOND_BOOTS) == 1,
					"一整套钻石装备应该给齐头盔、胸甲、护腿、靴子");

			send(context, "/现在几点了", null);
			expect(chatContains(context, "现在是第", "Day "), "问几点应该直接回答游戏内时间");

			send(context, "/把我传送到 100 64 100", null);
			context.waitTicks(20);
			double x = player(sp).getX();
			double z = player(sp).getZ();
			expect(Math.abs(x - 100.5) < 8 && Math.abs(z - 100.5) < 8,
					"应该传送到 100 64 100 附近，实际 " + x + ", " + player(sp).getY() + ", " + z);

			send(context, "/模式 创造", null);
			expect(player(sp).isCreative(), "/模式 创造 应该切换到创造模式");

			send(context, "/时间 白天", null);
			long dayTime = sp.getServer().computeOnServer(server ->
					server.overworld().getOverworldClockTime() % 24000L);
			expect(dayTime < 12000L, "/时间 白天 之后应该是白天（0~12000），实际 " + dayTime);

			long before = sp.getServer().computeOnServer(server -> server.overworld().getOverworldClockTime());
			send(context, "/时间 加 1000", null);
			long after = sp.getServer().computeOnServer(server -> server.overworld().getOverworldClockTime());
			expect(after - before >= 1000 && after - before <= 2000,
					"/时间 加 1000 应该让时间前进 1000 刻，实际 " + (after - before));

			send(context, "/效果 速度 30秒 2级", null);
			var speed = player(sp).getEffect(MobEffects.SPEED);
			expect(speed != null && speed.getAmplifier() == 1,
					"/效果 速度 30秒 2级 应该得到 2 级速度，实际 " + (speed == null ? "没有效果" : speed.getAmplifier()));

			send(context, "/召唤 僵尸", null);
			context.waitTicks(20);
			long zombies = sp.getServer().computeOnServer(server -> {
				long n = 0;
				for (Entity entity : server.overworld().getAllEntities()) {
					if (entity instanceof Zombie) {
						n++;
					}
				}
				return n;
			});
			expect(zombies >= 1, "/召唤 僵尸 应该生成僵尸，实际 " + zombies);

			send(context, "/召唤一个没有AI的僵尸", "07b-summon-traits");
			context.waitTicks(20);
			expect(anyZombie(sp, Zombie::isNoAi), "没有AI的僵尸应该是 NoAI");

			send(context, "/召唤一个无敌的僵尸", null);
			context.waitTicks(20);
			expect(anyZombie(sp, Zombie::isInvulnerable), "无敌的僵尸应该处于无敌状态");

			send(context, "/召唤一个血量100的僵尸", null);
			context.waitTicks(20);
			expect(anyZombie(sp, zombie -> zombie.getMaxHealth() == 100.0F),
					"血量100的僵尸最大生命应该是 100，实际 " + maxZombieHealth(sp));

			send(context, "/帮助", "03-help");
			expect(chatContains(context, "本地化指令 · 直接随口说就行", "Localized Commands ·"), "应该显示中文帮助");
			expect(chatContains(context, "/给我十个钻石剑", "/gimme ten diamond swords"), "帮助里应该有例子");

			send(context, "/飞上天", null);
			expect(chatContains(context, "没听懂", "Did not understand"), "应该提示没听懂");
			context.takeScreenshot("04-unknown");

			send(context, "/本地化指令 状态", null);
			expect(chatContains(context, "本地化指令：开启", "Localized Commands: on"), "状态里应该显示已开启");

			send(context, "/本地化指令 关闭", null);
			expect(chatContains(context, "本地化指令已关闭", "Localized Commands is off"), "应该提示已关闭");

			send(context, "/本地化指令 开启", null);
			expect(chatContains(context, "本地化指令已开启", "Localized Commands is on"), "应该提示已开启");

			sp.getServer().runCommand("clear @a");
			context.waitTicks(5);
			send(context, "/给 1个苹果", "05-final");
			int applesAfter = countItems(sp, Items.APPLE);
			expect(applesAfter == 1, "重新开启后 /给 1个苹果 应该拿到 1 个苹果，实际 " + applesAfter);

			context.takeScreenshot("06-inventory");
		}

		try (TestSingleplayerContext plain = context.worldBuilder()
				.setUseConsistentSettings(true)
				.adjustSettings(state -> state.setAllowCommands(false))
				.create()) {
			context.waitTicks(20);
			plain.getConnection().waitForChunksRender();

			send(context, "/给 1个苹果", null);
			expect(chatContains(context, "没有权限", "do not have permission"), "非管理员应该提示没有权限");
			expect(countItems(plain, Items.APPLE) == 0,
					"没有权限时不应该拿到苹果，实际 " + countItems(plain, Items.APPLE));
			context.takeScreenshot("07-no-permission");
		}

		LOGGER.info("[zhcmd-test] 全部本地化指令测试通过");
	}

	private static void send(ClientGameTestContext context, String typed, String screenshot) {
		type(context, typed);
		if (screenshot != null) {
			context.takeScreenshot(screenshot);
		}
		submit(context, typed);
	}

	private static void type(ClientGameTestContext context, String typed) {
		context.getInput().pressKey(options -> options.keyChat);
		context.waitTicks(3);
		context.runOnClient(client -> {
			if (!(client.gui.screen() instanceof ChatScreen)) {
				throw new IllegalStateException("聊天栏没有打开，当前界面：" + client.gui.screen());
			}
		});
		context.getInput().typeChars(typed);
		context.waitTicks(3);
	}

	private static void submit(ClientGameTestContext context, String typed) {
		context.getInput().pressKey(InputConstants.KEY_RETURN);
		context.waitTicks(15);
		context.runOnClient(client -> {
			if (client.gui.screen() instanceof ChatScreen) {
				throw new IllegalStateException("聊天栏没有关闭，指令没有发出去：" + typed);
			}
		});
	}

	private static ServerPlayer player(TestSingleplayerContext sp) {
		return sp.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst());
	}

	private static int bestEnchant(TestSingleplayerContext sp, Item item, ResourceKey<Enchantment> key) {
		return sp.getServer().computeOnServer(server -> {
			Holder<Enchantment> holder = server.registryAccess()
					.lookupOrThrow(Registries.ENCHANTMENT)
					.getOrThrow(key);
			int best = 0;
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
					ItemStack stack = player.getInventory().getItem(slot);
					if (stack.is(item)) {
						best = Math.max(best, stack.getEnchantments().getLevel(holder));
					}
				}
			}
			return best;
		});
	}

	private static boolean anyEffect(TestSingleplayerContext sp, Holder<?> effect) {
		return sp.getServer().computeOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			for (var instance : player.getActiveEffects()) {
				if (instance.getEffect().equals(effect)) {
					return true;
				}
			}
			return false;
		});
	}

	private static boolean anyZombie(TestSingleplayerContext sp, Predicate<Zombie> test) {
		return sp.getServer().computeOnServer(server -> {
			for (Entity entity : server.overworld().getAllEntities()) {
				if (entity instanceof Zombie zombie && test.test(zombie)) {
					return true;
				}
			}
			return false;
		});
	}

	private static float maxZombieHealth(TestSingleplayerContext sp) {
		return sp.getServer().computeOnServer(server -> {
			float best = 0.0F;
			for (Entity entity : server.overworld().getAllEntities()) {
				if (entity instanceof Zombie zombie) {
					best = Math.max(best, zombie.getMaxHealth());
				}
			}
			return best;
		});
	}

	private static int countItems(TestSingleplayerContext sp, Item item) {
		return sp.getServer().computeOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			int count = 0;
			for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
				ItemStack stack = player.getInventory().getItem(slot);
				if (stack.is(item)) {
					count += stack.getCount();
				}
			}
			return count;
		});
	}

	private static boolean anyItemNamed(TestSingleplayerContext sp, Item item, String name) {
		return sp.getServer().computeOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
				ItemStack stack = player.getInventory().getItem(slot);
				if (!stack.is(item)) {
					continue;
				}
				Component customName = stack.getCustomName();
				if (customName != null && name.equals(customName.getString())) {
					return true;
				}
			}
			return false;
		});
	}

	private static boolean anyItemLore(TestSingleplayerContext sp, Item item, String line) {
		return sp.getServer().computeOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
				ItemStack stack = player.getInventory().getItem(slot);
				if (!stack.is(item)) {
					continue;
				}
				ItemLore lore = stack.get(DataComponents.LORE);
				if (lore == null) {
					continue;
				}
				for (Component entry : lore.lines()) {
					if (line.equals(entry.getString())) {
						return true;
					}
				}
			}
			return false;
		});
	}

	private static boolean anyCommandBlock(TestSingleplayerContext sp, String command) {
		return sp.getServer().computeOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
				ItemStack stack = player.getInventory().getItem(slot);
				if (!stack.is(Items.COMMAND_BLOCK)) {
					continue;
				}
				TypedEntityData<?> data = stack.get(DataComponents.BLOCK_ENTITY_DATA);
				if (data != null && data.contains("Command")
						&& command.equals(data.copyTagWithoutId().getStringOr("Command", ""))) {
					return true;
				}
			}
			return false;
		});
	}

	@SuppressWarnings("unchecked")
	private static List<FormattedCharSequence> commandUsage(ClientGameTestContext context) {
		return context.computeOnClient(client -> {
			try {
				Field screenField = ChatScreen.class.getDeclaredField("commandSuggestions");
				screenField.setAccessible(true);
				Object suggestions = screenField.get(client.gui.screen());
				Field usageField = suggestions.getClass().getDeclaredField("commandUsage");
				usageField.setAccessible(true);
				return List.copyOf((List<FormattedCharSequence>) usageField.get(suggestions));
			} catch (ReflectiveOperationException e) {
				throw new IllegalStateException("读取聊天栏报错预览失败", e);
			}
		});
	}

	@SuppressWarnings("unchecked")
	private static List<String> chatLog(ClientGameTestContext context) {
		return context.computeOnClient(client -> {
			try {
				Field field = ChatComponent.class.getDeclaredField("allMessages");
				field.setAccessible(true);
				List<GuiMessage> messages = (List<GuiMessage>) field.get(chat(client));
				List<String> lines = new ArrayList<>(messages.size());
				for (GuiMessage message : messages) {
					lines.add(message.content().getString());
				}
				return lines;
			} catch (ReflectiveOperationException e) {
				throw new IllegalStateException("读取聊天记录失败", e);
			}
		});
	}

	private static ChatComponent chat(Minecraft client) {
		return client.gui.hud.getChat();
	}

	private static boolean chatContains(ClientGameTestContext context, String... texts) {

		for (int i = 0; i < 40; i++) {
			for (String line : chatLog(context)) {
				for (String text : texts) {
					if (line.contains(text)) {
						return true;
					}
				}
			}
			context.waitTicks(2);
		}
		return false;
	}

	private static void expect(boolean condition, String message) {
		if (!condition) {
			throw new IllegalStateException("[zhcmd-test] 失败：" + message);
		}
		LOGGER.info("[zhcmd-test] 通过：{}", message);
	}
}
