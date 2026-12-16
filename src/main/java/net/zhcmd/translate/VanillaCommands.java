package net.zhcmd.translate;

import net.zhcmd.msg.Msg;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class VanillaCommands {

	private static final Pattern COORD = Pattern.compile(
			"(?:x\\s*)?([~^](?:-?\\d+(?:\\.\\d+)?)?|-?\\d+(?:\\.\\d+)?)[ ,]+"
					+ "(?:y\\s*)?([~^](?:-?\\d+(?:\\.\\d+)?)?|-?\\d+(?:\\.\\d+)?)[ ,]+"
					+ "(?:z\\s*)?([~^](?:-?\\d+(?:\\.\\d+)?)?|-?\\d+(?:\\.\\d+)?)");

	private static final Pattern NUMBER = Pattern.compile("([0-9零一二两三四五六七八九十百千]+(?:\\.[0-9]+)?)");
	private static final Pattern NAME = Pattern.compile("[a-z0-9_]{3,16}");
	private static final Pattern SELECTOR = Pattern.compile("@[aeprs](?:\\[[^\\]]*\\])?");

	private static final String[][] TARGETS = {
			{"所有玩家", "@a"}, {"全部玩家", "@a"}, {"全体玩家", "@a"}, {"所有人", "@a"}, {"大家", "@a"},
			{"随机玩家", "@r"}, {"最近的玩家", "@p"}, {"附近的玩家", "@p"},
			{"我自己", "@s"}, {"自己", "@s"}, {"本人", "@s"}, {"我", "@s"}
	};

	private static final String[][] BLOCK_MODES = {
			{"destroy", "摧毁", "破坏", "砸掉"},
			{"keep", "保留", "不覆盖"},
			{"hollow", "空心", "中空"},
			{"outline", "轮廓", "边框"},
			{"strict", "严格"},
			{"replace", "替换", "覆盖"}
	};

	private static final String[] MODE_WORDS = {"创造", "生存", "冒险", "旁观"};

	private static final String[][] GAMEMODES = {
			{"creative", "创造"}, {"survival", "生存"}, {"adventure", "冒险"}, {"spectator", "旁观"}
	};

	private static final String[][] PARTICLES = {
			{"flame", "火焰", "火"},
			{"heart", "爱心", "心"},
			{"explosion", "爆炸", "爆炸效果"},
			{"smoke", "烟雾", "烟"},
			{"splash", "水花", "水"},
			{"note", "音符", "音乐"},
			{"lava", "岩浆", "岩浆粒子"},
			{"portal", "传送门", "末影"},
			{"cloud", "云", "白云"},
			{"snowflake", "雪花", "雪"},
			{"enchanted_hit", "附魔", "魔法"},
			{"electric_spark", "闪电", "电"},
			{"crit", "暴击", "暴击粒子"},
			{"happy_villager", "村民开心", "绿宝石"},
			{"witch", "女巫", "咒语"}
	};

	private static final String[][] SOUNDS = {
			{"entity.player.levelup", "升级", "升级音"},
			{"entity.experience_orb.pickup", "经验", "经验音"},
			{"ui.button.click", "点击", "按钮"},
			{"entity.explosion.generic", "爆炸", "爆炸声"},
			{"block.note_block.harp", "音符盒", "琴"},
			{"entity.villager.ambient", "村民", "村民声"},
			{"entity.creeper.primed", "苦力怕", "嘶嘶"},
			{"entity.ender_dragon.growl", "末影龙", "龙叫"},
			{"ambient.cave", "洞穴", "洞穴声"},
			{"entity.lightning_bolt.thunder", "雷", "雷声"},
			{"music_disc.cat", "唱片", "音乐"}
	};

	private static final String[][] ATTRIBUTES = {
			{"max_health", "最大生命", "生命上限", "血量上限"},
			{"attack_damage", "攻击力", "攻击伤害"},
			{"movement_speed", "移动速度", "移速"},
			{"armor", "护甲", "防御力"},
			{"knockback_resistance", "击退抗性", "抗击退"},
			{"attack_speed", "攻击速度", "攻速"},
			{"luck", "幸运", "幸运值"},
			{"jump_strength", "跳跃力", "跳跃高度"},
			{"scale", "体型", "大小"}
	};

	private static final String[][] BIOMES = {
			{"plains", "平原"},
			{"desert", "沙漠"},
			{"forest", "森林"},
			{"snowy_plains", "雪原"},
			{"taiga", "针叶林"},
			{"jungle", "丛林"},
			{"swamp", "沼泽"},
			{"ocean", "海洋"},
			{"badlands", "恶地"},
			{"nether_wastes", "下界荒地"},
			{"the_end", "末地"}
	};

	private static final String[] SAY_WORDS = {"说一句", "说一下", "喊话", "广播", "公告", "对大家说"};

	private final NameIndex index;

	public VanillaCommands(NameIndex index) {
		this.index = index;
	}

	public Translation translate(String norm, Predicate<String> itemExists) {
		In in = new In(norm);
		String k = in.compact;
		if (k.isEmpty()) {
			return null;
		}
		Translation r;
		if ((r = setblock(in, itemExists)) != null) {
			return r;
		}
		if ((r = fill(in, itemExists)) != null) {
			return r;
		}
		if ((r = cloneRegion(in)) != null) {
			return r;
		}
		if ((r = fillbiome(in)) != null) {
			return r;
		}
		if ((r = tag(in)) != null) {
			return r;
		}
		if ((r = team(in)) != null) {
			return r;
		}
		if ((r = scoreboard(in)) != null) {
			return r;
		}
		if ((r = title(in)) != null) {
			return r;
		}
		if ((r = tellraw(in)) != null) {
			return r;
		}
		if ((r = say(in)) != null) {
			return r;
		}
		if ((r = me(in)) != null) {
			return r;
		}
		if ((r = msg(in)) != null) {
			return r;
		}
		if ((r = particle(in)) != null) {
			return r;
		}
		if ((r = playsound(in)) != null) {
			return r;
		}
		if ((r = worldborder(in)) != null) {
			return r;
		}
		if ((r = attribute(in)) != null) {
			return r;
		}
		if ((r = ride(in)) != null) {
			return r;
		}
		if ((r = random(in)) != null) {
			return r;
		}
		if ((r = advancement(in)) != null) {
			return r;
		}
		if ((r = bossbar(in)) != null) {
			return r;
		}
		if ((r = forceload(in)) != null) {
			return r;
		}
		if ((r = setworldspawn(in)) != null) {
			return r;
		}
		if ((r = defaultgamemode(in)) != null) {
			return r;
		}
		if ((r = spectate(in)) != null) {
			return r;
		}
		if ((r = locate(in)) != null) {
			return r;
		}
		if ((r = damage(in)) != null) {
			return r;
		}
		if ((r = swing(in)) != null) {
			return r;
		}
		if ((r = rotate(in)) != null) {
			return r;
		}
		if ((r = spreadplayers(in)) != null) {
			return r;
		}
		if ((r = stopsound(in)) != null) {
			return r;
		}
		if ((r = stopwatch(in)) != null) {
			return r;
		}
		if ((r = kick(in)) != null) {
			return r;
		}
		if ((r = dialog(in)) != null) {
			return r;
		}
		if ((r = handItem(in, itemExists)) != null) {
			return r;
		}
		if ((r = simple(in)) != null) {
			return r;
		}
		return null;
	}

	private Translation setblock(In in, Predicate<String> items) {
		String k = in.compact;
		if (!has(k, "放个方块", "放一个方块", "放置方块", "摆个方块", "摆方块", "放方块", "设置方块", "放个",
				"放一个", "摆个", "摆一个", "在这里放", "在这放", "那里放")) {
			return null;
		}
		String block = block(in, items);
		if (block == null) {
			return null;
		}
		String pos = pos(in, "~ ~ ~");
		String mode = mode(in, BLOCK_MODES, "replace");
		return Translation.command("setblock " + pos + " " + block + " " + mode);
	}

	private Translation fill(In in, Predicate<String> items) {
		String k = in.compact;
		if (!has(k, "填满", "填充", "铺满", "铺一层", "盖一层", "填成", "铺成")) {
			return null;
		}
		String block = block(in, items);
		if (block == null) {
			return null;
		}
		String from = pos(in, null);
		if (from == null) {
			return Translation.fail(Msg.get("zhcmd.msg.ask_fill"));
		}
		String to = pos(in, null);
		if (to == null) {
			to = from;
		}
		String mode = mode(in, BLOCK_MODES, "replace");
		return Translation.command("fill " + from + " " + to + " " + block + " " + mode);
	}

	private Translation cloneRegion(In in) {
		String k = in.compact;
		if (!has(k, "克隆", "复制", "拷贝")) {
			return null;
		}
		if (has(k, "物品", "东西", "钻石", "剑")) {
			return null;
		}
		String from = pos(in, null);
		String to = pos(in, null);
		String dest = pos(in, null);
		if (from == null || to == null || dest == null) {
			return Translation.fail(Msg.get("zhcmd.msg.ask_clone"));
		}
		return Translation.command("clone " + from + " " + to + " " + dest);
	}

	private Translation fillbiome(In in) {
		String k = in.compact;
		if (!has(k, "群系", "生物群系")) {
			return null;
		}
		String bio = null;
		for (String[] row : BIOMES) {
			if (k.contains(row[1])) {
				bio = row[0];
				break;
			}
		}
		if (bio == null) {
			return null;
		}
		String from = pos(in, null);
		if (from == null) {
			return null;
		}
		String to = pos(in, null);
		if (to == null) {
			to = from;
		}
		return Translation.command("fillbiome " + from + " " + to + " minecraft:" + bio);
	}

	private Translation tag(In in) {
		String k = in.compact;
		String[] addWords = {"添加标签", "加标签", "打标签", "贴标签"};
		String[] removeWords = {"移除标签", "删除标签", "去掉标签", "取消标签"};
		String[] listWords = {"查看标签", "标签列表", "有什么标签"};
		int at = -1;
		String hit = null;
		int action = 0;
		for (String word : addWords) {
			int found = in.mt.indexOfFree(word);
			if (found >= 0 && (at < 0 || found < at)) {
				at = found;
				hit = word;
				action = 1;
			}
		}
		for (String word : removeWords) {
			int found = in.mt.indexOfFree(word);
			if (found >= 0 && (at < 0 || found < at)) {
				at = found;
				hit = word;
				action = 2;
			}
		}
		for (String word : listWords) {
			int found = in.mt.indexOfFree(word);
			if (found >= 0 && (at < 0 || found < at)) {
				at = found;
				hit = word;
				action = 3;
			}
		}
		if (hit == null) {
			return null;
		}
		String tail = in.mt.text.substring(at + hit.length());
		in.mt.mask(at, at + hit.length());
		String who = whoIn(in, 0, at);
		if (who == null) {
			who = "@s";
		}
		if (action == 3) {
			return Translation.command("tag " + who + " list");
		}
		String name = cleanName(tail);
		if (name.isEmpty()) {
			return Translation.fail(Msg.get("zhcmd.msg.ask_tag"));
		}
		return Translation.command("tag " + who + " " + (action == 1 ? "add " : "remove ") + safeId(name));
	}

	private Translation team(In in) {
		String k = in.compact;
		String[] createWords = {"创建队伍", "新建队伍", "建个队伍", "开个队伍"};
		String[] joinWords = {"加入队伍", "进入队伍", "加入小队"};
		String[] leaveWords = {"退出队伍", "离开队伍", "退出小队"};
		String[] listWords = {"队伍列表", "查看队伍", "有哪些队伍"};
		int at = -1;
		String hit = null;
		int action = 0;
		for (String word : createWords) {
			int found = in.mt.indexOfFree(word);
			if (found >= 0 && (at < 0 || found < at)) {
				at = found;
				hit = word;
				action = 1;
			}
		}
		for (String word : joinWords) {
			int found = in.mt.indexOfFree(word);
			if (found >= 0 && (at < 0 || found < at)) {
				at = found;
				hit = word;
				action = 2;
			}
		}
		for (String word : leaveWords) {
			int found = in.mt.indexOfFree(word);
			if (found >= 0 && (at < 0 || found < at)) {
				at = found;
				hit = word;
				action = 3;
			}
		}
		for (String word : listWords) {
			int found = in.mt.indexOfFree(word);
			if (found >= 0 && (at < 0 || found < at)) {
				at = found;
				hit = word;
				action = 4;
			}
		}
		if (hit == null) {
			return null;
		}
		if (action == 4) {
			in.mt.mask(at, at + hit.length());
			return Translation.command("team list");
		}
		if (action == 3) {
			in.mt.mask(at, at + hit.length());
			String who = whoIn(in, at + hit.length(), in.mt.text.length());
			return Translation.command("team leave " + (who == null ? "@s" : who));
		}
		String tail = in.mt.text.substring(at + hit.length());
		in.mt.mask(at, at + hit.length());
		String name = cleanName(tail);
		if (name.isEmpty()) {
			return Translation.fail(Msg.get("zhcmd.msg.ask_team"));
		}
		String id = safeId(name);
		if (action == 1) {
			return Translation.command("team add " + id + " " + json(name));
		}
		String who = whoIn(in, 0, at);
		return Translation.command("team join " + id + " " + (who == null ? "@s" : who));
	}

	private Translation scoreboard(In in) {
		String k = in.compact;
		if (!has(k, "计分板", "记分板", "计分牌", "记分牌")) {
			return null;
		}
		String[] createWords = {"创建计分板", "新建计分板", "创建记分板", "新建记分板", "创建计分牌", "新建计分牌"};
		String[] showWords = {"显示计分板", "显示记分板", "显示计分牌", "侧边栏计分板"};
		int at = -1;
		String hit = null;
		int action = 0;
		for (String word : createWords) {
			int found = in.mt.indexOfFree(word);
			if (found >= 0 && (at < 0 || found < at)) {
				at = found;
				hit = word;
				action = 1;
			}
		}
		for (String word : showWords) {
			int found = in.mt.indexOfFree(word);
			if (found >= 0 && (at < 0 || found < at)) {
				at = found;
				hit = word;
				action = 2;
			}
		}
		if (hit != null) {
			String tail = in.mt.text.substring(at + hit.length());
			in.mt.mask(at, at + hit.length());
			Integer value = integer(in, null);
			String raw = nameOf(tail);
			if (raw.isEmpty()) {
				if (action == 2) {
					return Translation.fail(Msg.get("zhcmd.msg.ask_scoreboard"));
				}
				raw = "score";
			}
			String id = safeId(raw);
			if (action == 1) {
				List<String> out = new ArrayList<>();
				out.add("scoreboard objectives add " + id + " dummy");
				out.add("scoreboard objectives modify " + id + " displayname " + json(raw));
				return Translation.commands(out);
			}
			if (value != null) {
				return Translation.command("scoreboard players set @s " + id + " " + value);
			}
			return Translation.command("scoreboard objectives setdisplay sidebar " + id);
		}
		Integer value = integer(in, null);
		String who = target(in, "@s");
		String raw = nameOf(in.mt.leftovers());
		if (raw.isEmpty()) {
			return Translation.fail(Msg.get("zhcmd.msg.ask_scoreboard"));
		}
		boolean add = has(k, "加", "增加");
		return Translation.command("scoreboard players " + (add ? "add " : "set ") + who + " " + safeId(raw) + " "
				+ (value == null ? 1 : value));
	}

	private Translation title(In in) {
		String k = in.compact;
		if (!has(k, "显示标题", "大标题", "屏幕标题", "弹出标题", "主标题", "副标题", "小标题", "动作栏", "清掉标题", "清除标题")) {
			return null;
		}
		String who = target(in, "@s");
		String body = body(in, "显示标题", "大标题", "屏幕标题", "弹出标题", "主标题", "副标题", "小标题",
				"动作栏", "清掉标题", "清除标题", "显示", "标题", "屏幕", "上面", "写", "打上", "内容", "是");
		if (has(k, "清掉标题", "清除标题")) {
			return Translation.command("title " + who + " clear");
		}
		if (body.isEmpty()) {
			return Translation.fail(Msg.get("zhcmd.msg.ask_text"));
		}
		String kind = has(k, "副标题", "小标题") ? "subtitle" : has(k, "动作栏") ? "actionbar" : "title";
		return Translation.command("title " + who + " " + kind + " " + json(body));
	}

	private Translation tellraw(In in) {
		String k = in.compact;
		if (!has(k, "发消息给", "发送消息给", "私聊给", "tellraw")) {
			return null;
		}
		String who = target(in, "@a");
		String body = body(in, "发消息给", "发送消息给", "私聊给", "tellraw", "消息", "说", "内容", "是");
		if (body.isEmpty()) {
			return Translation.fail(Msg.get("zhcmd.msg.ask_text"));
		}
		return Translation.command("tellraw " + who + " " + json(body));
	}

	private Translation say(In in) {
		String k = in.compact;
		boolean hit = false;
		for (String word : SAY_WORDS) {
			if (k.contains(word)) {
				hit = true;
				break;
			}
		}
		if (!hit) {
			return null;
		}
		String body = body(in, SAY_WORDS);
		if (body.isEmpty()) {
			return Translation.fail(Msg.get("zhcmd.msg.ask_text"));
		}
		return Translation.command("say " + body);
	}

	private Translation me(In in) {
		String k = in.compact;
		if (!has(k, "做个动作", "动作是", "做了个动作", "表情动作")) {
			return null;
		}
		String body = body(in, "做个动作", "动作是", "做了个动作", "表情动作", "个动作", "动作");
		if (body.isEmpty()) {
			return Translation.fail(Msg.get("zhcmd.msg.ask_text"));
		}
		return Translation.command("me " + body);
	}

	private Translation msg(In in) {
		String k = in.compact;
		if (!has(k, "私聊", "发给他", "发给她", "对说", "偷偷告诉")) {
			return null;
		}
		String who = target(in, null);
		if (who == null) {
			who = playerName(in);
		}
		if (who == null) {
			return Translation.fail(Msg.get("zhcmd.msg.ask_player"));
		}
		String body = body(in, "私聊", "告诉", "发给", "说", "内容", "是", "对");
		if (body.isEmpty()) {
			return Translation.fail(Msg.get("zhcmd.msg.ask_text"));
		}
		return Translation.command("msg " + who + " " + body);
	}

	private Translation particle(In in) {
		String k = in.compact;
		if (!has(k, "粒子", "粒子效果")) {
			return null;
		}
		String id = null;
		for (String[] row : PARTICLES) {
			if (k.contains(row[1])) {
				id = row[0];
				break;
			}
		}
		if (id == null) {
			return Translation.fail(Msg.get("zhcmd.msg.ask_particle"));
		}
		String pos = pos(in, "~ ~ ~");
		Integer count = integer(in, 10);
		return Translation.command("particle minecraft:" + id + " " + pos + " 0 0 0 1 " + count);
	}

	private Translation playsound(In in) {
		String k = in.compact;
		if (!has(k, "播放声音", "放个声音", "放声音", "来点音效", "音效", "播放音乐")) {
			return null;
		}
		String id = null;
		for (String[] row : SOUNDS) {
			if (k.contains(row[1])) {
				id = row[0];
				break;
			}
		}
		if (id == null) {
			return Translation.fail(Msg.get("zhcmd.msg.ask_sound"));
		}
		String who = target(in, "@s");
		return Translation.command("playsound minecraft:" + id + " master " + who + " ~ ~ ~ 1 1");
	}

	private Translation worldborder(In in) {
		String k = in.compact;
		if (!has(k, "世界边界", "边界大小", "边界")) {
			return null;
		}
		if (has(k, "查看", "多大", "多少")) {
			return Translation.command("worldborder get");
		}
		if (has(k, "中心", "中间")) {
			int x = integer(in, 0);
			int z = integer(in, 0);
			return Translation.command("worldborder center " + x + " " + z);
		}
		Integer size = integer(in, null);
		if (size == null) {
			return Translation.fail(Msg.get("zhcmd.msg.ask_border"));
		}
		Integer seconds = integer(in, null);
		return Translation.command("worldborder set " + size + (seconds == null ? "" : " " + seconds));
	}

	private Translation attribute(In in) {
		String k = in.compact;
		String id = null;
		for (String[] row : ATTRIBUTES) {
			for (int i = 1; i < row.length; i++) {
				if (k.contains(row[i])) {
					id = row[0];
					break;
				}
			}
			if (id != null) {
				break;
			}
		}
		if (id == null) {
			return null;
		}
		if (!has(k, "设置", "设为", "改成", "调成", "调到", "改成", "属性", "重置")) {
			return null;
		}
		String who = target(in, "@s");
		if (has(k, "重置", "恢复默认")) {
			return Translation.command("attribute " + who + " minecraft:" + id + " base reset");
		}
		Integer value = integer(in, null);
		if (value == null) {
			return Translation.fail(Msg.get("zhcmd.msg.ask_value"));
		}
		return Translation.command("attribute " + who + " minecraft:" + id + " base set " + value);
	}

	private Translation ride(In in) {
		String k = in.compact;
		if (!has(k, "骑上", "骑乘", "骑着", "下马", "下坐骑")) {
			return null;
		}
		if (has(k, "下马", "下坐骑")) {
			return Translation.command("ride " + target(in, "@s") + " dismount");
		}
		NameIndex.Match mount = index.find(NameIndex.Category.ENTITY, in.mt, id -> true);
		if (mount == null) {
			return Translation.fail(Msg.get("zhcmd.msg.ask_ride"));
		}
		return Translation.command("ride " + target(in, "@s") + " mount @e[type=" + mount.id() + ",limit=1,sort=nearest]");
	}

	private Translation random(In in) {
		String k = in.compact;
		if (!has(k, "随机数", "骰子", "掷骰")) {
			return null;
		}
		Integer from = null;
		Integer to = null;
		List<Integer> values = integers(in);
		if (values.size() >= 2) {
			from = values.get(0);
			to = values.get(1);
		} else if (values.size() == 1) {
			from = 1;
			to = values.get(0);
		}
		if (from == null) {
			from = 1;
			to = 100;
		}
		if (to < from) {
			int swap = from;
			from = to;
			to = swap;
		}
		return Translation.command("random value " + from + ".." + to);
	}

	private Translation advancement(In in) {
		String k = in.compact;
		if (!has(k, "成就", "进度")) {
			return null;
		}
		if (has(k, "收回", "撤销", "移除")) {
			return Translation.command("advancement revoke " + target(in, "@s") + " everything");
		}
		return Translation.command("advancement grant " + target(in, "@s") + " everything");
	}

	private Translation bossbar(In in) {
		String k = in.compact;
		if (!has(k, "boss栏", "boss血条", "boss条")) {
			return null;
		}
		if (has(k, "移除", "删除", "去掉")) {
			return Translation.command("bossbar remove zhcmd:bar");
		}
		String name = text(in, "boss栏", "boss血条", "boss条", "设置", "数值", "血量", "为", "叫", "名字", "是", "创建");
		if (has(k, "数值", "血量", "进度")) {
			Integer value = integer(in, 50);
			return Translation.command("bossbar set zhcmd:bar value " + value);
		}
		if (name.isEmpty()) {
			name = "Boss";
		}
		return Translation.command("bossbar add zhcmd:bar " + json(name));
	}

	private Translation forceload(In in) {
		String k = in.compact;
		if (!has(k, "强制加载", "加载区块", "区块加载")) {
			return null;
		}
		if (has(k, "取消", "停止", "移除")) {
			return Translation.command("forceload remove all");
		}
		String pos = pos(in, "~ ~");
		String[] parts = pos.split(" ");
		String column = parts.length >= 2 ? parts[0] + " " + parts[1] : "~ ~";
		return Translation.command("forceload add " + column);
	}

	private Translation setworldspawn(In in) {
		String k = in.compact;
		if (!has(k, "世界出生点", "世界重生点")) {
			return null;
		}
		return Translation.command("setworldspawn " + pos(in, "~ ~ ~"));
	}

	private Translation defaultgamemode(In in) {
		String k = in.compact;
		if (!has(k, "默认游戏模式", "默认模式")) {
			return null;
		}
		String mode = gamemode(in);
		if (mode == null) {
			return Translation.fail(Msg.get("zhcmd.msg.ask_gamemode"));
		}
		return Translation.command("defaultgamemode " + mode);
	}

	private Translation spectate(In in) {
		String k = in.compact;
		if (!has(k, "旁观", "观战")) {
			return null;
		}
		if (has(k, "模式")) {
			return null;
		}
		NameIndex.Match match = index.find(NameIndex.Category.ENTITY, in.mt, id -> true);
		if (match == null) {
			String player = playerName(in);
			if (player == null) {
				return Translation.fail(Msg.get("zhcmd.msg.ask_player"));
			}
			return Translation.command("spectate " + player + " " + target(in, "@s"));
		}
		return Translation.command("spectate @e[type=" + match.id() + ",limit=1,sort=nearest] " + target(in, "@s"));
	}

	private Translation locate(In in) {
		String k = in.compact;
		if (!has(k, "群系在哪", "找群系", "生物群系在")) {
			return null;
		}
		String bio = null;
		for (String[] row : BIOMES) {
			if (k.contains(row[1])) {
				bio = row[0];
				break;
			}
		}
		if (bio == null) {
			return Translation.fail(Msg.get("zhcmd.msg.ask_biome"));
		}
		return Translation.command("locate biome minecraft:" + bio);
	}

	private Translation simple(In in) {
		String k = in.compact;
		if (has(k, "玩家列表", "谁在线", "有几个人", "几个人在线")) {
			return Translation.command("list");
		}
		if (has(k, "版本号", "游戏版本")) {
			return Translation.command("version");
		}
		if (has(k, "重载数据包", "重新加载数据包", "重载资源包")) {
			return Translation.command("reload");
		}
		if (has(k, "解锁配方", "解锁所有配方", "全部配方")) {
			return Translation.command("recipe give " + target(in, "@s") + " *");
		}
		if (has(k, "路径点", "坐标点", "标记点")) {
			return Translation.command("waypoint list");
		}
		if (has(k, "去掉滤镜", "清除滤镜", "关闭滤镜", "取消滤镜")) {
			return Translation.command("posteffect clear " + target(in, "@s"));
		}
		if (has(k, "冻结时间", "暂停游戏", "冻结游戏")) {
			return Translation.command("tick freeze");
		}
		if (has(k, "恢复时间", "取消冻结", "继续游戏")) {
			return Translation.command("tick unfreeze");
		}
		if (has(k, "时间流速", "游戏速度")) {
			Integer rate = integer(in, null);
			if (rate == null) {
				return Translation.fail(Msg.get("zhcmd.msg.ask_value"));
			}
			return Translation.command("tick rate " + rate);
		}
		if (has(k, "保存世界", "保存存档")) {
			return Translation.fail(Msg.get("zhcmd.msg.save"));
		}
		return null;
	}

	private Translation damage(In in) {
		String k = in.compact;
		if (!has(k, "造成伤害", "掉血", "扣血", "受伤") && !(k.contains("伤害") && !k.contains("攻击伤害"))) {
			return null;
		}
		String who = target(in, "@s");
		Integer amount = integer(in, null);
		if (amount == null) {
			return Translation.fail(Msg.get("zhcmd.msg.ask_value"));
		}
		return Translation.command("damage " + who + " " + amount);
	}

	private Translation swing(In in) {
		String k = in.compact;
		if (!has(k, "挥下手", "挥挥手", "挥动", "挥一下", "摆动手", "甩手")) {
			return null;
		}
		return Translation.command("swing " + target(in, "@s") + " mainhand");
	}

	private Translation rotate(In in) {
		String k = in.compact;
		if (!has(k, "转向", "转头", "面向", "朝向我", "脸朝")) {
			return null;
		}
		String who = target(in, "@s");
		String pos = pos(in, null);
		if (pos != null) {
			return Translation.command("rotate " + who + " facing " + pos);
		}
		List<Integer> values = integers(in);
		if (values.size() < 2) {
			return Translation.fail(Msg.get("zhcmd.msg.ask_value"));
		}
		return Translation.command("rotate " + who + " " + values.get(0) + " " + values.get(1));
	}

	private Translation spreadplayers(In in) {
		String k = in.compact;
		if (!has(k, "分散", "散开", "随机散开")) {
			return null;
		}
		Integer range = integer(in, 100);
		String who = target(in, "@a");
		return Translation.command("spreadplayers ~ ~ 0 " + range + " false " + who);
	}

	private Translation stopsound(In in) {
		String k = in.compact;
		if (!has(k, "停止声音", "关掉声音", "关声音", "停止音效", "关闭音效", "全部静音")) {
			return null;
		}
		return Translation.command("stopsound " + target(in, "@s"));
	}

	private Translation stopwatch(In in) {
		String k = in.compact;
		if (!has(k, "秒表", "计时器", "计时表")) {
			return null;
		}
		String name = nameOf(in.mt.leftovers());
		if (name.isEmpty()) {
			name = "timer";
		}
		String id = safeId(name);
		if (has(k, "删除", "移除", "去掉")) {
			return Translation.command("stopwatch remove " + id);
		}
		if (has(k, "重启", "重置", "重新开始", "开始")) {
			return Translation.command("stopwatch restart " + id);
		}
		return Translation.command("stopwatch create " + id);
	}

	private Translation kick(In in) {
		String k = in.compact;
		if (!has(k, "踢出", "踢掉", "踢人")) {
			return null;
		}
		String who = target(in, null);
		if (who == null) {
			return Translation.fail(Msg.get("zhcmd.msg.ask_player"));
		}
		String reason = body(in, "踢出", "踢掉", "踢人", "把", "从服务器", "服务器", "原因", "是", "因为");
		if (reason.isEmpty()) {
			reason = "被踢出服务器";
		}
		return Translation.command("kick " + who + " " + reason);
	}

	private Translation dialog(In in) {
		String k = in.compact;
		if (!has(k, "关闭对话框", "关掉对话框", "关闭对话")) {
			return null;
		}
		return Translation.command("dialog clear " + target(in, "@s"));
	}

	private Translation handItem(In in, Predicate<String> items) {
		String k = in.compact;
		if (!has(k, "主手换成", "手上换成", "手里换成", "手持换成")) {
			return null;
		}
		NameIndex.Match match = index.find(NameIndex.Category.ITEM, in.mt, items);
		if (match == null) {
			return null;
		}
		return Translation.command("item replace entity " + target(in, "@s") + " weapon.mainhand with "
				+ match.id() + " 1");
	}

	private String gamemode(In in) {
		for (String[] row : GAMEMODES) {
			if (in.compact.contains(row[1])) {
				return row[0];
			}
		}
		return null;
	}

	private String block(In in, Predicate<String> items) {
		NameIndex.Match block = index.find(NameIndex.Category.BLOCK, in.mt, items);
		if (block != null) {
			return block.id();
		}
		NameIndex.Match item = index.find(NameIndex.Category.ITEM, in.mt, items);
		return item == null ? null : item.id();
	}

	private String mode(In in, String[][] table, String fallback) {
		for (String[] row : table) {
			for (int i = 1; i < row.length; i++) {
				if (in.compact.contains(row[i])) {
					return row[0];
				}
			}
		}
		return fallback;
	}

	private String pos(In in, String fallback) {
		Matcher matcher = COORD.matcher(in.mt.text);
		while (matcher.find()) {
			if (in.mt.isFree(matcher.start(), matcher.end())) {
				in.mt.mask(matcher.start(), matcher.end());
				return matcher.group(1) + " " + matcher.group(2) + " " + matcher.group(3);
			}
		}
		return fallback;
	}

	private Integer integer(In in, Integer fallback) {
		Matcher matcher = NUMBER.matcher(in.mt.text);
		while (matcher.find()) {
			if (!in.mt.isFree(matcher.start(), matcher.end())) {
				continue;
			}
			double value = ChineseNumbers.parse(matcher.group(1));
			if (Double.isNaN(value)) {
				continue;
			}
			in.mt.mask(matcher.start(), matcher.end());
			return (int) Math.round(value);
		}
		return fallback;
	}

	private List<Integer> integers(In in) {
		List<Integer> out = new ArrayList<>();
		Matcher matcher = NUMBER.matcher(in.mt.text);
		while (matcher.find()) {
			if (!in.mt.isFree(matcher.start(), matcher.end())) {
				continue;
			}
			double value = ChineseNumbers.parse(matcher.group(1));
			if (Double.isNaN(value)) {
				continue;
			}
			in.mt.mask(matcher.start(), matcher.end());
			out.add((int) Math.round(value));
		}
		return out;
	}

	private String target(In in, String fallback) {
		Matcher matcher = Pattern.compile("@[aeprs](?:\\[[^\\]]*\\])?").matcher(in.mt.text);
		while (matcher.find()) {
			if (in.mt.isFree(matcher.start(), matcher.end())) {
				in.mt.mask(matcher.start(), matcher.end());
				return matcher.group();
			}
		}
		for (String[] pair : TARGETS) {
			int at = in.mt.indexOfFree(pair[0]);
			if (at >= 0) {
				in.mt.mask(at, at + pair[0].length());
				return pair[1];
			}
		}
		String name = playerName(in);
		return name != null ? name : fallback;
	}

	private String playerName(In in) {
		Matcher matcher = NAME.matcher(in.mt.leftovers());
		while (matcher.find()) {
			String token = matcher.group();
			if (index.isKnownId(token)) {
				continue;
			}
			int at = in.mt.text.indexOf(token);
			if (at >= 0 && in.mt.isFree(at, at + token.length())) {
				in.mt.mask(at, at + token.length());
				return token;
			}
		}
		return null;
	}

	private String body(In in, String... drop) {
		for (String word : drop) {
			int at;
			while ((at = in.mt.indexOfFree(word)) >= 0) {
				in.mt.mask(at, at + word.length());
			}
		}
		String left = in.mt.leftovers();
		left = left.replaceAll("^[\\s:：,，。]+", "");
		return left.trim();
	}

	private String text(In in, String... drop) {
		for (String word : drop) {
			int at;
			while ((at = in.mt.indexOfFree(word)) >= 0) {
				in.mt.mask(at, at + word.length());
			}
		}
		String left = in.mt.leftovers();
		for (String filler : new String[]{"请", "帮我", "给我", "麻烦", "一个", "一下", "吧", "啊", "呢", "的", "了"}) {
			left = left.replace(filler, " ");
		}
		return left.replaceAll(" +", " ").trim();
	}

	private String whoIn(In in, int from, int to) {
		String segment = in.mt.text.substring(from, to);
		Matcher matcher = SELECTOR.matcher(segment);
		while (matcher.find()) {
			int at = from + matcher.start();
			if (in.mt.isFree(at, at + matcher.group().length())) {
				in.mt.mask(at, at + matcher.group().length());
				return matcher.group();
			}
		}
		for (String[] pair : TARGETS) {
			int idx = segment.indexOf(pair[0]);
			if (idx >= 0 && in.mt.isFree(from + idx, from + idx + pair[0].length())) {
				in.mt.mask(from + idx, from + idx + pair[0].length());
				return pair[1];
			}
		}
		Matcher names = NAME.matcher(segment);
		while (names.find()) {
			String token = names.group();
			if (index.isKnownId(token)) {
				continue;
			}
			int at = from + names.start();
			if (in.mt.isFree(at, at + token.length())) {
				in.mt.mask(at, at + token.length());
				return token;
			}
		}
		return null;
	}

	private static String cleanName(String text) {
		String out = text;
		for (String filler : new String[]{"请", "帮我", "给我", "麻烦", "叫做", "名字叫", "名字", "一个", "一下",
				"吧", "啊", "呢", "的", "了", "叫", "是"}) {
			out = out.replace(filler, " ");
		}
		return out.replaceAll(" +", " ").trim();
	}

	private static String nameOf(String text) {
		String out = text;
		for (String noise : new String[]{"计分板", "记分板", "计分牌", "记分牌", "侧边栏", "右边", "设置的", "设置成",
				"设置为", "设置", "改成", "增加", "加", "到", "在", "给", "为"}) {
			out = out.replace(noise, " ");
		}
		return cleanName(out);
	}

	private static String safeId(String name) {
		String lower = name.toLowerCase(Locale.ROOT);
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < lower.length() && sb.length() < 16; i++) {
			char c = lower.charAt(i);
			if ((c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '_' || c == '-' || c == '.') {
				sb.append(c);
			} else if (c == ' ' && sb.length() > 0 && sb.charAt(sb.length() - 1) != '_') {
				sb.append('_');
			}
		}
		String id = sb.toString().replaceAll("^_+|_+$", "");
		if (id.isEmpty()) {
			id = "x" + Integer.toHexString(name.hashCode());
		}
		return id;
	}

	private static String json(String text) {
		return "{\"text\":\"" + escape(text) + "\"}";
	}

	private static String escape(String text) {
		return text.replace("\\", "\\\\").replace("\"", "\\\"");
	}

	private static boolean has(String compact, String... words) {
		for (String word : words) {
			if (compact.contains(word.toLowerCase(Locale.ROOT))) {
				return true;
			}
		}
		return false;
	}

	private static final class In {
		final String norm;
		final String compact;
		final MaskedText mt;

		In(String norm) {
			this.norm = norm;
			this.compact = TextNormalizer.compact(norm);
			this.mt = new MaskedText(norm);
		}
	}
}
