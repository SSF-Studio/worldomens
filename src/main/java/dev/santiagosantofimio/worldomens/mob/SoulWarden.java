package dev.santiagosantofimio.worldomens.mob;

import dev.santiagosantofimio.worldomens.event.impl.SoulTempestEvent;
import dev.santiagosantofimio.worldomens.i18n.Lang;
import dev.santiagosantofimio.worldomens.item.EventItems;
import dev.santiagosantofimio.worldomens.util.Drops;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class SoulWarden {
	public static final Creature.Kind KIND = Creature.kind("soul_warden", Items.WITHER_SKELETON_SPAWN_EGG,
					(level, pos, language, summoner) -> spawn(level, pos, language, 220.0))
			.acting(SoulWarden::act)
			.boss(BossEvent.BossBarColor.BLUE, ChatFormatting.AQUA);
	public static final String TAG = KIND.tag();
	public static final String NAME_KEY = KIND.nameKey();
	public static final Creature.Part BODY = Creature.register(Creature.Part.of(Items.SOUL_SOIL, "soul_warden", 1.45f).big().tall(32.0f));
	private static final int DRAIN_SECONDS = 10;
	private static final double DRAIN_RANGE = 12.0;
	private static final float DRAIN_DAMAGE = 4.0f;
	private static final float DRAIN_HEAL = 4.0f;
	private static final int DRAIN_PARTICLES = 12;
	private static final int XP_REWARD = 150;

	private SoulWarden() {
	}

	public static Mob spawn(ServerLevel level, BlockPos pos, String language, double health) {
		Mob hag = EntityTypes.WITHER_SKELETON.create(level, EntitySpawnReason.EVENT);
		if (hag == null) {
			return null;
		}
		hag.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, level.getRandom().nextFloat() * 360.0f, 0.0f);
		hag.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), EntitySpawnReason.EVENT, null);
		hag.setCanPickUpLoot(false);
		MobSpawning.setBase(hag, Attributes.SCALE, 1.35);
		MobSpawning.setBase(hag, Attributes.MAX_HEALTH, health);
		MobSpawning.setBase(hag, Attributes.ATTACK_DAMAGE, 9.0);
		MobSpawning.setBase(hag, Attributes.ARMOR, 6.0);
		MobSpawning.setBase(hag, Attributes.KNOCKBACK_RESISTANCE, 0.8);
		MobSpawning.setBase(hag, Attributes.FOLLOW_RANGE, 40.0);
		hag.setHealth(hag.getMaxHealth());
		for (EquipmentSlot slot : EquipmentSlot.values()) {
			hag.setItemSlot(slot, ItemStack.EMPTY);
		}
		MobSpawning.name(hag, NAME_KEY, language, ChatFormatting.AQUA);
		Creature.mark(hag, KIND);
		level.addFreshEntityWithPassengers(hag);
		Creature.dress(hag, BODY);
		return hag;
	}

	public static boolean is(Entity entity) {
		return KIND.is(entity);
	}

	private static void act(ServerLevel level, Mob warden, int tick) {
		if (Creature.everySeconds(warden, tick, DRAIN_SECONDS) && warden.getTarget() != null) {
			drain(level, warden);
		}
	}

	public static void drain(ServerLevel level, Mob warden) {
		AABB area = warden.getBoundingBox().inflate(DRAIN_RANGE);
		level.playSound(null, warden.getX(), warden.getY(), warden.getZ(), SoundEvents.SOUL_ESCAPE, SoundSource.HOSTILE, 3.0f, 0.6f);
		Vec3 from = warden.position().add(0.0, warden.getBbHeight() * 0.6, 0.0);
		for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, area, player -> !player.isSpectator())) {
			player.hurtServer(level, level.damageSources().mobAttack(warden), DRAIN_DAMAGE);
			warden.heal(DRAIN_HEAL);
			Vec3 to = player.position().add(0.0, player.getBbHeight() * 0.6, 0.0);
			for (int i = 0; i <= DRAIN_PARTICLES; i++) {
				Vec3 point = to.lerp(from, i / (double) DRAIN_PARTICLES);
				level.sendParticles(ParticleTypes.SOUL, point.x, point.y, point.z, 1, 0.05, 0.05, 0.05, 0.0);
			}
		}
	}

	public static void dropLoot(ServerLevel level, Mob hag, ServerPlayer killer, double relicChance) {
		RandomSource random = level.getRandom();
		Vec3 at = hag.position().add(0.0, 0.5, 0.0);
		if (random.nextDouble() < relicChance) {
			Drops.spawn(level, at, EventItems.WARDEN_LANTERN.create(Lang.language(killer), 1));
		}
		Drops.spawn(level, at, new ItemStack(Items.QUARTZ, Mth.nextInt(random, 10, 18)));
		Drops.spawn(level, at, new ItemStack(Items.SOUL_SAND, Mth.nextInt(random, 8, 16)));
		ExperienceOrb.award(level, at, XP_REWARD);
	}
}
