YOUR OWN GOLEMS / СВОИ ГОЛЕМЫ
=============================

EN: Put one .json file per golem into this folder and restart the game. The file name is the id of the golem.
    Statue, shard, block, pictures and recipes are made automatically. Servers and players need the same files.
    A golem whose resource is in no installed mod stays hidden. "color" paints the golem, its shard and shard block.
RU: Положите в эту папку по одному файлу .json на голема и перезапустите игру. Имя файла станет id голема.
    Статую, осколок, блок, картинки и рецепты мод сделает сам. На сервере и у игроков файлы должны совпадать.
    Голем, ресурса которого нет ни в одном моде сборки, остаётся скрытым. "color" красит голема, его осколок и блок.

Example / пример: mythril.json
(lines with // are explanations / строки с // это пояснения)

{
  "name": { "en_us": "Mythril", "ru_ru": "Мифрил" },
  "tier": 3,                                   // 1-4
  "color": "#5fd3e8",
  "smelting": { "shards": 3, "result": "#c:ingots/mythril", "count": 1 },   // item or #tag / предмет или #тег
  "sources": [ "#c:ores/mythril", "minecraft:diamond_ore", "fluid:minecraft:lava" ],
  "traits": [ "swift", "lucky" ],
  "immune_to": [ "fall", "minecraft:poison" ],
  "aura": { "effect": "minecraft:haste", "level": 1, "radius": 6, "target": "players" },
  "additive": "lucky",
  "forging": [ { "parents": [ "diamond", "iron" ], "catalyst": "#c:ingots/mythril", "chance": 0.25, "conditions": [ "below_zero", "near:minecraft:lava" ] } ],
  "obtain": { "soak": "#c:storage_blocks/mythril", "ruins": true },
  "block_change": { "from": "minecraft:stone", "to": "#c:ores/mythril", "rare": true }
}

Needed / обязательны: tier, color, smelting. Everything else may be left out / остальное можно не писать.

obtain           ways to the golem without breeding / как добыть голема без скрещивания:
                   "soak": "minecraft:coal_block"       greased copper golem among 4 of these for a day / смазанный медный голем среди 4 таких блоков
                   "lightning": "minecraft:iron_block"  lightning hits a copper golem on it / молния бьёт медного голема на нём
                   "wild": "#minecraft:is_forest"       biome, #tag or "caves" / биом, #тег или пещеры
                   "ruins": true                        brushed out of ruins / раскапывается в руинах
                   "trophy": "minecraft:warden"         dropped by this entity / выпадает с этого существа
traits           fireproof glowing conductive swift blink hop hot chime cools_lava spark echo lucky diligent sturdy self_repair
additive         one of the traits, lent by grease mixed with this shard / черта, которую даёт смазка с этим осколком
immune_to        fall explosion drowning freezing projectile, or any effect / или любой эффект
aura.target      players golems monsters
conditions       all have to hold / должны выполняться все:
                   below_zero high_up near_water nether end day night full_moon rain thunder dark shrieking
                   near:<block|#tag>  biome:<biome|#tag>  entity:<entity>

A file named like a golem of the mod (iron.json) replaces that golem.
Файл с именем голема из мода (iron.json) заменяет этого голема.
