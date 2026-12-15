# 从官方 26.4 资源包里的 zh_cn.json 生成中文名 -> 注册名 的词典。
# 用法： powershell -ExecutionPolicy Bypass -File tools/gen-names.ps1
param(
	[string]$Version = "26.4",
	[string]$OutFile = ""
)

$ErrorActionPreference = "Stop"
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12

$root = Split-Path -Parent (Split-Path -Parent $MyInvocation.MyCommand.Path)
if (-not $OutFile) {
	$OutFile = Join-Path $root "src\main\resources\assets\zhcmd\names.json"
}
$cacheDir = Join-Path $root "tools\cache"
New-Item -ItemType Directory -Force $cacheDir | Out-Null

# ---- 1. 找到该版本的语言文件 ----
$langCache = Join-Path $cacheDir "zh_cn-$Version.json"
if (-not (Test-Path $langCache)) {
	Write-Host "正在查询 $Version 的资源索引..."
	$manifest = (Invoke-WebRequest "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json" -UseBasicParsing).Content | ConvertFrom-Json
	$entry = $manifest.versions | Where-Object { $_.id -eq $Version } | Select-Object -First 1
	if (-not $entry) { throw "找不到版本 $Version" }
	$versionJson = (Invoke-WebRequest $entry.url -UseBasicParsing).Content | ConvertFrom-Json
	$index = (Invoke-WebRequest $versionJson.assetIndex.url -UseBasicParsing).Content | ConvertFrom-Json
	$asset = $index.objects.'minecraft/lang/zh_cn.json'
	if (-not $asset) { throw "该版本的资源索引里没有 minecraft/lang/zh_cn.json" }
	$hash = $asset.hash
	$url = "https://resources.download.minecraft.net/$($hash.Substring(0,2))/$hash"
	Write-Host "正在下载语言文件 $hash ..."
	Invoke-WebRequest $url -OutFile $langCache -UseBasicParsing
}
Write-Host "使用语言文件: $langCache"

$lang = Get-Content $langCache -Raw -Encoding UTF8 | ConvertFrom-Json

function Get-Id([string]$key, [string]$prefix) {
	return $key.Substring($prefix.Length)
}

$items = @{}
$blocks = @{}
$entities = @{}
$effects = @{}
$enchants = @{}

foreach ($p in $lang.PSObject.Properties) {
	$k = $p.Name
	$v = [string]$p.Value
	if ([string]::IsNullOrWhiteSpace($v)) { continue }
	# 名字里带换行/制表符的条目跳过
	if ($v -match "[\r\n\t]") { continue }
	if ($k.StartsWith("item.minecraft.")) {
		$id = Get-Id $k "item.minecraft."
		if (-not $items.ContainsKey($v)) { $items[$v] = $id }
	} elseif ($k.StartsWith("block.minecraft.")) {
		$id = Get-Id $k "block.minecraft."
		if (-not $blocks.ContainsKey($v)) { $blocks[$v] = $id }
	} elseif ($k.StartsWith("entity.minecraft.")) {
		$id = Get-Id $k "entity.minecraft."
		if (-not $entities.ContainsKey($v)) { $entities[$v] = $id }
	} elseif ($k.StartsWith("effect.minecraft.")) {
		$id = Get-Id $k "effect.minecraft."
		if (-not $effects.ContainsKey($v)) { $effects[$v] = $id }
	} elseif ($k.StartsWith("enchantment.minecraft.")) {
		$id = Get-Id $k "enchantment.minecraft."
		if (-not $enchants.ContainsKey($v)) { $enchants[$v] = $id }
	}
}

# ---- 2. 口语化别名（游戏里没有这么叫，但玩家会这么说） ----
$itemAliases = [ordered]@{
	"铁" = "iron_ingot"; "金" = "gold_ingot"; "金锭" = "gold_ingot"; "钻石" = "diamond";
	"绿宝石" = "emerald"; "煤炭" = "coal"; "木炭" = "charcoal"; "木棍" = "stick";
	"苹果" = "apple"; "金苹果" = "golden_apple"; "附魔金苹果" = "enchanted_golden_apple";
	"面包" = "bread"; "胡萝卜" = "carrot"; "马铃薯" = "potato"; "土豆" = "potato";
	"火药" = "gunpowder"; "箭" = "arrow"; "弓" = "bow"; "钻石剑" = "diamond_sword";
	"钻石镐" = "diamond_pickaxe"; "钻石斧" = "diamond_axe"; "钻石锹" = "diamond_shovel";
	"钻石锄" = "diamond_hoe"; "铁剑" = "iron_sword"; "铁镐" = "iron_pickaxe";
	"铁斧" = "iron_axe"; "石剑" = "stone_sword"; "木剑" = "wooden_sword";
	"金剑" = "golden_sword"; "下界合金剑" = "netherite_sword"; "下界合金镐" = "netherite_pickaxe";
	"鞘翅" = "elytra"; "盾牌" = "shield"; "末影珍珠" = "ender_pearl"; "末影之眼" = "ender_eye";
	"烈焰棒" = "blaze_rod"; "烈焰粉" = "blaze_powder"; "下界之星" = "nether_star";
	"不死图腾" = "totem_of_undying"; "图腾" = "totem_of_undying"; "信标" = "beacon";
	"床" = "white_bed"; "红石" = "redstone"; "红石粉" = "redstone"; "萤石粉" = "glowstone_dust";
	"青金石" = "lapis_lazuli"; "石英" = "quartz"; "海晶碎片" = "prismarine_shard";
	"熟牛肉" = "cooked_beef"; "牛排" = "cooked_beef"; "熟猪肉" = "cooked_porkchop";
	"鸡肉" = "chicken"; "熟鸡肉" = "cooked_chicken"; "生牛肉" = "beef"; "生猪肉" = "porkchop";
	"腐肉" = "rotten_flesh"; "骨头" = "bone"; "线" = "string"; "羽毛" = "feather";
	"皮革" = "leather"; "鸡蛋" = "egg"; "牛奶" = "milk_bucket"; "奶桶" = "milk_bucket";
	"水桶" = "water_bucket"; "岩浆桶" = "lava_bucket"; "雪球" = "snowball";
	"火把" = "torch"; "末地烛" = "end_rod"; "工作台" = "crafting_table"; "熔炉" = "furnace";
	"箱子" = "chest"; "潜影箱" = "shulker_box"; "潜影盒" = "shulker_box"; "末影箱" = "ender_chest";
	"铁块" = "iron_block"; "金块" = "gold_block"; "钻石块" = "diamond_block";
	"绿宝石块" = "emerald_block"; "下界合金块" = "netherite_block"; "煤炭块" = "coal_block";
	"玻璃" = "glass"; "石头" = "stone"; "圆石" = "cobblestone"; "泥土" = "dirt";
	"草方块" = "grass_block"; "木头" = "oak_log"; "原木" = "oak_log"; "木板" = "oak_planks";
	"黑曜石" = "obsidian"; "基岩" = "bedrock"; "沙子" = "sand"; "砂砾" = "gravel";
	"tnt" = "tnt";
}

$entityAliases = [ordered]@{
	"苦力怕" = "creeper"; "爬行者" = "creeper"; "小黑" = "enderman"; "末影人" = "enderman";
	"僵尸" = "zombie"; "骷髅" = "skeleton"; "小白" = "skeleton"; "蜘蛛" = "spider";
	"洞穴蜘蛛" = "cave_spider"; "女巫" = "witch"; "村民" = "villager"; "铁傀儡" = "iron_golem";
	"雪傀儡" = "snow_golem"; "凋灵" = "wither"; "末影龙" = "ender_dragon"; "猪" = "pig";
	"牛" = "cow"; "羊" = "sheep"; "鸡" = "chicken"; "马" = "horse"; "狼" = "wolf";
	"猫" = "cat"; "熊猫" = "panda"; "兔子" = "rabbit"; "狐狸" = "fox"; "蜜蜂" = "bee";
	"海豚" = "dolphin"; "乌龟" = "turtle"; "北极熊" = "polar_bear"; "羊驼" = "llama";
	"流浪商人" = "wandering_trader"; "猪灵" = "piglin"; "猪灵蛮兵" = "piglin_brute";
	"僵尸猪灵" = "zombified_piglin"; "僵尸猪人" = "zombified_piglin"; "疣猪兽" = "hoglin";
	"僵尸疣猪兽" = "zoglin"; "守卫者" = "guardian"; "远古守卫者" = "elder_guardian";
	"末影螨" = "endermite"; "蠹虫" = "silverfish"; "幻翼" = "phantom"; "恼鬼" = "vex";
	"潜影贝" = "shulker"; "恶魂" = "ghast"; "烈焰人" = "blaze"; "岩浆怪" = "magma_cube";
	"史莱姆" = "slime"; "掠夺者" = "pillager"; "卫道士" = "vindicator"; "唤魔者" = "evoker";
	"劫掠兽" = "ravager"; "溺尸" = "drowned"; "尸壳" = "husk"; "流浪者" = "stray";
	"凋灵骷髅" = "wither_skeleton"; "鱿鱼" = "squid"; "发光鱿鱼" = "glow_squid";
	"蝙蝠" = "bat"; "哞菇" = "mooshroom"; "海龟" = "turtle"; "美西螈" = "axolotl";
	"山羊" = "goat"; "青蛙" = "frog"; "蝾螈" = "axolotl"; "监守者" = "warden";
	"悦灵" = "allay"; "凋灵玫瑰" = "wither_rose";
}

$effectAliases = [ordered]@{
	"速度" = "speed"; "迅捷" = "speed"; "缓慢" = "slowness"; "跳跃" = "jump_boost";
	"跳跃提升" = "jump_boost"; "力量" = "strength"; "抗性" = "resistance";
	"抗性提升" = "resistance"; "生命恢复" = "regeneration"; "回复" = "regeneration";
	"夜视" = "night_vision"; "隐身" = "invisibility"; "水下呼吸" = "water_breathing";
	"防火" = "fire_resistance"; "抗火" = "fire_resistance"; "急迫" = "haste";
	"挖掘加速" = "haste"; "挖掘疲劳" = "mining_fatigue"; "失明" = "blindness";
	"中毒" = "poison"; "凋零" = "wither"; "发光" = "glowing"; "飘浮" = "levitation";
	"虚弱" = "weakness"; "反胃" = "nausea"; "饥饿" = "hunger"; "饱和" = "saturation";
	"伤害吸收" = "absorption"; "生命提升" = "health_boost"; "缓降" = "slow_falling";
	"不祥之兆" = "bad_omen"; "村庄英雄" = "hero_of_the_village"; "潮涌能量" = "conduit_power";
	"海豚的恩惠" = "dolphins_grace"; "黑暗" = "darkness"; "冰冻" = "freezing";
	"幸运" = "luck"; "霉运" = "unluck"; "瞬间治疗" = "instant_health";
	"瞬间伤害" = "instant_damage"; "治疗" = "instant_health"; "受伤" = "instant_damage";
}

$enchantAliases = [ordered]@{
	"保护" = "protection"; "锋利" = "sharpness"; "耐久" = "unbreaking"; "效率" = "efficiency";
	"力量" = "power"; "冲击" = "punch"; "火焰附加" = "fire_aspect"; "火矢" = "flame";
	"抢夺" = "looting"; "时运" = "fortune"; "经验修补" = "mending"; "无限" = "infinity";
	"水下呼吸" = "respiration"; "水下速掘" = "aqua_affinity"; "深海探索者" = "depth_strider";
	"冰霜行者" = "frost_walker"; "灵魂疾行" = "soul_speed"; "迅捷潜行" = "swift_sneak";
	"穿刺" = "impaling"; "忠诚" = "loyalty"; "引雷" = "channeling"; "激流" = "riptide";
	"多重射击" = "multishot"; "穿透" = "piercing"; "快速装填" = "quick_charge";
	"节肢杀手" = "bane_of_arthropods"; "亡灵杀手" = "smite"; "击退" = "knockback";
	"爆炸保护" = "blast_protection"; "火焰保护" = "fire_protection"; "摔落缓冲" = "feather_falling";
	"弹射物保护" = "projectile_protection"; "荆棘" = "thorns"; "绑定诅咒" = "binding_curse";
	"消失诅咒" = "vanishing_curse"; "破甲" = "breach"; "致密" = "density"; "风爆" = "wind_burst";
	"饵钓" = "lure"; "海之眷顾" = "luck_of_the_sea"; "横扫之刃" = "sweeping_edge";
}

foreach ($k in $itemAliases.Keys) { $items[$k] = $itemAliases[$k] }
foreach ($k in $entityAliases.Keys) { $entities[$k] = $entityAliases[$k] }
foreach ($k in $effectAliases.Keys) { $effects[$k] = $effectAliases[$k] }
foreach ($k in $enchantAliases.Keys) { $enchants[$k] = $enchantAliases[$k] }

# ---- 3. 输出 JSON（UTF-8 无 BOM） ----
function Escape([string]$s) {
	$s = $s.Replace("\", "\\").Replace('"', '\"')
	return $s
}

function To-Json([hashtable]$map) {
	$parts = New-Object System.Collections.Generic.List[string]
	foreach ($k in ($map.Keys | Sort-Object)) {
		$parts.Add("`t`t`"$(Escape $k)`": `"$(Escape $map[$k])`"")
	}
	return "`n" + ($parts -join ",`n") + "`n`t"
}

$sb = New-Object System.Text.StringBuilder
[void]$sb.Append("{`n")
[void]$sb.Append("`t`"items`": {")
[void]$sb.Append((To-Json $items))
[void]$sb.Append("},`n`t`"blocks`": {")
[void]$sb.Append((To-Json $blocks))
[void]$sb.Append("},`n`t`"entities`": {")
[void]$sb.Append((To-Json $entities))
[void]$sb.Append("},`n`t`"effects`": {")
[void]$sb.Append((To-Json $effects))
[void]$sb.Append("},`n`t`"enchantments`": {")
[void]$sb.Append((To-Json $enchants))
[void]$sb.Append("}`n}")
[void]$sb.Append("`n")

$enc = New-Object System.Text.UTF8Encoding($false)
New-Item -ItemType Directory -Force (Split-Path -Parent $OutFile) | Out-Null
[System.IO.File]::WriteAllText($OutFile, $sb.ToString(), $enc)
Write-Host "已生成: $OutFile"
Write-Host "物品 $($items.Count) / 方块 $($blocks.Count) / 生物 $($entities.Count) / 效果 $($effects.Count) / 附魔 $($enchants.Count)"
