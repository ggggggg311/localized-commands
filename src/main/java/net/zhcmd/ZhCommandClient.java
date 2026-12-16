package net.zhcmd;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.commands.SuggestionBox;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.zhcmd.msg.Msg;
import net.zhcmd.translate.EnglishTranslator;
import net.zhcmd.translate.NameIndex;
import net.zhcmd.translate.TextNormalizer;
import net.zhcmd.translate.Translation;
import net.zhcmd.translate.Translator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

public final class ZhCommandClient implements ClientModInitializer {

	public static final String MOD_ID = "localized_commands";
	private static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private static Settings settings;
	private static Translator translator;
	private static EnglishTranslator english;
	private static String lastInput;
	private static Translation lastResult;

	@Override
	public void onInitializeClient() {
		settings = Settings.load();
		Msg.install((key, args) -> I18n.get(key, args));
		try {
			translator = new Translator(NameIndex.load());
		} catch (Throwable t) {
			LOGGER.error("dictionary failed to load, the mod stays inactive", t);
			return;
		}
		try {
			english = new EnglishTranslator();
		} catch (Throwable t) {
			LOGGER.error("english dictionary failed to load", t);
		}

		ClientSendMessageEvents.ALLOW_COMMAND.register(ZhCommandClient::allowCommand);
		ClientSendMessageEvents.MODIFY_COMMAND.register(ZhCommandClient::modifyCommand);
	}

	public static boolean isEnabled() {
		return settings != null && settings.enabled;
	}

	private static boolean isOurs(String text) {
		if (text == null) {
			return false;
		}
		if (TextNormalizer.hasChinese(text)) {
			return true;
		}
		if (english == null) {
			return false;
		}
		String[] parts = text.trim().split("\\s+");
		if (parts.length < 2) {
			return false;
		}
		return !english.looksLikeVanillaCommand(text);
	}

	public static boolean hidesParseError(String text) {
		return settings != null && settings.enabled && isOurs(text);
	}

	private static boolean allowCommand(String command) {
		if (command == null || command.isBlank()) {
			return true;
		}
		if (!isOurs(command)) {
			return true;
		}
		if (!settings.enabled && !isConfig(command)) {
			return true;
		}

		Translation result = translate(command);
		if (result == null) {
			return true;
		}
		if (result.kind() == Translation.Kind.COMMAND) {

			List<String> commands = result.commandList();
			for (String one : commands) {
				SuggestionBox.CommandCheckResult check = checkCommand(one);
				if (check == null || check == SuggestionBox.CommandCheckResult.NO_ISSUES) {
					continue;
				}
				if (check == SuggestionBox.CommandCheckResult.PARSE_ERRORS) {
					String key = commandExists(one) ? "zhcmd.msg.unsupported" : "zhcmd.msg.unknown_command";
					showLines(Msg.get(key, "/" + one), ChatFormatting.RED);
				} else {
					showLines(Msg.get("zhcmd.msg.no_permission"), ChatFormatting.RED);
				}
				return false;
			}
			if (commands.size() > 1) {

				if (settings.feedback) {
					showLines(Msg.get("zhcmd.msg.multi", commands.size()), ChatFormatting.DARK_GRAY);
				}
				Minecraft client = Minecraft.getInstance();
				ClientPacketListener connection = client == null || client.player == null
						? null : client.player.connection;
				if (connection == null) {
					return false;
				}
				for (String one : commands) {
					connection.sendCommand(one);
				}
				return false;
			}
			return true;
		}

		handle(result);
		return false;
	}

	private static String modifyCommand(String command) {
		if (command == null || command.isBlank()) {
			return command;
		}
		if (!isOurs(command)) {
			return command;
		}
		if (!settings.enabled && !isConfig(command)) {
			return command;
		}

		Translation result = translate(command);
		if (result == null || result.kind() != Translation.Kind.COMMAND) {
			return command;
		}

		if (settings.feedback) {
			show(Component.literal(Msg.get("zhcmd.prefix") + " ").withStyle(ChatFormatting.DARK_AQUA)
					.append(Component.literal("→ /").withStyle(ChatFormatting.DARK_GRAY))
					.append(Component.literal(result.command()).withStyle(ChatFormatting.GRAY)));
			if (!result.message().isEmpty()) {
				show(Component.literal("  " + result.message()).withStyle(ChatFormatting.DARK_GRAY));
			}
		}
		return result.command();
	}

	private static Translation translate(String command) {
		if (command.equals(lastInput) && lastResult != null) {
			return lastResult;
		}
		Translation result;
		if (TextNormalizer.hasChinese(command)) {
			result = translator.translate(command, ZhCommandClient::itemExists);
		} else if (english != null) {
			result = english.translate(command, ZhCommandClient::itemExists);
			if (result == null) {
				lastInput = command;
				lastResult = null;
				return null;
			}
			if (result.kind() == Translation.Kind.FAIL) {
				result = null;
			}
		} else {
			result = null;
		}
		lastInput = command;
		lastResult = result;
		return result;
	}

	private static SuggestionBox.CommandCheckResult checkCommand(String command) {
		Minecraft client = Minecraft.getInstance();
		if (client == null || client.player == null) {
			return null;
		}
		ClientPacketListener connection = client.getConnection();
		if (connection == null) {
			return null;
		}
		SuggestionBox box = connection.commandSuggestions();
		if (box == SuggestionBox.EMPTY) {
			return null;
		}
		try {
			SuggestionContext context = connection.getSuggestionsProvider();
			return box.verifyCommand(command, context, context);
		} catch (RuntimeException e) {
			LOGGER.warn("command check failed, letting the server decide: /{}", command, e);
			return null;
		}
	}

	private static boolean commandExists(String command) {
		Minecraft client = Minecraft.getInstance();
		if (client == null || client.player == null) {
			return true;
		}
		ClientPacketListener connection = client.getConnection();
		if (connection == null) {
			return true;
		}
		SuggestionBox box = connection.commandSuggestions();
		if (box == SuggestionBox.EMPTY) {
			return true;
		}
		try {
			SuggestionContext context = connection.getSuggestionsProvider();
			SuggestionBox.Result parsed = box.parse(command, context);
			return parsed != null && parsed.parseResults().getContext().getNodes().size() > 1;
		} catch (RuntimeException e) {
			return true;
		}
	}

	private static void handle(Translation result) {
		switch (result.kind()) {
			case HELP -> showLines(result.message(), ChatFormatting.GRAY);
			case INFO -> showLines(result.message(), ChatFormatting.GRAY);
			case POSITION -> showPosition();
			case CLOCK -> showClock();
			case CLIMATE -> showClimate();
			case FAIL -> showLines(result.message(), ChatFormatting.RED);
			case CONFIG -> applyConfig(result.configAction());
			default -> {
			}
		}
	}

	private static void showPosition() {
		Minecraft client = Minecraft.getInstance();
		if (client == null || client.player == null) {
			showLines(Msg.get("zhcmd.msg.no_world"), ChatFormatting.RED);
			return;
		}
		var player = client.player;
		String line = Msg.get("zhcmd.msg.position", String.format("%.1f", player.getX()),
					String.format("%.1f", player.getY()), String.format("%.1f", player.getZ()));
		ok(line);
	}

	private static void showClock() {
		Minecraft client = Minecraft.getInstance();
		if (client == null || client.player == null || client.player.level() == null) {
			showLines(Msg.get("zhcmd.msg.no_world"), ChatFormatting.RED);
			return;
		}
		long time = client.player.level().getOverworldClockTime();
		long day = time / 24000L + 1L;
		long ticks = Math.floorMod(time, 24000L);
		long clockTicks = (ticks + 6000L) % 24000L;
		int hour = (int) (clockTicks / 1000L);
		int minute = (int) ((clockTicks % 1000L) * 60L / 1000L);
		String phase;
		if (clockTicks >= 23000L || clockTicks < 1000L) {
			phase = Msg.get("zhcmd.phase.sunrise");
		} else if (clockTicks < 11000L) {
			phase = Msg.get("zhcmd.phase.day");
		} else if (clockTicks < 13000L) {
			phase = Msg.get("zhcmd.phase.noon");
		} else if (clockTicks < 23000L) {
			phase = Msg.get("zhcmd.phase.night");
		} else {
			phase = Msg.get("zhcmd.phase.midnight");
		}
		ok(Msg.get("zhcmd.msg.clock", day, String.format("%02d", hour),
					String.format("%02d", minute), phase));
	}

	private static void showClimate() {
		Minecraft client = Minecraft.getInstance();
		if (client == null || client.player == null || client.player.level() == null) {
			showLines(Msg.get("zhcmd.msg.no_world"), ChatFormatting.RED);
			return;
		}
		var level = client.player.level();
		String weather;
		if (level.isThundering()) {
			weather = Msg.get("zhcmd.weather.thunder");
		} else if (level.isRaining()) {
			weather = Msg.get("zhcmd.weather.rain");
		} else {
			weather = Msg.get("zhcmd.weather.clear");
		}
		ok(Msg.get("zhcmd.msg.climate", weather));
	}

	private static void applyConfig(String action) {		switch (action) {
			case "on" -> {
				settings.enabled = true;
				settings.save();
				ok(Msg.get("zhcmd.cfg.on"));
			}
			case "off" -> {
				settings.enabled = false;
				settings.save();
				ok(Msg.get("zhcmd.cfg.off"));
			}
			case "feedback_on" -> {
				settings.feedback = true;
				settings.save();
				ok(Msg.get("zhcmd.cfg.feedback_on"));
			}
			case "feedback_off" -> {
				settings.feedback = false;
				settings.save();
				ok(Msg.get("zhcmd.cfg.feedback_off"));
			}
			case "status" -> ok(Msg.get("zhcmd.cfg.status", Msg.get(settings.enabled ? "zhcmd.state.on" : "zhcmd.state.off"),
					Msg.get(settings.feedback ? "zhcmd.state.feedback_on" : "zhcmd.state.feedback_off")));
			default -> showLines(Msg.get("zhcmd.cfg.unknown"), ChatFormatting.RED);
		}
	}

	private static boolean isConfig(String command) {
		String compact = TextNormalizer.compact(TextNormalizer.normalize(command));
		return compact.startsWith("本地化指令") || compact.startsWith("localized");
	}

	private static boolean itemExists(String id) {
		Identifier identifier = Identifier.tryParse(id.indexOf(':') >= 0 ? id : "minecraft:" + id);
		return identifier != null && BuiltInRegistries.ITEM.containsKey(identifier);
	}

	private static void showLines(String text, ChatFormatting color) {
		String[] lines = text.split("\n");
		for (int i = 0; i < lines.length; i++) {
			if (lines[i].isBlank()) {
				continue;
			}
			MutableComponent line = Component.literal(i == 0 ? Msg.get("zhcmd.prefix") + " " : "  ")
					.withStyle(ChatFormatting.DARK_AQUA)
					.append(Component.literal(lines[i]).withStyle(color));
			show(line);
		}
	}

	private static void ok(String message) {
		show(Component.literal(Msg.get("zhcmd.prefix") + " ").withStyle(ChatFormatting.AQUA)
				.append(Component.literal(message).withStyle(ChatFormatting.GRAY)));
	}

	private static void show(Component component) {
		Minecraft client = Minecraft.getInstance();
		if (client != null && client.gui != null && client.gui.hud != null) {
			client.gui.hud.getChat().addClientSystemMessage(component);
		}
	}
}
