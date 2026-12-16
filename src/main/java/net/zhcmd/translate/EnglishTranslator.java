package net.zhcmd.translate;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.zhcmd.msg.Msg;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class EnglishTranslator {

	private static final long MAX_GIVE = 64;
	private static final long MAX_COUNT = 2304;
	private static final int MAX_ENCHANT_LEVEL = 255;

	private static final String[] OP_ENCHANTS = {
			"sharpness", "smite", "bane_of_arthropods", "knockback", "fire_aspect",
			"looting", "sweeping_edge", "unbreaking", "mending", "protection",
			"thorns", "respiration"
	};

	private static final String[][] GAMERULES = {
			{"keep_inventory", "keep inventory", "keep my inventory", "keep items", "keep my items", "keep my stuff",
					"dont drop", "don't drop", "not drop my items", "keepinventory"},
			{"spawn_mobs", "mob spawning", "mobs spawning", "spawn mobs", "mobs spawn", "monster spawning"},
			{"mob_griefing", "creeper griefing", "mob griefing", "griefing", "creepers break"},
			{"advance_time", "daylight cycle", "day night cycle", "time passing", "time goes by"},
			{"advance_weather", "weather cycle", "weather changing"},
			{"natural_health_regeneration", "natural regeneration", "natural healing"}
	};

	private static boolean containsAny(String text, String[] words) {
		for (String word : words) {
			if (text.contains(word)) {
				return true;
			}
		}
		return false;
	}

	private static final String[][] COMMON_LEVELS = {			{"sharpness", "5"}, {"smite", "5"}, {"bane_of_arthropods", "5"}, {"efficiency", "5"},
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

	private static final String[][] DESCRIPTORS = {
			{"tnt", "block that explodes", "block that explodes", "something that explodes",
					"thing that explodes", "explosive block", "exploding block", "block that blows up",
					"explosive thing"},
			{"command_block", "block that runs commands", "block that runs a command",
					"block that executes commands", "command running block"},
			{"elytra", "thing that flies", "something that flies", "wings to fly"},
			{"glowstone", "block that glows", "glowing block", "something that glows"},
			{"flint_and_steel", "thing to light fires", "something to light a fire", "lighter thing"},
			{"bow", "thing to shoot arrows", "something to shoot arrows", "shoots arrows"},
			{"crossbow", "thing that shoots fast"},
			{"water_bucket", "thing to put out fire", "something to put out fire"},
			{"totem_of_undying", "thing that revives me", "something that revives me"}
	};

	private static final String[][] ARMOR_MATERIALS = {
			{"netherite", "netherite"},
			{"diamond", "diamond"},
			{"golden", "golden", "gold"},
			{"iron", "iron"},
			{"chainmail", "chainmail", "chain"},
			{"leather", "leather"}
	};

	private static final String[] SET_WORDS = {"full set", "whole set", "complete set", "entire set",
			"set of", "full", "whole", "complete", "entire", "everything", "all things", "all of it"};

	private static final String[] ARMOR_WORDS = {"armor", "armour", "gear", "equipment", "kit", "everything",
			"all things"};

	private static final String[] VANILLA_FIRST = {"give", "tp", "teleport", "summon", "kill", "gamemode",
			"time", "weather", "effect", "enchant", "clear", "seed", "spreadplayers", "locate", "execute",
			"difficulty", "spawnpoint", "say", "tell", "msg", "w", "help", "setblock", "fill", "clone",
			"scoreboard", "tag", "team", "title", "playsound", "particle", "xp", "experience", "op", "deop"};

	private static final String[] GIVE_WORDS = {"give", "gimme", "get", "want", "need", "take", "hand",
			"send", "bring", "have", "grab", "spawn", "make", "create", "need", "request", "want some",
			"drop", "hook me up", "lemme", "let me get", "hook up", "throw me", "toss me"};

	private static final String[] STOP_WORDS = {"give", "gimme", "get", "want", "need", "me", "my", "a", "an",
			"the", "some", "please", "pls", "plz", "to", "for", "of", "with", "and", "can", "could", "you",
			"i", "im", "i'm", "have", "has", "is", "are", "it", "that", "this", "there", "any", "at", "in",
			"on", "named", "called", "name", "lore", "description", "tag", "command", "commands", "fully",
			"full", "max", "level", "levels", "times", "x", "now", "just", "also", "so", "do", "does",
			"would", "like", "let", "us", "we", "he", "she", "they", "them", "him", "her", "new", "one"};

	private final Map<NameIndex.Category, List<Entry>> byCategory = new HashMap<>();
	private final Map<NameIndex.Category, List<Entry>> byName = new HashMap<>();

	private record Entry(String name, int words, String id) {
	}

	private final NameIndex.Category[] categories = {
			NameIndex.Category.ITEM, NameIndex.Category.BLOCK, NameIndex.Category.ENTITY,
			NameIndex.Category.EFFECT, NameIndex.Category.ENCHANTMENT
	};

	public EnglishTranslator() {
		this(load("/assets/localized_commands/names_en.json"));
	}

	public EnglishTranslator(Map<NameIndex.Category, Map<String, String>> source) {
		Map<String, String> extraAliases = new LinkedHashMap<>();
		extraAliases.put("armor", "diamond_chestplate");
		extraAliases.put("armour", "diamond_chestplate");
		extraAliases.put("pants", "diamond_leggings");
		extraAliases.put("trousers", "diamond_leggings");
		extraAliases.put("hat", "diamond_helmet");
		extraAliases.put("cap", "diamond_helmet");
		extraAliases.put("shoes", "diamond_boots");
		extraAliases.put("sneakers", "diamond_boots");
		extraAliases.put("op sword", "netherite_sword");
		extraAliases.put("super sword", "netherite_sword");
		extraAliases.put("best sword", "netherite_sword");
		extraAliases.put("op pickaxe", "netherite_pickaxe");
		extraAliases.put("best pickaxe", "netherite_pickaxe");
		extraAliases.put("best armor", "netherite_chestplate");
		extraAliases.put("op armor", "netherite_chestplate");
		extraAliases.put("bomb", "tnt");
		extraAliases.put("dynamite", "tnt");
		extraAliases.put("explosive", "tnt");
		extraAliases.put("water bucket", "water_bucket");
		extraAliases.put("bucket of water", "water_bucket");
		extraAliases.put("lava bucket", "lava_bucket");
		extraAliases.put("bucket of lava", "lava_bucket");
		extraAliases.put("milk bucket", "milk_bucket");
		extraAliases.put("bucket of milk", "milk_bucket");
		extraAliases.put("boat", "oak_boat");
		extraAliases.put("a boat", "oak_boat");
		extraAliases.put("chest boat", "oak_chest_boat");
		extraAliases.put("minecart", "minecart");		extraAliases.put("magic table", "enchanting_table");
		extraAliases.put("enchant table", "enchanting_table");
		extraAliases.put("music box", "jukebox");
		extraAliases.put("trash can", "cauldron");
		extraAliases.put("elevator", "scaffolding");
		for (NameIndex.Category category : NameIndex.Category.values()) {
			Map<String, String> raw = new LinkedHashMap<>(source.getOrDefault(category, Map.of()));
			if (category == NameIndex.Category.ITEM) {
				for (Map.Entry<String, String> e : extraAliases.entrySet()) {
					raw.put(e.getKey(), e.getValue());
				}
			} else if (category == NameIndex.Category.BLOCK) {
				for (Map.Entry<String, String> e : extraAliases.entrySet()) {
					if (e.getKey().split(" ").length >= 2) {
						raw.putIfAbsent(e.getKey(), e.getValue());
					}
				}
			} else if (category == NameIndex.Category.ENTITY) {
				for (String[] row : ENTITY_ALIASES) {
					for (int i = 1; i < row.length; i++) {
						raw.put(row[i], row[0]);
					}
				}
			}
			List<Entry> list = new ArrayList<>(raw.size());
			for (Map.Entry<String, String> e : raw.entrySet()) {
				String name = e.getKey().toLowerCase(Locale.ROOT).trim();
				if (name.isEmpty()) {
					continue;
				}
				list.add(new Entry(name, name.split(" ").length, e.getValue()));
			}
			list.sort(Comparator.comparingInt(Entry::words).reversed()
					.thenComparing(Comparator.comparingInt((Entry e) -> e.name().length()).reversed()));
			byCategory.put(category, list);
			List<Entry> sorted = new ArrayList<>(list);
			sorted.sort(Comparator.comparingInt(Entry::words).reversed()
					.thenComparing(Comparator.comparingInt((Entry e) -> e.name().length()).reversed()));
			byName.put(category, sorted);
		}
	}

	public static Map<NameIndex.Category, Map<String, String>> load(String path) {
		try (InputStream in = EnglishTranslator.class.getResourceAsStream(path)) {
			if (in == null) {
				throw new IllegalStateException("missing dictionary " + path);
			}
			JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			Map<NameIndex.Category, Map<String, String>> maps = new HashMap<>();
			for (NameIndex.Category category : NameIndex.Category.values()) {
				Map<String, String> map = new HashMap<>();
				JsonObject object = root.getAsJsonObject(category.jsonKey);
				if (object != null) {
					for (Map.Entry<String, com.google.gson.JsonElement> e : object.entrySet()) {
						map.put(e.getKey(), e.getValue().getAsString());
					}
				}
				maps.put(category, map);
			}
			return maps;
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static final class Words {
		final String raw;
		final String lower;
		final List<String> tokens = new ArrayList<>();
		final List<Integer> starts = new ArrayList<>();
		final boolean[] used;
		long forcedCount = -1;

		Words(String raw) {
			this.raw = raw;
			this.lower = raw.toLowerCase(Locale.ROOT).replace('\u2019', '\'');
			int i = 0;
			int n = lower.length();
			while (i < n) {
				char c = lower.charAt(i);
				if (Character.isLetterOrDigit(c) || c == '_' || c == ':') {
					int start = i;
					while (i < n) {
						char d = lower.charAt(i);
						if (Character.isLetterOrDigit(d) || d == '_' || d == ':') {
							i++;
						} else if (d == '\'' && i + 1 < n && Character.isLetter(lower.charAt(i + 1))) {
							i++;
						} else {
							break;
						}
					}
					tokens.add(lower.substring(start, i));
					starts.add(start);
				} else {
					i++;
				}
			}
			this.used = new boolean[tokens.size()];
		}

		int size() {
			return tokens.size();
		}

		String token(int index) {
			return index >= 0 && index < tokens.size() ? tokens.get(index) : "";
		}

		boolean free(int from, int count) {
			for (int i = from; i < from + count; i++) {
				if (i < 0 || i >= tokens.size() || used[i]) {
					return false;
				}
			}
			return from >= 0 && from + count <= tokens.size();
		}

		void mark(int from, int count) {
			for (int i = from; i < from + count; i++) {
				if (i >= 0 && i < used.length) {
					used[i] = true;
				}
			}
		}

		String join(int from, int count) {
			StringBuilder sb = new StringBuilder();
			for (int i = from; i < from + count && i < tokens.size(); i++) {
				if (i > from) {
					sb.append(' ');
				}
				sb.append(tokens.get(i));
			}
			return sb.toString();
		}

		boolean containsPhrase(String phrase) {
			List<String> parts = splitPhrase(phrase);
			if (parts.isEmpty()) {
				return false;
			}
			for (int i = 0; i + parts.size() <= tokens.size(); i++) {
				boolean ok = true;
				for (int j = 0; j < parts.size(); j++) {
					if (!matchesToken(tokens.get(i + j), parts.get(j))) {
						ok = false;
						break;
					}
				}
				if (ok) {
					return true;
				}
			}
			return false;
		}

		int indexOfPhrase(String phrase) {
			List<String> parts = splitPhrase(phrase);
			if (parts.isEmpty()) {
				return -1;
			}
			for (int i = 0; i + parts.size() <= tokens.size(); i++) {
				if (!free(i, parts.size())) {
					continue;
				}
				boolean ok = true;
				for (int j = 0; j < parts.size(); j++) {
					if (!matchesToken(tokens.get(i + j), parts.get(j))) {
						ok = false;
						break;
					}
				}
				if (ok) {
					return i;
				}
			}
			return -1;
		}
	}

	private static boolean matchesToken(String token, String word) {
		if (token.equals(word)) {
			return true;
		}
		if (token.endsWith("s") && token.substring(0, token.length() - 1).equals(word)) {
			return true;
		}
		if (token.endsWith("es") && token.substring(0, token.length() - 2).equals(word)) {
			return true;
		}
		if (token.equals(word + "s") || token.equals(word + "es")) {
			return true;
		}
		return false;
	}

	private static List<String> splitPhrase(String phrase) {
		List<String> out = new ArrayList<>();
		for (String part : phrase.toLowerCase(Locale.ROOT).split("\\s+")) {
			if (!part.isEmpty()) {
				out.add(part);
			}
		}
		return out;
	}

	public boolean looksLikeVanillaCommand(String text) {
		String lower = text.toLowerCase(Locale.ROOT).trim();
		if (lower.contains("@") || lower.contains(":") || lower.contains("~") || lower.contains("^")) {
			return true;
		}
		String first = lower.split("\\s+")[0];
		for (String command : VANILLA_FIRST) {
			if (command.equals(first)) {
				String rest = lower.substring(first.length()).trim();
				if (rest.isEmpty()) {
					return true;
				}
				if (rest.split("\\s+").length <= 1 && !rest.contains(" ")) {
					return true;
				}
				return false;
			}
		}
		return false;
	}

	public Translation translate(String input, Predicate<String> itemExists) {
		if (input == null) {
			return null;
		}
		Words w = new Words(input);
		if (w.size() == 0) {
			return Translation.fail(Msg.get("zhcmd.msg.empty"));
		}

		Translation config = config(w);
		if (config != null) {
			return config;
		}
		if (w.containsPhrase("help") || w.containsPhrase("commands") || w.containsPhrase("what can you do")
				|| w.containsPhrase("how to use")) {
			boolean rescue = w.containsPhrase("dying") || w.containsPhrase("about to die")
					|| w.containsPhrase("starving") || w.containsPhrase("hungry")
					|| w.containsPhrase("fell in lava") || w.containsPhrase("in lava")
					|| w.containsPhrase("im hurt") || w.containsPhrase("save me");
			if (!rescue) {
				return Translation.help(Msg.get("zhcmd.help"));
			}
		}
		Translation position = queryPosition(w);
		if (position != null) {
			return position;
		}
		Translation time = queryTime(w);
		if (time != null) {
			return time;
		}
		Translation climate = queryWeather(w);
		if (climate != null) {
			return climate;
		}
		Translation located = locate(w);
		if (located != null) {
			return located;
		}
		Translation hint = clientHint(w);
		if (hint != null) {
			return hint;
		}
		Translation dimension = dimension(w);
		if (dimension != null) {
			return dimension;
		}
		Translation set = equipmentSet(w);
		if (set != null) {
			return set;
		}
		Translation item = itemRequest(w, itemExists);
		if (item != null) {
			return item;
		}
		Translation summoned = summonWithTraits(w, itemExists);
		if (summoned != null) {
			return summoned;
		}
		Translation levels = addLevels(w);
		if (levels != null) {
			return levels;
		}

		Translation intent = intent(w, itemExists);
		if (intent != null) {
			return intent;
		}
		return bareItem(w, itemExists);
	}

	private Translation config(Words w) {
		String lower = w.lower.trim();
		String rest = null;
		if (lower.startsWith("localized")) {
			rest = lower.substring("localized".length()).trim();
			if (rest.startsWith("commands")) {
				rest = rest.substring("commands".length()).trim();
			} else if (rest.startsWith("command")) {
				rest = rest.substring("command".length()).trim();
			}
		} else if (lower.contains("turn yourself off") || lower.contains("turn yourself on")
				|| lower.contains("disable localized") || lower.contains("turn off localized")
				|| lower.contains("stop working") || lower.contains("shut yourself")
				|| lower.contains("turn on localized")) {
			boolean off = !lower.contains("turn on") && !lower.contains("turn yourself on")
					&& !lower.contains("enable");
			rest = off ? "off" : "on";
		}
		if (rest == null) {
			return null;
		}
		if (rest.isEmpty() || rest.contains("help") || rest.contains("usage")) {
			return Translation.help(Msg.get("zhcmd.help.config"));
		}
		if (rest.contains("status") || rest.contains("state")) {
			return Translation.config("status");
		}
		if (rest.contains("feedback") || rest.contains("show")) {
			boolean off = rest.contains("off") || rest.contains("hide") || rest.contains("no");
			return Translation.config(off ? "feedback_off" : "feedback_on");
		}
		if (rest.contains("off") || rest.contains("disable") || rest.contains("stop")) {
			return Translation.config("off");
		}
		if (rest.contains("on") || rest.contains("enable") || rest.contains("start")) {
			return Translation.config("on");
		}
		return Translation.help(Msg.get("zhcmd.help.config"));
	}

	private Translation queryPosition(Words w) {
		if (w.containsPhrase("where am i") || w.containsPhrase("my position") || w.containsPhrase("my coords")
				|| w.containsPhrase("my coordinates") || w.containsPhrase("what are my coordinates")
				|| w.containsPhrase("whats my location") || w.containsPhrase("where am i now")
				|| w.containsPhrase("position") && w.containsPhrase("what")
				|| w.containsPhrase("where") && w.containsPhrase("am i")) {
			return Translation.position();
		}
		return null;
	}

	private Translation queryTime(Words w) {
		if (w.containsPhrase("how many days") || w.containsPhrase("how long has it been")) {
			return Translation.command("time query time");
		}
		if (w.containsPhrase("what time is it") || w.containsPhrase("whats the time")
				|| w.containsPhrase("what is the time") || w.containsPhrase("is it day")
				|| w.containsPhrase("is it night") || w.containsPhrase("what day is it")
				|| w.containsPhrase("game time") || w.containsPhrase("what time")) {
			return Translation.clock();
		}
		return null;
	}

	private Translation queryWeather(Words w) {
		if (w.containsPhrase("whats the weather") || w.containsPhrase("what is the weather")
				|| w.containsPhrase("is it raining") || w.containsPhrase("is it snowing")
				|| w.containsPhrase("weather right now")) {
			return Translation.climate();
		}
		return null;
	}

	private static final String[][] STRUCTURES = {
			{"#minecraft:village", "village", "villages"},
			{"village_desert", "desert village"},
			{"village_snowy", "snowy village"},
			{"village_savanna", "savanna village"},
			{"village_plains", "plains village"},
			{"village_taiga", "taiga village"},
			{"stronghold", "stronghold"},
			{"mansion", "woodland mansion", "mansion"},
			{"monument", "ocean monument", "monument"},
			{"shipwreck", "shipwreck"},
			{"ancient_city", "ancient city"},
			{"trial_chambers", "trial chambers"},
			{"trail_ruins", "trail ruins"},
			{"fortress", "nether fortress", "fortress"},
			{"bastion_remnant", "bastion", "bastion remnant"},
			{"end_city", "end city"},
			{"desert_pyramid", "desert pyramid", "desert temple"},
			{"jungle_pyramid", "jungle temple", "jungle pyramid"},
			{"igloo", "igloo"},
			{"swamp_hut", "swamp hut", "witch hut"},
			{"#minecraft:mineshaft", "mineshaft"},
			{"buried_treasure", "buried treasure"},
			{"pillager_outpost", "pillager outpost", "outpost"},
			{"ocean_ruin_cold", "ocean ruins", "ruins"},
			{"ruined_portal", "ruined portal"},
			{"nether_fossil", "nether fossil"}
	};

	private Translation locate(Words w) {
		boolean asking = w.containsPhrase("nearby") || w.containsPhrase("where is")
				|| w.containsPhrase("nearest") || w.containsPhrase("find") || w.containsPhrase("locate")
				|| w.containsPhrase("is there") || w.containsPhrase("any");
		if (!asking) {
			return null;
		}
		String best = null;
		int bestWords = 0;
		for (String[] row : STRUCTURES) {
			for (int i = 1; i < row.length; i++) {
				if (w.containsPhrase(row[i])) {
					int words = row[i].split(" ").length;
					if (words > bestWords) {
						best = row[0];
						bestWords = words;
					}
				}
			}
		}
		if (best == null) {
			for (String[] row : STRUCTURES) {
				for (int i = 1; i < row.length; i++) {
					int words = row[i].split(" ").length;
					if (words != 1) {
						continue;
					}
					for (int t = 0; t < w.size(); t++) {
						if (w.used[t]) {
							continue;
						}
						String token = w.token(t);
						if (token.length() >= 4 && nearWord(token, row[i])) {
							best = row[0];
							bestWords = words;
							break;
						}
					}
					if (best != null) {
						break;
					}
				}
				if (best != null) {
					break;
				}
			}
		}
		return best == null ? null : Translation.command("locate structure " + best);
	}

	private static boolean nearWord(String a, String b) {
		if (Math.abs(a.length() - b.length()) > 1) {
			return false;
		}
		if (a.length() != b.length()) {
			String longer = a.length() > b.length() ? a : b;
			String shorter = a.length() > b.length() ? b : a;
			for (int i = 0; i < longer.length(); i++) {
				if (longer.substring(0, i).concat(longer.substring(i + 1)).equals(shorter)) {
					return true;
				}
			}
			return false;
		}
		int diff = 0;
		for (int i = 0; i < a.length(); i++) {
			if (a.charAt(i) != b.charAt(i)) {
				diff++;
				if (diff > 1) {
					return false;
				}
			}
		}
		return diff == 1;
	}

	private Translation clientHint(Words w) {
		if (w.containsPhrase("third person") || w.containsPhrase("first person")
				|| w.containsPhrase("change view") || w.containsPhrase("camera")
				|| w.containsPhrase("perspective") || w.containsPhrase("change the view")) {
			return Translation.info(Msg.get("zhcmd.msg.view"));
		}
		if (w.containsPhrase("fullscreen") || w.containsPhrase("full screen")) {
			return Translation.info(Msg.get("zhcmd.msg.fullscreen"));
		}
		if ((w.containsPhrase("fly") || w.containsPhrase("flying"))
				&& !w.containsPhrase("wings") && !w.containsPhrase("elytra")
				&& !w.containsPhrase("let me fly") && !w.containsPhrase("earlier")) {
			return Translation.info(Msg.get("zhcmd.msg.fly"));
		}
		return null;
	}

	private Translation dimension(Words w) {
		boolean move = w.containsPhrase("go to") || w.containsPhrase("take me to")
				|| w.containsPhrase("teleport me to") || w.containsPhrase("teleport me to")
				|| w.containsPhrase("enter") || w.containsPhrase("travel to")
				|| w.containsPhrase("send me to") || w.containsPhrase("bring me to")
				|| w.containsPhrase("back to") || w.containsPhrase("get me to");
		if (!move) {
			return null;
		}
		if (w.containsPhrase("the end") || w.containsPhrase("end dimension")) {
			return Translation.command("execute in minecraft:the_end run tp @s 0 100 0");
		}
		if (w.containsPhrase("nether") || w.containsPhrase("hell")) {
			return Translation.command("execute in minecraft:the_nether run tp @s 0 64 0");
		}
		if (w.containsPhrase("overworld") || w.containsPhrase("surface")) {
			return Translation.command("execute in minecraft:overworld run tp @s 0 100 0");
		}
		return null;
	}

	private static final String[][] ENTITY_ALIASES = {
			{"zombified_piglin", "zombified pigman", "zombie pigman", "pigman", "zombie pig"},
			{"magma_cube", "lava slime"},
			{"slime", "slime"},
			{"mooshroom", "mushroom cow"},
			{"cave_spider", "cave spider"},
			{"elder_guardian", "elder guardian"},
			{"wither_skeleton", "wither skeleton"},
			{"snow_golem", "snow golem", "snowman"},
			{"iron_golem", "iron golem"},
			{"trader_llama", "trader llama"},
			{"wandering_trader", "wandering trader"},
			{"pillager", "pillager"},
			{"vindicator", "vindicator"},
			{"evoker", "evoker"},
			{"ravager", "ravager"},
			{"phantom", "phantom"},
			{"shulker", "shulker"},
			{"drowned", "drowned"},
			{"husk", "husk"},
			{"stray", "stray"},
			{"blaze", "blaze"},
			{"ghast", "ghast"},
			{"guardian", "guardian"},
			{"silverfish", "silverfish"},
			{"endermite", "endermite"},
			{"hoglin", "hoglin"},
			{"zoglin", "zoglin"},
			{"piglin", "piglin"},
			{"axolotl", "axolotl"},
			{"goat", "goat"},
			{"frog", "frog"},
			{"allay", "allay"},
			{"warden", "warden"},
			{"breeze", "breeze"},
			{"bogged", "bogged"},
			{"armadillo", "armadillo"},
			{"creaking", "creaking"}
	};

	private Translation equipmentSet(Words w) {
		String lower = w.lower;
		if (lower.contains("kill") || lower.contains("slay") || lower.contains("wipe") || lower.contains("rid of")
				|| lower.contains("command block") || lower.contains("chest of") || lower.contains("chests of")
				|| lower.contains("box of") || lower.contains("boxes of")) {
			return null;
		}
		String material = null;
		for (String[] row : ARMOR_MATERIALS) {
			for (int i = 1; i < row.length; i++) {
				if (w.containsPhrase(row[i] + " armor") || w.containsPhrase(row[i] + " armour")
						|| w.containsPhrase(row[i] + " gear") || w.containsPhrase(row[i] + " kit")
						|| w.containsPhrase(row[i] + " equipment")) {
					material = row[0];
					break;
				}
			}
			if (material != null) {
				break;
			}
		}
		boolean armor = false;
		for (String word : ARMOR_WORDS) {
			if (w.containsPhrase(word)) {
				armor = true;
				break;
			}
		}
		boolean setWord = false;
		for (String word : SET_WORDS) {
			if (w.containsPhrase(word + " set") || w.containsPhrase(word)) {
				setWord = true;
				break;
			}
		}
		if (material == null && (setWord || armor)) {
			for (String[] row : ARMOR_MATERIALS) {
				boolean hit = false;
				for (int i = 1; i < row.length; i++) {
					if (w.containsPhrase(row[i])) {
						hit = true;
						break;
					}
				}
				if (hit) {
					material = row[0];
					break;
				}
			}
		}
		if (material == null) {
			if (!setWord || !armor) {
				return null;
			}
		} else if (!setWord && !armor) {
			boolean bare = true;
			for (int i = 0; i < w.size(); i++) {
				if (w.used[i]) {
					continue;
				}
				String token = w.token(i);
				if (!isFiller(token) && !token.equals("some") && !token.equals("a") && !token.equals("an")
						&& !token.equals("the") && !token.equals("please") && !token.equals("i")
						&& !token.equals("want") && !token.equals("need") && !token.equals("give")
						&& !token.equals("me") && !token.equals("get")) {
					bare = false;
					break;
				}
			}
			if (!bare) {
				return null;
			}
		}
		if (material != null) {
			boolean covered = true;
			for (String piece : new String[]{"armor", "armour", "gear", "kit", "equipment", "set", "helmet",
					"chestplate", "leggings", "boots", "sword"}) {
				if (w.containsPhrase(piece) && !piece.equals("armor") && !piece.equals("armour")
						&& !piece.equals("gear") && !piece.equals("kit") && !piece.equals("equipment")
						&& !piece.equals("set")) {
					covered = false;
					break;
				}
			}
			if (!covered) {
				return null;
			}
		}
		if (material == null) {
			material = "iron";
		}
		boolean preset = w.containsPhrase("32k") || w.containsPhrase("max") || w.containsPhrase("maxed");
		boolean enchanted = preset || w.containsPhrase("enchant") || w.containsPhrase("enchanted")
				|| w.containsPhrase("op");
		String who = target(w, "@s");
		List<String> commands = new ArrayList<>();
		List<String> pieces = new ArrayList<>();
		pieces.add(material + "_helmet");
		pieces.add(material + "_chestplate");
		pieces.add(material + "_leggings");
		pieces.add(material + "_boots");
		if (w.containsPhrase("gear") || w.containsPhrase("kit") || w.containsPhrase("equipment")
				|| w.containsPhrase("everything")) {
			pieces.add(material + "_sword");
			pieces.add(material + "_pickaxe");
		}
		for (String piece : pieces) {
			List<Ench> enchants = enchanted ? defaultEnchants(piece, true) : List.of();
			commands.add(giveCommand(who, piece, enchants, preset, 1, new Extras(null, null, null)));
		}
		return Translation.commands(commands);
	}

	private boolean looksLikeEffect(Words w) {
		if (effectAlias(w) != null) {
			return true;
		}
		for (String phrase : new String[]{"fire resistance", "water breathing", "jump boost", "night vision",
				"instant health", "slow falling", "conduit power", "dolphins grace"}) {
			if (w.containsPhrase(phrase)) {
				return true;
			}
		}
		return false;
	}

	private Translation itemRequest(Words w, Predicate<String> itemExists) {
		maskBoxUnit(w);
		if (looksLikeEffect(w)) {
			return null;
		}
		boolean summoning = w.containsPhrase("summon") || w.containsPhrase("spawn");
		long forced = w.forcedCount;
		boolean[] snapshot = w.used.clone();
		String command = takeCommand(w);
		String lore = takeLore(w);
		String name = summoning ? null : takeName(w);
		boolean extras = command != null || lore != null || name != null;

		Match item = findItem(w, true);
		if (item == null) {
			if (!extras && !hasGiveIntent(w)) {
				System.arraycopy(snapshot, 0, w.used, 0, snapshot.length);
				w.forcedCount = forced;
				return null;
			}
			item = findItem(w, false);
			if (item == null) {
				System.arraycopy(snapshot, 0, w.used, 0, snapshot.length);
				w.forcedCount = forced;
				return null;
			}
		}
		if (!extras && !hasGiveIntent(w) && !(item.count() > 1) && !hasEnchantWord(w)) {
			int unused = 0;
			for (int i = 0; i < w.size(); i++) {
				if (!w.used[i]) {
					unused++;
				}
			}
			if (unused > 3) {
				System.arraycopy(snapshot, 0, w.used, 0, snapshot.length);
				w.forcedCount = forced;
				return null;
			}
		}
		if (command == null && item.id().contains("command_block")) {
			command = commandTail(w);
			if (command == null) {
				command = selfTranslate(w, itemExists);
			}
			extras = extras || command != null;
			if (command == null) {
				return null;
			}
		}
		boolean preset = take32k(w) || wantsMax(w);
		boolean lots = wantsAll(w);
		boolean explicit = !rejectEnchant(w) && (preset || lots || w.containsPhrase("enchanted")
				|| w.containsPhrase("enchant") || w.containsPhrase("enchantment")
				|| w.containsPhrase("enchantments"));
		List<Ench> enchants = enchantments(w, explicit);
		if (explicit && !preset && enchants.isEmpty()) {
			enchants = defaultEnchants(item.id(), lots);
			if (enchants.isEmpty()) {
				return Translation.fail(Msg.get("zhcmd.msg.ask_enchant"));
			}
		}
		long count = count(w);
		String who = target(w, "@s");
		Extras extra = new Extras(name, lore,
				command != null && item.id().contains("command_block") ? command : null);
		return giveResult(who, item.id(), enchants, preset, count, extra);
	}

	private Translation bareItem(Words w, Predicate<String> itemExists) {
		if (hasGiveIntent(w)) {
			return null;
		}
		int before = countUsed(w);
		Match item = findItem(w, false);
		if (item == null) {
			return null;
		}
		long count = count(w);
		int rest = 0;
		for (int i = 0; i < w.size(); i++) {
			if (!w.used[i]) {
				rest++;
			}
		}
		if (rest > 2 && count <= 1) {
			return null;
		}
		return Translation.command("give " + target(w, "@s") + " " + item.id() + " " + count);
	}

	private static int countUsed(Words w) {
		int used = 0;
		for (boolean b : w.used) {
			if (b) {
				used++;
			}
		}
		return used;
	}

	private boolean hasEnchantWord(Words w) {
		for (Entry entry : byName.getOrDefault(NameIndex.Category.ENCHANTMENT, List.of())) {
			if (entry.words() > 3) {
				continue;
			}
			for (int i = 0; i + entry.words() <= w.size(); i++) {
				if (!w.free(i, entry.words())) {
					continue;
				}
				if (phraseEquals(w, i, entry.words(), entry.name())) {
					return true;
				}
			}
		}
		return w.containsPhrase("enchant") || w.containsPhrase("enchanted");
	}

	private boolean hasGiveIntent(Words w) {
		for (String word : GIVE_WORDS) {
			if (w.containsPhrase(word)) {
				return true;
			}
		}
		return w.containsPhrase("do you have") || w.containsPhrase("can i have")
				|| w.containsPhrase("rest of") || w.containsPhrase("im out of")
				|| w.containsPhrase("i dont have") || w.containsPhrase("i have no")
				|| w.containsPhrase("there isnt") || w.containsPhrase("theres no")
				|| w.containsPhrase("ran out of");
	}

	private record Match(String id, int from, int count) {
	}

	private Match findItem(Words w, boolean exactOnly) {
		Match descriptor = descriptorMatch(w);
		if (descriptor != null) {
			return descriptor;
		}
		Match known = longestItem(w, NameIndex.Category.ITEM);
		Match block = longestItem(w, NameIndex.Category.BLOCK);
		Match best = longer(known, block);
		if (best != null) {
			w.mark(best.from(), best.count());
			return best;
		}
		Match alias = aliasMatch(w);
		if (alias != null) {
			w.mark(alias.from(), alias.count());
			return alias;
		}
		if (exactOnly) {
			return null;
		}
		Match fuzzy = fuzzyItem(w);
		if (fuzzy != null) {
			w.mark(fuzzy.from(), fuzzy.count());
		}
		return fuzzy;
	}

	private static Match longer(Match a, Match b) {
		if (a == null) {
			return b;
		}
		if (b == null) {
			return a;
		}
		return b.count() > a.count() ? b : a;
	}

	private Match longestItem(Words w, NameIndex.Category category) {
		List<Entry> list = byName.get(category);
		if (list == null) {
			return null;
		}
		for (Entry entry : list) {
			if (entry.words() > 6 || entry.words() > w.size()) {
				continue;
			}
			for (int i = 0; i + entry.words() <= w.size(); i++) {
				if (!w.free(i, entry.words())) {
					continue;
				}
				if (phraseEquals(w, i, entry.words(), entry.name())) {
					return new Match(entry.id(), i, entry.words());
				}
			}
		}
		return null;
	}

	private static boolean phraseEquals(Words w, int from, int count, String name) {
		List<String> parts = splitPhrase(name);
		for (int j = 0; j < parts.size(); j++) {
			String token = w.token(from + j);
			String word = parts.get(j);
			if (token.equals(word)) {
				continue;
			}
			if (j == parts.size() - 1 && matchesToken(token, word)) {
				continue;
			}
			return false;
		}
		return true;
	}

	private Match descriptorMatch(Words w) {
		Match best = null;
		for (String[] row : DESCRIPTORS) {
			for (int i = 1; i < row.length; i++) {
				int from = w.indexOfPhrase(row[i]);
				if (from < 0) {
					continue;
				}
				int count = row[i].split(" ").length;
				if (best == null || count > best.count()) {
					best = new Match(row[0], from, count);
				}
			}
		}
		if (best != null) {
			w.mark(best.from(), best.count());
		}
		return best;
	}

	private Match aliasMatch(Words w) {
		for (NameIndex.Category category : new NameIndex.Category[]{NameIndex.Category.ITEM,
				NameIndex.Category.BLOCK}) {
			Match found = longestItem(w, category);
			if (found != null) {
				return found;
			}
		}
		return null;
	}

	private Match fuzzyItem(Words w) {
		String leftover = leftovers(w);
		if (leftover.length() < 3) {
			return null;
		}
		String candidate = null;
		int best = 0;
		int bestFrom = -1;
		for (NameIndex.Category category : new NameIndex.Category[]{NameIndex.Category.ITEM,
				NameIndex.Category.BLOCK}) {
			for (Entry entry : byName.getOrDefault(category, List.of())) {
				if (entry.words() > 3) {
					continue;
				}
				int score = partialScore(entry.name(), leftover);
				if (score > best) {
					best = score;
					candidate = entry.id();
					bestFrom = entry.words();
				}
			}
		}
		if (candidate == null || best < 60) {
			return null;
		}
		return new Match(candidate, 0, Math.max(1, bestFrom));
	}

	private static int partialScore(String name, String text) {
		if (text.contains(name)) {
			return 100;
		}
		int hit = 0;
		for (String part : name.split(" ")) {
			if (part.length() >= 3 && text.contains(part)) {
				hit++;
			}
		}
		return hit == 0 ? 0 : 40 + hit;
	}

	private static String leftovers(Words w) {
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < w.size(); i++) {
			if (!w.used[i] && !isStopWord(w.token(i))) {
				sb.append(' ').append(w.token(i));
			}
		}
		return sb.toString().trim();
	}

	private static boolean isStopWord(String token) {
		for (String word : STOP_WORDS) {
			if (token.equals(word)) {
				return true;
			}
		}
		return false;
	}

	private record Extras(String name, String lore, String command) {
		static final Extras NONE = new Extras(null, null, null);
	}

	private record Ench(String id, int level) {
	}

	private String takeName(Words w) {
		for (String phrase : new String[]{"named", "called", "name it", "with the name", "with name",
				"name is", "rename to", "renamed", "nicknamed"}) {
			int from = w.indexOfPhrase(phrase);
			if (from < 0) {
				continue;
			}
			int start = from + phrase.split(" ").length;
			int end = start;
			while (end < w.size() && !w.used[end] && !isBoundary(w.token(end))) {
				end++;
			}
			if (end <= start) {
				w.mark(from, 1);
				continue;
			}
			String name = w.join(start, end - start);
			w.mark(from, end - from);
			if (!name.isEmpty()) {
				return name;
			}
		}
		return null;
	}

	private static boolean isBoundary(String token) {
		return switch (token) {
			case "with", "and", "that", "which", "to", "for", "in", "of", "on", "at", "give", "please" -> true;
			default -> false;
		};
	}

	private String takeLore(Words w) {
		for (String phrase : new String[]{"with lore", "lore is", "lore", "with description",
				"description is", "description", "with tag", "tag is", "with text", "text is",
				"described as", "with the lore", "that says", "which says", "that reads"}) {
			if ((phrase.equals("that says") || phrase.equals("which says") || phrase.equals("that reads"))
					&& w.containsPhrase("command block")) {
				continue;
			}
			int from = w.indexOfPhrase(phrase);
			if (from < 0) {
				continue;
			}
			int start = from + phrase.split(" ").length;
			int end = start;
			while (end < w.size() && !w.used[end] && !isBoundary(w.token(end))) {
				end++;
			}
			if (end <= start) {
				continue;
			}
			String lore = w.join(start, end - start);
			w.mark(from, end - from);
			if (!lore.isEmpty()) {
				return lore;
			}
		}
		return null;
	}

	private String takeCommand(Words w) {
		for (String phrase : new String[]{"with command", "with the command", "command is", "command:",
				"that runs", "running", "that executes", "executes", "with cmd", "cmd is"}) {
			int from = w.indexOfPhrase(phrase);
			if (from < 0) {
				continue;
			}
			int start = from + phrase.split(" ").length;
			int end = w.size();
			for (int i = start; i < w.size(); i++) {
				if (w.used[i]) {
					end = i;
					break;
				}
			}
			String command = w.join(start, end - start).trim();
			w.mark(from, end - from);
			if (!command.isEmpty()) {
				return command;
			}
		}
		return null;
	}

	private String commandTail(Words w) {
		for (String phrase : new String[]{"says", "say", "prints", "shows"}) {
			int from = w.indexOfPhrase(phrase);
			if (from < 0) {
				continue;
			}
			String text = w.join(from + 1, w.size() - from - 1).trim();
			if (text.isEmpty()) {
				continue;
			}
			w.mark(from, w.size() - from);
			if (text.startsWith("the message ") || text.startsWith("message ")) {
				text = text.substring(text.indexOf(' ') + 1);
			}
			return "say " + text;
		}
		for (String phrase : new String[]{"that kills", "that gives", "that clears", "that teleports",
				"that sets", "to kill", "to give", "that says", "which says", "that will say",
				"that tells", "that runs", "that does", "that makes"}) {
			int from = w.indexOfPhrase(phrase);
			if (from < 0) {
				continue;
			}
			Translation inner = translate(w.join(from, w.size() - from), id -> true);
			w.mark(from, w.size() - from);
			if (inner != null && inner.kind() == Translation.Kind.COMMAND) {
				return inner.command();
			}
		}
		return null;
	}

	private String selfTranslate(Words w, Predicate<String> itemExists) {
		String rest = leftovers(w);
		if (rest.split(" ").length < 2) {
			return null;
		}
		for (String verb : new String[]{"kill", "summon", "give", "tp", "teleport", "clear", "time",
				"weather", "difficulty", "xp", "effect", "enchant", "gamemode"}) {
			if (rest.startsWith(verb) || rest.contains(" " + verb + " ")) {
				Translation inner = translate(rest, itemExists);
				if (inner != null && inner.kind() == Translation.Kind.COMMAND) {
					return inner.command();
				}
				return null;
			}
		}
		return null;
	}

	private boolean take32k(Words w) {
		boolean found = false;
		for (String marker : new String[]{"32k", "32767"}) {
			int from;
			while ((from = w.indexOfPhrase(marker)) >= 0) {
				w.mark(from, 1);
				found = true;
			}
		}
		return found;
	}

	private static boolean wantsMax(Words w) {
		return w.containsPhrase("full enchants") || w.containsPhrase("max enchants")
				|| w.containsPhrase("maxed out") || w.containsPhrase("fully" ) && w.containsPhrase("enchant")
				|| w.containsPhrase("best enchants");
	}

	private static boolean wantsAll(Words w) {
		return w.containsPhrase("all enchants") || w.containsPhrase("every enchant")
				|| w.containsPhrase("lots of enchants") || w.containsPhrase("many enchants");
	}

	private static boolean rejectEnchant(Words w) {
		return w.containsPhrase("no enchants") || w.containsPhrase("without enchant")
				|| w.containsPhrase("not enchanted");
	}

	private List<Ench> enchantments(Words w, boolean loose) {
		Map<String, Ench> found = new LinkedHashMap<>();
		for (int guard = 0; guard < 12; guard++) {
			Match match = enchantMatch(w);
			if (match == null) {
				break;
			}
			String id = match.id();
			if (found.containsKey(id)) {
				break;
			}
			found.put(id, new Ench(id, enchantLevel(w, match)));
		}
		return new ArrayList<>(found.values());
	}

	private Match enchantMatch(Words w) {
		Match best = null;
		for (Entry entry : byName.getOrDefault(NameIndex.Category.ENCHANTMENT, List.of())) {
			if (entry.words() > 5) {
				continue;
			}
			for (int i = 0; i + entry.words() <= w.size(); i++) {
				if (!w.free(i, entry.words())) {
					continue;
				}
				if (phraseEquals(w, i, entry.words(), entry.name())) {
					best = new Match(entry.id(), i, entry.words());
					break;
				}
			}
			if (best != null) {
				break;
			}
		}
		if (best != null) {
			w.mark(best.from(), best.count());
		}
		return best;
	}

	private int enchantLevel(Words w, Match match) {
		if (w.containsPhrase("max") || w.containsPhrase("level 255")) {
			return MAX_ENCHANT_LEVEL;
		}
		int after = match.from() + match.count();
		if (after < w.size() && !w.used[after]) {
			double value = numberAt(w, after);
			if (!Double.isNaN(value)) {
				w.used[after] = true;
				return (int) clamp(Math.round(value), 1, MAX_ENCHANT_LEVEL);
			}
		}
		if (match.from() > 0 && !w.used[match.from() - 1]) {
			double value = numberAt(w, match.from() - 1);
			if (!Double.isNaN(value)) {
				w.used[match.from() - 1] = true;
				return (int) clamp(Math.round(value), 1, MAX_ENCHANT_LEVEL);
			}
		}
		return commonLevel(match.id());
	}

	private static int commonLevel(String id) {
		for (String[] row : COMMON_LEVELS) {
			if (row[0].equals(id)) {
				return Integer.parseInt(row[1]);
			}
		}
		return 1;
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

	private Translation summonWithTraits(Words w, Predicate<String> itemExists) {
		boolean verb = w.containsPhrase("summon") || w.containsPhrase("spawn") || w.containsPhrase("place")
				|| w.containsPhrase("create") || w.containsPhrase("gimme") || w.containsPhrase("give me")
				|| w.containsPhrase("hand me") || w.containsPhrase("i want") || w.containsPhrase("want a")
				|| w.containsPhrase("want an") || w.containsPhrase("get me");
		if (!verb) {
			return null;
		}
		if (w.containsPhrase("kill") || w.containsPhrase("clear")) {
			return null;
		}
		if (!hasTrait(w)) {
			return null;
		}
		Match entity = entityMatch(w);
		if (entity == null) {
			return null;
		}
		return summonCommand(w, entity);
	}

	private Translation summon(Words w, Predicate<String> itemExists) {
		Match entity = entityMatch(w);
		if (entity == null) {
			return null;
		}
		return summonCommand(w, entity);
	}

	private Match entityMatch(Words w) {
		Match best = null;
		for (Entry entry : byName.getOrDefault(NameIndex.Category.ENTITY, List.of())) {
			if (entry.words() > 3) {
				continue;
			}
			for (int i = 0; i + entry.words() <= w.size(); i++) {
				if (!w.free(i, entry.words())) {
					continue;
				}
				if (phraseEquals(w, i, entry.words(), entry.name())) {
					best = new Match(entry.id(), i, entry.words());
					break;
				}
			}
			if (best != null) {
				break;
			}
		}
		if (best == null) {
			for (String word : new String[]{"mob", "mobs", "monster", "monsters", "animal", "animals"}) {
				int from = w.indexOfPhrase(word);
				if (from >= 0) {
					best = new Match(word, from, 1);
					break;
				}
			}
		}
		if (best != null) {
			w.mark(best.from(), best.count());
		}
		return best;
	}

	private static final String[][] SUMMON_FLAGS = {
			{"NoAI:1b", "no ai", "without ai", "no a i", "stand still", "does not move"},
			{"Invulnerable:1b", "invincible", "invulnerable", "cannot die", "immortal", "no damage"},
			{"Glowing:1b", "glowing"},
			{"Silent:1b", "silent", "no sound", "quiet"},
			{"NoGravity:1b", "no gravity", "floating", "without gravity"},
			{"IsBaby:1b", "baby", "small"}
	};

	private record Trait(String attribute, String[] words, boolean health) {
	}

	private static final Trait[] SUMMON_ATTRIBUTES = {
			new Trait("max_health", new String[]{"health", "hp", "max health", "life"}, true),
			new Trait("attack_damage", new String[]{"attack damage", "attack", "damage", "strength"}, false),
			new Trait("armor", new String[]{"armor", "armour", "defense"}, false),
			new Trait("movement_speed", new String[]{"speed", "movement speed"}, false),
			new Trait("knockback_resistance", new String[]{"knockback resistance"}, false)
	};

	private boolean hasTrait(Words w) {
		for (String[] flag : SUMMON_FLAGS) {
			for (int i = 1; i < flag.length; i++) {
				if (w.indexOfPhrase(flag[i]) >= 0) {
					return true;
				}
			}
		}
		for (Trait trait : SUMMON_ATTRIBUTES) {
			for (String word : trait.words()) {
				if (w.indexOfPhrase(word) >= 0) {
					return true;
				}
			}
		}
		return false;
	}

	private Translation summonCommand(Words w, Match match) {
		List<String> tags = new ArrayList<>();
		String customName = takeName(w);
		if (customName != null) {
			tags.add("CustomName:'" + snbt(customName) + "'");
		}
		for (String[] flag : SUMMON_FLAGS) {
			for (int i = 1; i < flag.length; i++) {
				int from = w.indexOfPhrase(flag[i]);
				if (from >= 0) {
					w.mark(from, flag[i].split(" ").length);
					tags.add(flag[0]);
					break;
				}
			}
		}
		List<String> attributes = new ArrayList<>();
		Double health = null;
		for (Trait trait : SUMMON_ATTRIBUTES) {
			for (String word : trait.words()) {
				int from = w.indexOfPhrase(word);
				if (from < 0) {
					continue;
				}
				int at = from + word.split(" ").length;
				at = skipFiller(w, at);
				double value = numberAt(w, at);
				int valueAt = at;
				if (Double.isNaN(value) && trait.health()) {
					int back = from - 1;
					if (back >= 0 && !w.used[back]) {
						double before = numberAt(w, back);
						if (!Double.isNaN(before)) {
							value = before;
							valueAt = back;
						}
					}
					if (Double.isNaN(value) && from - 2 >= 0 && isFiller(w.token(from - 1))) {
						double before = numberAt(w, from - 2);
						if (!Double.isNaN(before)) {
							value = before;
							valueAt = from - 2;
						}
					}
				}
				if (Double.isNaN(value)) {
					continue;
				}
				w.mark(from, word.split(" ").length);
				w.used[valueAt] = true;
				double base = clampDouble(value, 0, 1024);
				attributes.add("{id:\"minecraft:" + trait.attribute() + "\",base:" + decimal(base) + "}");
				if (trait.health()) {
					health = base;
				}
				break;
			}
		}
		if (health != null) {
			tags.add("Health:" + decimal(health) + "f");
		}
		String entityName = summonName(w);
		if (entityName != null) {
			tags.add("CustomName:'" + entityName + "'");
		}
		String coords = coords(w);
		long amount = summonCount(w);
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
		if (amount > 1) {
			List<String> batch = new ArrayList<>();
			for (long i = 0; i < Math.min(amount, 64); i++) {
				batch.add(command.toString());
			}
			return Translation.commands(batch);
		}
		return Translation.command(command.toString());
	}

	private String summonName(Words w) {
		for (int t = 0; t < w.size(); t++) {
			if (w.used[t]) {
				continue;
			}
			String token = w.token(t);
			for (String prefix : new String[]{"named", "called"}) {
				if (token.startsWith(prefix) && token.length() > prefix.length()) {
					w.used[t] = true;
					return token.substring(prefix.length());
				}
			}
		}
		int at = -1;
		int words = 0;
		for (String key : new String[]{"named", "called", "name is", "with the name"}) {
			int from = w.indexOfPhrase(key);
			if (from >= 0) {
				at = from + key.split(" ").length;
				words = key.split(" ").length;
				break;
			}
		}
		if (at < 0) {
			return null;
		}
		StringBuilder sb = new StringBuilder();
		int i = at;
		while (i < w.size() && !w.used[i]) {
			String token = w.token(i);
			if (token.equals("with") || token.equals("that") || token.equals("which") || token.equals("and")) {
				break;
			}
			if (sb.length() > 0) {
				sb.append(' ');
			}
			sb.append(token);
			w.used[i] = true;
			i++;
		}
		if (i == at) {
			return null;
		}
		if (words > 0) {
			w.mark(at - words, words);
		}
		return sb.toString();
	}

	private static boolean isFiller(String token) {
		return token.equals("of") || token.equals("with") || token.equals("to") || token.equals("at")
				|| token.equals("about") || token.equals("around");
	}

	private static int skipFiller(Words w, int index) {
		int at = index;
		while (at < w.size() && !w.used[at] && (w.token(at).equals("of") || w.token(at).equals("with")
				|| w.token(at).equals("to") || w.token(at).equals("at"))) {
			at++;
		}
		return at;
	}

	private long summonCount(Words w) {
		if (w.containsPhrase("a group of") || w.containsPhrase("a bunch of") || w.containsPhrase("swarm")) {
			return 5;
		}
		for (int i = 0; i < w.size(); i++) {
			if (w.used[i]) {
				continue;
			}
			double value = numberAt(w, i);
			if (!Double.isNaN(value) && value >= 1 && value <= 64) {
				boolean nextIsEntity = false;
				if (i + 1 < w.size()) {
					int index = i + 1;
					for (Entry entry : byName.getOrDefault(NameIndex.Category.ENTITY, List.of())) {
						if (entry.words() == 1 && phraseEquals(w, index, 1, entry.name())) {
							nextIsEntity = true;
							break;
						}
					}
				}
				if (nextIsEntity || i + 2 < w.size()) {
					w.used[i] = true;
					return (long) value;
				}
			}
		}
		return 1;
	}

	private Translation addLevels(Words w) {
		if (w.containsPhrase("enchant") || w.containsPhrase("enchantment")) {
			return null;
		}
		boolean levels = w.containsPhrase("level") || w.containsPhrase("levels");
		if (!levels) {
			return null;
		}
		for (int i = 0; i < w.size(); i++) {
			if (w.used[i]) {
				continue;
			}
			double value = numberAt(w, i);
			if (!Double.isNaN(value) && value > 0) {
				w.used[i] = true;
				return Translation.command("xp add " + target(w, "@s") + " " + Math.round(value) + " levels");
			}
		}
		return null;
	}

	private Translation intent(Words w, Predicate<String> itemExists) {
		if (w.containsPhrase("seed")) {
			return Translation.command("seed");
		}
		Translation gamerule = gamerule(w);
		if (gamerule != null) {
			return gamerule;
		}
		Translation clearInv = clearInventory(w);
		if (clearInv != null) {
			return clearInv;
		}
		Translation difficulty = difficulty(w);
		if (difficulty != null) {
			return difficulty;
		}
		Translation weather = weather(w);
		if (weather != null) {
			return weather;
		}
		Translation time = time(w);
		if (time != null) {
			return time;
		}
		Translation gamemode = gamemode(w);
		if (gamemode != null) {
			return gamemode;
		}
		Translation spawnpoint = spawnpoint(w);
		if (spawnpoint != null) {
			return spawnpoint;
		}
		Translation effect = effect(w);
		if (effect != null) {
			return effect;
		}
		Translation enchant = enchant(w);
		if (enchant != null) {
			return enchant;
		}
		Translation spread = spread(w);
		if (spread != null) {
			return spread;
		}
		Translation tp = teleport(w);
		if (tp != null) {
			return tp;
		}
		Translation kill = kill(w);
		if (kill != null) {
			return kill;
		}
		Translation summon = summon(w, itemExists);
		if (summon != null) {
			return summon;
		}
		Translation xp = experience(w);
		if (xp != null) {
			return xp;
		}
		Translation heal = heal(w);
		if (heal != null) {
			return heal;
		}
		Translation feed = feed(w);
		if (feed != null) {
			return feed;
		}
		return spread(w);
	}

	private Translation clearInventory(Words w) {
		boolean clear = w.containsPhrase("clear") || w.containsPhrase("empty") || w.containsPhrase("wipe")
				|| w.containsPhrase("delete");
		if (!clear) {
			return null;
		}
		boolean inventory = w.containsPhrase("inventory") || w.containsPhrase("items")
				|| w.containsPhrase("stuff") || w.containsPhrase("backpack");
		boolean effects = w.containsPhrase("effect") || w.containsPhrase("effects")
				|| w.containsPhrase("potion effects");
		if (effects && !inventory) {
			return Translation.command("effect clear " + target(w, "@s"));
		}
		if (!inventory) {
			return null;
		}
		String who = explicitTarget(w);
		return Translation.command(who == null ? "clear" : "clear " + who);
	}

	private Translation gamerule(Words w) {
		String id = null;
		int bestLength = 0;
		for (String[] row : GAMERULES) {
			for (int i = 1; i < row.length; i++) {
				if (row[i].length() > bestLength && w.containsPhrase(row[i])) {
					id = row[0];
					bestLength = row[i].length();
				}
			}
		}
		if (id == null) {
			return null;
		}
		boolean off = containsAny(w.lower, new String[]{"off", "disable", "stop", "dont", "don't", "false",
				"no ", "turn it off"});
		boolean on = containsAny(w.lower, new String[]{"on ", "enable", "allow", "true", "turn on"});
		boolean value = on || !off;
		return Translation.command("gamerule " + id + " " + value);
	}

	private Translation difficulty(Words w) {
		String level = null;
		if (w.containsPhrase("peaceful")) {
			level = "peaceful";
		} else if (w.containsPhrase("easy")) {
			level = "easy";
		} else if (w.containsPhrase("normal")) {
			level = "normal";
		} else if (w.containsPhrase("hard")) {
			level = "hard";
		}
		if (level == null) {
			if (w.containsPhrase("difficulty")
					&& (w.containsPhrase("what") || w.containsPhrase("which") || w.containsPhrase("whats"))) {
				return Translation.command("difficulty");
			}
			return null;
		}
		boolean intent = w.containsPhrase("difficulty") || w.containsPhrase("set")
				|| w.containsPhrase("mode") || w.containsPhrase("make it");
		return intent ? Translation.command("difficulty " + level) : null;
	}

	private Translation weather(Words w) {
		String type = null;
		if (w.containsPhrase("thunder") || w.containsPhrase("storm") || w.containsPhrase("lightning")) {
			type = "thunder";
		} else if (w.containsPhrase("rain") || w.containsPhrase("raining") || w.containsPhrase("snow")) {
			type = w.containsPhrase("stop") || w.containsPhrase("no more") ? "clear" : "rain";
		} else if (w.containsPhrase("clear") || w.containsPhrase("sunny") || w.containsPhrase("sunshine")) {
			type = "clear";
		}
		if (type == null) {
			return null;
		}
		boolean intent = w.containsPhrase("weather") || w.containsPhrase("make it")
				|| w.containsPhrase("set") || w.containsPhrase("stop") || w.containsPhrase("start")
				|| w.containsPhrase("let it") || w.containsPhrase("i want it")
				|| w.containsPhrase("i want the weather to") || w.containsPhrase("starts");
		if (!intent) {
			return null;
		}
		return Translation.command("weather " + type);
	}

	private Translation time(Words w) {
		boolean add = w.containsPhrase("add") || w.containsPhrase("advance") || w.containsPhrase("skip");
		String value = null;
		if (w.containsPhrase("noon")) {
			value = "6000";
		} else if (w.containsPhrase("midnight")) {
			value = "18000";
		} else if (w.containsPhrase("sunrise") || w.containsPhrase("morning")) {
			value = "23000";
		} else if (w.containsPhrase("sunset") || w.containsPhrase("evening") || w.containsPhrase("dusk")) {
			value = "12000";
		} else if (w.containsPhrase("day") || w.containsPhrase("daytime")) {
			value = "1000";
		} else if (w.containsPhrase("night")) {
			value = "13000";
		}
		boolean intent = w.containsPhrase("time") || w.containsPhrase("make it") || w.containsPhrase("set it")
				|| w.containsPhrase("turn it") || w.containsPhrase("change it")
				|| w.containsPhrase("let it be") || w.containsPhrase("i want it")
				|| w.containsPhrase("i want the time to");
		if (value != null && intent) {
			return Translation.command("time set " + value);
		}
		if (add && intent) {
			for (int i = 0; i < w.size(); i++) {
				if (w.used[i]) {
					continue;
				}
				double number = numberAt(w, i);
				if (!Double.isNaN(number)) {
					w.used[i] = true;
					return Translation.command("time add " + Math.max(1, Math.round(number)));
				}
			}
			return Translation.fail(Msg.get("zhcmd.msg.ask_time_add"));
		}
		if (intent && value == null) {
			for (int i = 0; i < w.size(); i++) {
				if (w.used[i]) {
					continue;
				}
				double number = numberAt(w, i);
				if (!Double.isNaN(number)) {
					w.used[i] = true;
					return Translation.command("time set " + Math.max(0, Math.round(number)));
				}
			}
		}
		return null;
	}

	private Translation gamemode(Words w) {
		String mode = null;
		if (w.containsPhrase("creative")) {
			mode = "creative";
		} else if (w.containsPhrase("survival")) {
			mode = "survival";
		} else if (w.containsPhrase("adventure")) {
			mode = "adventure";
		} else if (w.containsPhrase("spectator")) {
			mode = "spectator";
		}
		if (mode == null) {
			return null;
		}
		boolean intent = w.containsPhrase("gamemode") || w.containsPhrase("game mode")
				|| w.containsPhrase("mode") || w.containsPhrase("switch") || w.containsPhrase("set")
				|| w.containsPhrase("go") || w.containsPhrase("put me") || w.containsPhrase("make me")
				|| w.containsPhrase("let me") || w.containsPhrase("i want to be")
				|| w.containsPhrase("change to");
		if (!intent && w.size() <= 2) {
			intent = true;
		}
		if (!intent) {
			return null;
		}
		String who = explicitTarget(w);
		return Translation.command("gamemode " + mode + " " + (who == null ? "@s" : who));
	}

	private Translation spawnpoint(Words w) {
		boolean intent = w.containsPhrase("spawnpoint") || w.containsPhrase("spawn point")
				|| w.containsPhrase("respawn point") || w.containsPhrase("my spawn")
				|| w.containsPhrase("set spawn") || w.containsPhrase("set my spawn")
				|| w.containsPhrase("respawn here");
		if (!intent) {
			return null;
		}
		String coords = coords(w);
		String who = explicitTarget(w);
		StringBuilder command = new StringBuilder("spawnpoint");
		if (who != null) {
			command.append(' ').append(who);
		}
		if (coords != null) {
			command.append(' ').append(coords);
		}
		return Translation.command(command.toString());
	}

	private static final String[][] EFFECT_ALIASES = {
			{"resistance", "invincible", "invulnerable", "god mode", "cant die", "can't die", "immortal"},
			{"invisibility", "invisible", "see through"},
			{"night_vision", "see in the dark", "see in darkness", "night sight"},
			{"regeneration", "regen", "heal over time"},
			{"fire_resistance", "fire proof", "lava proof", "fire proofing"},
			{"water_breathing", "breathe underwater", "breath underwater"},
			{"jump_boost", "jump high", "higher jump"},
			{"speed", "faster", "run fast", "move fast", "be fast", "fast"},
			{"strength", "hit harder", "more damage", "stronger", "one punch"},
			{"absorption", "extra hearts"},
			{"haste", "mine faster", "dig faster"},
			{"slow_falling", "float down", "fall slowly"},
			{"saturation", "not hungry", "no hunger"}
	};

	private Match effectAlias(Words w) {
		Match best = null;
		for (String[] row : EFFECT_ALIASES) {
			for (int i = 1; i < row.length; i++) {
				int words = row[i].split(" ").length;
				if (best != null && words <= best.count()) {
					continue;
				}
				for (int at = 0; at + words <= w.size(); at++) {
					if (!w.free(at, words)) {
						continue;
					}
					if (phraseEquals(w, at, words, row[i])) {
						best = new Match(row[0], at, words);
						break;
					}
				}
			}
		}
		return best;
	}

	private Translation effect(Words w) {
		Match match = effectAlias(w);
		if (match == null) {
			for (Entry entry : byName.getOrDefault(NameIndex.Category.EFFECT, List.of())) {
				if (entry.words() > 4) {
					continue;
				}
				for (int i = 0; i + entry.words() <= w.size(); i++) {
					if (!w.free(i, entry.words())) {
						continue;
					}
					if (phraseEquals(w, i, entry.words(), entry.name())) {
						match = new Match(entry.id(), i, entry.words());
						break;
					}
				}
				if (match != null) {
					break;
				}
			}
		}
		boolean mentions = w.containsPhrase("effect") || w.containsPhrase("potion") || w.containsPhrase("buff");
		if (match == null) {
			if (mentions && (w.containsPhrase("clear") || w.containsPhrase("remove"))) {
				return Translation.command("effect clear " + target(w, "@s"));
			}
			return null;
		}
		w.mark(match.from(), match.count());
		if (w.containsPhrase("clear") || w.containsPhrase("remove") || w.containsPhrase("take off")) {
			return Translation.command("effect clear " + target(w, "@s"));
		}
		int duration = 30;
		int amplifier = 0;
		if (w.containsPhrase("infinite") || w.containsPhrase("forever") || w.containsPhrase("permanent")
				|| w.containsPhrase("permanently") || w.containsPhrase("for good")) {
			duration = 999999;
		}
		for (int i = match.from() + match.count(); i < w.size(); i++) {
			if (w.used[i]) {
				continue;
			}
			double number = numberAt(w, i);
			if (Double.isNaN(number)) {
				continue;
			}
			String unit = i + 1 < w.size() ? w.token(i + 1) : "";
			if (unit.startsWith("second") || unit.equals("sec") || unit.equals("s")) {
				duration = (int) clamp(Math.round(number), 1, 1_000_000);
				w.used[i] = true;
				w.used[i + 1] = true;
				break;
			}
			if (unit.startsWith("minute") || unit.equals("min")) {
				duration = (int) clamp(Math.round(number * 60), 1, 1_000_000);
				w.used[i] = true;
				w.used[i + 1] = true;
				break;
			}
			if (number <= 255 && number == Math.rint(number)) {
				amplifier = (int) clamp(Math.round(number) - 1, 0, 255);
				w.used[i] = true;
				break;
			}
		}
		return Translation.command("effect give " + target(w, "@s") + " " + match.id() + " " + duration
				+ " " + amplifier);
	}

	private Translation enchant(Words w) {
		boolean intent = w.containsPhrase("enchant") || w.containsPhrase("enchantment");
		Match match = null;
		for (Entry entry : byName.getOrDefault(NameIndex.Category.ENCHANTMENT, List.of())) {
			if (entry.words() > 5) {
				continue;
			}
			for (int i = 0; i + entry.words() <= w.size(); i++) {
				if (!w.free(i, entry.words())) {
					continue;
				}
				if (phraseEquals(w, i, entry.words(), entry.name())) {
					match = new Match(entry.id(), i, entry.words());
					break;
				}
			}
			if (match != null) {
				break;
			}
		}
		if (match == null || !intent) {
			return null;
		}
		w.mark(match.from(), match.count());
		int level = 1;
		for (int i = match.from() + match.count(); i < w.size(); i++) {
			if (w.used[i]) {
				continue;
			}
			double number = numberAt(w, i);
			if (!Double.isNaN(number)) {
				level = (int) clamp(Math.round(number), 1, 255);
				w.used[i] = true;
				break;
			}
		}
		return Translation.command("enchant " + target(w, "@s") + " " + match.id() + " " + level);
	}

	private Translation teleport(Words w) {
		boolean move = w.containsPhrase("tp") || w.containsPhrase("teleport") || w.containsPhrase("move")
				|| w.containsPhrase("bring") || w.containsPhrase("send") || w.containsPhrase("come")
				|| w.containsPhrase("go to") || w.containsPhrase("take me") || w.containsPhrase("beam")
				|| w.containsPhrase("warp") || w.containsPhrase("put me") || w.containsPhrase("get me");
		if (!move) {
			return null;
		}
		if (dimension(w) != null) {
			return null;
		}
		String coords = coords(w);
		int to = w.indexOfPhrase("to");
		String mover;
		String dest;
		if (to > 0) {
			mover = side(w.join(0, to));
			dest = side(w.join(to + 1, w.size() - to - 1));
		} else if (to == 0) {
			mover = null;
			dest = side(w.join(1, w.size() - 1));
		} else {
			mover = side(w.join(0, w.size()));
			dest = null;
		}
		if ("@s".equals(mover)) {
			mover = null;
		}
		if (coords != null) {
			return Translation.command("teleport " + (mover == null ? "@s" : mover) + " " + coords);
		}
		if (w.containsPhrase("here")) {
			if (mover != null && !"@s".equals(mover)) {
				return Translation.command("teleport " + mover + " @s");
			}
			return Translation.command("teleport @s @s");
		}
		if (dest != null && !"@s".equals(dest)) {
			if (mover != null) {
				return Translation.command("teleport " + mover + " " + dest);
			}
			return Translation.command("teleport @s " + dest);
		}
		if (dest != null) {
			if (mover != null) {
				return Translation.command("teleport " + mover + " @s");
			}
			return Translation.fail(Msg.get("zhcmd.msg.ask_tp"));
		}
		if (mover != null) {
			return Translation.command("teleport @s " + mover);
		}
		return Translation.fail(Msg.get("zhcmd.msg.ask_tp"));
	}

	private Translation kill(Words w) {
		boolean kill = w.containsPhrase("kill") || w.containsPhrase("slay") || w.containsPhrase("destroy")
				|| w.containsPhrase("murder") || w.containsPhrase("kill off") || w.containsPhrase("get rid of")
				|| w.containsPhrase("wipe out") || w.containsPhrase("delete") || w.containsPhrase("remove all")
				|| w.containsPhrase("clean up");
		boolean passive = w.containsPhrase("dont kill me") || w.containsPhrase("do not kill me")
				|| w.containsPhrase("don't kill me") || w.containsPhrase("i dont want to die")
				|| w.containsPhrase("i dont want to be killed");
		if (passive) {
			return Translation.info(Msg.get("zhcmd.msg.protect"));
		}
		if (!kill) {
			return null;
		}
		if (w.containsPhrase("myself") || w.containsPhrase("me") && w.containsPhrase("suicide")) {
			return Translation.command("kill @s");
		}
		if (w.containsPhrase("items") || w.containsPhrase("item drops") || w.containsPhrase("dropped items")
				|| w.containsPhrase("drops") || w.containsPhrase("dropped") || w.containsPhrase("on the ground")
				|| w.containsPhrase("on the floor") || w.containsPhrase("loot")) {
			return Translation.command("kill @e[type=item]");
		}
		if (w.containsPhrase("everything") || w.containsPhrase("all of them") || w.containsPhrase("all of these")) {
			return Translation.command("kill @e[type=!player,type=!item,distance=..30]");
		}
		if (w.containsPhrase("all mobs") || w.containsPhrase("all monsters") || w.containsPhrase("mobs nearby")
				|| w.containsPhrase("monsters nearby") || w.containsPhrase("all the mobs")
				|| w.containsPhrase("mobs") || w.containsPhrase("monsters")) {
			return Translation.command("kill @e[type=!player,type=!item,distance=..30]");
		}
		Match entity = entityMatch(w);
		if (entity != null && !"mob".equals(entity.id()) && !"monster".equals(entity.id())) {
			return Translation.command("kill @e[type=" + entity.id() + ",distance=..30]");
		}
		if (entity != null || w.containsPhrase("mobs") || w.containsPhrase("monsters")
				|| w.containsPhrase("mob") || w.containsPhrase("monster")) {
			return Translation.command("kill @e[type=!player,type=!item,distance=..30]");
		}
		String who = explicitTarget(w);
		if (who != null) {
			return Translation.command("kill " + who);
		}
		String name = playerName(w);
		if (name != null) {
			return Translation.command("kill " + name);
		}
		return Translation.fail(Msg.get("zhcmd.msg.ask_kill"));
	}

	private Translation experience(Words w) {
		boolean intent = w.containsPhrase("xp") || w.containsPhrase("experience") || w.containsPhrase("levels")
				|| w.containsPhrase("level up");
		if (!intent) {
			return null;
		}
		boolean levels = w.containsPhrase("level") || w.containsPhrase("levels");
		for (int i = 0; i < w.size(); i++) {
			if (w.used[i]) {
				continue;
			}
			double number = numberAt(w, i);
			if (!Double.isNaN(number) && number > 0) {
				w.used[i] = true;
				return Translation.command("xp add " + target(w, "@s") + " " + Math.round(number)
						+ (levels ? " levels" : " points"));
			}
		}
		return Translation.fail(Msg.get("zhcmd.msg.ask_xp"));
	}

	private Translation heal(Words w) {
		boolean heal = w.containsPhrase("heal") || w.containsPhrase("full health")
				|| w.containsPhrase("restore health") || w.containsPhrase("im dying")
				|| w.containsPhrase("about to die") || w.containsPhrase("low health")
				|| w.containsPhrase("need health") || w.containsPhrase("im hurt")
				|| w.containsPhrase("save me") || w.containsPhrase("fell in lava")
				|| w.containsPhrase("in lava") || w.containsPhrase("on fire") || w.containsPhrase("burning")
				|| w.containsPhrase("im burning");
		if (!heal) {
			return null;
		}
		return Translation.command("effect give " + target(w, "@s") + " instant_health 1 10");
	}

	private Translation feed(Words w) {
		boolean feed = w.containsPhrase("feed me") || w.containsPhrase("im hungry")
				|| w.containsPhrase("i am hungry") || w.containsPhrase("hunger") && w.containsPhrase("fill")
				|| w.containsPhrase("saturation") || w.containsPhrase("im starving")
				|| w.containsPhrase("i am starving") || w.containsPhrase("starving")
				|| w.containsPhrase("need food");
		if (!feed) {
			return null;
		}
		return Translation.command("effect give " + target(w, "@s") + " saturation 1 10");
	}

	private Translation spread(Words w) {
		boolean random = w.containsPhrase("random teleport") || w.containsPhrase("teleport randomly")
				|| w.containsPhrase("randomly teleport") || w.containsPhrase("spreadplayers")
				|| w.containsPhrase("teleport me somewhere random");
		if (!random) {
			return null;
		}
		String who = "@s";
		if (w.containsPhrase("everyone") || w.containsPhrase("all players") || w.containsPhrase("us")) {
			who = "@a";
		} else {
			String name = playerName(w);
			if (name != null) {
				who = name;
			}
		}
		return Translation.command("spreadplayers ~ ~ 0 500 false " + who);
	}

	private String target(Words w, String fallback) {
		String explicit = explicitTarget(w);
		if (explicit != null) {
			return explicit;
		}
		String name = playerName(w);
		return name != null ? name : fallback;
	}

	private String explicitTarget(Words w) {
		for (int i = 0; i < w.size(); i++) {
			String token = w.token(i);
			if (token.startsWith("@") && token.length() > 1) {
				w.used[i] = true;
				return token;
			}
		}
		for (int i = 0; i < w.size(); i++) {
			if (w.used[i]) {
				continue;
			}
			String token = w.token(i);
			if (token.equals("me") || token.equals("myself") || token.equals("i")) {
				w.used[i] = true;
				return "@s";
			}
			if (token.equals("everyone") || token.equals("everybody") || token.equals("all")
					|| token.equals("players") || token.equals("all players")) {
				if (i + 1 < w.size() && w.token(i + 1).equals("my")) {
					w.used[i] = true;
					w.used[i + 1] = true;
					return "@s";
				}
				w.used[i] = true;
				return "@a";
			}
			if (token.equals("everyone else")) {
				w.used[i] = true;
				return "@a";
			}
			if (token.equals("somebody") || token.equals("someone") || token.equals("random")) {
				w.used[i] = true;
				return "@r";
			}
		}
		return null;
	}

	private String playerName(Words w) {
		for (int i = 0; i < w.size(); i++) {
			if (w.used[i]) {
				continue;
			}
			int start = w.starts.get(i);
			int end = start + w.token(i).length();
			if (start > 0 && start <= w.raw.length() && end <= w.raw.length()) {
				String original = w.raw.substring(start, end);
				if (!original.isEmpty() && Character.isUpperCase(original.charAt(0)) && original.length() >= 3
						&& !isStopWord(w.token(i))) {
					w.used[i] = true;
					return w.token(i);
				}
			}
		}
		return null;
	}

	private String side(String text) {
		if (text == null || text.isEmpty()) {
			return null;
		}
		String trimmed = text.trim();
		if (trimmed.startsWith("@")) {
			return trimmed.split("\\s+")[0];
		}
		for (String raw : trimmed.split("\\s+")) {
			String word = raw.trim();
			if (word.isEmpty()) {
				continue;
			}
			if (word.equals("me") || word.equals("myself")) {
				return "@s";
			}
			if (word.equals("here") || word.equals("us") || word.equals("everyone") || word.equals("everybody")) {
				return "@a";
			}
			if (word.equals("all") || word.equals("players")) {
				return "@a";
			}
			if (word.equals("random") || word.equals("someone") || word.equals("somebody")) {
				return "@r";
			}
			if (word.equals("tp") || word.equals("teleport") || word.equals("move") || word.equals("bring")
					|| word.equals("send") || word.equals("take") || word.equals("come") || word.equals("go")
					|| word.equals("the") || word.equals("beam") || word.equals("beamed") || word.equals("warp")
					|| word.equals("put") || word.equals("get") || word.equals("beem") || word.equals("fly")) {
				continue;
			}
			if (word.length() >= 3) {
				return word;
			}
		}
		return null;
	}

	private static final Pattern COORDS = Pattern.compile(
			"(~|-?\\d+(?:\\.\\d+)?)(?:\\s+|\\s*,\\s*)(~|-?\\d+(?:\\.\\d+)?)(?:\\s+|\\s*,\\s*)(~|-?\\d+(?:\\.\\d+)?)");

	private String coords(Words w) {
		Matcher matcher = COORDS.matcher(w.lower);
		while (matcher.find()) {
			String a = matcher.group(1);
			String b = matcher.group(2);
			String c = matcher.group(3);
			if (a.equals("~") && b.equals("~") && c.equals("~")) {
				continue;
			}
			return a + " " + b + " " + c;
		}
		return null;
	}

	private void maskBoxUnit(Words w) {
		if (w.forcedCount >= 0) {
			return;
		}
		for (int i = 0; i < w.size(); i++) {
			if (w.used[i]) {
				continue;
			}
			String token = w.token(i);
			if (!token.equals("chest") && !token.equals("chests") && !token.equals("box") && !token.equals("boxes")
					&& !token.equals("shulker") && !token.equals("double")) {
				continue;
			}
			boolean nextOf = i + 1 < w.size() && w.token(i + 1).equals("of");
			boolean nextShulker = i + 1 < w.size() && w.token(i + 1).equals("shulker");
			long units = 1;
			boolean prevNumber = i > 0 && !w.used[i - 1];
			if (prevNumber) {
				double number = numberAt(w, i - 1);
				if (Double.isNaN(number)) {
					prevNumber = false;
				} else {
					units = Math.max(1, Math.round(number));
				}
			}
			if (!nextOf && !nextShulker && !prevNumber) {
				continue;
			}
			if (token.equals("double")) {
				if (nextOf || nextShulker) {
					units *= 2;
					w.mark(i, 1);
					i++;
				} else {
					continue;
				}
			}
			if (nextShulker) {
				w.mark(i, 2);
			} else {
				w.mark(i, 1);
			}
			if (prevNumber) {
				w.used[i - 1] = true;
			}
			w.forcedCount = units * 1728;
			return;
		}
	}

	private int countFreeNumbers(Words w) {
		int total = 0;
		for (int i = 0; i < w.size(); i++) {
			if (w.used[i]) {
				continue;
			}
			if (w.token(i).matches("\\d+")) {
				total++;
			}
		}
		return total;
	}

	private long count(Words w) {
		if (w.forcedCount >= 0) {
			return clamp(w.forcedCount, 1, MAX_COUNT);
		}
		if (w.containsPhrase("half a stack") || w.containsPhrase("half stack")) {
			return 32;
		}
		long value = -1;
		for (int i = 0; i < w.size(); i++) {
			if (w.used[i]) {
				continue;
			}
			String token = w.token(i);
			if (token.startsWith("stack") || token.equals("stack") || token.equals("stacks")) {
				w.used[i] = true;
				long stacks = 1;
				if (i > 0 && !w.used[i - 1]) {
					double number = numberAt(w, i - 1);
					if (!Double.isNaN(number)) {
						stacks = Math.max(1, Math.round(number));
						w.used[i - 1] = true;
					}
				}
				return clamp(stacks * 64, 1, MAX_COUNT);
			}
			if (token.equals("chest") || token.equals("box") || token.equals("shulker")) {
				boolean prevNumber = i > 0 && !w.used[i - 1];
				if (prevNumber || i + 1 < w.size() && w.token(i + 1).equals("of")) {
					w.used[i] = true;
					long chests = 1;
					if (prevNumber) {
						double number = numberAt(w, i - 1);
						if (!Double.isNaN(number)) {
							chests = Math.max(1, Math.round(number));
							w.used[i - 1] = true;
						}
					}
					return clamp(chests * 1728, 1, MAX_COUNT);
				}
			}
		}
		if (w.containsPhrase("half a stack")) {
			return 32;
		}
		if (w.containsPhrase("a couple")) {
			return 2;
		}
		if (w.containsPhrase("a few")) {
			return 3;
		}
		if (w.containsPhrase("a dozen")) {
			return 12;
		}
		if (w.containsPhrase("lots of") || w.containsPhrase("many") || w.containsPhrase("a lot of")) {
			return 64;
		}
		for (int i = 0; i < w.size(); i++) {
			if (w.used[i]) {
				continue;
			}
			double number = numberAt(w, i);
			if (Double.isNaN(number)) {
				continue;
			}
			w.used[i] = true;
			return clamp(Math.round(number), 1, MAX_COUNT);
		}
		return 1;
	}

	private static final Map<String, Integer> NUMBER_WORDS = new HashMap<>();

	static {
		NUMBER_WORDS.put("one", 1);
		NUMBER_WORDS.put("two", 2);
		NUMBER_WORDS.put("three", 3);
		NUMBER_WORDS.put("four", 4);
		NUMBER_WORDS.put("five", 5);
		NUMBER_WORDS.put("six", 6);
		NUMBER_WORDS.put("seven", 7);
		NUMBER_WORDS.put("eight", 8);
		NUMBER_WORDS.put("nine", 9);
		NUMBER_WORDS.put("ten", 10);
		NUMBER_WORDS.put("eleven", 11);
		NUMBER_WORDS.put("twelve", 12);
		NUMBER_WORDS.put("thirteen", 13);
		NUMBER_WORDS.put("fourteen", 14);
		NUMBER_WORDS.put("fifteen", 15);
		NUMBER_WORDS.put("sixteen", 16);
		NUMBER_WORDS.put("seventeen", 17);
		NUMBER_WORDS.put("eighteen", 18);
		NUMBER_WORDS.put("nineteen", 19);
		NUMBER_WORDS.put("twenty", 20);
		NUMBER_WORDS.put("thirty", 30);
		NUMBER_WORDS.put("forty", 40);
		NUMBER_WORDS.put("fifty", 50);
		NUMBER_WORDS.put("sixty", 60);
		NUMBER_WORDS.put("seventy", 70);
		NUMBER_WORDS.put("eighty", 80);
		NUMBER_WORDS.put("ninety", 90);
		NUMBER_WORDS.put("hundred", 100);
		NUMBER_WORDS.put("thousand", 1000);
		NUMBER_WORDS.put("a", 1);
		NUMBER_WORDS.put("an", 1);
		NUMBER_WORDS.put("couple", 2);
		NUMBER_WORDS.put("dozen", 12);
	}

	private static double numberAt(Words w, int index) {
		if (index < 0 || index >= w.size()) {
			return Double.NaN;
		}
		String token = w.token(index);
		if (token.isEmpty()) {
			return Double.NaN;
		}
		char first = token.charAt(0);
		if (first >= '0' && first <= '9') {
			try {
				return Double.parseDouble(token.replace(",", ""));
			} catch (NumberFormatException e) {
				return Double.NaN;
			}
		}
		Integer direct = NUMBER_WORDS.get(token);
		if (direct == null) {
			return Double.NaN;
		}
		if ((token.equals("a") || token.equals("an")) && index + 1 < w.size()) {
			String next = w.token(index + 1);
			if (next.equals("couple") || next.equals("dozen") || next.equals("few") || next.equals("stack")
					|| next.equals("stacks") || next.equals("lot") || next.equals("bunch")) {
				return Double.NaN;
			}
		}
		int total = direct;
		int next = index + 1;
		while (next < w.size() && NUMBER_WORDS.containsKey(w.token(next))) {
			Integer add = NUMBER_WORDS.get(w.token(next));
			if (add == null || add < 10) {
				break;
			}
			total += add;
			next++;
		}
		return total;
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
}
