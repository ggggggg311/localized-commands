package net.zhcmd.msg;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.function.BiFunction;

public final class Msg {

	private static final String FALLBACK_LANG = "/assets/localized_commands/lang/zh_cn.json";

	private static final Map<String, String> FALLBACK = load(FALLBACK_LANG);

	private static BiFunction<String, Object[], String> handler;

	private Msg() {
	}

	public static void install(BiFunction<String, Object[], String> resolver) {
		handler = resolver;
	}

	public static String get(String key, Object... args) {
		String pattern = null;
		if (handler != null) {
			try {
				String resolved = handler.apply(key, args);
				if (resolved != null && !resolved.isEmpty() && !resolved.equals(key)) {
					return resolved;
				}
			} catch (RuntimeException ignored) {
				pattern = null;
			}
		}
		pattern = FALLBACK.getOrDefault(key, key);
		if (args.length == 0) {
			return pattern;
		}
		return String.format(pattern, args);
	}

	private static Map<String, String> load(String path) {
		Map<String, String> map = new HashMap<>();
		try (InputStream in = Msg.class.getResourceAsStream(path)) {
			if (in == null) {
				return map;
			}
			JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			for (Map.Entry<String, com.google.gson.JsonElement> e : root.entrySet()) {
				map.put(e.getKey(), e.getValue().getAsString());
			}
			return map;
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}
}
