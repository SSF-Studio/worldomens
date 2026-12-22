package dev.santiagosantofimio.worldomens.test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.santiagosantofimio.worldomens.config.ModConfig;
import dev.santiagosantofimio.worldomens.data.PlayerStatsData;
import dev.santiagosantofimio.worldomens.data.WorldOmensData;
import dev.santiagosantofimio.worldomens.event.ActiveEvent;
import dev.santiagosantofimio.worldomens.event.EventManager;
import dev.santiagosantofimio.worldomens.event.EventRegistry;
import dev.santiagosantofimio.worldomens.event.EventScores;
import dev.santiagosantofimio.worldomens.event.WorldEvent;
import dev.santiagosantofimio.worldomens.event.impl.AssaultEvent;
import dev.santiagosantofimio.worldomens.event.impl.BogHauntEvent;
import dev.santiagosantofimio.worldomens.event.impl.DeepTremorEvent;
import dev.santiagosantofimio.worldomens.event.impl.DrownedTideEvent;
import dev.santiagosantofimio.worldomens.event.impl.FishingFestivalEvent;
import dev.santiagosantofimio.worldomens.event.impl.MeteorShowerEvent;
import dev.santiagosantofimio.worldomens.event.impl.PiglinWarbandEvent;
import dev.santiagosantofimio.worldomens.event.impl.PillagerExpeditionEvent;
import dev.santiagosantofimio.worldomens.event.impl.SandstormEvent;
import dev.santiagosantofimio.worldomens.event.impl.SoulTempestEvent;
import dev.santiagosantofimio.worldomens.event.impl.VillageSiegeEvent;
import dev.santiagosantofimio.worldomens.item.EventItems;
import dev.santiagosantofimio.worldomens.mob.BogHag;
import dev.santiagosantofimio.worldomens.mob.Burrower;
import dev.santiagosantofimio.worldomens.mob.Creature;
import dev.santiagosantofimio.worldomens.mob.Gravedigger;
import dev.santiagosantofimio.worldomens.mob.HarvestSpirit;
import dev.santiagosantofimio.worldomens.mob.PiglinWarchief;
import dev.santiagosantofimio.worldomens.mob.SandPharaoh;
import dev.santiagosantofimio.worldomens.mob.SoulWarden;
import dev.santiagosantofimio.worldomens.mob.Tidecaller;
import dev.santiagosantofimio.worldomens.mob.VoidStalker;
import dev.santiagosantofimio.worldomens.util.Advancements;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.monster.Pillager;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.piglin.PiglinBrute;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.raid.Raid;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class NewEventsGameTests implements FabricGameTest {
	private static final String MOCK_PLAYER_NAME = "test-mock-player";

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "piglin_warchief", timeoutTicks = 200)
	public void piglinWarchiefDropsItsCleaverAndCallsReinforcements(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		reset(level);
		JsonObject settings = new JsonObject();
		settings.addProperty("relicChance", 1.0);
		Runnable restore = override(PiglinWarbandEvent.ID, settings);
		ServerPlayer player = player(helper, new BlockPos(1, 1, 1));
		EventManager.start(level, event(PiglinWarbandEvent.ID));
		PiglinBrute chief = PiglinWarchief.spawn(level, helper.absolutePos(new BlockPos(4, 1, 4)), "en_us", 160.0);
		PiglinBrute second = PiglinWarchief.spawn(level, helper.absolutePos(new BlockPos(5, 1, 5)), "en_us", 160.0);

		helper.assertTrue(chief != null && PiglinWarchief.is(chief), "no warchief");
		helper.assertTrue(Math.abs(chief.getMaxHealth() - 160.0f) < 1e-3, "warchief health " + chief.getMaxHealth());
		helper.assertTrue(chief.getMainHandItem().isEmpty() && chief.getOffhandItem().isEmpty(), "the warchief holds something");
		helper.assertTrue(chief.hasEffect(MobEffects.INVISIBILITY), "the warchief's brute is visible");
		helper.assertFalse(Creature.parts(chief).isEmpty(), "the warchief has no model");
		second.hurt(level.damageSources().generic(), 130.0f);

		helper.runAfterDelay(30, () -> {
			helper.assertTrue(second.isAlive() && second.getHealth() < second.getMaxHealth() / 2.0f, "the second warchief should be wounded");
			int brutes = 0;
			for (Mob mob : level.getEntitiesOfClass(Mob.class, second.getBoundingBox().inflate(16.0), mob -> mob.getTags().contains(PiglinWarbandEvent.MOB_TAG))) {
				brutes++;
			}
			helper.assertTrue(brutes >= 1, "no reinforcements at half health");
			int bosses = PlayerStatsData.get(level.getServer()).stats(player.getUUID()).bosses();
			chief.hurt(level.damageSources().playerAttack(player), 10000.0f);
			helper.runAfterDelay(3, () -> {
				helper.assertValueEqual(countSpecial(helper, EventItems.WARCHIEFS_CLEAVER), 1, "cleavers dropped");
				helper.assertTrue(count(helper, Items.GOLD_INGOT) >= 8, "not enough gold from the warchief");
				helper.assertTrue(Advancements.has(player, "defeat_piglin_warchief"), "no advancement for the warchief");
				helper.assertValueEqual(PlayerStatsData.get(level.getServer()).stats(player.getUUID()).bosses(), bosses + 1, "boss stat");
				EventManager.stop(level);

				ItemStack cleaver = EventItems.WARCHIEFS_CLEAVER.create("en_us", 1);
				player.setItemInHand(InteractionHand.MAIN_HAND, cleaver);
				InteractionResult used = UseItemCallback.EVENT.invoker().interact(player, level, InteractionHand.MAIN_HAND).getResult();
				helper.assertTrue(used == InteractionResult.SUCCESS, "no gilded resolve: " + used);
				helper.assertTrue(player.hasEffect(MobEffects.ABSORPTION) && player.hasEffect(MobEffects.FIRE_RESISTANCE), "no resolve effects");
				tickCooldowns(player, 3);
				helper.assertTrue(player.getCooldowns().isOnCooldown(cleaver.getItem()), "the cleaver has no cooldown");
				helper.assertTrue(UseItemCallback.EVENT.invoker().interact(player, level, InteractionHand.MAIN_HAND).getResult() == InteractionResult.PASS,
						"a second resolve during the cooldown");
				second.discard();
				restore.run();
				remove(player);
				helper.succeed();
			});
		});
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "tidecaller", timeoutTicks = 100)
	public void tidecallerDropsItsConchAndTheConchBlessesTheSea(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		reset(level);
		JsonObject settings = new JsonObject();
		settings.addProperty("relicChance", 1.0);
		Runnable restore = override(DrownedTideEvent.ID, settings);
		ServerPlayer player = player(helper, new BlockPos(1, 1, 1));
		EventManager.start(level, event(DrownedTideEvent.ID));
		Drowned caller = Tidecaller.spawn(level, helper.absolutePos(new BlockPos(4, 1, 4)), "en_us", 180.0);

		helper.assertTrue(caller != null && Tidecaller.is(caller), "no tidecaller");
		helper.assertTrue(Math.abs(caller.getMaxHealth() - 180.0f) < 1e-3, "tidecaller health " + caller.getMaxHealth());
		helper.assertTrue(caller.getItemBySlot(EquipmentSlot.MAINHAND).isEmpty(), "the tidecaller holds something");
		helper.assertFalse(Creature.parts(caller).isEmpty(), "the tidecaller has no model");
		helper.assertTrue(caller.hasEffect(MobEffects.FIRE_RESISTANCE), "the tidecaller can burn in daylight");
		caller.hurt(level.damageSources().playerAttack(player), 10000.0f);

		helper.runAfterDelay(3, () -> {
			helper.assertValueEqual(countSpecial(helper, EventItems.TIDECALLERS_CONCH), 1, "conchs dropped");
			helper.assertTrue(count(helper, Items.PRISMARINE_CRYSTALS) >= 6, "not enough prismarine from the tidecaller");
			helper.assertTrue(Advancements.has(player, "defeat_tidecaller"), "no advancement for the tidecaller");
			EventManager.stop(level);

			ItemStack conch = EventItems.TIDECALLERS_CONCH.create("en_us", 1);
			player.setItemInHand(InteractionHand.MAIN_HAND, conch);
			InteractionResult used = UseItemCallback.EVENT.invoker().interact(player, level, InteractionHand.MAIN_HAND).getResult();
			helper.assertTrue(used == InteractionResult.SUCCESS, "no tidal blessing: " + used);
			helper.assertTrue(player.hasEffect(MobEffects.CONDUIT_POWER) && player.hasEffect(MobEffects.DOLPHINS_GRACE)
					&& player.hasEffect(MobEffects.WATER_BREATHING), "no blessing effects");
			tickCooldowns(player, 3);
			helper.assertTrue(player.getCooldowns().isOnCooldown(conch.getItem()), "the conch has no cooldown");
			restore.run();
			remove(player);
			helper.succeed();
		});
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "piglin_waves", timeoutTicks = 3000)
	public void piglinWarbandWavesEndInVictory(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		reset(level);
		boolean spawnMobs = level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING);
		level.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(true, level.getServer());
		JsonObject quick = new JsonObject();
		quick.addProperty("mobsPerPlayer", 1);
		quick.addProperty("extraMobsPerWave", 0);
		quick.addProperty("waveBreak", 1);
		quick.addProperty("boss", false);
		Runnable restore = override(PiglinWarbandEvent.ID, quick);
		ServerPlayer player = player(helper, new BlockPos(4, 1, 4));
		List<ChunkPos> forced = forceArea(level, player.chunkPosition(), 2);
		runWaves(helper, level, player, forced, PiglinWarbandEvent.ID, "survive_piglin_warband", restore, spawnMobs);
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "tide_waves", timeoutTicks = 3000)
	public void drownedTideWavesComeFromTheWaterAndEndInVictory(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		reset(level);
		boolean spawnMobs = level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING);
		level.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(true, level.getServer());
		helper.getLevel().setDayTime(15000);
		JsonObject quick = new JsonObject();
		quick.addProperty("mobsPerPlayer", 1);
		quick.addProperty("extraMobsPerWave", 0);
		quick.addProperty("waveBreak", 1);
		quick.addProperty("boss", false);
		Runnable restore = override(DrownedTideEvent.ID, quick);
		ServerPlayer player = player(helper, new BlockPos(4, 1, 4));
		List<ChunkPos> forced = forceArea(level, player.chunkPosition(), 4);
		BlockPos center = helper.absolutePos(new BlockPos(4, 1, 4));
		Map<BlockPos, BlockState> original = new HashMap<>();
		BlockPos.betweenClosed(center.offset(-34, -7, -34), center.offset(34, 0, 34))
				.forEach(pos -> original.put(pos.immutable(), level.getBlockState(pos)));
		Runnable drain = () -> {
			original.forEach((pos, state) -> level.setBlock(pos, state, 2));
			restore.run();
		};
		for (int x = -34; x <= 34; x++) {
			for (int z = -34; z <= 34; z++) {
				boolean island = Math.abs(x) <= 4 && Math.abs(z) <= 4;
				level.setBlock(center.offset(x, -7, z), Blocks.STONE.defaultBlockState(), 2);
				for (int y = -6; y <= -1; y++) {
					level.setBlock(center.offset(x, y, z), (island ? Blocks.STONE : Blocks.WATER).defaultBlockState(), 2);
				}
				level.setBlock(center.offset(x, 0, z), (island ? Blocks.STONE : Blocks.AIR).defaultBlockState(), 2);
			}
		}
		player.teleportTo(center.getX() + 0.5, center.getY() + 1, center.getZ() + 0.5);
		helper.startSequence().thenWaitUntil(() -> helper.assertTrue(level.isNight(), "waiting for night")).thenExecute(() -> {
			DrownedTideEvent tide = (DrownedTideEvent) event(DrownedTideEvent.ID);
			helper.assertTrue(DrownedTideEvent.isOnCoast(level, player), "a player on the island is not on a coast");
			helper.assertTrue(tide.canStart(level), "the tide cannot start on a coast at night");
			runWaves(helper, level, player, forced, DrownedTideEvent.ID, "survive_drowned_tide", drain, spawnMobs);
		});
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "gravedigger", timeoutTicks = 100)
	public void gravediggerRaisesTheDeadAndDropsItsShovel(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		reset(level);
		JsonObject settings = new JsonObject();
		settings.addProperty("relicChance", 1.0);
		Runnable restore = override(VillageSiegeEvent.ID, settings);
		ServerPlayer player = player(helper, new BlockPos(1, 1, 1));
		EventManager.start(level, event(VillageSiegeEvent.ID));
		Husk digger = Gravedigger.spawn(level, helper.absolutePos(new BlockPos(4, 1, 4)), "en_us", 170.0);

		helper.assertTrue(digger != null && Gravedigger.is(digger), "no gravedigger");
		helper.assertTrue(Math.abs(digger.getMaxHealth() - 170.0f) < 1e-3, "gravedigger health " + digger.getMaxHealth());
		helper.assertTrue(digger.getMainHandItem().isEmpty() && digger.getOffhandItem().isEmpty(), "the gravedigger holds something");
		helper.assertTrue(digger.hasEffect(MobEffects.INVISIBILITY), "the gravedigger's husk is visible");
		helper.assertFalse(Creature.parts(digger).isEmpty(), "the gravedigger has no model");
		Gravedigger.raiseDead(level, digger);
		List<Zombie> raised = level.getEntitiesOfClass(Zombie.class, digger.getBoundingBox().inflate(16.0),
				zombie -> zombie.getTags().contains(Gravedigger.RAISED_TAG));
		helper.assertFalse(raised.isEmpty(), "the gravedigger raised nothing");
		helper.assertTrue(raised.getFirst().getTags().contains(VillageSiegeEvent.MOB_TAG), "the raised dead are not part of the siege");
		digger.hurt(level.damageSources().playerAttack(player), 10000.0f);

		helper.runAfterDelay(3, () -> {
			helper.assertValueEqual(countSpecial(helper, EventItems.GRAVEDIGGERS_SHOVEL), 1, "shovels dropped");
			helper.assertTrue(count(helper, Items.EMERALD) >= 6, "not enough emeralds from the gravedigger");
			helper.assertTrue(Advancements.has(player, "defeat_gravedigger"), "no advancement for the gravedigger");
			EventManager.stop(level);

			Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(2, 1, 2));
			zombie.setBaby(false);
			ItemStack shovel = EventItems.GRAVEDIGGERS_SHOVEL.create("en_us", 1);
			player.setItemInHand(InteractionHand.MAIN_HAND, shovel);
			InteractionResult used = UseItemCallback.EVENT.invoker().interact(player, level, InteractionHand.MAIN_HAND).getResult();
			helper.assertTrue(used == InteractionResult.SUCCESS, "the shovel did nothing");
			helper.assertTrue(zombie.getHealth() < zombie.getMaxHealth(), "the last rites did not hurt the undead");
			helper.assertTrue(player.hasEffect(MobEffects.REGENERATION), "no regeneration from the shovel");
			helper.assertTrue(player.getCooldowns().isOnCooldown(shovel.getItem()), "the shovel has no cooldown");
			zombie.discard();
			restore.run();
			remove(player);
			helper.succeed();
		});
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "burrower", timeoutTicks = 100)
	public void burrowerQuakesAndDropsItsPick(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		reset(level);
		JsonObject settings = new JsonObject();
		settings.addProperty("relicChance", 1.0);
		Runnable restore = override(DeepTremorEvent.ID, settings);
		ServerPlayer player = player(helper, new BlockPos(1, 1, 1));
		EventManager.start(level, event(DeepTremorEvent.ID));
		Mob burrower = Burrower.spawn(level, helper.absolutePos(new BlockPos(4, 1, 4)), "en_us", 180.0);

		helper.assertTrue(burrower != null && Burrower.is(burrower), "no burrower");
		helper.assertTrue(Math.abs(burrower.getMaxHealth() - 180.0f) < 1e-3, "burrower health " + burrower.getMaxHealth());
		helper.assertTrue(burrower.getMainHandItem().isEmpty() && burrower.getOffhandItem().isEmpty(), "the burrower holds something");
		helper.assertTrue(burrower.hasEffect(MobEffects.INVISIBILITY), "the burrower's ravager is visible");
		helper.assertFalse(Creature.parts(burrower).isEmpty(), "the burrower has no model");
		player.setOnGround(true);
		float health = player.getHealth();
		Burrower.quake(level, burrower);
		helper.assertTrue(player.getHealth() < health || player.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "the quake did nothing to a player next to it");
		burrower.hurt(level.damageSources().playerAttack(player), 10000.0f);

		helper.runAfterDelay(3, () -> {
			helper.assertValueEqual(countSpecial(helper, EventItems.BURROWERS_PICK), 1, "picks dropped");
			helper.assertTrue(count(helper, Items.DIAMOND) >= 3, "not enough diamonds from the burrower");
			helper.assertTrue(Advancements.has(player, "defeat_burrower"), "no advancement for the burrower");
			EventManager.stop(level);

			Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(2, 1, 2));
			zombie.setBaby(false);
			ItemStack pick = EventItems.BURROWERS_PICK.create("en_us", 1);
			player.setItemInHand(InteractionHand.MAIN_HAND, pick);
			InteractionResult used = UseItemCallback.EVENT.invoker().interact(player, level, InteractionHand.MAIN_HAND).getResult();
			helper.assertTrue(used == InteractionResult.SUCCESS, "the pick did nothing");
			helper.assertTrue(zombie.getHealth() < zombie.getMaxHealth(), "the seismic pulse did not hurt the monster");
			helper.assertTrue(zombie.hasEffect(MobEffects.GLOWING), "the pulse did not mark the monster");
			helper.assertTrue(player.hasEffect(MobEffects.DIG_SPEED), "no haste from the pick");
			helper.assertTrue(player.getCooldowns().isOnCooldown(pick.getItem()), "the pick has no cooldown");
			zombie.discard();
			restore.run();
			remove(player);
			helper.succeed();
		});
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "deep_tremor", timeoutTicks = 100)
	public void deepTremorNeedsDepthAndCollapsesOnlyNaturalStone(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		reset(level);
		JsonObject settings = new JsonObject();
		settings.addProperty("maxY", 10000);
		Runnable restore = override(DeepTremorEvent.ID, settings);
		for (int x = 0; x <= 8; x++) {
			for (int z = 0; z <= 8; z++) {
				helper.setBlock(x, 0, z, Blocks.STONE);
				helper.setBlock(x, 1, z, Blocks.AIR);
				helper.setBlock(x, 2, z, Blocks.AIR);
				helper.setBlock(x, 3, z, Blocks.AIR);
				helper.setBlock(x, 4, z, Blocks.STONE);
			}
		}
		BlockPos chest = new BlockPos(4, 4, 5);
		BlockPos ore = new BlockPos(5, 4, 4);
		helper.setBlock(chest, Blocks.CHEST);
		helper.setBlock(ore, Blocks.DIAMOND_ORE);
		ServerPlayer player = player(helper, new BlockPos(4, 1, 4));
		DeepTremorEvent tremor = (DeepTremorEvent) event(DeepTremorEvent.ID);

		helper.assertTrue(tremor.canStart(level), "the tremor cannot start under a stone roof below the height limit");
		JsonObject shallow = new JsonObject();
		shallow.addProperty("maxY", -10000);
		Runnable restoreDeep = override(DeepTremorEvent.ID, shallow);
		helper.assertFalse(tremor.canStart(level), "the tremor started above the height limit");
		restoreDeep.run();
		Runnable restoreAgain = override(DeepTremorEvent.ID, settings);

		int scheduled = tremor.warn(level, player);
		helper.assertTrue(scheduled >= 1, "no ceiling blocks were marked to fall");
		tremor.dropPending(level);
		List<FallingBlockEntity> rubble = level.getEntitiesOfClass(FallingBlockEntity.class, player.getBoundingBox().inflate(16.0),
				entity -> entity.getTags().contains(DeepTremorEvent.COLLAPSE_TAG));
		helper.assertFalse(rubble.isEmpty(), "nothing fell from the ceiling");
		helper.assertTrue(rubble.size() <= 4, "too many blocks fell: " + rubble.size());
		helper.assertTrue(level.getBlockState(helper.absolutePos(chest)).is(Blocks.CHEST), "the collapse took a chest");
		helper.assertTrue(level.getBlockState(helper.absolutePos(ore)).is(Blocks.DIAMOND_ORE), "the collapse took an ore");
		rubble.forEach(FallingBlockEntity::discard);
		restoreAgain.run();
		restore.run();
		remove(player);
		helper.succeed();
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "sand_pharaoh", timeoutTicks = 100)
	public void sandPharaohBlindsAndDropsItsScepter(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		reset(level);
		JsonObject settings = new JsonObject();
		settings.addProperty("relicChance", 1.0);
		Runnable restore = override(SandstormEvent.ID, settings);
		ServerPlayer player = player(helper, new BlockPos(1, 1, 1));
		EventManager.start(level, event(SandstormEvent.ID));
		Husk pharaoh = SandPharaoh.spawn(level, helper.absolutePos(new BlockPos(4, 1, 4)), "en_us", 190.0);

		helper.assertTrue(pharaoh != null && SandPharaoh.is(pharaoh), "no sand pharaoh");
		helper.assertTrue(Math.abs(pharaoh.getMaxHealth() - 190.0f) < 1e-3, "pharaoh health " + pharaoh.getMaxHealth());
		helper.assertTrue(pharaoh.getMainHandItem().isEmpty() && pharaoh.getOffhandItem().isEmpty(), "the pharaoh holds something");
		helper.assertTrue(pharaoh.hasEffect(MobEffects.INVISIBILITY), "the pharaoh's husk is visible");
		helper.assertFalse(Creature.parts(pharaoh).isEmpty(), "the pharaoh has no model");
		SandPharaoh.sandBlast(level, pharaoh);
		helper.assertTrue(player.hasEffect(MobEffects.BLINDNESS), "the sand blast did not blind the player");
		player.removeAllEffects();
		pharaoh.hurt(level.damageSources().playerAttack(player), 10000.0f);

		helper.runAfterDelay(3, () -> {
			helper.assertValueEqual(countSpecial(helper, EventItems.PHARAOHS_SCEPTER), 1, "scepters dropped");
			helper.assertTrue(count(helper, Items.GOLD_INGOT) >= 10, "not enough gold from the pharaoh");
			helper.assertTrue(Advancements.has(player, "defeat_sand_pharaoh"), "no advancement for the pharaoh");
			EventManager.stop(level);

			Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(2, 1, 2));
			zombie.setBaby(false);
			zombie.setTarget(player);
			ItemStack scepter = EventItems.PHARAOHS_SCEPTER.create("en_us", 1);
			player.setItemInHand(InteractionHand.MAIN_HAND, scepter);
			InteractionResult used = UseItemCallback.EVENT.invoker().interact(player, level, InteractionHand.MAIN_HAND).getResult();
			helper.assertTrue(used == InteractionResult.SUCCESS, "the scepter did nothing");
			helper.assertTrue(player.hasEffect(MobEffects.INVISIBILITY) && player.hasEffect(MobEffects.MOVEMENT_SPEED), "no mirage effects");
			helper.assertTrue(zombie.getTarget() == null, "the monster still sees the player through the mirage");
			helper.assertTrue(player.getCooldowns().isOnCooldown(scepter.getItem()), "the scepter has no cooldown");
			zombie.discard();
			restore.run();
			remove(player);
			helper.succeed();
		});
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "sandstorm", timeoutTicks = 400)
	public void sandstormStartsInTheDesertByDayOnly(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		reset(level);
		boolean spawnMobs = level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING);
		level.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(true, level.getServer());
		ServerPlayer player = player(helper, new BlockPos(4, 1, 4));
		SandstormEvent storm = (SandstormEvent) event(SandstormEvent.ID);
		helper.assertTrue(storm.isAvailable(level), "not available in the overworld");
		helper.assertTrue(Math.abs(storm.settings().getDouble("bossHealth") - 190.0) < 1e-3, "default boss health");
		level.setDayTime(2000);
		helper.runAfterDelay(10, () -> {
			helper.assertFalse(level.isNight(), "still night");
			helper.assertTrue(storm.canStart(level) == SandstormEvent.isDesert(level, player.blockPosition()), "the sandstorm by day does not follow the biome");
			level.setDayTime(15000);
			helper.runAfterDelay(10, () -> {
				helper.assertTrue(level.isNight(), "still day");
				helper.assertFalse(storm.canStart(level), "the sandstorm started at night");
				level.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(spawnMobs, level.getServer());
				remove(player);
				helper.succeed();
			});
		});
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "creature_relics", timeoutTicks = 100)
	public void creatureRelicsDropAndWork(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		reset(level);
		ServerPlayer player = player(helper, new BlockPos(1, 1, 1));
		Mob caller = Tidecaller.spawn(level, helper.absolutePos(new BlockPos(5, 1, 5)), "en_us", 100.0);
		Tidecaller.dropLoot(level, caller, player, 1.0);
		Creature.remove(caller);
		Mob stalker = VoidStalker.spawn(level, helper.absolutePos(new BlockPos(5, 1, 5)), "en_us");
		VoidStalker.dropLoot(level, stalker, player, 0.0, 1.0);
		Creature.remove(stalker);
		Allay spirit = HarvestSpirit.spawn(level, helper.absolutePos(new BlockPos(5, 2, 5)), "en_us", player);
		HarvestSpirit.leaveSeed(level, spirit, player, 1.0);
		Creature.remove(spirit);
		helper.assertValueEqual(countSpecial(helper, EventItems.TIDE_STAFF), 1, "staffs dropped");
		helper.assertValueEqual(countSpecial(helper, EventItems.VOID_BLADE), 1, "blades dropped");
		helper.assertValueEqual(countSpecial(helper, EventItems.HARVEST_WAND), 1, "wands dropped");

		Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(4, 1, 1));
		zombie.setBaby(false);
		zombie.setNoAi(true);
		float before = zombie.getHealth();
		ItemStack staff = useRelic(helper, player, EventItems.TIDE_STAFF, InteractionResult.SUCCESS);
		helper.assertTrue(zombie.getHealth() < before && zombie.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "the wave did not hurt and slow the monster");
		helper.assertTrue(zombie.getDeltaMovement().x > 0.5, "the wave did not push the monster away");
		helper.assertTrue(player.getCooldowns().isOnCooldown(staff.getItem()), "the staff has no cooldown");

		player.lookAt(EntityAnchorArgument.Anchor.EYES, player.position().add(-5.0, 1.5, 0.0));
		useRelic(helper, player, EventItems.VOID_BLADE, InteractionResult.FAIL);
		zombie.setDeltaMovement(Vec3.ZERO);
		zombie.setYRot(90.0f);
		zombie.setYHeadRot(90.0f);
		player.lookAt(EntityAnchorArgument.Anchor.EYES, zombie.getBoundingBox().getCenter());
		useRelic(helper, player, EventItems.VOID_BLADE, InteractionResult.SUCCESS);
		helper.assertTrue(player.getX() > zombie.getX(), "the blade did not carry the player behind the monster");

		useRelic(helper, player, EventItems.NOMAD_LANTERN, InteractionResult.SUCCESS);
		helper.assertTrue(player.hasEffect(MobEffects.NIGHT_VISION) && player.hasEffect(MobEffects.MOVEMENT_SPEED), "the lantern gave no light");

		useRelic(helper, player, EventItems.HARVEST_WAND, InteractionResult.FAIL);
		BlockPos crop = player.blockPosition().relative(Direction.NORTH);
		level.setBlockAndUpdate(crop.below(), Blocks.FARMLAND.defaultBlockState());
		level.setBlockAndUpdate(crop, Blocks.WHEAT.defaultBlockState());
		useRelic(helper, player, EventItems.HARVEST_WAND, InteractionResult.SUCCESS);
		helper.assertTrue(((CropBlock) Blocks.WHEAT).isMaxAge(level.getBlockState(crop)), "the wand did not ripen the wheat");
		zombie.discard();
		remove(player);
		helper.succeed();
	}

	private static ItemStack useRelic(GameTestHelper helper, ServerPlayer player, EventItems.EventItem relic, InteractionResult expected) {
		ItemStack stack = relic.create("en_us", 1);
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		InteractionResult result = UseItemCallback.EVENT.invoker().interact(player, helper.getLevel(), InteractionHand.MAIN_HAND).getResult();
		helper.assertTrue(result == expected, relic.id() + " returned " + result);
		return stack;
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "bog_hag", timeoutTicks = 100)
	public void bogHagPoisonsSpawnsSlimesAndDropsItsLadle(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		reset(level);
		JsonObject settings = new JsonObject();
		settings.addProperty("relicChance", 1.0);
		Runnable restore = override(BogHauntEvent.ID, settings);
		ServerPlayer player = player(helper, new BlockPos(1, 1, 1));
		EventManager.start(level, event(BogHauntEvent.ID));
		Mob hag = BogHag.spawn(level, helper.absolutePos(new BlockPos(4, 1, 4)), "en_us", 200.0);

		helper.assertTrue(hag != null && BogHag.is(hag), "no bog hag");
		helper.assertTrue(Math.abs(hag.getMaxHealth() - 200.0f) < 1e-3, "hag health " + hag.getMaxHealth());
		helper.assertTrue(hag.getMainHandItem().isEmpty() && hag.getOffhandItem().isEmpty(), "the hag holds something");
		helper.assertTrue(hag.hasEffect(MobEffects.INVISIBILITY), "the hag's witch is visible");
		helper.assertFalse(Creature.parts(hag).isEmpty(), "the hag has no model");
		hag.setTarget(player);
		BogHag.brew(level, hag);
		helper.assertTrue(player.hasEffect(MobEffects.POISON), "the brew did not poison the player");
		helper.assertTrue(!level.getEntitiesOfClass(Slime.class, hag.getBoundingBox().inflate(24.0), slime -> slime.getTags().contains(BogHauntEvent.MOB_TAG)).isEmpty(), "the brew called no slimes");
		player.removeAllEffects();
		hag.hurt(level.damageSources().playerAttack(player), 10000.0f);

		helper.runAfterDelay(3, () -> {
			helper.assertValueEqual(countSpecial(helper, EventItems.HAG_LADLE), 1, "ladles dropped");
			helper.assertTrue(count(helper, Items.SLIME_BALL) >= 8, "not enough slime from the hag");
			helper.assertTrue(Advancements.has(player, "defeat_bog_hag"), "no advancement for the hag");
			EventManager.stop(level);

			Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(2, 1, 2));
			zombie.setBaby(false);
			ItemStack ladle = EventItems.HAG_LADLE.create("en_us", 1);
			player.setItemInHand(InteractionHand.MAIN_HAND, ladle);
			float before = zombie.getHealth();
			InteractionResult used = UseItemCallback.EVENT.invoker().interact(player, level, InteractionHand.MAIN_HAND).getResult();
			helper.assertTrue(used == InteractionResult.SUCCESS, "the ladle did nothing");
			helper.assertTrue(player.hasEffect(MobEffects.REGENERATION), "no regeneration for the player");
			helper.assertTrue(zombie.hasEffect(MobEffects.WEAKNESS) && zombie.getHealth() < before, "the monster was not hurt and weakened");
			helper.assertTrue(player.getCooldowns().isOnCooldown(ladle.getItem()), "the ladle has no cooldown");
			zombie.discard();
			restore.run();
			remove(player);
			helper.succeed();
		});
	}


	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "bog_haunt", timeoutTicks = 400)
	public void bogHauntStartsInTheSwampAtNightOnly(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		reset(level);
		boolean spawnMobs = level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING);
		level.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(true, level.getServer());
		ServerPlayer player = player(helper, new BlockPos(4, 1, 4));
		BogHauntEvent haunt = (BogHauntEvent) event(BogHauntEvent.ID);
		helper.assertTrue(haunt.isAvailable(level), "not available in the overworld");
		helper.assertTrue(Math.abs(haunt.settings().getDouble("bossHealth") - 200.0) < 1e-3, "default boss health");
		level.setDayTime(2000);
		helper.runAfterDelay(10, () -> {
			helper.assertFalse(level.isNight(), "still night");
			helper.assertFalse(haunt.canStart(level), "the haunting started by day");
			level.setDayTime(15000);
			helper.runAfterDelay(10, () -> {
				helper.assertTrue(level.isNight(), "still day");
				helper.assertTrue(haunt.canStart(level) == BogHauntEvent.isSwamp(level, player.blockPosition()), "the haunting at night does not follow the biome");
				level.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(spawnMobs, level.getServer());
				remove(player);
				helper.succeed();
			});
		});
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "soul_warden", timeoutTicks = 100)
	public void soulWardenDrainsLifeAndDropsItsLantern(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		reset(level);
		JsonObject settings = new JsonObject();
		settings.addProperty("relicChance", 1.0);
		Runnable restore = override(SoulTempestEvent.ID, settings);
		ServerPlayer player = player(helper, new BlockPos(1, 1, 1));
		EventManager.start(level, event(SoulTempestEvent.ID));
		Mob warden = SoulWarden.spawn(level, helper.absolutePos(new BlockPos(4, 1, 4)), "en_us", 220.0);

		helper.assertTrue(warden != null && SoulWarden.is(warden), "no soul warden");
		helper.assertTrue(Math.abs(warden.getMaxHealth() - 220.0f) < 1e-3, "warden health " + warden.getMaxHealth());
		helper.assertTrue(warden.getMainHandItem().isEmpty() && warden.getOffhandItem().isEmpty(), "the warden holds something");
		helper.assertTrue(warden.hasEffect(MobEffects.INVISIBILITY), "the warden's skeleton is visible");
		helper.assertFalse(Creature.parts(warden).isEmpty(), "the warden has no model");
		warden.setHealth(100.0f);
		SoulWarden.drain(level, warden);
		helper.assertTrue(warden.getHealth() > 100.0f, "the warden did not heal");
		player.removeAllEffects();
		warden.hurt(level.damageSources().playerAttack(player), 10000.0f);

		helper.runAfterDelay(3, () -> {
			helper.assertValueEqual(countSpecial(helper, EventItems.WARDEN_LANTERN), 1, "lanterns dropped");
			helper.assertTrue(count(helper, Items.QUARTZ) >= 10, "not enough quartz from the warden");
			helper.assertTrue(Advancements.has(player, "defeat_soul_warden"), "no advancement for the warden");
			EventManager.stop(level);

			Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(2, 1, 2));
			zombie.setBaby(false);
			ItemStack lantern = EventItems.WARDEN_LANTERN.create("en_us", 1);
			player.setItemInHand(InteractionHand.MAIN_HAND, lantern);
			float before = zombie.getHealth();
			InteractionResult used = UseItemCallback.EVENT.invoker().interact(player, level, InteractionHand.MAIN_HAND).getResult();
			helper.assertTrue(used == InteractionResult.SUCCESS, "the lantern did nothing");
			helper.assertTrue(player.hasEffect(MobEffects.MOVEMENT_SPEED), "no speed for the player");
			helper.assertTrue(zombie.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && zombie.hasEffect(MobEffects.GLOWING) && zombie.getHealth() < before, "the monster was not hurt, slowed and marked");
			helper.assertTrue(player.getCooldowns().isOnCooldown(lantern.getItem()), "the lantern has no cooldown");
			zombie.discard();
			restore.run();
			remove(player);
			helper.succeed();
		});
	}


	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "soul_tempest", timeoutTicks = 100)
	public void soulTempestIsOnlyForTheNether(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		reset(level);
		ServerPlayer player = player(helper, new BlockPos(4, 1, 4));
		SoulTempestEvent tempest = (SoulTempestEvent) event(SoulTempestEvent.ID);
		helper.assertTrue(Math.abs(tempest.settings().getDouble("bossHealth") - 220.0) < 1e-3, "default boss health");
		helper.assertFalse(tempest.isAvailable(level), "available outside the nether");
		helper.assertFalse(tempest.canStart(level) && !SoulTempestEvent.isValley(level, player.blockPosition()), "started outside the valley");
		remove(player);
		helper.succeed();
	}


	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "village_siege", timeoutTicks = 3000)
	public void villageSiegeNeedsVillagersAndKeepsThemAlive(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		reset(level);
		boolean spawnMobs = level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING);
		level.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(true, level.getServer());
		level.setDayTime(15000);
		JsonObject quick = new JsonObject();
		quick.addProperty("mobsPerPlayer", 1);
		quick.addProperty("extraMobsPerWave", 0);
		quick.addProperty("waveBreak", 1);
		quick.addProperty("boss", false);
		Runnable restore = override(VillageSiegeEvent.ID, quick);
		ServerPlayer player = player(helper, new BlockPos(4, 1, 4));
		List<ChunkPos> forced = forceArea(level, player.chunkPosition(), 4);
		BlockPos center = helper.absolutePos(new BlockPos(4, 1, 4));
		for (int x = -34; x <= 34; x++) {
			for (int z = -34; z <= 34; z++) {
				level.setBlock(center.offset(x, -1, z), Blocks.STONE.defaultBlockState(), 2);
				for (int y = 0; y <= 5; y++) {
					level.setBlock(center.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
				}
			}
		}
		List<Villager> villagers = new ArrayList<>();
		helper.startSequence().thenWaitUntil(() -> helper.assertTrue(level.isNight(), "waiting for night")).thenExecute(() -> {
			VillageSiegeEvent siege = (VillageSiegeEvent) event(VillageSiegeEvent.ID);
			level.getEntitiesOfClass(Villager.class, player.getBoundingBox().inflate(64.0)).forEach(Villager::discard);
			helper.assertFalse(siege.canStart(level), "the siege started without villagers");
			for (int i = 0; i < 3; i++) {
				Villager villager = helper.spawn(EntityType.VILLAGER, new BlockPos(3 + i, 1, 6));
				villager.setNoAi(true);
				villagers.add(villager);
			}
		}).thenIdle(2).thenExecute(() -> {
			VillageSiegeEvent siege = (VillageSiegeEvent) event(VillageSiegeEvent.ID);
			helper.assertTrue(siege.canStart(level), "the siege cannot start next to a village at night");
			boolean[] immunityChecked = {false};
			helper.onEachTick(() -> {
				Villager villager = villagers.getFirst();
				if (!immunityChecked[0] && EventManager.active(level) != null && villager.hasEffect(MobEffects.DAMAGE_RESISTANCE)) {
					villager.hurt(level.damageSources().generic(), 100.0f);
					helper.assertTrue(villager.isAlive() && villager.getHealth() == villager.getMaxHealth(), "a villager was hurt during the siege");
					immunityChecked[0] = true;
				}
			});
			runWaves(helper, level, player, forced, VillageSiegeEvent.ID, "survive_village_siege", () -> {
				helper.assertTrue(immunityChecked[0], "the villagers were never protected");
				helper.assertTrue(player.hasEffect(MobEffects.HERO_OF_THE_VILLAGE), "no hero of the village");
				villagers.forEach(Villager::discard);
				restore.run();
			}, spawnMobs);
		});
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "pillager_expedition", timeoutTicks = 400)
	public void pillagerExpeditionNeedsOpenCountryByDayAwayFromVillages(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		reset(level);
		boolean spawnMobs = level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING);
		level.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(true, level.getServer());
		ServerPlayer player = player(helper, new BlockPos(4, 1, 4));
		PillagerExpeditionEvent expedition = (PillagerExpeditionEvent) event(PillagerExpeditionEvent.ID);
		helper.assertTrue(expedition.isAvailable(level), "not available in the overworld");
		helper.assertFalse(expedition.peaceful(), "the expedition is peaceful");
		helper.assertTrue(Math.abs(expedition.settings().getDouble("bossHealth") - PillagerExpeditionEvent.CAPTAIN_HEALTH) < 1e-3, "default captain health");
		helper.assertTrue(expedition.settings().getInt("strengthMinutes") == 10, "default reward minutes");
		Villager[] villager = new Villager[1];
		level.setDayTime(2000);
		helper.startSequence().thenWaitUntil(() -> helper.assertFalse(level.isNight(), "waiting for daylight")).thenExecute(() -> {
			boolean open = PillagerExpeditionEvent.isOpenCountry(level, player.blockPosition());
			helper.assertFalse(PillagerExpeditionEvent.inVillage(level, player), "villagers in an empty test area");
			helper.assertTrue(expedition.canStart(level) == open, "the expedition by day does not follow the biome and the sky");
			villager[0] = helper.spawn(EntityType.VILLAGER, new BlockPos(3, 1, 6));
			villager[0].setNoAi(true);
		}).thenIdle(2).thenExecute(() -> {
			helper.assertTrue(PillagerExpeditionEvent.inVillage(level, player), "a villager next to the player is not a village");
			helper.assertFalse(expedition.canStart(level), "the expedition started inside a village");
			villager[0].discard();
			level.setDayTime(15000);
		}).thenWaitUntil(() -> helper.assertTrue(level.isNight(), "waiting for night")).thenExecute(() -> {
			helper.assertFalse(expedition.canStart(level), "the expedition started at night");
			level.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(spawnMobs, level.getServer());
			remove(player);
		}).thenSucceed();
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "expedition_captain", timeoutTicks = 100)
	public void expeditionCaptainCarriesTheBannerWithoutStartingARaid(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		reset(level);
		ServerPlayer player = player(helper, new BlockPos(1, 1, 1));
		Pillager captain = PillagerExpeditionEvent.spawnCaptain(level, helper.absolutePos(new BlockPos(4, 1, 4)), "en_us", 60.0);

		helper.assertTrue(captain != null && PillagerExpeditionEvent.CAPTAIN.is(captain), "no captain");
		helper.assertTrue(Math.abs(captain.getMaxHealth() - 60.0f) < 1e-3, "captain health " + captain.getMaxHealth());
		ItemStack ominous = Raid.getLeaderBannerInstance(level.registryAccess().lookupOrThrow(Registries.BANNER_PATTERN));
		helper.assertTrue(ItemStack.matches(captain.getItemBySlot(EquipmentSlot.HEAD), ominous), "the captain does not wear the banner");
		helper.assertFalse(captain.isCaptain(), "the captain counts as a raid captain");
		helper.assertFalse(captain.canJoinRaid(), "the captain can join a raid");
		helper.assertTrue(captain.getCustomName() != null, "the captain has no name");
		helper.assertTrue(captain.getCurrentRaid() == null, "the captain is in a raid");

		captain.hurt(level.damageSources().playerAttack(player), 10000.0f);
		helper.assertTrue(count(helper, Items.OMINOUS_BOTTLE) == 0, "the captain dropped an ominous bottle");
		helper.assertTrue(level.getRaids().getNearbyRaid(captain.blockPosition(), 9216) == null, "a raid started");
		remove(player);
		helper.succeed();
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "expedition_waves", timeoutTicks = 3000)
	public void pillagerExpeditionWavesEndWithTheCaptainFelled(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		reset(level);
		boolean spawnMobs = level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING);
		level.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(true, level.getServer());
		JsonObject quick = new JsonObject();
		quick.addProperty("mobsPerPlayer", 1);
		quick.addProperty("extraMobsPerWave", 0);
		quick.addProperty("waveBreak", 1);
		Runnable restoreConfig = override(PillagerExpeditionEvent.ID, quick);
		ServerPlayer player = player(helper, new BlockPos(4, 1, 4));
		List<ChunkPos> forced = forceArea(level, player.chunkPosition(), 4);
		BlockPos center = helper.absolutePos(new BlockPos(4, 1, 4));
		for (int x = -34; x <= 34; x++) {
			for (int z = -34; z <= 34; z++) {
				level.setBlock(center.offset(x, -1, z), Blocks.STONE.defaultBlockState(), 2);
				for (int y = 0; y <= 5; y++) {
					level.setBlock(center.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
				}
			}
		}
		boolean[] captainSeen = {false};
		helper.onEachTick(() -> {
			for (Mob mob : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(80.0), PillagerExpeditionEvent.CAPTAIN::is)) {
				captainSeen[0] = true;
				mob.hurt(level.damageSources().playerAttack(player), 10000.0f);
			}
		});
		Runnable checks = () -> {
			helper.assertTrue(captainSeen[0], "the captain never appeared");
			helper.assertTrue(player.hasEffect(MobEffects.DAMAGE_BOOST), "no strength for the winner");
			helper.assertTrue(level.getRaids().getNearbyRaid(center, 9216) == null, "a raid started");
			restoreConfig.run();
		};
		helper.startSequence().thenWaitUntil(() -> helper.assertFalse(level.isNight(), "waiting for daylight")).thenExecute(() ->
				runWaves(helper, level, player, forced, PillagerExpeditionEvent.ID, "survive_pillager_expedition", checks, spawnMobs));
		level.setDayTime(2000);
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "fishing_festival", timeoutTicks = 100)
	public void fishingFestivalRewardsCatchesButNotDroppedItems(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		reset(level);
		JsonObject settings = new JsonObject();
		settings.addProperty("goal", 2);
		settings.addProperty("catchLimit", 3);
		Runnable restore = override(FishingFestivalEvent.ID, settings);
		for (int x = 0; x < 6; x++) {
			for (int z = 0; z < 6; z++) {
				helper.setBlock(x, 0, z, Blocks.STONE);
				helper.setBlock(x, 1, z, Blocks.WATER);
			}
		}
		ServerPlayer player = player(helper, new BlockPos(8, 1, 8));
		helper.getLevel().setDayTime(2000);
		helper.startSequence().thenWaitUntil(() -> helper.assertFalse(level.isNight(), "waiting for daylight"))
				.thenExecute(() -> festivalChecks(helper, level, player, restore)).thenSucceed();
	}

	private static void festivalChecks(GameTestHelper helper, ServerLevel level, ServerPlayer player, Runnable restore) {
		FishingFestivalEvent festival = (FishingFestivalEvent) event(FishingFestivalEvent.ID);
		helper.assertTrue(festival.isAvailable(level), "not available in the overworld");
		helper.assertTrue(festival.canStart(level), "cannot start with water nearby in daytime");
		helper.assertTrue(EventManager.start(level, festival), "the festival did not start");
		ActiveEvent active = EventManager.active(level);
		festival.tick(level, active);
		helper.assertTrue(player.hasEffect(MobEffects.LUCK), "no luck from the festival");

		BlockPos waterPos = helper.absolutePos(new BlockPos(3, 1, 3));
		FishingHook hook = new FishingHook(player, level, 0, 0);
		hook.setPos(waterPos.getX() + 0.5, waterPos.getY() + 0.5, waterPos.getZ() + 0.5);
		player.fishing = hook;
		int xp = player.totalExperience;

		ItemEntity dropped = new ItemEntity(level, waterPos.getX() + 0.5, waterPos.getY() + 0.5, waterPos.getZ() + 0.5, new ItemStack(Items.COD));
		dropped.setThrower(player);
		level.addFreshEntity(dropped);
		helper.assertValueEqual(FishingFestivalEvent.catches(active, player), 0, "an item thrown by the player counted as a catch");

		for (int i = 1; i <= 3; i++) {
			level.addFreshEntity(new ItemEntity(level, waterPos.getX() + 0.5, waterPos.getY() + 0.5, waterPos.getZ() + 0.5, new ItemStack(Items.SALMON)));
		}
		level.addFreshEntity(new ItemEntity(level, waterPos.getX() + 0.5, waterPos.getY() + 0.5, waterPos.getZ() + 0.5, new ItemStack(Items.COD)));
		helper.assertValueEqual(FishingFestivalEvent.catches(active, player), 3, "catches stop at the limit");
		helper.assertValueEqual(player.totalExperience, xp + 9, "experience per catch");
		helper.assertTrue(Advancements.has(player, "festival_angler"), "no advancement at the goal");
		helper.assertValueEqual(EventScores.ranking(active).getFirst().points(), EventManager.isConvergence(active) ? 6 : 3, "festival score");
		helper.assertValueEqual(PlayerStatsData.get(level.getServer()).stats(player.getUUID()).points(),
				EventManager.isConvergence(active) ? 6 : 3, "stats points");

		player.fishing = null;
		ItemEntity far = new ItemEntity(level, waterPos.getX() + 20.5, waterPos.getY() + 0.5, waterPos.getZ() + 0.5, new ItemStack(Items.COD));
		level.addFreshEntity(far);
		helper.assertValueEqual(FishingFestivalEvent.catches(active, player), 3, "an item with no hook counted");
		far.discard();
		EventManager.stop(level);
		helper.assertFalse(player.hasEffect(MobEffects.LUCK), "luck stayed after the festival");
		restore.run();
		remove(player);
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "assault_restart", timeoutTicks = 100)
	public void assaultVictoryRewardsSurviveARestart(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		reset(level);
		ServerPlayer winner = player(helper, new BlockPos(4, 1, 4));
		ServerPlayer bystander = player(helper, new BlockPos(6, 1, 4));
		WorldEvent expedition = event(PillagerExpeditionEvent.ID);
		ActiveEvent active = new ActiveEvent(expedition, 6000, 3000, new CompoundTag());
		AssaultEvent.recordFighter(active, winner.getUUID());
		active.data().putBoolean("victory", true);
		ActiveEvent restored = restart(active);
		expedition.end(level, restored);
		helper.assertTrue(Advancements.has(winner, "survive_pillager_expedition"), "the winner lost the advancement on restart");
		helper.assertTrue(winner.hasEffect(MobEffects.DAMAGE_BOOST), "the winner lost the reward on restart");
		helper.assertFalse(Advancements.has(bystander, "survive_pillager_expedition"), "a bystander got the advancement");
		helper.assertFalse(bystander.hasEffect(MobEffects.DAMAGE_BOOST), "a bystander got the reward");
		remove(winner);
		remove(bystander);
		helper.succeed();
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "meteor_unloaded", timeoutTicks = 100)
	public void meteorCraterChecksNeverForceAChunkToLoad(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos far = new BlockPos(1000000, 64, 1000000);
		helper.assertFalse(level.isLoaded(far), "the far position is already loaded");
		helper.assertFalse(MeteorShowerEvent.canChange(level, far), "an unloaded block was reported changeable");
		helper.assertFalse(level.isLoaded(far), "the check loaded a chunk");
		helper.succeed();
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "meteor_restart", timeoutTicks = 3000)
	public void meteorLaunchCapSurvivesARestart(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		reset(level);
		helper.getLevel().setDayTime(18000);
		ServerPlayer player = player(helper, new BlockPos(4, 1, 4));
		List<ChunkPos> forced = forceArea(level, player.chunkPosition(), 4);
		JsonObject settings = new JsonObject();
		settings.addProperty("shootingStarInterval", 1);
		settings.addProperty("impactChance", 1.0);
		settings.addProperty("impactsPerPlayer", 1);
		Runnable restore = override(MeteorShowerEvent.ID, settings);
		boolean[] started = {false};
		helper.onEachTick(() -> {
			if (!started[0]) {
				boolean ready = true;
				for (ChunkPos chunk : forced) {
					ready &= level.isPositionEntityTicking(new BlockPos(chunk.getMiddleBlockX(), player.getBlockY(), chunk.getMiddleBlockZ()));
				}
				if (ready) {
					EventManager.start(level, event(MeteorShowerEvent.ID));
					started[0] = true;
				}
				return;
			}
			ActiveEvent active = EventManager.active(level);
			if (active == null || MeteorShowerEvent.launchedBy(active, player.getUUID()) == 0) {
				return;
			}
			ActiveEvent restored = restart(active);
			EventManager.stop(level);
			restore.run();
			for (ChunkPos chunk : forced) {
				level.setChunkForced(chunk.x, chunk.z, false);
			}
			UUID id = player.getUUID();
			remove(player);
			helper.assertTrue(MeteorShowerEvent.launchedBy(restored, id) == 1, "the launched count was lost on restart: " + MeteorShowerEvent.launchedBy(restored, id));
			helper.succeed();
		});
	}

	private static ActiveEvent restart(ActiveEvent active) {
		return ActiveEvent.CODEC.parse(NbtOps.INSTANCE, ActiveEvent.CODEC.encodeStart(NbtOps.INSTANCE, active).getOrThrow()).getOrThrow();
	}

	private static void runWaves(GameTestHelper helper, ServerLevel level, ServerPlayer player, List<ChunkPos> forced, String eventId,
			String advancement, Runnable restore, boolean spawnMobs) {
		boolean[] started = {false};
		int[] lastWave = {0};
		helper.onEachTick(() -> {
			if (!started[0]) {
				boolean ready = true;
				for (ChunkPos chunk : forced) {
					ready &= level.isPositionEntityTicking(new BlockPos(chunk.getMiddleBlockX(), player.getBlockY(), chunk.getMiddleBlockZ()));
				}
				if (ready) {
					EventManager.start(level, event(eventId));
					started[0] = true;
				}
				return;
			}
			ActiveEvent active = EventManager.active(level);
			if (active != null) {
				lastWave[0] = AssaultEvent.wave(active);
				for (Mob mob : AssaultEvent.waveMobs(active)) {
					mob.hurt(level.damageSources().playerAttack(player), 10000.0f);
				}
				return;
			}
			helper.assertValueEqual(lastWave[0], AssaultEvent.WAVES, "waves before the end");
			helper.assertTrue(Advancements.has(player, advancement), "no advancement for beating the event");
			restore.run();
			for (ChunkPos chunk : forced) {
				level.setChunkForced(chunk.x, chunk.z, false);
			}
			level.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(spawnMobs, level.getServer());
			remove(player);
			helper.succeed();
		});
	}

	private static WorldEvent event(String id) {
		return EventRegistry.get(id);
	}

	private static void clearSky(ServerLevel level) {
		level.setWeatherParameters(24000, 0, false, false);
		level.setRainLevel(0.0f);
		level.setThunderLevel(0.0f);
	}

	private static void reset(ServerLevel level) {
		EventManager.stop(level);
		clearSky(level);
		WorldOmensData.get(level).setPlan(null);
		for (ServerPlayer leftover : new ArrayList<>(level.getServer().getPlayerList().getPlayers())) {
			if (leftover.getScoreboardName().equals(MOCK_PLAYER_NAME)) {
				remove(leftover);
			}
		}
	}

	private static ServerPlayer player(GameTestHelper helper, BlockPos relative) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		BlockPos pos = helper.absolutePos(relative);
		player.teleportTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
		return player;
	}

	private static void remove(ServerPlayer player) {
		player.level().getServer().getPlayerList().remove(player);
	}

	private static void tickCooldowns(ServerPlayer player, int ticks) {
		for (int i = 0; i < ticks; i++) {
			player.getCooldowns().tick();
		}
	}

	private static int count(GameTestHelper helper, net.minecraft.world.item.Item item) {
		int total = 0;
		for (ItemEntity entity : helper.getEntities(EntityType.ITEM)) {
			if (entity.getItem().is(item)) {
				total += entity.getItem().getCount();
			}
		}
		return total;
	}

	private static int countSpecial(GameTestHelper helper, EventItems.EventItem item) {
		int total = 0;
		for (ItemEntity entity : helper.getEntities(EntityType.ITEM)) {
			if (item.is(entity.getItem())) {
				total += entity.getItem().getCount();
			}
		}
		return total;
	}

	private static List<ChunkPos> forceArea(ServerLevel level, ChunkPos center, int radius) {
		List<ChunkPos> forced = new ArrayList<>();
		for (int dx = -radius; dx <= radius; dx++) {
			for (int dz = -radius; dz <= radius; dz++) {
				ChunkPos chunk = new ChunkPos(center.x + dx, center.z + dz);
				if (level.setChunkForced(chunk.x, chunk.z, true)) {
					forced.add(chunk);
				}
			}
		}
		return forced;
	}

	private static Runnable override(String eventId, JsonObject values) {
		Path path = ModConfig.path();
		try {
			String original = Files.readString(path, StandardCharsets.UTF_8);
			JsonObject json = JsonParser.parseString(original).getAsJsonObject();
			JsonObject section = json.getAsJsonObject("events").getAsJsonObject(eventId);
			for (String key : values.keySet()) {
				section.add(key, values.get(key));
			}
			Files.writeString(path, json.toString(), StandardCharsets.UTF_8);
			ModConfig.load();
			return () -> {
				try {
					Files.writeString(path, original, StandardCharsets.UTF_8);
				} catch (IOException e) {
					throw new UncheckedIOException(e);
				}
				ModConfig.load();
			};
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}
}
