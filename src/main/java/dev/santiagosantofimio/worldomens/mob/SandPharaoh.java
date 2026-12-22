package dev.santiagosantofimio.worldomens.mob;

import dev.santiagosantofimio.worldomens.i18n.Lang;
import dev.santiagosantofimio.worldomens.item.EventItems;
import dev.santiagosantofimio.worldomens.util.BreakSounds;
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
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class SandPharaoh {
	public static final Creature.Kind KIND = Creature.kind("sand_pharaoh", Items.HUSK_SPAWN_EGG,
					(level, pos, language, summoner) -> spawn(level, pos, language, 190.0))
			.acting(SandPharaoh::act)
			.boss(BossEvent.BossBarColor.WHITE, ChatFormatting.YELLOW);
	public static final String TAG = KIND.tag();
	public static final String NAME_KEY = KIND.nameKey();
	public static final Creature.Part BODY = Creature.register(Creature.Part.of(Items.CHISELED_SANDSTONE, "sand_pharaoh", 1.45f).big().tall(30.0f));
	private static final int BLAST_SECONDS = 14;
	private static final double BLAST_RANGE = 8.0;
	private static final float BLAST_DAMAGE = 3.0f;
	private static final int BLAST_BLINDNESS_TICKS = 50;
	private static final int BLAST_SLOWNESS_TICKS = 60;
	private static final int XP_REWARD = 150;

	private SandPharaoh() {
	}

	public static Husk spawn(ServerLevel level, BlockPos pos, String language, double health) {
		Husk pharaoh = EntityTypes.HUSK.create(level, EntitySpawnReason.EVENT);
		if (pharaoh == null) {
			return null;
		}
		pharaoh.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, level.getRandom().nextFloat() * 360.0f, 0.0f);
		pharaoh.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), EntitySpawnReason.EVENT, null);
		pharaoh.setCanBreakDoors(false);
		pharaoh.setCanPickUpLoot(false);
		pharaoh.setBaby(false);
		MobSpawning.setBase(pharaoh, Attributes.SCALE, 1.35);
		MobSpawning.setBase(pharaoh, Attributes.MAX_HEALTH, health);
		MobSpawning.setBase(pharaoh, Attributes.ATTACK_DAMAGE, 8.0);
		MobSpawning.setBase(pharaoh, Attributes.ARMOR, 6.0);
		MobSpawning.setBase(pharaoh, Attributes.KNOCKBACK_RESISTANCE, 0.8);
		MobSpawning.setBase(pharaoh, Attributes.FOLLOW_RANGE, 40.0);
		pharaoh.setHealth(pharaoh.getMaxHealth());
		for (EquipmentSlot slot : EquipmentSlot.values()) {
			pharaoh.setItemSlot(slot, ItemStack.EMPTY);
		}
		MobSpawning.name(pharaoh, NAME_KEY, language, ChatFormatting.YELLOW);
		Creature.mark(pharaoh, KIND);
		level.addFreshEntityWithPassengers(pharaoh);
		Creature.dress(pharaoh, BODY);
		return pharaoh;
	}

	public static boolean is(Entity entity) {
		return KIND.is(entity);
	}

	private static void act(ServerLevel level, Mob pharaoh, int tick) {
		if (Creature.everySeconds(pharaoh, tick, BLAST_SECONDS) && pharaoh.getTarget() != null) {
			sandBlast(level, pharaoh);
		}
	}

	public static void sandBlast(ServerLevel level, Mob pharaoh) {
		AABB area = pharaoh.getBoundingBox().inflate(BLAST_RANGE);
		level.playSound(null, pharaoh.getX(), pharaoh.getY(), pharaoh.getZ(), BreakSounds.of(SoundEvents.SAND), SoundSource.HOSTILE, 3.0f, 0.5f);
		level.sendParticles(ParticleTypes.CLOUD, pharaoh.getX(), pharaoh.getY() + 1.0, pharaoh.getZ(), 80, BLAST_RANGE / 2, 0.8, BLAST_RANGE / 2, 0.08);
		for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, area, player -> !player.isSpectator())) {
			player.hurtServer(level, level.damageSources().mobAttack(pharaoh), BLAST_DAMAGE);
			player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, BLAST_BLINDNESS_TICKS, 0));
			player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, BLAST_SLOWNESS_TICKS, 1));
		}
	}

	public static void dropLoot(ServerLevel level, Mob pharaoh, ServerPlayer killer, double relicChance) {
		RandomSource random = level.getRandom();
		Vec3 at = pharaoh.position().add(0.0, 0.5, 0.0);
		if (random.nextDouble() < relicChance) {
			Drops.spawn(level, at, EventItems.PHARAOHS_SCEPTER.create(Lang.language(killer), 1));
		}
		Drops.spawn(level, at, new ItemStack(Items.GOLD_INGOT, Mth.nextInt(random, 10, 18)));
		Drops.spawn(level, at, new ItemStack(Items.LAPIS_LAZULI, Mth.nextInt(random, 6, 12)));
		ExperienceOrb.award(level, at, XP_REWARD);
	}
}
