param(
	[string]$Jar = "C:\Users\pc\.gradle\caches\fabric-loom\26.4\minecraft-merged.jar",
	[string]$OutFile = ""
)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent (Split-Path -Parent $MyInvocation.MyCommand.Path)
if (-not $OutFile) {
	$OutFile = Join-Path $root "src\main\resources\assets\zhcmd\names_en.json"
}

Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [System.IO.Compression.ZipFile]::OpenRead($Jar)
$entry = $zip.Entries | Where-Object { $_.FullName -eq "assets/minecraft/lang/en_us.json" } | Select-Object -First 1
if (-not $entry) { throw "jar 里没有 en_us.json" }
$reader = New-Object System.IO.StreamReader($entry.Open(), [System.Text.Encoding]::UTF8)
$json = $reader.ReadToEnd()
$reader.Close()
$zip.Dispose()

$lang = $json | ConvertFrom-Json

$items = [ordered]@{}
$blocks = [ordered]@{}
$entities = [ordered]@{}
$effects = [ordered]@{}
$enchants = [ordered]@{}

function Add-Name($map, [string]$key, [string]$prefix) {
	$id = $key.Substring($prefix.Length)
	$v = [string]$lang.$key
	if ([string]::IsNullOrWhiteSpace($v)) { return }
	if ($v -match "[\r\n\t%]") { return }
	$name = $v.ToLowerInvariant()
	if (-not $map.Contains($name)) { $map[$name] = $id }
}

foreach ($p in $lang.PSObject.Properties) {
	$k = $p.Name
	if ($k.StartsWith("item.minecraft.")) { Add-Name $items $k "item.minecraft." }
	elseif ($k.StartsWith("block.minecraft.")) { Add-Name $blocks $k "block.minecraft." }
	elseif ($k.StartsWith("entity.minecraft.")) { Add-Name $entities $k "entity.minecraft." }
	elseif ($k.StartsWith("effect.minecraft.")) { Add-Name $effects $k "effect.minecraft." }
	elseif ($k.StartsWith("enchantment.minecraft.")) { Add-Name $enchants $k "enchantment.minecraft." }
}

$itemAliases = [ordered]@{
	"sword" = "diamond_sword"; "pickaxe" = "diamond_pickaxe"; "pick" = "diamond_pickaxe";
	"axe" = "diamond_axe"; "shovel" = "diamond_shovel"; "spade" = "diamond_shovel";
	"helmet" = "diamond_helmet"; "hat" = "diamond_helmet"; "cap" = "diamond_helmet";
	"chestplate" = "diamond_chestplate"; "chest plate" = "diamond_chestplate";
	"leggings" = "diamond_leggings"; "pants" = "diamond_leggings"; "trousers" = "diamond_leggings";
	"boots" = "diamond_boots"; "shoes" = "diamond_boots";
	"gun" = "crossbow"; "dynamite" = "tnt"; "bomb" = "tnt"; "explosive" = "tnt";
	"wings" = "elytra"; "glider" = "elytra";
	"totem" = "totem_of_undying"; "respawn totem" = "totem_of_undying";
	"command block" = "command_block"; "cmd block" = "command_block";
	"enchanted book" = "enchanted_book"; "firework" = "firework_rocket";
	"pearl" = "ender_pearl"; "fire starter" = "flint_and_steel"; "lighter" = "flint_and_steel";
	"water bucket" = "water_bucket"; "lava bucket" = "lava_bucket"; "milk" = "milk_bucket";
	"steak" = "cooked_beef"; "cooked beef" = "cooked_beef";
	"shulker" = "shulker_box"; "backpack" = "shulker_box";
	"crafting bench" = "crafting_table"; "workbench" = "crafting_table";
	"wood" = "oak_log"; "log" = "oak_log"; "planks" = "oak_planks"; "plank" = "oak_planks";
	"gold" = "gold_ingot"; "iron" = "iron_ingot"; "coal" = "coal"; "stick" = "stick";
	"diamonds" = "diamond"; "emeralds" = "emerald"; "apples" = "apple"; "bread" = "bread";
	"ender pearl" = "ender_pearl"; "eye of ender" = "ender_eye";
	"god apple" = "enchanted_golden_apple"; "notch apple" = "enchanted_golden_apple";
	"op Apple" = "enchanted_golden_apple";
}

$entityAliases = [ordered]@{
	"creeper" = "creeper"; "enderman" = "enderman"; "ender man" = "enderman";
	"zombie" = "zombie"; "skeleton" = "skeleton"; "spider" = "spider";
	"cave spider" = "cave_spider"; "witch" = "witch"; "villager" = "villager";
	"iron golem" = "iron_golem"; "snow golem" = "snow_golem"; "wither" = "wither";
	"ender dragon" = "ender_dragon"; "dragon" = "ender_dragon"; "pig" = "pig";
	"cow" = "cow"; "sheep" = "sheep"; "chicken" = "chicken"; "horse" = "horse";
	"wolf" = "wolf"; "dog" = "wolf"; "cat" = "cat"; "panda" = "panda"; "rabbit" = "rabbit";
	"fox" = "fox"; "bee" = "bee"; "dolphin" = "dolphin"; "turtle" = "turtle";
	"polar bear" = "polar_bear"; "llama" = "llama"; "wandering trader" = "wandering_trader";
	"piglin" = "piglin"; "zombified piglin" = "zombified_piglin"; "zombie pigman" = "zombified_piglin";
	"hoglin" = "hoglin"; "zoglin" = "zoglin"; "guardian" = "guardian";
	"elder guardian" = "elder_guardian"; "silverfish" = "silverfish"; "phantom" = "phantom";
	"vex" = "vex"; "shulker" = "shulker"; "ghast" = "ghast"; "blaze" = "blaze";
	"magma cube" = "magma_cube"; "slime" = "slime"; "pillager" = "pillager";
	"vindicator" = "vindicator"; "evoker" = "evoker"; "ravager" = "ravager";
	"drowned" = "drowned"; "husk" = "husk"; "stray" = "stray";
	"wither skeleton" = "wither_skeleton"; "squid" = "squid"; "glow squid" = "glow_squid";
	"bat" = "bat"; "mooshroom" = "mooshroom"; "axolotl" = "axolotl"; "goat" = "goat";
	"frog" = "frog"; "warden" = "warden"; "allay" = "allay";
}

$effectAliases = [ordered]@{
	"speed" = "speed"; "swiftness" = "speed"; "slowness" = "slowness"; "jump boost" = "jump_boost";
	"jump" = "jump_boost"; "strength" = "strength"; "resistance" = "resistance";
	"regeneration" = "regeneration"; "regen" = "regeneration"; "night vision" = "night_vision";
	"invisibility" = "invisibility"; "water breathing" = "water_breathing";
	"fire resistance" = "fire_resistance"; "haste" = "haste"; "mining fatigue" = "mining_fatigue";
	"blindness" = "blindness"; "poison" = "poison"; "wither" = "wither"; "glowing" = "glowing";
	"levitation" = "levitation"; "weakness" = "weakness"; "nausea" = "nausea";
	"hunger" = "hunger"; "saturation" = "saturation"; "absorption" = "absorption";
	"health boost" = "health_boost"; "slow falling" = "slow_falling"; "bad omen" = "bad_omen";
	"hero of the village" = "hero_of_the_village"; "conduit power" = "conduit_power";
	"dolphins grace" = "dolphins_grace"; "darkness" = "darkness"; "luck" = "luck";
	"instant health" = "instant_health"; "healing" = "instant_health";
}

$enchantAliases = [ordered]@{
	"protection" = "protection"; "sharpness" = "sharpness"; "unbreaking" = "unbreaking";
	"efficiency" = "efficiency"; "power" = "power"; "punch" = "punch";
	"fire aspect" = "fire_aspect"; "flame" = "flame"; "looting" = "looting";
	"fortune" = "fortune"; "mending" = "mending"; "infinity" = "infinity";
	"respiration" = "respiration"; "aqua affinity" = "aqua_affinity";
	"depth strider" = "depth_strider"; "frost walker" = "frost_walker";
	"soul speed" = "soul_speed"; "swift sneak" = "swift_sneak"; "impaling" = "impaling";
	"loyalty" = "loyalty"; "channeling" = "channeling"; "riptide" = "riptide";
	"multishot" = "multishot"; "piercing" = "piercing"; "quick charge" = "quick_charge";
	"bane of arthropods" = "bane_of_arthropods"; "smite" = "smite"; "knockback" = "knockback";
	"blast protection" = "blast_protection"; "fire protection" = "fire_protection";
	"feather falling" = "feather_falling"; "projectile protection" = "projectile_protection";
	"thorns" = "thorns"; "binding curse" = "binding_curse";
	"vanishing curse" = "vanishing_curse"; "breach" = "breach"; "density" = "density";
	"wind burst" = "wind_burst"; "lure" = "lure"; "luck of the sea" = "luck_of_the_sea";
	"sweeping edge" = "sweeping_edge";
}

foreach ($k in $itemAliases.Keys) { if (-not $items.Contains($k)) { $items[$k] = $itemAliases[$k] } }
foreach ($k in $entityAliases.Keys) { if (-not $entities.Contains($k)) { $entities[$k] = $entityAliases[$k] } }
foreach ($k in $effectAliases.Keys) { if (-not $effects.Contains($k)) { $effects[$k] = $effectAliases[$k] } }
foreach ($k in $enchantAliases.Keys) { if (-not $enchants.Contains($k)) { $enchants[$k] = $enchantAliases[$k] } }

function Escape([string]$s) {
	return $s.Replace("\", "\\").Replace('"', '\"')
}

function To-Json($map) {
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
