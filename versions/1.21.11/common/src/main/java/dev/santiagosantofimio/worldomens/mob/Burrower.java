package dev.santiagosantofimio.worldomens.mob;

import dev.santiagosantofimio.worldomens.i18n.Lang;
import dev.santiagosantofimio.worldomens.item.EventItems;
import dev.santiagosantofimio.worldomens.platform.Hooks;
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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class Burrower {
	public static final Creature.Kind KIND = Creature.kind("burrower", Items.RAVAGER_SPAWN_EGG,
					(level, pos, language, summoner) -> spawn(level, pos, language, 180.0))
			.acting(Burrower::act)
			.boss(BossEvent.BossBarColor.YELLOW, ChatFormatting.GOLD);
	public static final String TAG = KIND.tag();
	public static final String NAME_KEY = KIND.nameKey();
	public static final Creature.Part BODY = Creature.register(Creature.Part.of(Items.COBBLED_DEEPSLATE, "burrower", 1.2f).big().tall(19.0f));
	private static final int QUAKE_SECONDS = 12;
	private static final double QUAKE_RANGE = 6.0;
	private static final float QUAKE_DAMAGE = 5.0f;
	private static final int QUAKE_SLOWNESS_TICKS = 60;
	private static final int XP_REWARD = 150;

	private Burrower() {
	}

	public static Mob spawn(ServerLevel level, BlockPos pos, String language, double health) {
		Mob burrower = EntityType.RAVAGER.create(level, EntitySpawnReason.EVENT);
		if (burrower == null) {
			return null;
		}
		burrower.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, level.getRandom().nextFloat() * 360.0f, 0.0f);
		burrower.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), EntitySpawnReason.EVENT, null);
		burrower.setCanPickUpLoot(false);
		MobSpawning.setBase(burrower, Attributes.MAX_HEALTH, health);
		MobSpawning.setBase(burrower, Attributes.ATTACK_DAMAGE, 10.0);
		MobSpawning.setBase(burrower, Attributes.ARMOR, 8.0);
		MobSpawning.setBase(burrower, Attributes.KNOCKBACK_RESISTANCE, 1.0);
		MobSpawning.setBase(burrower, Attributes.FOLLOW_RANGE, 40.0);
		burrower.setHealth(burrower.getMaxHealth());
		MobSpawning.name(burrower, NAME_KEY, language, ChatFormatting.GOLD);
		Creature.mark(burrower, KIND);
		level.addFreshEntityWithPassengers(burrower);
		Creature.dress(burrower, BODY);
		return burrower;
	}

	public static boolean is(Entity entity) {
		return KIND.is(entity);
	}

	private static void act(ServerLevel level, Mob burrower, int tick) {
		if (Creature.everySeconds(burrower, tick, QUAKE_SECONDS) && burrower.getTarget() != null) {
			quake(level, burrower);
		}
	}

	public static void quake(ServerLevel level, Mob burrower) {
		AABB area = burrower.getBoundingBox().inflate(QUAKE_RANGE, 2.0, QUAKE_RANGE);
		level.playSound(null, burrower.getX(), burrower.getY(), burrower.getZ(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 2.0f, 0.5f);
		level.sendParticles(ParticleTypes.POOF, burrower.getX(), burrower.getY() + 0.2, burrower.getZ(), 40, QUAKE_RANGE / 2, 0.1, QUAKE_RANGE / 2, 0.05);
		for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, area, player -> !player.isSpectator() && player.onGround())) {
			player.hurtServer(level, level.damageSources().mobAttack(burrower), QUAKE_DAMAGE);
			player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, QUAKE_SLOWNESS_TICKS, 1));
		}
	}

	public static void dropLoot(ServerLevel level, Mob burrower, ServerPlayer killer, double relicChance) {
		RandomSource random = level.getRandom();
		Vec3 at = burrower.position().add(0.0, 0.5, 0.0);
		if (random.nextDouble() < relicChance) {
			Drops.spawn(level, at, EventItems.BURROWERS_PICK.create(Lang.language(killer), 1));
		}
		Drops.spawn(level, at, new ItemStack(Items.DIAMOND, Mth.nextInt(random, 3, 6)));
		Drops.spawn(level, at, new ItemStack(Items.RAW_IRON, Mth.nextInt(random, 8, 14)));
		ExperienceOrb.award(level, at, XP_REWARD);
	}
}
