say [smoke] start
forceload add ~-32 ~-32 ~32 ~32
worldomens list
worldomens status
worldomens help
worldomens help firefly_night
worldomens help blood_moon
worldomens help piglin_warband
worldomens ranking
worldomens contract
worldomens stats
worldomens preset
worldomens preset calm
worldomens preset epic
worldomens preset normal
omens status
worldomens give @s warchiefs_cleaver
worldomens give @s tidecallers_conch
worldomens give @s gravediggers_shovel
worldomens give @s burrowers_pick
worldomens give @s pharaohs_scepter
worldomens give @s tide_staff
worldomens give @s void_blade
worldomens give @s harvest_wand
worldomens give @s nomad_lantern
time set night
worldomens summon blood_moon_lord ~0 ~3 ~0
worldomens summon blood_eye ~3 ~3 ~0
worldomens summon mimic_sack ~6 ~3 ~0
worldomens summon living_meteorite ~9 ~3 ~0
worldomens summon storm_spirit ~0 ~3 ~3
worldomens summon harvest_spirit ~3 ~3 ~3
worldomens summon nomad_merchant ~6 ~3 ~3
worldomens summon horde_warlord ~9 ~3 ~3
worldomens summon spectral_captain ~0 ~3 ~6
worldomens summon magma_colossus ~3 ~3 ~6
worldomens summon void_stalker ~6 ~3 ~6
worldomens summon eclipse_wraith ~9 ~3 ~6
worldomens summon frost_yeti ~0 ~3 ~9
worldomens summon piglin_warchief ~3 ~3 ~9
worldomens summon tidecaller ~6 ~3 ~9
worldomens summon gravedigger ~9 ~3 ~9
worldomens summon burrower ~0 ~3 ~12
worldomens summon sand_pharaoh ~3 ~3 ~12
worldomens summon bog_hag ~6 ~3 ~12
worldomens summon soul_warden ~9 ~3 ~12
setblock ~ ~20 ~ minecraft:iron_ore
loot spawn ~ ~22 ~ mine ~ ~20 ~ minecraft:diamond_pickaxe[minecraft:custom_data={worldomens_item:"starfall_pickaxe"}]
schedule function smoke:step1 40t
