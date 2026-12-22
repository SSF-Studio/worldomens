# Changelog

All notable changes to this project are documented here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and the project uses
[Semantic Versioning](https://semver.org/).

## [2.6.1] - 2026-12-22

### Added

- Minecraft 26.4.1 on Fabric, NeoForge and Forge. NeoForge for 26.4.1 is still a beta. The content is the same as in 2.6.0.

### Changed

- 26.4.1 takes the place of 26.3 among the supported versions; 2.6.0 is the last release for 26.3. Minecraft 1.21.1 and older stay on 2.6.0, which does not have the bug fixed below.
- On 26.4.1 Frostfang slows undead monsters but no longer freezes them, because Minecraft now makes every undead mob immune to freezing.

### Fixed

- Soul soil, mossy stone bricks, cobbled deepslate and chiseled sandstone showed the missing texture as items on Minecraft 1.21.11 and later.

## [2.6.0] - 2026-12-22

### Added

- **Bog Haunting** (`bog_haunt`, overworld, at night, with a player in a swamp or mangrove swamp): a green fog (`fogParticles`) creeps over the swamp and three waves of zombies, slimes, spiders and witches come out of it, led by The Bog Hag (200 health, `bossHealth`), a witch with her own model who poisons and slows everyone near her and calls small slimes. It ends at dawn, or when everyone has left the swamp for `leaveSeconds`. Winning gives Jump Boost (`jumpMinutes`, 10 by default), points, event seals and the new advancements Fog of the Fen, Stew's Done and Bubble, Bubble. Nothing is destroyed.
- **Hag's Ladle**, the relic of the Bog Hag: using it stirs a cloud that hurts and weakens nearby monsters and gives you and nearby players Regeneration. Nomad merchants trade it for seals.
- **Soul Tempest** (`soul_tempest`, Nether, with a player in a Soul Sand Valley): souls and blue flames (`soulParticles`) rise from the valley and three waves of skeletons, wither skeletons and blazes come over the sand, led by The Soul Warden (220 health, `bossHealth`), a wither skeleton with his own model who drains the life of every player within range and heals himself with it. It ends when everyone has left the valley for `leaveSeconds`. Winning gives Fire Resistance (`fireMinutes`, 10 by default), points, event seals and the new advancements Hush of the Valley, Warden Unlit and Light for the Lost. Nothing is destroyed.
- **Warden's Lantern**, the relic of the Soul Warden: raising it releases a pulse of souls that hurts, slows and marks nearby monsters and gives you and nearby players Speed. Nomad merchants trade it for seals.
- Four relics that creatures already carried in their hands are now real items, each with its own power, advancement and Almanac entry:
  - **Tide Staff**, from the Tidecaller (`relicChance`): a wave that hurts, throws back and slows nearby monsters and puts out the fire on you and nearby players.
  - **Void Blade**, a rare drop from void stalkers (`bladeChance`, 0.08 by default): aim at a monster and appear right behind it.
  - **Harvest Wand**, left now and then by the harvest spirit together with a golden seed (`wandChance`, 0.1 by default): ripens the crops around you without being used up.
  - **Nomad's Lantern**, always on offer at the nomad merchant for six event seals: Night Vision and Speed for you and nearby players.
- The Omen Almanac lists the new events, bosses and relics.
- On Minecraft 1.21.5 and later the spawn eggs of the mod's creatures are egg-shaped like the vanilla ones, each with the face of its creature, instead of showing the creature model. Older versions keep the model.

### Changed

- New models in a blockier, more detailed style, with parts that glow in the dark on Minecraft 1.21.2 and later, for The Bog Hag, The Soul Warden, the Frost Yeti, the Magma Colossus, the Mimic Sack, the Void Stalker, the Harvest Spirit, the Nomad Merchant, the Horde Warlord, the Spectral Captain, the Piglin Warchief, the Tidecaller, The Gravedigger, The Burrower and The Sand Pharaoh.

### Fixed

- The Meteor Shower remembers how many meteors it has launched at each player in the saved event data, so restarting the world or server in the middle of the event no longer resets the per-player limit (`impactsPerPlayer`).
- Large creature models stand on the ground instead of sinking into it, and their name floats above the model instead of crossing it.
- The Sand Pharaoh faces the way he walks.

## [2.5.0] - 2026-12-19

A new event for the open country and two fixes for events that run across a restart or near the edge of the loaded area.

### Added

- **Pillager Expedition** (`pillager_expedition`, overworld, by day, with a player on the surface of a plains, meadow or
  forest biome and no villager nearby): three waves of pillagers and vindicators, with ravagers in the last one, march in
  led by an Expedition Captain (60 health, `bossHealth`) who wears an ominous banner. It is not a raid: the captain never
  joins or starts one and gives no Bad Omen or ominous bottle. Nothing is destroyed. Winning gives Strength
  (`strengthMinutes`, 10 by default), points, event seals and the new advancement Broken Banner. It uses only vanilla
  creatures, so it adds no new art.

### Fixed

- Wave events (Horde, Piglin Warband, Tide of the Drowned, Village Siege, Deep Tremor, Sandstorm and Pillager
  Expedition) now remember who fought in the saved event data, so restarting the world or server in the middle of an
  event no longer leaves the winners without their reward and advancement.
- The Meteor Shower checks that a chunk is loaded before reading its blocks, so a crater near the edge of the loaded
  area can no longer force a chunk to load.

## [2.4.0] - 2026-12-18

Two new events with their own bosses and relics, a calm night event, a book that tracks your progress and a reworked Meteor Shower. The changes planned for 2.3.0 ship together with this version.

### Added

- A written Omen Almanac from `/worldomens almanac` or `almanaque`, also available through `/omens` and `/eventos` without operator permission. It tracks experienced events, defeated bosses and obtained relics per player, with clues for undiscovered entries and Spanish or English text.
- **Aurora Night** (`aurora_night`): a peaceful event on clear Overworld nights. Bounded, configurable vanilla color particles form curtains above outdoor players, who receive Night Vision while outside. Players present at dawn earn configurable experience, a point and an advancement. The aurora ends at dawn or when rain begins. No mobs, new items or art.
- **Deep Tremor** (`deep_tremor`, overworld, with a player below `maxY`, Y 0 by default, and under a roof): three waves of
  cave creatures (zombies, skeletons, spiders, cave spiders and silverfish) come out of the rock, led in the last wave by
  **The Burrower** (180 health, shakes the ground and slows nearby players). Ends early if nobody is underground for
  `surfaceGraceSeconds` (90).
- Small cave-ins (`collapses`, every `collapseSeconds` for each player underground): a few blocks of natural stone
  (`collapseBlocks`) crack, smoke for a moment and fall from the ceiling. They never take chests, ores, fluids or any block
  with a block entity, and never touch the spawn protection.
- Winning gives Haste (`hasteMinutes`, 10 by default).
- **Burrower's Pick**: use it for a seismic pulse that hurts and marks nearby monsters and gives Haste to nearby players. It
  drops from The Burrower, sometimes, and the Nomad Merchant trades it for event seals.
- **Sandstorm** (`sandstorm`, overworld, by day, with a player in a desert or badlands): a cloud of sand around the players
  cuts the visibility (`sandParticles`) and three waves of husks, pillagers and vindicators come over the dunes, led in the
  last wave by **The Sand Pharaoh** (190 health, blinds and slows nearby players with a blast of sand). Ends early if nobody
  is in the desert for `leaveSeconds` (90). Winning gives Speed (`speedMinutes`, 10 by default).
- **Pharaoh's Scepter**: use it for a mirage that makes you and nearby players invisible and fast for ten seconds and makes
  the monsters that were chasing them lose track. It drops from The Sand Pharaoh, sometimes, and the Nomad Merchant trades it
  for event seals.
- New advancements, final art and Spanish and English texts for both events, both bosses and both relics, on all seven
  Minecraft versions. On 1.20.1 and older the Sand Pharaoh keeps the normal Husk hitbox, and on 1.16.5 there is no deepslate or
  raw iron: the Burrower looks like a cobblestone beast and drops iron ingots.

### Changed

- **Meteor Shower**, reworked:
  - Impacts are easier to find: an arrow with the type and distance of the nearest impact you have not visited shows on the
    action bar, and a beam of light marks each crater until you reach it. Craters smolder for a while.
  - Four kinds of meteor, picked by weight (`ironWeight`, `goldWeight`, `crystalWeight`, `bolideWeight`): iron (the old one), gold,
    crystal (amethyst and calcite) and the rare bolide, which digs a wider crater, leaves more fragments, may drop Netherite
    Scrap (`bolideScrapChance`) and has ancient debris in its walls.
  - Impacts push nearby creatures away with a shock wave, without damaging them or any block.
  - Visiting an impact site (`visitPoints`) and mining its ores (`minePoints`, up to 8 per site) give event points.
  - A last bolide falls near every player in the final 20 seconds (`finale`).
  - On Minecraft 1.16.5 there is no amethyst, calcite, raw metal or deepslate: the gold and crystal meteorites use gold and lapis blocks and
    only the ores that exist there.

## [2.2.0] - 2026-12-05

A new event that defends a village, and Minecraft 1.21.1 and 1.20.1.

### Added

- **Village Siege** (`village_siege`, overworld at night): starts only when a player is near a village with at least
  `minVillagers` villagers (3 by default). Three waves of undead march on it, led in the last wave by **The Gravedigger**
  (170 health, raises zombies while it fights). Ends at dawn.
- Villagers and iron golems near the players take no damage from the attack (`protectVillagers`), and the attackers do
  not break doors or pick up items.
- Players who win the siege get Hero of the Village (`heroMinutes`, 20 by default).
- **Gravedigger's Shovel**: use it to drive back nearby undead and give Regeneration to nearby players. It drops from
  The Gravedigger, sometimes, and the Nomad Merchant trades it for event seals.
- New advancements and Spanish and English texts for everything.
- **Minecraft 1.21.1** for Fabric, NeoForge and Forge, with its own resource pack. On this version relic cooldowns are
  shared with the vanilla item they are made from, eatable relics are eaten like vanilla food, and the Gravedigger's
  eyes do not glow in the dark.
- **Minecraft 1.20.1** for Fabric and Forge, with its own resource pack. On this version bigger creatures keep the hitbox
  of their base mob, eatable relics are eaten at once on right-click, relic cooldowns are shared with the vanilla item
  they are made from, the Colossus Hammer is a netherite axe (there is no mace yet) and the Gravedigger's eyes do not
  glow in the dark.

### Fixed

- On Forge 1.18.2 the Gold Rush did not add any extra ore drops, and the Blood Moon also strengthened the Wither.

## [2.1.1] - 2026-11-30

The final art for the Piglin Warchief, The Tidecaller, the Warchief's Cleaver and the Tidecaller's Conch.

### Changed

- New 3D models for the Piglin Warchief and The Tidecaller, and new icons for the Warchief's Cleaver and the Tidecaller's Conch, in the resource pack of every version.

### Fixed

- The Tidecaller no longer catches fire in daylight (a summoned one burned like a torch).

## [2.1.0] - 2026-11-30

Three new events, presets to tune how much combat you want, and personal statistics, on all five Minecraft versions.

### Added

- **Piglin Warband** (`piglin_warband`, Nether): three waves of piglins, brutes and hoglins, led in the last wave by the
  **Piglin Warchief** (150-160 health, calls two brutes at half health). Golden armor calms regular piglins but not the
  brutes or the Warchief. Drops gold and, sometimes, the **Warchief's Cleaver** (use it for Absorption and Fire Resistance).
- **Tide of the Drowned** (`drowned_tide`, overworld coast at night): three waves of drowned come out of the water near
  players standing on a coast, led by **The Tidecaller** (pulls nearby players toward it with an undertow). Drops prismarine
  and, sometimes, the **Tidecaller's Conch** (use it for Conduit Power, Dolphin's Grace and Water Breathing). Ends at dawn.
- **Fishing Festival** (`fishing_festival`, overworld daytime near water): a calm event with Luck while it lasts, experience
  and points for every catch (up to a configurable limit per player) and an advancement at the goal.
- **Presets**: `preset` in `config/worldomens.json` (`calm`, `normal` or `epic`) and `/worldomens preset [name]` (operators change it).
  Calm makes events less frequent and favours peaceful ones; epic does the opposite. Your own values are kept.
- `/worldomens stats`: your events taken part in, points, seals and bosses defeated, saved across restarts.
- The `/omens` alias (the 2.0.0 notes promised it, but it was missing).
- The Nomad Merchant can now trade the two new relics for event seals. New advancements and Spanish and English texts for everything.

### Fixed

- In the 1.18.2 and 1.16.5 resource packs the models of relics, creatures and spawn eggs did not apply: their model numbers
  were still computed from the old mod id. The packs are regenerated with the right numbers.

### Changed

- Every comment was removed from the code and configuration files.

## [2.0.0] - Unreleased

The mod id, package and command now match the name: everything that was `worldevents` is `worldomens`.

### Changed

- **Breaking:** the mod id is `worldomens`. The command is `/worldomens` (the alias `/eventos` stays), the
  config file is `config/worldomens.json`, and data and resource pack namespaces use `worldomens:`.
- Jar files are named `worldomens-<loader>-<minecraft>-<version>.jar`.
- The resource pack must be updated together with the mod: the old pack uses the old namespace and will not apply.

### Migration

- On first start, `config/worldevents.json` is moved to `config/worldomens.json` with its values.
- Each dimension's saved event state (running event, planned event and cooldowns) is copied from the old data.
- Event relics and creature spawn eggs you already own still work.
- Not migrated: advancement progress (the advancements have new ids), creatures alive at the moment of the update, and
  the custom model of items you already own until they are given again.

## [1.2.0] - Unreleased

### Added

- **Firefly Night** (`firefly_night`, on all supported Minecraft versions): a five-minute
  nighttime search in the overworld, including Peaceful difficulty. Follow personal green
  lights on nearby open ground with direction, distance and progress hints in English or
  Spanish. Each find grants 5 XP and 2 event points; finding all five grants an advancement.
  Progress survives restarts, and each player has their own lights and reward limit.
  The event ends at dawn and never changes blocks or creates creatures. Vanilla nighttime
  dangers still apply. Config defaults: `lightsPerPlayer` 5 (limited to 1–20) and
  `experiencePerLight` 5 (limited to 0–100), weight 10, cooldown 4800 s, duration 300 s.
  Existing config files receive the new section automatically.
- Added `/worldevents help [id]` and `/eventos help [id]` in English and Spanish.
  With no id, it describes the active event in the current dimension. Players can use help without operator permissions. With an id, it
  explains that event’s objective, reward and conditions without changing world state.
- **Caravan contracts**: players near an active caravan merchant can deliver 48 wheat, 12 iron ingots or 64 rotten flesh for one event seal. `/worldevents contract [id]` and `/eventos encargo [id]` show or complete these deliveries without operator permissions. Each player can complete two per caravan; progress survives server restarts. Creative and spectator players cannot claim seals.
- `/worldevents ranking` and `/eventos ranking` show the current event’s top three scores and your own score and rank. Everyone can use them while an event is active.

- NeoForge and Forge builds for Minecraft 26.3, with the same content as the Fabric build.

### Fixed

- Players on 1.18.2 and 1.16.5 can now use read-only event help without operator permissions.

### Changed

- Meteor Shower shooting stars now start closer and above the player's forward view, then cross toward its center. The existing particle trail and sounds remain; the change makes stars easier to notice without a client mod.
- The Colossus Hammer keeps its dark rock and lava colors in a squarer 16×16 item icon.
- The Nomad Merchant, Harvest Spirit, Horde Warlord and Spectral Captain use their original creature models and textures again.

## [1.1.1] - 2026-11-19

The meteor shower is much easier to notice.

### Changed

- **Meteor Shower**: shooting stars are now thick, glowing lines with a white core and a flame around
  it, lower and closer to the players, twice as frequent and with a whoosh, instead of faint dots high in
  the sky. Meteors fall from higher up with a long fiery tail and a roar, and every impact brings a crack
  of thunder that carries far, more flames and a ring of smoke. Up to 4 meteors per player (was 3).
  The new defaults are `shootingStarInterval` 1, `impactChance` 0.03 and `impactsPerPlayer` 4. A
  `config/worldevents.json` that already exists keeps its old values: delete the `meteor_shower` section
  (or set those three keys) to get the new ones.

## [1.1.0] - 2026-11-16

Two new events, convergences, and a new look for every creature and item.

### Added

- **Eclipse** (`eclipse`, overworld, daytime): the sky goes dark for 5 minutes and the monsters it
  brings walk in the sun without burning. Phantoms dive at players, and after a minute the **Eclipse
  Wraith** (boss) arrives: it swoops at players, blinds those below with darkness pulses and calls
  more phantoms. It can drop the **Eclipse Shard**: right-click for night vision and every monster
  around glows for a while (60 s cooldown). When the sun comes back, what the eclipse brought burns
  again.
- **Blizzard** (`blizzard`, overworld, only when a player is in a snowy biome): snow and wind for
  5 minutes, with strays coming out of the storm. Players out in the open freeze little by little,
  unless they are under a roof, near a fire or wearing leather. After a minute the **Frost Yeti**
  (boss) arrives and its roar chills and slows everyone near it. It can drop **Frostfang**: a sword
  whose hits chill and slow. No block is touched.
- **Convergence**: an event can come as a convergence (8% by default, `convergenceChance` in the
  config; `0` turns it off). It lasts half as long again and gives double points and double seals. The
  boss bar says so.
- New advancements for the two bosses and the two new items, with translations in English and Spanish.

### Changed

- Every creature has a new model in a vanilla style, made of a few blocks with Minecraft-like
  textures, in every version of the mod. The Living Meteorite is unchanged.
- New 16x16 icons for the mod's items, with vanilla-style lighting.
- 1.18.2: the Eclipse Shard is an amethyst shard (there are no echo shards); 1.16.5: a prismarine
  shard. In 1.16.5 there is no freezing, so the blizzard's cold slows players and bites now and
  then instead.

## [1.0.1] - 2026-11-03

Fixes from players' feedback.

### Changed

- The mod is called **World Omens** in game too, as on its pages: in the mod list, the creative tab,
  the advancement tab and the resource pack (also in Spanish). Its id (`worldevents`), the
  `/worldevents` command and `config/worldevents.json` stay the same, so worlds and configs carry on.

### Fixed

- **Captain's Cutlass**: its lunge now moves the player. The push only happened on the server and
  never reached the player's game, so the lunge did nothing but start its cooldown. The same went
  for the Magma Colossus's slam and the eruption's geysers, which now also throw players.
  (26.3, 26.1.2 and 1.21.11; 1.18.2 and 1.16.5 were fine.)
- **Magma Colossus**: it attacks. It now always goes after the nearest player within 32 blocks,
  even one it can't see, and no longer calms down and lets go of its prey near nether portals,
  respawn anchors or warped fungus, as a vanilla hoglin does.
- **Magma Colossus**: it no longer burns or takes damage from fire and lava (hidden, permanent fire
  resistance; colossi from 1.0.0 get it too).
- **Magma Colossus**: it no longer spawns stuck half inside the ground on uneven terrain or inside a
  hill. Twice a hoglin's size, it now looks for a spot with room for it, up to 10 blocks away, and
  gets out by itself if it ever ends up inside blocks.
- **Magma Colossus** (1.18.2 and 1.16.5): its ground slam never went off; now it does.
- Relic weapons (Blood Scythe, Starfall Pickaxe, Warlord's Axe, Captain's Cutlass and Colossus
  Hammer) show their own sprite in hand, like vanilla tools, instead of 3D models that were too big
  and blocky in first person and odd in other players' hands. 1.18.2 and 1.16.5 already did.

## [1.0.0] - 2026-11-01

First public release.

### Added

- Event system: one event at a time per dimension. After a global cooldown, the next
  event is drawn by weight among those available in the dimension and waits for its
  moment (night, enough players) before starting. Per-event cooldowns stop repeats.
- Boss bar with the event name and time left, shown in each player's client language.
  Players who join or change dimension mid-event see it and get a chat notice.
- The active event, the planned next event and all cooldowns are saved with the world
  and survive restarts.
- `config/worldevents.json`: `enabled`, `weight`, `cooldown` and `duration` per event
  (times in seconds), plus each event's own values. Missing keys are added on load
  without touching existing ones; a broken file is never overwritten.
- `/worldevents` (alias `/eventos`, permission level 2): `list`, `start <id>`, `stop`,
  `status`, `reload`. `start` refuses events that cannot happen in the current dimension.
- Server-side translations for `en_us` and `es_es`; vanilla clients see translated text.
- **Blood Moon** (`blood_moon`): a night with extra hostile mobs around players. Hostile
  mobs get more health and damage, and drop double loot and XP when killed by a player.
  Ends at dawn, darkens the sky through the boss bar, adds a faint red mist and blocks
  sleeping (all configurable). No extra mobs inside spawn protection.
- **Gold Rush** (`gold_rush`): for 5 minutes, ores mined by players drop double, with a
  golden sparkle and a chime. Silk touch drops are not multiplied.
- **Meteor Shower** (`meteor_shower`): shooting stars across the night sky, and a few
  meteors that fall near players and leave a small crater lined with ores around a magma
  core. Craters only dig natural terrain and never touch blocks with a block entity,
  liquids or spawn protection. With block damage off, meteors only drop the ores.
- **Thunderstorm** (`thunderstorm`): rain and thunder, visual-only lightning around players,
  creepers charged by the storm and storm spirits. The sky clears when it ends.
- **Blessed Harvest** (`blessed_harvest`): for 5 minutes in the daytime, crops around players
  grow by themselves and ripe crops drop double. It only makes crops grow; no blocks are placed
  or broken.
- **Merchant Caravan** (`merchant_caravan`): for 10 minutes in the daytime, a nomad merchant and
  their llamas camp near players and sell the events' items and rare vanilla goods for emeralds.
- **Horde** (`horde`): three waves of monsters at night, each bigger than the last, the third led
  by a boss. No creepers, zombies never break doors, monsters only come out of the dark, and the
  wave number shows in the boss bar. Players who help beat it get XP; leftovers leave at dawn.
- **Creatures** with their own 3D models, made for vanilla clients: an invisible vanilla mob
  does the moving and fighting, and item displays riding it show the model from the resource
  pack (a floating block without it). The Blood Moon Lord (boss), the Blood Eye, the Mimic
  Sack (gold rush; one hit and it bursts into gold), the Living Meteorite (climbs out of
  craters), the Storm Spirit (calls lightning), the Harvest Spirit (friendly; follows a player
  and leaves golden seeds), the Nomad Merchant (trades like a vanilla merchant) and the Horde
  Warlord (boss; its war cry spurs the horde on).
- **Items**, built on vanilla items with their own name, description and effects: Meteorite
  Fragment, Lucky Nugget, Bloody Tear (summons a blood moon at night), Blood Scythe
  (lifesteal), Starfall Pickaxe (smelts ores as it mines), Bottled Lightning (calls a
  lightning bolt where you look), Golden Seed (ripens the crops around at once) and Warlord's
  Axe (war cry: Strength and Speed for nearby players, with a cooldown shown on the axe).
- An advancement tab for the events.
- `/worldevents give <players> <item> [count]`.
- A spawn egg for every creature (the vanilla egg of its base mob, which brings out the real
  creature) and `/worldevents summon <creature> [pos]`. Summoned creatures belong to no event:
  they stay until defeated, with their abilities, boss bar and loot.
- A creative tab with every item and egg, for games with the mod on the client (singleplayer).
  Vanilla clients don't see it; `/worldevents give` hands out the same items and eggs.
- Optional resource pack (`./gradlew resourcePack`) with 2D item icons, 3D models for the
  scythe and pickaxe in hand and for every creature, and the names of items, creatures and
  advancements in each player's language. Without it everything works with the vanilla look.
- Game tests (`./gradlew runGameTest`, also part of `./gradlew build`) that run the events,
  items and mobs on a real test server, and a client test (`./gradlew runClientGameTest`)
  that saves screenshots of the items and mobs.
- **Event ranking**: players score points during events (kills, ores, crops, trades, bosses).
  When an event ends, the best three are announced and everyone who took part earns
  **Event Seals**, with extra seals for the winner.
- **Treasure Hunt** (`treasure_hunt`): a chest full of loot appears near players, and the action
  bar tells each one how warm they are. The first to open it takes the prize, but the **Spectral
  Captain** (boss; calls cannon fire that never harms the terrain) rises to guard it and the chest
  stays shut until it falls. It may drop the **Captain's Cutlass**, which lunges forward.
- **Eruption** (`eruption`, Nether only): geysers of fire burst around players after a moment's
  warning and the **Magma Colossus** (boss; its slams burn and throw everything around it) comes up
  to hunt them. Nothing touches a block. Monsters killed meanwhile may leave a **Magma Heart**, and
  the colossus may drop the **Colossus Hammer**, a heavy mace that sets its target on fire.
- **Void Storm** (`void_storm`, End only): **Void Stalkers** blink behind their prey and blind it,
  and pulses of the void lift players straight up and let them float back down. Stalkers may drop
  the **Unstable Pearl**, which blinks the player forward.
- Nomad merchants now sell relics (the strongest event items) for event seals.
- Players get a warning a minute before a drawn event starts (`warningSeconds`). Events started
  by command skip it.
