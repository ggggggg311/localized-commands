package net.zhcmd.test;

import net.minecraft.commands.SuggestionBox;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.zhcmd.translate.EnglishTranslator;
import net.zhcmd.translate.NameIndex;
import net.zhcmd.translate.Translation;
import net.zhcmd.translate.Translator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

public final class TranslationCoverage {

	private static final Logger LOGGER = LoggerFactory.getLogger("zhcmd-coverage");

	private static final String[] CHINESE = {
			"放个石头在这里",
			"在 10 64 10 放个钻石块",
			"放个火把",
			"摆个箱子",
			"设置方块 10 64 10 石头",
			"用石头填满 0 64 0 到 10 70 10",
			"用玻璃铺满 0 64 0 到 10 64 10",
			"用泥土填成 0 60 0 到 5 60 5",
			"铺一层石头 0 64 0 到 5 64 5",
			"复制 0 64 0 到 5 70 5 到 20 64 20",
			"克隆 0 64 0 到 3 66 3 到 30 64 30",
			"拷贝 0 64 0 到 2 66 2 到 40 64 40",
			"群系 沙漠 0 64 0 到 10 70 10",
			"生物群系 平原 0 64 0 到 20 70 20",
			"给 Steve 加标签 vip",
			"给我加标签 管理员",
			"移除标签 vip",
			"查看标签",
			"创建队伍 红队",
			"加入队伍 红队",
			"退出队伍",
			"队伍列表",
			"创建计分板 击杀数",
			"显示计分板 击杀数 到侧边栏",
			"设置计分板 击杀数 5",
			"给计分板 击杀数 加 3",
			"显示标题 欢迎来到服务器",
			"显示副标题 第一局",
			"显示动作栏 你好",
			"清掉标题",
			"发消息给 @a 大家集合",
			"广播 大家集合",
			"对大家说 开服了",
			"说一句 测试",
			"做个动作 挥手",
			"私聊 Steve 你好",
			"偷偷告诉 Steve 秘密",
			"粒子 火焰",
			"在 10 64 10 放粒子 爱心",
			"粒子效果 爆炸",
			"播放声音 升级",
			"放个声音 点击",
			"来点音效 爆炸",
			"世界边界 100",
			"世界边界 中心 0 0",
			"查看世界边界",
			"攻击力 设置 20",
			"把最大生命设置成 40",
			"移动速度 设为 2",
			"重置攻击力",
			"骑上马",
			"骑乘猪",
			"下马",
			"随机数 1 到 100",
			"掷骰子",
			"给我所有成就",
			"收回成就",
			"创建boss栏 血量",
			"boss栏 数值 30",
			"移除boss栏",
			"加载区块 0 0",
			"取消加载区块",
			"世界出生点 0 64 0",
			"设置世界重生点",
			"默认模式 创造",
			"设置默认游戏模式 生存",
			"旁观 僵尸",
			"观战 Steve",
			"找群系 沙漠",
			"群系在哪 森林",
			"给 Steve 造成 5 点伤害",
			"伤害 @s 3",
			"挥下手",
			"转向 90 0",
			"让 Steve 面向 100 64 100",
			"把大家分散到 200 以内",
			"停止声音",
			"秒表 创建 round1",
			"秒表 重置 round1",
			"秒表 删除 round1",
			"把 Steve 踢出服务器",
			"关闭对话框",
			"主手换成钻石剑",
			"玩家列表",
			"谁在线",
			"版本号",
			"重载数据包",
			"解锁所有配方",
			"路径点",
			"去掉滤镜",
			"冻结时间",
			"恢复时间",
			"时间流速 20",
			"给我 64 个钻石",
			"杀死 Steve",
			"清除僵尸",
			"效果 速度 30秒 2级",
			"附魔 锋利 5",
			"模式 创造",
			"给所有人创造模式",
			"时间 白天",
			"时间 正午",
			"时间 加 1000",
			"天气 下雨",
			"天气 雷雨",
			"放晴",
			"难度 和平",
			"种子多少",
			"传送到 100 64 100",
			"把 Steve 传送到我",
			"传送 Steve 到我这里",
			"召唤 僵尸",
			"生成 一只猪",
			"给我三十级经验",
			"复活点",
			"打开死亡不掉落",
			"关闭死亡不掉落",
			"设置出生点",
			"清除我的效果",
			"给 Steve 一把钻石剑",
			"附近有村庄没"
	};

	private static final String[] ENGLISH = {
			"tp me to 100 64 100",
			"teleport Steve to me",
			"time day",
			"turn it to night",
			"put me in creative",
			"survival please",
			"make it rain",
			"stop the rain already",
			"set it to peaceful",
			"gimme 64 diamonds",
			"give me 5 apples",
			"summon a zombie",
			"kill that zombie",
			"give me speed 2 for 30 seconds",
			"remove all my effects",
			"set the time to noon",
			"give me a stack of diamonds",
			"spawn a pig",
			"clear my inventory",
			"whats my seed",
			"is there a village nearby"
	};

	private TranslationCoverage() {
	}

	public static void run() {
		NameIndex index = NameIndex.load();
		Translator chinese = new Translator(index);
		EnglishTranslator english = new EnglishTranslator();

		List<String> problems = new ArrayList<>();
		int checked = 0;
		int skipped = 0;

		checked += sweep("中文", CHINESE, text -> chinese.translate(text, id -> true), problems);
		checked += sweep("英文", ENGLISH, text -> {
			Translation result = english.translate(text, id -> true);
			if (result == null) {
				return null;
			}
			return result;
		}, problems);

		if (!problems.isEmpty()) {
			LOGGER.error("[zhcmd-coverage] 共 {} 个问题", problems.size());
			StringBuilder all = new StringBuilder();
			for (String problem : problems) {
				LOGGER.error("[zhcmd-coverage] {}", problem);
				all.append(problem).append('\n');
			}
			throw new IllegalStateException("[zhcmd-coverage] 有 " + problems.size() + " 条指令不能用：\n" + all);
		}
		LOGGER.info("[zhcmd-coverage] {} 条短语全部翻译成功且能在 26.4 里解析", checked);
	}

	private static int sweep(String label, String[] phrases, Function<String, Translation> translator, List<String> problems) {
		int ok = 0;
		for (String phrase : phrases) {
			Translation result;
			try {
				result = translator.apply(phrase);
			} catch (RuntimeException e) {
				problems.add(label + "「" + phrase + "」翻译时抛异常：" + e);
				continue;
			}
			if (result == null || result.kind() == Translation.Kind.FAIL) {
				problems.add(label + "「" + phrase + "」没有被翻译成指令");
				continue;
			}
			if (result.kind() != Translation.Kind.COMMAND) {
				problems.add(label + "「" + phrase + "」不是指令翻译，而是 " + result.kind());
				continue;
			}
			boolean good = true;
			for (String command : result.commandList()) {
				SuggestionBox.CommandCheckResult check = verify(command);
				if (check == SuggestionBox.CommandCheckResult.PARSE_ERRORS) {
					problems.add(label + "「" + phrase + "」生成的 /" + command + " 在 26.4 里解析不了");
					good = false;
				} else if (check == null) {
					problems.add(label + "「" + phrase + "」无法校验 /" + command);
					good = false;
				}
			}
			if (good) {
				ok++;
			}
		}
		LOGGER.info("[zhcmd-coverage] {} 通过 {}/{}", label, ok, phrases.length);
		return ok;
	}

	private static SuggestionBox.CommandCheckResult verify(String command) {
		ClientPacketListener connection = net.minecraft.client.Minecraft.getInstance().getConnection();
		if (connection == null) {
			return null;
		}
		SuggestionBox box = connection.commandSuggestions();
		if (box == SuggestionBox.EMPTY) {
			return null;
		}
		SuggestionContext context = connection.getSuggestionsProvider();
		try {
			return box.verifyCommand(command, context, context);
		} catch (RuntimeException e) {
			LOGGER.warn("[zhcmd-coverage] 校验 /{} 失败", command, e);
			return null;
		}
	}
}
