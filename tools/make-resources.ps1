# Writes the textures and the small hand-maintained data files for the road blocks.
# Run from anywhere:  powershell -ExecutionPolicy Bypass -File tools\make-resources.ps1
# Models, blockstates, item models and translations come from "gradlew runData" instead.
Add-Type -AssemblyName System.Drawing
$ErrorActionPreference = 'Stop'
$res = Join-Path (Split-Path $PSScriptRoot -Parent) 'src\main\resources'
$assets = Join-Path $res 'assets\cars_3b5alek'
$data = Join-Path $res 'data\cars_3b5alek'
$mod = 'cars_3b5alek'

function Write-Text($path, $text) {
    New-Item -ItemType Directory -Force (Split-Path $path -Parent) | Out-Null
    [IO.File]::WriteAllText($path, ($text.Replace("`r`n", "`n").TrimEnd() + "`n"))
}
function Save-Png($bmp, $path) {
    New-Item -ItemType Directory -Force (Split-Path $path -Parent) | Out-Null
    $bmp.Save($path, [System.Drawing.Imaging.ImageFormat]::Png)
}
function New-Grey($v) { [System.Drawing.Color]::FromArgb(255, $v, ($v + 1), ($v + 3)) }

# ---- Textures: asphalt "C, smooth highway" (same pixels as the approved draft, seed 7) ----
$r = New-Object System.Random 7
$plain = New-Object System.Drawing.Bitmap 16, 16
for ($x = 0; $x -lt 16; $x++) { for ($y = 0; $y -lt 16; $y++) { $plain.SetPixel($x, $y, (New-Grey (48 + $r.Next(-2, 3)))) } }
foreach ($i in 1..7) {
    $x = $r.Next(16); $y = $r.Next(16); $v = $r.Next(53, 57)
    foreach ($dx in 0..2) { foreach ($dy in 0..1) { $plain.SetPixel(($x + $dx) % 16, ($y + $dy) % 16, (New-Grey ($v + $r.Next(-2, 3)))) } }
}
foreach ($i in 1..9) { $plain.SetPixel($r.Next(16), $r.Next(16), (New-Grey ($r.Next(82, 100)))) }
Save-Png $plain (Join-Path $assets 'textures\block\asphalt.png')

# Painted lines. Each shape runs from the block centre towards two of eight directions (north is the top
# of the texture). A dash stops short of the block edge, so neighbours show a gap; a solid line runs to the edge.
$yellow = @(229, 181, 41)
$white = @(218, 219, 214)
$styles = @{
    centre_dashed = @{ colour = $yellow; dashed = $true }
    centre_solid  = @{ colour = $yellow; dashed = $false }
    lane_dashed   = @{ colour = $white; dashed = $true }
    edge_solid    = @{ colour = $white; dashed = $false }
}
$ends = @{ n = @(8, 0); s = @(8, 16); ne = @(16, 0); sw = @(0, 16); nw = @(0, 0) }
$shapes = @{ '' = @('s', 'n'); '_diagonal' = @('sw', 'ne'); '_bend_left' = @('s', 'nw'); '_bend_right' = @('s', 'ne') }
foreach ($style in $styles.Keys) {
    $colour = $styles[$style].colour
    foreach ($name in $shapes.Keys) {
        $tile = New-Object System.Drawing.Bitmap $plain
        $r = New-Object System.Random 2
        for ($x = 0; $x -lt 16; $x++) { for ($y = 0; $y -lt 16; $y++) {
            $px = $x + 0.5 - 8; $py = $y + 0.5 - 8
            foreach ($end in $shapes[$name]) {
                $dx = $ends[$end][0] - 8; $dy = $ends[$end][1] - 8
                $length = [math]::Sqrt($dx * $dx + $dy * $dy)
                $along = ($px * $dx + $py * $dy) / $length
                $across = [math]::Abs($px * $dy - $py * $dx) / $length
                $reach = if (-not $styles[$style].dashed) { $length + 1 } elseif ($length -gt 9) { 7.0 } else { 5.0 }
                if ($along -ge -0.5 -and $along -le $reach -and $across -le 1.0) {
                    $n = $r.Next(-9, 6)
                    $tile.SetPixel($x, $y, [System.Drawing.Color]::FromArgb(255, $colour[0] + $n, $colour[1] + $n, $colour[2] + $n))
                    break
                }
            }
        } }
        Save-Png $tile (Join-Path $assets "textures\block\asphalt_$style$name.png")
    }
}

# Sidewalk "A, concrete slabs" (same pixels as the approved draft, seed 11) and the lighter curb concrete
$r = New-Object System.Random 11
$walk = New-Object System.Drawing.Bitmap 16, 16
for ($x = 0; $x -lt 16; $x++) { for ($y = 0; $y -lt 16; $y++) {
    $n = $r.Next(-4, 5)
    $v = if (($x % 8) -eq 7 -or ($y % 8) -eq 7) { 122 } else { 158 + $n }
    $walk.SetPixel($x, $y, [System.Drawing.Color]::FromArgb(255, $v, $v, ($v - 4)))
} }
Save-Png $walk (Join-Path $assets 'textures\block\sidewalk.png')
$r = New-Object System.Random 13
$stone = New-Object System.Drawing.Bitmap 16, 16
for ($x = 0; $x -lt 16; $x++) { for ($y = 0; $y -lt 16; $y++) {
    $v = 208 + $r.Next(-5, 6)
    if (($x % 8) -eq 7) { $v -= 34 }
    $stone.SetPixel($x, $y, [System.Drawing.Color]::FromArgb(255, $v, $v, ($v - 8)))
} }
Save-Png $stone (Join-Path $assets 'textures\block\curb.png')

# Paint roller item (placeholder drawing)
$roller = New-Object System.Drawing.Bitmap 16, 16
$art = @(
    '................',
    '.......kkkkkk...',
    '......kyyyyyywk.',
    '......kyyyyyywk.',
    '.......kkkkkkwk.',
    '............kk..',
    '...........kk...',
    '..........kk....',
    '.........kk.....',
    '........kk......',
    '.......hh.......',
    '......hhd.......',
    '.....hhd........',
    '....hhd.........',
    '...hhd..........',
    '................')
$palette = @{ k = @(60, 60, 64); y = @(232, 184, 44); w = @(225, 226, 222); h = @(150, 104, 55); d = @(100, 66, 32) }
for ($y = 0; $y -lt 16; $y++) { for ($x = 0; $x -lt 16; $x++) {
    $ch = [string]$art[$y][$x]
    if ($ch -ne '.') { $c = $palette[$ch]; $roller.SetPixel($x, $y, [System.Drawing.Color]::FromArgb(255, $c[0], $c[1], $c[2])) }
} }
Save-Png $roller (Join-Path $assets 'textures\item\paint_roller.png')

# ---- Parent shapes for the layer heights (4, 8, 12 pixels) ----
foreach ($layers in 1..3) {
    $h = $layers * 4
    $v = 16 - $h
    $sides = ('north', 'south', 'west', 'east' | ForEach-Object { "        `"$_`": { `"uv`": [0, $v, 16, 16], `"texture`": `"#side`", `"cullface`": `"$_`" }" }) -join ",`n"
    Write-Text (Join-Path $assets "models\block\template_asphalt_layer_$layers.json") @"
{
  "parent": "minecraft:block/thin_block",
  "elements": [
    {
      "from": [0, 0, 0],
      "to": [16, $h, 16],
      "faces": {
        "down": { "uv": [0, 0, 16, 16], "texture": "#side", "cullface": "down" },
        "up": { "uv": [0, 0, 16, 16], "texture": "#top" },
$sides
      }
    }
  ]
}
"@
}

# ---- Curb shape: a strip 4 wide and 4 high along the north side ----
Write-Text (Join-Path $assets 'models\block\template_curb.json') @"
{
  "parent": "minecraft:block/block",
  "textures": { "particle": "#all" },
  "elements": [
    {
      "from": [0, 0, 0],
      "to": [16, 4, 4],
      "faces": {
        "down": { "uv": [0, 12, 16, 16], "texture": "#all", "cullface": "down" },
        "up": { "uv": [0, 0, 16, 4], "texture": "#all" },
        "north": { "uv": [0, 12, 16, 16], "texture": "#all", "cullface": "north" },
        "south": { "uv": [0, 12, 16, 16], "texture": "#all" },
        "west": { "uv": [0, 12, 4, 16], "texture": "#all", "cullface": "west" },
        "east": { "uv": [12, 12, 16, 16], "texture": "#all", "cullface": "east" }
      }
    }
  ]
}
"@

# ---- Recipes (placeholders until balancing) ----
Write-Text (Join-Path $data 'recipe\sidewalk.json') @"
{
  "type": "minecraft:crafting_shapeless",
  "category": "building",
  "ingredients": ["minecraft:stone", "minecraft:sand", "minecraft:gravel"],
  "result": { "id": "$($mod):sidewalk", "count": 4 }
}
"@
Write-Text (Join-Path $data 'recipe\curb.json') @"
{
  "type": "minecraft:crafting_shaped",
  "category": "building",
  "key": { "#": "$($mod):sidewalk" },
  "pattern": ["###"],
  "result": { "id": "$($mod):curb", "count": 12 }
}
"@
Write-Text (Join-Path $data 'recipe\asphalt.json') @"
{
  "type": "minecraft:crafting_shaped",
  "category": "building",
  "key": { "G": "minecraft:gravel", "C": "minecraft:coal" },
  "pattern": [" G ", "GCG", " G "],
  "result": { "id": "$($mod):asphalt", "count": 8 }
}
"@
Write-Text (Join-Path $data 'recipe\asphalt_layer.json') @"
{
  "type": "minecraft:crafting_shaped",
  "category": "building",
  "key": { "#": "$($mod):asphalt" },
  "pattern": ["###"],
  "result": { "id": "$($mod):asphalt_layer", "count": 12 }
}
"@
Write-Text (Join-Path $data 'recipe\paint_roller.json') @"
{
  "type": "minecraft:crafting_shapeless",
  "category": "equipment",
  "ingredients": ["minecraft:stick", "minecraft:white_wool", "minecraft:white_dye", "minecraft:yellow_dye"],
  "result": { "id": "$($mod):paint_roller" }
}
"@

# ---- Loot tables: what a broken block drops ----
Write-Text (Join-Path $data 'loot_table\blocks\asphalt.json') @"
{
  "type": "minecraft:block",
  "pools": [
    {
      "rolls": 1,
      "entries": [ { "type": "minecraft:item", "name": "$($mod):asphalt", "modifier": { "type": "minecraft:explosion_decay" } } ]
    }
  ],
  "random_sequence": "$($mod):blocks/asphalt"
}
"@
$counts = (2, 3 | ForEach-Object { "            { `"type`": `"minecraft:set_count`", `"count`": $_, `"condition`": { `"type`": `"minecraft:match_block`", `"blocks`": `"$($mod):asphalt_layer`", `"state`": { `"layers`": `"$_`" } } }" }) -join ",`n"
Write-Text (Join-Path $data 'loot_table\blocks\asphalt_layer.json') @"
{
  "type": "minecraft:block",
  "pools": [
    {
      "rolls": 1,
      "entries": [
        {
          "type": "minecraft:item",
          "name": "$($mod):asphalt_layer",
          "modifier": [
$counts,
            { "type": "minecraft:explosion_decay" }
          ]
        }
      ]
    }
  ],
  "random_sequence": "$($mod):blocks/asphalt_layer"
}
"@

foreach ($name in 'sidewalk', 'curb') {
    Write-Text (Join-Path $data "loot_table\blocks\$name.json") @"
{
  "type": "minecraft:block",
  "pools": [
    {
      "rolls": 1,
      "entries": [ { "type": "minecraft:item", "name": "$($mod):$name", "modifier": { "type": "minecraft:explosion_decay" } } ]
    }
  ],
  "random_sequence": "$($mod):blocks/$name"
}
"@
}

# ---- Tags: labels on blocks ----
$both = "{`n  `"values`": [`"$($mod):asphalt`", `"$($mod):asphalt_layer`"]`n}"
$mineable = "{`n  `"values`": [`"$($mod):asphalt`", `"$($mod):asphalt_layer`", `"$($mod):sidewalk`", `"$($mod):curb`"]`n}"
Write-Text (Join-Path $res 'data\minecraft\tags\block\mineable\pickaxe.json') $mineable
Write-Text (Join-Path $data 'tags\block\fast_road.json') $both
"resources written under $res"
