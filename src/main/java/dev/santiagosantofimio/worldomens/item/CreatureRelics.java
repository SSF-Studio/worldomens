package dev.santiagosantofimio.worldomens.item;

import dev.santiagosantofimio.worldomens.event.impl.BlessedHarvestEvent;
import dev.santiagosantofimio.worldomens.i18n.Lang;
import dev.santiagosantofimio.worldomens.mob.VoidStalker;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class CreatureRelics {
	private static final double SURGE_RANGE = 7.0;
	private static final float SURGE_DAMAGE = 5.0f;
	private static final double SURGE_PUSH = 1.5;
	private static final double SURGE_LIFT = 0.45;
	private static final int SURGE_SLOWNESS_TICKS = 80;
	private static final double STEP_RANGE = 14.0;
	private static final double STEP_AIM = 0.94;
	private static final double WAYLIGHT_RANGE = 12.0;
	private static final int WAYLIGHT_VISION_TICKS = 3600;
	private static final int WAYLIGHT_SPEED_TICKS = 1200;

	private CreatureRelics() {
	}

	private static void surge(ServerLevel level, ServerPlayer player) {
		AABB area = player.getBoundingBox().inflate(SURGE_RANGE);
		for (Mob mob : level.getEntitiesOfClass(Mob.class, area, mob -> mob.isAlive() && mob instanceof Enemy)) {
			mob.hurtServer(level, level.damageSources().playerAttack(player), SURGE_DAMAGE);
			Vec3 away = mob.position().subtract(player.position()).multiply(1.0, 0.0, 1.0).normalize();
			mob.setDeltaMovement(away.x * SURGE_PUSH, SURGE_LIFT, away.z * SURGE_PUSH);
			mob.syncVelocity = true;
			mob.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, SURGE_SLOWNESS_TICKS, 1));
			level.sendParticles(ParticleTypes.SPLASH, mob.getX(), mob.getY() + 1.0, mob.getZ(), 20, 0.4, 0.6, 0.4, 0.1);
		}
		for (ServerPlayer ally : level.getEntitiesOfClass(ServerPlayer.class, area, ally -> !ally.isSpectator())) {
			ally.clearFire();
		}
		level.sendParticles(ParticleTypes.SPLASH, player.getX(), player.getY() + 0.3, player.getZ(), 200, SURGE_RANGE / 2, 0.2, SURGE_RANGE / 2, 0.2);
		level.sendParticles(ParticleTypes.BUBBLE_POP, player.getX(), player.getY() + 0.8, player.getZ(), 60, SURGE_RANGE / 3, 0.4, SURGE_RANGE / 3, 0.05);
		level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.PLAYERS, 1.5f, 0.8f);
		player.sendSystemMessage(Lang.component(player, "item.tide_staff.surge").withStyle(ChatFormatting.AQUA), true);
	}

	private static Mob aimedMonster(ServerLevel level, ServerPlayer player) {
		Vec3 eyes = player.getEyePosition();
		Vec3 look = player.getLookAngle();
		Mob nearest = null;
		double best = STEP_RANGE * STEP_RANGE;
		for (Mob mob : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(STEP_RANGE), mob -> mob.isAlive() && mob instanceof Enemy)) {
			Vec3 toward = mob.getBoundingBox().getCenter().subtract(eyes);
			double distance = toward.lengthSqr();
			if (distance < best && toward.normalize().dot(look) > STEP_AIM && player.hasLineOfSight(mob)) {
				best = distance;
				nearest = mob;
			}
		}
		return nearest;
	}

	private static boolean step(ServerLevel level, ServerPlayer player) {
		Mob target = aimedMonster(level, player);
		if (target == null || !VoidStalker.blinkBehind(level, player, target)) {
			player.sendSystemMessage(Lang.component(player, "item.void_blade.fail").withStyle(ChatFormatting.GRAY), true);
			return false;
		}
		player.lookAt(EntityAnchorArgument.Anchor.EYES, target.getBoundingBox().getCenter());
		return true;
	}

	private static boolean bounty(ServerLevel level, ServerPlayer player) {
		if (BlessedHarvestEvent.ripenAround(level, player.blockPosition()) == 0) {
			player.sendSystemMessage(Lang.component(player, "item.harvest_wand.fail").withStyle(ChatFormatting.GRAY), true);
			return false;
		}
		level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0f, 1.2f);
		player.sendSystemMessage(Lang.component(player, "item.harvest_wand.bounty").withStyle(ChatFormatting.GREEN), true);
		return true;
	}

	private static void waylight(ServerLevel level, ServerPlayer player) {
		for (ServerPlayer ally : level.getEntitiesOfClass(ServerPlayer.class, player.getBoundingBox().inflate(WAYLIGHT_RANGE), ally -> !ally.isSpectator())) {
			ally.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, WAYLIGHT_VISION_TICKS, 0));
			ally.addEffect(new MobEffectInstance(MobEffects.SPEED, WAYLIGHT_SPEED_TICKS, 0));
			level.sendParticles(ParticleTypes.FLAME, ally.getX(), ally.getY() + 1.0, ally.getZ(), 16, 0.5, 0.7, 0.5, 0.01);
		}
		level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FLINTANDSTEEL_USE, SoundSource.PLAYERS, 1.0f, 0.8f);
		player.sendSystemMessage(Lang.component(player, "item.nomad_lantern.light").withStyle(ChatFormatting.GOLD), true);
	}

	private static InteractionResult used(ServerPlayer player, ItemStack stack, Identifier ability, int seconds) {
		player.getCooldowns().addCooldown(ability, seconds * 20);
		return InteractionResult.SUCCESS;
	}

	public static void registerHooks() {
		UseItemCallback.EVENT.register((player, world, hand) -> {
			ItemStack stack = player.getItemInHand(hand);
			EventItems.EventItem item = EventItems.identify(stack);
			if (item == null || !(player instanceof ServerPlayer user) || !(world instanceof ServerLevel level)
					|| player.getCooldowns().isOnCooldown(stack)) {
				return InteractionResult.PASS;
			}
			if (item == EventItems.TIDE_STAFF) {
				surge(level, user);
				return used(user, stack, EventItems.SURGE, EventItems.SURGE_COOLDOWN_SECONDS);
			}
			if (item == EventItems.VOID_BLADE) {
				return step(level, user) ? used(user, stack, EventItems.SHADOW_STEP, EventItems.SHADOW_STEP_COOLDOWN_SECONDS) : InteractionResult.FAIL;
			}
			if (item == EventItems.HARVEST_WAND) {
				return bounty(level, user) ? used(user, stack, EventItems.BOUNTY, EventItems.BOUNTY_COOLDOWN_SECONDS) : InteractionResult.FAIL;
			}
			if (item == EventItems.NOMAD_LANTERN) {
				waylight(level, user);
				return used(user, stack, EventItems.WAYLIGHT, EventItems.WAYLIGHT_COOLDOWN_SECONDS);
			}
			return InteractionResult.PASS;
		});
	}
}
