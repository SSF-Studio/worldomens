execute unless entity @e[nbt={Offers:{Recipes:[{sell:{components:{"minecraft:custom_data":{worldomens_item:"blood_scythe"}}}}]}}] run say [smoke] missing blood_scythe
execute unless entity @e[nbt={Offers:{Recipes:[{sell:{components:{"minecraft:custom_data":{worldomens_item:"starfall_pickaxe"}}}}]}}] run say [smoke] missing starfall_pickaxe
execute unless entity @e[nbt={Offers:{Recipes:[{sell:{components:{"minecraft:custom_data":{worldomens_item:"warlord_axe"}}}}]}}] run say [smoke] missing warlord_axe
execute unless entity @e[nbt={Offers:{Recipes:[{sell:{components:{"minecraft:custom_data":{worldomens_item:"captains_cutlass"}}}}]}}] run say [smoke] missing captains_cutlass
execute unless entity @e[nbt={Offers:{Recipes:[{sell:{components:{"minecraft:custom_data":{worldomens_item:"colossus_hammer"}}}}]}}] run say [smoke] missing colossus_hammer
execute unless entity @e[nbt={Offers:{Recipes:[{sell:{components:{"minecraft:custom_data":{worldomens_item:"warchiefs_cleaver"}}}}]}}] run say [smoke] missing warchiefs_cleaver
execute unless entity @e[nbt={Offers:{Recipes:[{sell:{components:{"minecraft:custom_data":{worldomens_item:"tidecallers_conch"}}}}]}}] run say [smoke] missing tidecallers_conch
execute unless entity @e[nbt={Offers:{Recipes:[{sell:{components:{"minecraft:custom_data":{worldomens_item:"gravediggers_shovel"}}}}]}}] run say [smoke] missing gravediggers_shovel
execute unless entity @e[nbt={Offers:{Recipes:[{sell:{components:{"minecraft:custom_data":{worldomens_item:"burrowers_pick"}}}}]}}] run say [smoke] missing burrowers_pick
execute unless entity @e[nbt={Offers:{Recipes:[{sell:{components:{"minecraft:custom_data":{worldomens_item:"pharaohs_scepter"}}}}]}}] run say [smoke] missing pharaohs_scepter
execute unless entity @e[nbt={Offers:{Recipes:[{sell:{components:{"minecraft:custom_data":{worldomens_item:"hag_ladle"}}}}]}}] run say [smoke] missing hag_ladle
execute unless entity @e[nbt={Offers:{Recipes:[{sell:{components:{"minecraft:custom_data":{worldomens_item:"warden_lantern"}}}}]}}] run say [smoke] missing warden_lantern
execute unless entity @e[nbt={Offers:{Recipes:[{sell:{components:{"minecraft:custom_data":{worldomens_item:"tide_staff"}}}}]}}] run say [smoke] missing tide_staff
execute unless entity @e[nbt={Offers:{Recipes:[{sell:{components:{"minecraft:custom_data":{worldomens_item:"void_blade"}}}}]}}] run say [smoke] missing void_blade
execute unless entity @e[nbt={Offers:{Recipes:[{sell:{components:{"minecraft:custom_data":{worldomens_item:"harvest_wand"}}}}]}}] run say [smoke] missing harvest_wand
execute unless entity @e[nbt={Offers:{Recipes:[{sell:{components:{"minecraft:custom_data":{worldomens_item:"nomad_lantern"}}}}]}}] run say [smoke] missing nomad_lantern
kill @e[type=!player]
say [smoke] checked relics
schedule function smoke:step4 40t
