package dev.santiagosantofimio.worldomens.event.impl;

import com.google.gson.JsonObject;
import dev.santiagosantofimio.worldomens.config.EventSettings;
import dev.santiagosantofimio.worldomens.data.WorldOmensData;
import dev.santiagosantofimio.worldomens.event.ActiveEvent;
import dev.santiagosantofimio.worldomens.event.EventManager;
import dev.santiagosantofimio.worldomens.event.WorldEvent;
import dev.santiagosantofimio.worldomens.util.Advancements;
import dev.santiagosantofimio.worldomens.util.DayCycle;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class AuroraNightEvent implements WorldEvent {
	public static final String ID = "aurora_night";
	private static final String REWARDED = "rewarded";
	private static final int VISION_TICKS = 80;
	private static final DustParticleOptions[] COLORS = {
			new DustParticleOptions(Vec3.fromRGB24(0x58E0BA).toVector3f(), 1.3f),
			new DustParticleOptions(Vec3.fromRGB24(0x7CDCEB).toVector3f(), 1.3f),
			new DustParticleOptions(Vec3.fromRGB24(0xB78CE8).toVector3f(), 1.3f)
	};

	@Override
	public String id() {
		return ID;
	}

	@Override
	public boolean peaceful() {
		return true;
	}

	@Override
	public JsonObject defaultSettings() {
		JsonObject json = EventSettings.defaults(true, 5, 7200, 600);
		json.addProperty("particlesPerPlayer", 8);
		json.addProperty("experience", 8);
		return json;
	}

	@Override
	public boolean isAvailable(ServerLevel level) {
		return level.dimension() == Level.OVERWORLD && DayCycle.hasDayCycle(level);
	}

	@Override
	public boolean canStart(ServerLevel level) {
		return DayCycle.isBetween(level, DayCycle.NIGHT_START, DayCycle.DAWN) && !level.isRaining();
	}

	@Override
	public int initialDuration(ServerLevel level) {
		return (int) Math.min(settings().durationTicks(), DayCycle.DAWN - DayCycle.timeOfDay(level));
	}

	@Override
	public boolean shouldEndEarly(ServerLevel level, ActiveEvent active) {
		return level.isRaining() || !DayCycle.isBetween(level, DayCycle.NIGHT_START, DayCycle.DAWN);
	}

	@Override
	public BossEvent.BossBarColor barColor() {
		return BossEvent.BossBarColor.PURPLE;
	}

	@Override
	public ChatFormatting textColor() {
		return ChatFormatting.LIGHT_PURPLE;
	}

	@Override
	public Holder<SoundEvent> startSound() {
		return SoundEvents.NOTE_BLOCK_CHIME;
	}

	@Override
	public void tick(ServerLevel level, ActiveEvent active) {
		if (level.isRaining()) {
			return;
		}
		if (isFinishing(level, active) && !active.data().getBoolean(REWARDED)) {
			active.data().putBoolean(REWARDED, true);
			WorldOmensData.get(level).setDirty();
			int experience = Math.max(0, Math.min(100, settings().getInt("experience")));
			for (ServerPlayer player : level.players()) {
				if (!player.isSpectator() && player.isAlive()) {
					player.giveExperiencePoints(experience);
					EventManager.score(player, ID, 1);
					Advancements.award(player, "witness_aurora");
				}
			}
		}
		if (!DayCycle.isBetween(level, DayCycle.NIGHT_START, DayCycle.DAWN)) {
			return;
		}
		for (ServerPlayer player : level.players()) {
			if (!player.isSpectator() && player.isAlive() && level.canSeeSky(player.blockPosition())) {
				player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, VISION_TICKS, 0, true, false));
			}
		}
	}

	private static boolean isFinishing(ServerLevel level, ActiveEvent active) {
		return active.remainingTicks() <= EventManager.ACTIVE_TICK_INTERVAL || DayCycle.timeOfDay(level) >= DayCycle.DAWN;
	}

	@Override
	public void fastTick(ServerLevel level, ActiveEvent active) {
		if (level.getGameTime() % 5 != 0 || level.isRaining()
				|| !DayCycle.isBetween(level, DayCycle.NIGHT_START, DayCycle.DAWN)) {
			return;
		}
		int count = Math.max(0, Math.min(16, settings().getInt("particlesPerPlayer")));
		for (ServerPlayer player : level.players()) {
			if (player.isSpectator() || !player.isAlive() || !level.canSeeSky(player.blockPosition())) {
				continue;
			}
			double height = Math.min(level.getMaxBuildHeight() - 4, player.getY() + 27);
			for (int index = 0; index < count; index++) {
				double phase = level.getGameTime() * 0.025 + index * 0.7;
				double x = player.getX() + (index - (count - 1) / 2.0) * 2.4 + Math.sin(phase) * 1.5;
				double y = height + Math.sin(phase * 0.7) * 2.0;
				double z = player.getZ() + 14 + Math.cos(phase * 0.5) * 2.0;
				level.sendParticles(player, COLORS[index % COLORS.length], false,
						x, y, z, 1, 0, 0, 0, 0);
			}
		}
	}
}
