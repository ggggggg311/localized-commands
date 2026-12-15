$ErrorActionPreference = "Stop"
$path = "C:\Users\pc\Desktop\MODS\中文指令\src\main\java\net\zhcmd\translate\Translator.java"
$t = [System.IO.File]::ReadAllText($path, [System.Text.Encoding]::UTF8)

$rules = @(
	@{ p = 'import java\.util\.regex\.Pattern;'; r = "import java.util.regex.Pattern;`n`nimport net.zhcmd.msg.Msg;"; n = 1 },
	@{ p = 'Translation\.info\(String\.join\("\\n",\s*"想找东西可以这样问："[\s\S]*?"想知道自己在哪：/我在哪"\)\);'; r = 'Translation.info(Msg.get("zhcmd.msg.around"));'; n = 1 },
	@{ p = 'Translation\.info\("切换视角没有指令，直接按 F5 就行。"\)'; r = 'Translation.info(Msg.get("zhcmd.msg.view"))'; n = 1 },
	@{ p = 'Translation\.info\("全屏按 F11。"\)'; r = 'Translation.info(Msg.get("zhcmd.msg.fullscreen"))'; n = 1 },
	@{ p = 'Translation\.info\("原版没有直接飞的指令。\\n"\s*\+\s*"想要飞：/模式 创造（创造模式能飞）、/给我一个鞘翅（配烟花能滑翔）"\)'; r = 'Translation.info(Msg.get("zhcmd.msg.fly"))'; n = 1 },
	@{ p = 'Translation\.help\(CONFIG_HELP\)'; r = 'Translation.help(configHelp())'; n = 2 },
	@{ p = 'Translation\.help\(HELP\)'; r = 'Translation.help(help())'; n = 1 },
	@{ p = 'Translation\.fail\("没有输入内容。例：/给 10个钻石剑"\)'; r = 'Translation.fail(Msg.get("zhcmd.msg.empty"))'; n = 1 },
	@{ p = 'Translation\.fail\("要把难度设成什么？\\n例：/难度 和平、/难度 简单、/难度 普通、/难度 困难"\)'; r = 'Translation.fail(Msg.get("zhcmd.msg.ask_difficulty"))'; n = 1 },
	@{ p = 'Translation\.fail\("要什么天气？\\n例：/天气 晴天、/天气 下雨、/天气 雷雨"\)'; r = 'Translation.fail(Msg.get("zhcmd.msg.ask_weather"))'; n = 1 },
	@{ p = 'Translation\.fail\("要加多少游戏刻？\\n例：/时间 加 1000"\)'; r = 'Translation.fail(Msg.get("zhcmd.msg.ask_time_add"))'; n = 1 },
	@{ p = 'Translation\.fail\("时间要设成什么？\\n例：/时间 白天、/时间 夜晚、/时间 正午、/时间 1000"\)'; r = 'Translation.fail(Msg.get("zhcmd.msg.ask_time"))'; n = 1 },
	@{ p = 'Translation\.fail\("要切换到哪个模式？\\n例：/模式 创造、/模式 生存、/模式 冒险、/模式 旁观"\)'; r = 'Translation.fail(Msg.get("zhcmd.msg.ask_gamemode"))'; n = 1 },
	@{ p = 'Translation\.info\("放心，没人要杀你。想保命可以说：/给我一套钻石装备、/给我一个不死图腾"\)'; r = 'Translation.info(Msg.get("zhcmd.msg.protect"))'; n = 1 },
	@{ p = 'Translation\.fail\("要杀死谁？\\n例：/杀死 Steve、/杀死所有僵尸、/自杀"\)'; r = 'Translation.fail(Msg.get("zhcmd.msg.ask_kill"))'; n = 1 },
	@{ p = 'Translation\.fail\("要传送到哪里？\\n例：/传送 Steve、/传送到 100 64 100、/把我传送到 Steve"\)'; r = 'Translation.fail(Msg.get("zhcmd.msg.ask_tp"))'; n = 1 },
	@{ p = 'Translation\.fail\("起点和终点是同一个地方。"\)'; r = 'Translation.fail(Msg.get("zhcmd.msg.tp_same"))'; n = 1 },
	@{ p = 'Translation\.fail\("原版没有「家」的记录，得告诉我家的坐标。\\n"\s*\+\s*"例：/回家 100 64 200、/传回家 -500 70 30\\n"\s*\+\s*"想设死亡重生点用：/出生点 100 64 200"\)'; r = 'Translation.fail(Msg.get("zhcmd.msg.home"))'; n = 1 },
	@{ p = 'Translation\.fail\("要传送到哪里？\\n"\s*\+\s*"例：/传送 Steve、/传送到 100 64 200、/传到我这里"\)'; r = 'Translation.fail(Msg.get("zhcmd.msg.ask_tp_with_home"))'; n = 1 },
	@{ p = 'Translation\.fail\("要给什么附魔？\\n例：/给我一个锋利5的钻石剑、/给我一把32k钻石剑、/给我一个保护4的钻石胸甲"\)'; r = 'Translation.fail(Msg.get("zhcmd.msg.ask_enchant"))'; n = 1 },
	@{ p = 'Translation\.fail\("要加多少经验？\\n例：/经验 30级、/经验 1000点"\)'; r = 'Translation.fail(Msg.get("zhcmd.msg.ask_xp"))'; n = 1 },
	@{ p = 'StringBuilder message = new StringBuilder\("没听懂："\)\.append\(compact\);'; r = 'StringBuilder message = new StringBuilder(Msg.get("zhcmd.msg.unknown", compact));'; n = 1 },
	@{ p = 'message\.append\("\\n相近："\)\.append\(String\.join\("、", hints\)\);'; r = 'message.append("\n").append(Msg.get("zhcmd.msg.similar", String.join("、", hints)));'; n = 1 },
	@{ p = 'message\.append\("\\n可以这样说：/给我10个钻石剑、/来把锋利5的钻石剑、/名字叫屠龙的木剑"\);'; r = 'message.append("\n").append(Msg.get("zhcmd.msg.unknown_tips"));'; n = 1 },
	@{ p = 'message\.append\("\\n也会这些：/给我一整套钻石装备、/我要一个会爆炸的方块、/现在几点了"\);\s*message\.append\("\\n全部说法看 /帮助"\);'; r = ''; n = 1 }
)

$fail = @()
foreach ($rule in $rules) {
	$matches = [regex]::Matches($t, $rule.p)
	if ($matches.Count -ne $rule.n) {
		$fail += ("模式命中 {0} 次（期望 {1}）：{2}" -f $matches.Count, $rule.n, $rule.p.Substring(0, [Math]::Min(40, $rule.p.Length)))
		continue
	}
	$t = [regex]::Replace($t, $rule.p, $rule.r.Replace('$', '$$'))
}

if ($fail.Count -gt 0) {
	$fail | ForEach-Object { Write-Host $_ }
	exit 1
}

$utf8 = New-Object System.Text.UTF8Encoding($false)
[System.IO.File]::WriteAllText($path, $t, $utf8)
Write-Host "已替换全部提示文案"
