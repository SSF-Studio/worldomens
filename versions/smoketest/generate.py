import json, os, sys

legacy = len(sys.argv) > 1 and sys.argv[1] == "legacy"
here = os.path.dirname(os.path.abspath(__file__))
pack = os.path.join(here, "datapack-legacy" if legacy else "datapack")
folder = os.path.join(pack, "data", "smoke", "functions" if legacy else "function")
tags = os.path.join(pack, "data", "minecraft", "tags", "functions" if legacy else "function")
for base in (folder, tags):
    if os.path.isdir(base):
        for name in os.listdir(base):
            os.remove(os.path.join(base, name))
os.makedirs(folder, exist_ok=True)
os.makedirs(tags, exist_ok=True)

kinds = ["blood_moon_lord", "blood_eye", "mimic_sack", "living_meteorite", "storm_spirit", "harvest_spirit",
         "nomad_merchant", "horde_warlord", "spectral_captain", "magma_colossus", "void_stalker",
         "eclipse_wraith", "frost_yeti", "piglin_warchief", "tidecaller", "gravedigger", "burrower", "sand_pharaoh", "bog_hag", "soul_warden"]
events = [("blood_moon", "overworld"), ("gold_rush", "overworld"), ("meteor_shower", "overworld"),
          ("thunderstorm", "overworld"), ("blessed_harvest", "overworld"), ("merchant_caravan", "overworld"),
          ("horde", "overworld"), ("treasure_hunt", "overworld"), ("eruption", "the_nether"), ("void_storm", "the_end"),
          ("eclipse", "overworld"), ("blizzard", "overworld"), ("firefly_night", "overworld"),
          ("fishing_festival", "overworld"), ("piglin_warband", "the_nether"), ("drowned_tide", "overworld"), ("village_siege", "overworld"), ("deep_tremor", "overworld"), ("sandstorm", "overworld"), ("aurora_night", "overworld"), ("pillager_expedition", "overworld"), ("bog_haunt", "overworld"), ("soul_tempest", "the_nether")]
if legacy:
    pickaxe = 'minecraft:diamond_pickaxe{worldomens_item:"starfall_pickaxe"}'
else:
    pickaxe = 'minecraft:diamond_pickaxe[minecraft:custom_data={worldomens_item:"starfall_pickaxe"}]'

steps = []
steps.append(["say [smoke] start", "forceload add ~-32 ~-32 ~32 ~32", "worldomens list", "worldomens status", "worldomens help", "worldomens help firefly_night",
              "worldomens help blood_moon", "worldomens help piglin_warband", "worldomens ranking", "worldomens contract",
              "worldomens stats", "worldomens preset", "worldomens preset calm", "worldomens preset epic", "worldomens preset normal", "omens status",
              "time set night"]
             + [f"worldomens summon {k} ~{(i % 4) * 3} ~3 ~{(i // 4) * 3}" for i, k in enumerate(kinds)]
             + ["setblock ~ ~20 ~ minecraft:iron_ore", f"loot spawn ~ ~22 ~ mine ~ ~20 ~ {pickaxe}"])
steps.append(['execute if entity @e[type=item,nbt={Item:{id:"minecraft:iron_ingot"}}] run say [smoke] loot hook ok',
              "kill @e[type=!player]", "say [smoke] killed creatures"])
relics = ["blood_scythe", "starfall_pickaxe", "warlord_axe", "captains_cutlass", "colossus_hammer", "warchiefs_cleaver", "tidecallers_conch",
          "gravediggers_shovel", "burrowers_pick", "pharaohs_scepter", "hag_ladle", "warden_lantern", "tide_staff", "void_blade", "harvest_wand", "nomad_lantern"]
offer = '{tag:{worldomens_item:"%s"}}' if legacy else '{components:{"minecraft:custom_data":{worldomens_item:"%s"}}}'
steps.append([f"worldomens summon nomad_merchant ~{(i % 10) * 2} ~3 ~{(i // 10) * 2}" for i in range(100)])
steps.append(["execute unless entity @e[nbt={Offers:{Recipes:[{sell:" + offer % relic + "}]}}] run say [smoke] missing " + relic for relic in relics]
             + ["kill @e[type=!player]", "say [smoke] checked relics"])
for event, dim in events:
    steps.append([f"say [smoke] start {event}", f"execute in minecraft:{dim} run worldomens start {event}"])
    steps.append([f"execute in minecraft:{dim} run worldomens status", f"execute in minecraft:{dim} run worldomens help", f"execute in minecraft:{dim} run worldomens ranking", f"execute in minecraft:{dim} run worldomens stop",
                  f"say [smoke] stopped {event}"])
steps.append(["worldomens reload", "say [smoke] done", "stop"])

for i, lines in enumerate(steps):
    lines = list(lines)
    if i + 1 < len(steps):
        lines.append(f"schedule function smoke:step{i + 1} 40t")
    with open(os.path.join(folder, f"step{i}.mcfunction"), "w") as f:
        f.write("\n".join(lines) + "\n")
with open(os.path.join(folder, "load.mcfunction"), "w") as f:
    f.write("schedule function smoke:step0 100t\n")
with open(os.path.join(tags, "load.json"), "w") as f:
    json.dump({"values": ["smoke:load"]}, f, indent=1)
