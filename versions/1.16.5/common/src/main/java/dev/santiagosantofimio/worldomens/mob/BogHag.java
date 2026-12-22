package dev.santiagosantofimio.worldomens.mob;

import dev.santiagosantofimio.worldomens.WorldOmensMod;
import dev.santiagosantofimio.worldomens.event.impl.BogHauntEvent;
import dev.santiagosantofimio.worldomens.i18n.Lang;
import dev.santiagosantofimio.worldomens.item.EventItems;
import dev.santiagosantofimio.worldomens.util.Drops;
import dev.santiagosantofimio.worldomens.util.Entities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import java.util.Random;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class BogHag {
	public static final Creature.Kind KIND = Creature.kind("bog_hag", Items.WITCH_SPAWN_EGG,
					(level, pos, language, summoner) -> spawn(level, pos, language, 200.0))
			.acting(BogHag::act)
			.boss(BossEvent.BossBarColor.GREEN, ChatFormatting.DARK_GREEN);
	public static final String TAG = KIND.tag();
	public static final String NAME_KEY = KIND.nameKey();
	public static final Creature.Part BODY = Creature.register(Creature.Part.of(Items.MOSSY_STONE_BRICKS, "bog_hag", 1.45f).big().tall(32.0f));
	private static final int BREW_SECONDS = 12;
	private static final double BREW_RANGE = 7.0;
	private static final float BREW_DAMAGE = 2.0f;
	private static final int BREW_POISON_TICKS = 100;
	private static final int BREW_SLOWNESS_TICKS = 60;
	private static final int SLIMES_PER_BREW = 2;
	private static final int SLIME_LIMIT = 6;
	private static final double SLIME_SEARCH_RANGE = 24.0;
	private static final String SLIME_TAG = WorldOmensMod.MOD_ID + ".hag_slime";
	private static final int XP_REWARD = 150;

	private BogHag() {
	}

	public static Mob spawn(ServerLevel level, BlockPos pos, String language, double health) {
		Mob hag = EntityType.WITCH.create(level);
		if (hag == null) {
			return null;
		}
		hag.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, level.getRandom().nextFloat() * 360.0f, 0.0f);
		hag.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null, null);
		hag.setCanPickUpLoot(false);
				MobSpawning.setBase(hag, Attributes.MAX_HEALTH, health);
		MobSpawning.setBase(hag, Attributes.ATTACK_DAMAGE, 6.0);
		MobSpawning.setBase(hag, Attributes.ARMOR, 4.0);
		MobSpawning.setBase(hag, Attributes.KNOCKBACK_RESISTANCE, 0.7);
		MobSpawning.setBase(hag, Attributes.FOLLOW_RANGE, 40.0);
		hag.setHealth(hag.getMaxHealth());
		for (EquipmentSlot slot : EquipmentSlot.values()) {
			hag.setItemSlot(slot, ItemStack.EMPTY);
		}
		MobSpawning.name(hag, NAME_KEY, language, ChatFormatting.DARK_GREEN);
		Creature.mark(hag, KIND);
		level.addFreshEntityWithPassengers(hag);
		Creature.dress(hag, BODY);
		return hag;
	}

	public static boolean is(Entity entity) {
		return KIND.is(entity);
	}

	private static void act(ServerLevel level, Mob hag, int tick) {
		if (Creature.everySeconds(hag, tick, BREW_SECONDS) && hag.getTarget() != null) {
			brew(level, hag);
		}
	}

	public static void brew(ServerLevel level, Mob hag) {
		AABB area = hag.getBoundingBox().inflate(BREW_RANGE);
		level.playSound(null, hag.getX(), hag.getY(), hag.getZ(), SoundEvents.WITCH_CELEBRATE, SoundSource.HOSTILE, 3.0f, 0.6f);
		level.sendParticles(ParticleTypes.SNEEZE, hag.getX(), hag.getY() + 1.0, hag.getZ(), 80, BREW_RANGE / 2, 0.8, BREW_RANGE / 2, 0.05);
		for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, area, player -> !player.isSpectator())) {
			player.hurt(DamageSource.mobAttack(hag), BREW_DAMAGE);
			player.addEffect(new MobEffectInstance(MobEffects.POISON, BREW_POISON_TICKS, 0));
			player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, BREW_SLOWNESS_TICKS, 1));
		}
		int existing = level.getEntitiesOfClass(Slime.class, hag.getBoundingBox().inflate(SLIME_SEARCH_RANGE),
				slime -> slime.isAlive() && slime.getTags().contains(SLIME_TAG)).size();
		int wanted = Math.min(SLIMES_PER_BREW, SLIME_LIMIT - existing);
		for (int i = 0; i < wanted; i++) {
			BlockPos spot = MobSpawning.spotNear(level, EntityType.SLIME, hag.blockPosition(), 2, 5, 3, 8);
			if (spot == null) {
				continue;
			}
			Slime slime = EntityType.SLIME.create(level);
			if (slime == null) {
				continue;
			}
			slime.moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, level.getRandom().nextFloat() * 360.0f, 0.0f);
			slime.finalizeSpawn(level, level.getCurrentDifficultyAt(spot), MobSpawnType.EVENT, null, null);
			CompoundTag size = new CompoundTag();
			size.putInt("Size", 0);
			slime.readAdditionalSaveData(size);
			slime.setHealth(slime.getMaxHealth());
			slime.setCanPickUpLoot(false);
			slime.addTag(SLIME_TAG);
			if (!Creature.isSummoned(hag)) {
				slime.addTag(BogHauntEvent.MOB_TAG);
			}
			level.addFreshEntityWithPassengers(slime);
			if (hag.getTarget() != null) {
				slime.setTarget(hag.getTarget());
			}
		}
	}

	public static void dropLoot(ServerLevel level, Mob hag, ServerPlayer killer, double relicChance) {
		Random random = level.getRandom();
		Vec3 at = hag.position().add(0.0, 0.5, 0.0);
		if (random.nextDouble() < relicChance) {
			Drops.spawn(level, at, EventItems.HAG_LADLE.create(Lang.language(killer), 1));
		}
		Drops.spawn(level, at, new ItemStack(Items.SLIME_BALL, Mth.nextInt(random, 8, 14)));
		Drops.spawn(level, at, new ItemStack(Items.SPIDER_EYE, Mth.nextInt(random, 4, 8)));
		Entities.awardExperience(level, at, XP_REWARD);
	}
}
