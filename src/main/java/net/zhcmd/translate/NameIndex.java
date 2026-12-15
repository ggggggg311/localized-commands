package net.zhcmd.translate;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.regex.Pattern;

public final class NameIndex {

	public enum Category {
		ITEM("items"),
		BLOCK("blocks"),
		ENTITY("entities"),
		EFFECT("effects"),
		ENCHANTMENT("enchantments");

		final String jsonKey;

		Category(String jsonKey) {
			this.jsonKey = jsonKey;
		}
	}

	public record Match(Category category, String id, String name, int start, int end) {
	}

	private record Entry(String name, String id) {
	}

	private static final Pattern VALID_ID = Pattern.compile("[a-z0-9_]+(?::[a-z0-9_]+)?");

	private final Map<Category, List<Entry>> sorted = new EnumMap<>(Category.class);
	private final Map<Category, Set<String>> ids = new EnumMap<>(Category.class);

	public NameIndex(Map<Category, Map<String, String>> source) {
		for (Category category : Category.values()) {
			Map<String, String> normalized = new HashMap<>();
			Map<String, String> raw = source.getOrDefault(category, Map.of());
			for (Map.Entry<String, String> e : raw.entrySet()) {
				String name = TextNormalizer.normalize(e.getKey());
				if (name.isEmpty() || name.length() > 24) {
					continue;
				}
				String id = e.getValue().toLowerCase(Locale.ROOT);

				if (!VALID_ID.matcher(id).matches()) {
					continue;
				}
				normalized.putIfAbsent(name, id);
			}
			List<Entry> list = new ArrayList<>(normalized.size());
			for (Map.Entry<String, String> e : normalized.entrySet()) {
				list.add(new Entry(e.getKey(), e.getValue()));
			}

			list.sort(Comparator.comparingInt((Entry e) -> e.name().length()).reversed().thenComparing(Entry::name));
			sorted.put(category, list);
			ids.put(category, new HashSet<>(normalized.values()));
		}
	}

	public static NameIndex load() {
		String path = "/assets/localized_commands/names.json";
		try (InputStream in = NameIndex.class.getResourceAsStream(path)) {
			if (in == null) {
				throw new IllegalStateException("找不到词典 " + path);
			}
			JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			Map<Category, Map<String, String>> maps = new EnumMap<>(Category.class);
			for (Category category : Category.values()) {
				Map<String, String> map = new HashMap<>();
				JsonObject object = root.getAsJsonObject(category.jsonKey);
				if (object != null) {
					for (Map.Entry<String, com.google.gson.JsonElement> e : object.entrySet()) {
						map.put(e.getKey(), e.getValue().getAsString());
					}
				}
				maps.put(category, map);
			}
			return new NameIndex(maps);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	public Match find(Category category, MaskedText text, Predicate<String> valid) {
		for (Entry entry : sorted.get(category)) {
			int at = text.indexOfFree(entry.name());
			if (at >= 0 && valid.test(entry.id())) {
				return new Match(category, entry.id(), entry.name(), at, at + entry.name().length());
			}
		}
		return null;
	}

	public Match findFuzzy(Category category, MaskedText text, Predicate<String> valid, double threshold) {
		String left = text.leftovers().replace(" ", "");
		if (left.length() < 2) {
			return null;
		}
		Match best = null;
		double bestScore = 0.0;
		for (Entry entry : sorted.get(category)) {
			String name = entry.name();
			if (name.length() < 2 || !valid.test(entry.id())) {
				continue;
			}
			double score = similarity(name, left);
			if (score > bestScore) {
				bestScore = score;
				best = new Match(category, entry.id(), name, -1, -1);
			}
		}
		return bestScore >= threshold ? best : null;
	}

	public boolean isKnownId(String token) {
		for (Set<String> set : ids.values()) {
			if (set.contains(token)) {
				return true;
			}
		}
		return false;
	}

	public String findEnglish(Category category, String text) {
		for (String token : text.split("[^a-z0-9_:]+")) {
			if (token.isEmpty()) {
				continue;
			}
			int colon = token.indexOf(':');
			String id = colon >= 0 ? token.substring(colon + 1) : token;
			if (ids.get(category).contains(id)) {
				return id;
			}
		}
		return null;
	}

	public List<String> suggest(Category category, String text, int limit) {
		String left = TextNormalizer.normalize(text).replace(" ", "");
		if (left.isEmpty()) {
			return List.of();
		}
		List<Scored> scored = new ArrayList<>();
		for (Entry entry : sorted.get(category)) {
			if (entry.name().length() < 2) {
				continue;
			}
			double score = similarity(entry.name(), left);
			if (score >= 0.45) {
				scored.add(new Scored(entry.name(), score));
			}
		}
		scored.sort(Comparator.comparingDouble(Scored::score).reversed());
		List<String> out = new ArrayList<>(limit);
		for (Scored s : scored) {
			if (out.size() >= limit) {
				break;
			}
			if (!out.contains(s.name())) {
				out.add(s.name());
			}
		}
		return out;
	}

	private record Scored(String name, double score) {
	}

	private static double similarity(String name, String text) {
		int nameLen = name.length();
		if (text.isEmpty()) {
			return 0.0;
		}
		if (text.equals(name)) {
			return 1.0;
		}
		double best = 0.0;
		int minLen = Math.max(1, nameLen - 1);
		int maxLen = Math.min(text.length(), nameLen + 1);
		for (int len = minLen; len <= maxLen; len++) {
			for (int start = 0; start + len <= text.length(); start++) {
				double score = 1.0 - (double) levenshtein(name, text.substring(start, start + len)) / Math.max(nameLen, len);
				if (score > best) {
					best = score;
				}
			}
		}
		if (nameLen >= text.length()) {
			double score = 1.0 - (double) levenshtein(name, text) / Math.max(nameLen, text.length());
			best = Math.max(best, score);
		}
		return best;
	}

	private static int levenshtein(String a, String b) {
		int[] prev = new int[b.length() + 1];
		int[] cur = new int[b.length() + 1];
		for (int j = 0; j <= b.length(); j++) {
			prev[j] = j;
		}
		for (int i = 1; i <= a.length(); i++) {
			cur[0] = i;
			for (int j = 1; j <= b.length(); j++) {
				int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
				cur[j] = Math.min(Math.min(cur[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost);
			}
			int[] tmp = prev;
			prev = cur;
			cur = tmp;
		}
		return prev[b.length()];
	}
}
