package dev.santiagosantofimio.worldomens.test;

import dev.santiagosantofimio.worldomens.data.PlayerStatsData;
import dev.santiagosantofimio.worldomens.event.ActiveEvent;
import dev.santiagosantofimio.worldomens.event.EventManager;
import dev.santiagosantofimio.worldomens.event.EventRegistry;
import dev.santiagosantofimio.worldomens.event.EventScores;
import dev.santiagosantofimio.worldomens.event.impl.AuroraNightEvent;
import dev.santiagosantofimio.worldomens.util.Advancements;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;

public final class AuroraNightGameTests {
	@GameTest(environment = "worldomens-test:aurora_start", maxTicks = 100, skyAccess = true)
	public void auroraStartsOnlyOnClearOverworldNights(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		long originalTime = level.getDefaultClockTime();
		boolean originalRain = level.getWeatherData().isRaining();
		float originalRainLevel = level.getRainLevel(1.0f);
		AuroraNightEvent event = (AuroraNightEvent) EventRegistry.get(AuroraNightEvent.ID);
		try {
			level.getWeatherData().setRaining(false);
			level.setRainLevel(0.0f);
			helper.assertTrue(event.peaceful(), "aurora is not peaceful");
			helper.assertTrue(event.isAvailable(level), "aurora unavailable in Overworld");
			helper.assertFalse(event.isAvailable(level.getServer().getLevel(Level.NETHER)), "aurora available in Nether");
			helper.assertFalse(event.isAvailable(level.getServer().getLevel(Level.END)), "aurora available in End");
			helper.setTime(6000);
			helper.assertFalse(event.canStart(level), "aurora starts during day");
			helper.setTime(18000);
			helper.assertTrue(event.canStart(level), "aurora cannot start on clear night");
			level.getWeatherData().setRaining(true);
			level.setRainLevel(1.0f);
			helper.assertFalse(event.canStart(level), "aurora starts in rain");
			level.getWeatherData().setRaining(false);
			level.setRainLevel(0.0f);
			helper.assertTrue(event.canStart(level), "aurora cannot restart after rain clears");
			helper.assertTrue(EventManager.start(level, event), "aurora did not start");
			level.getWeatherData().setRaining(true);
			level.setRainLevel(1.0f);
			helper.assertTrue(event.shouldEndEarly(level, EventManager.active(level)), "aurora continues in rain");
			EventManager.stop(level);
			helper.succeed();
		} finally {
			EventManager.stop(level);
			level.getWeatherData().setRaining(originalRain);
			level.setRainLevel(originalRainLevel);
			helper.setTime((int) originalTime);
		}
	}

	@GameTest(environment = "worldomens-test:aurora_reward", maxTicks = 100, skyAccess = true)
	public void auroraGrantsVisionAndExperienceAtDawn(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		long originalTime = level.getDefaultClockTime();
		boolean originalRain = level.getWeatherData().isRaining();
		float originalRainLevel = level.getRainLevel(1.0f);
		AuroraNightEvent event = (AuroraNightEvent) EventRegistry.get(AuroraNightEvent.ID);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		BlockPos pos = helper.absolutePos(new BlockPos(1, 2, 1));
		player.teleportTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
		try {
			level.getWeatherData().setRaining(false);
			level.setRainLevel(0.0f);
			helper.setTime(18000);
			helper.assertTrue(level.canSeeSky(player.blockPosition()), "test player is under a roof");
			helper.assertTrue(EventManager.start(level, event), "aurora did not start");
			ActiveEvent active = EventManager.active(level);
			int before = player.totalExperience;
			event.tick(level, active);
			helper.assertTrue(player.hasEffect(MobEffects.NIGHT_VISION), "outdoor player has no Night Vision");
			helper.setTime(23500);
			event.tick(level, active);
			helper.assertValueEqual(player.totalExperience, before + 8, "experience at dawn");
			helper.assertTrue(Advancements.has(player, "witness_aurora"), "aurora advancement missing");
			helper.assertValueEqual(EventScores.ranking(active).getFirst().points(), 1, "aurora score");
			event.tick(level, active);
			helper.assertValueEqual(player.totalExperience, before + 8, "dawn reward repeated");
			helper.assertTrue(event.shouldEndEarly(level, active), "aurora stays active at dawn");
			EventManager.stop(level);
			helper.assertTrue(PlayerStatsData.get(level.getServer()).stats(player.getUUID())
					.experiencedEvents().contains(AuroraNightEvent.ID), "aurora not recorded");
			helper.succeed();
		} finally {
			EventManager.stop(level);
			level.getServer().getPlayerList().remove(player);
			level.getWeatherData().setRaining(originalRain);
			level.setRainLevel(originalRainLevel);
			helper.setTime((int) originalTime);
		}
	}

	@GameTest(environment = "worldomens-test:aurora_course", maxTicks = 260, skyAccess = true)
	public void auroraRewardsTheNightThatRunsItsCourse(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		long originalTime = level.getDefaultClockTime();
		boolean originalRain = level.getWeatherData().isRaining();
		float originalRainLevel = level.getRainLevel(1.0f);
		AuroraNightEvent event = (AuroraNightEvent) EventRegistry.get(AuroraNightEvent.ID);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		BlockPos pos = helper.absolutePos(new BlockPos(1, 2, 1));
		player.teleportTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
		try {
			level.getWeatherData().setRaining(false);
			level.setRainLevel(0.0f);
			helper.setTime(23400);
			helper.assertTrue(level.canSeeSky(player.blockPosition()), "test player is under a roof");
			helper.assertTrue(EventManager.start(level, event), "aurora did not start");
			int before = player.totalExperience;
			helper.runAfterDelay(160, () -> {
				try {
					helper.assertValueEqual(player.totalExperience, before + 8, "experience when the night ran its course");
					helper.assertTrue(Advancements.has(player, "witness_aurora"), "aurora advancement missing");
					helper.assertTrue(EventManager.active(level) == null, "aurora still active after its course");
					helper.assertTrue(PlayerStatsData.get(level.getServer()).stats(player.getUUID())
							.experiencedEvents().contains(AuroraNightEvent.ID), "aurora not recorded");
					helper.succeed();
				} finally {
					EventManager.stop(level);
					level.getServer().getPlayerList().remove(player);
					level.getWeatherData().setRaining(originalRain);
					level.setRainLevel(originalRainLevel);
					helper.setTime((int) originalTime);
				}
			});
		} catch (RuntimeException exception) {
			EventManager.stop(level);
			level.getServer().getPlayerList().remove(player);
			level.getWeatherData().setRaining(originalRain);
			level.setRainLevel(originalRainLevel);
			helper.setTime((int) originalTime);
			throw exception;
		}
	}
}
