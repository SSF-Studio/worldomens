package dev.santiagosantofimio.worldomens.mob;

import dev.santiagosantofimio.worldomens.event.impl.VillageSiegeEvent;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

public final class Gravedigger {
	public static final Creature.Kind KIND = Creature.kind("gravedigger", Items.HUSK_SPAWN_EGG,
					(level, pos, language, summoner) -> spawn(level, pos, language, 170.0))
			.acting(Gravedigger::act)
			.boss(BossEvent.BossBarColor.GREEN, ChatFormatting.DARK_GREEN);
	public static final String TAG = KIND.tag();
	public static final String NAME_KEY = KIND.nameKey();
	public static final String RAISED_TAG = TAG + ".raised";
	public static final Creature.Part BODY = Creature.register(Creature.Part.of(Items.MOSSY_COBBLESTONE, "gravedigger", 1.45f).big().tall(30.0f));
	private static final int RAISE_SECONDS = 15;
	private static final int RAISED_PER_CALL = 2;
	private static final int RAISED_LIMIT = 4;
	private static final double RAISED_SEARCH_RANGE = 24.0;
	private static final int XP_REWARD = 150;

	private Gravedigger() {
	}

	public static Husk spawn(ServerLevel level, BlockPos pos, String language, double health) {
		Husk digger = EntityTypes.HUSK.create(level, EntitySpawnReason.EVENT);
		if (digger == null) {
			return null;
		}
		digger.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, level.getRandom().nextFloat() * 360.0f, 0.0f);
		digger.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), EntitySpawnReason.EVENT, null);
		digger.setCanBreakDoors(false);
		digger.setCanPickUpLoot(false);
		digger.setBaby(false);
		MobSpawning.setBase(digger, Attributes.SCALE, 1.35);
		MobSpawning.setBase(digger, Attributes.MAX_HEALTH, health);
		MobSpawning.setBase(digger, Attributes.ATTACK_DAMAGE, 8.0);
		MobSpawning.setBase(digger, Attributes.ARMOR, 6.0);
		MobSpawning.setBase(digger, Attributes.KNOCKBACK_RESISTANCE, 0.9);
		MobSpawning.setBase(digger, Attributes.FOLLOW_RANGE, 40.0);
		digger.setHealth(digger.getMaxHealth());
		for (EquipmentSlot slot : EquipmentSlot.values()) {
			digger.setItemSlot(slot, ItemStack.EMPTY);
		}
		MobSpawning.name(digger, NAME_KEY, language, ChatFormatting.DARK_GREEN);
		Creature.mark(digger, KIND);
		level.addFreshEntityWithPassengers(digger);
		Creature.dress(digger, BODY);
		return digger;
	}

	public static boolean is(Entity entity) {
		return KIND.is(entity);
	}

	private static void act(ServerLevel level, Mob digger, int tick) {
		if (Creature.everySeconds(digger, tick, RAISE_SECONDS) && digger.getTarget() != null) {
			raiseDead(level, digger);
		}
	}

	public static void raiseDead(ServerLevel level, Mob digger) {
		int raised = level.getEntitiesOfClass(Zombie.class, digger.getBoundingBox().inflate(RAISED_SEARCH_RANGE),
				zombie -> zombie.isAlive() && zombie.entityTags().contains(RAISED_TAG)).size();
		int wanted = Math.min(RAISED_PER_CALL, RAISED_LIMIT - raised);
		if (wanted <= 0) {
			return;
		}
		level.playSound(null, digger.getX(), digger.getY(), digger.getZ(), SoundEvents.HUSK_CONVERTED_TO_ZOMBIE, SoundSource.HOSTILE, 2.0f, 0.6f);
		for (int i = 0; i < wanted; i++) {
			BlockPos spot = MobSpawning.spotNear(level, EntityTypes.ZOMBIE, digger.blockPosition(), 2, 5, 3, 8);
			if (spot == null) {
				continue;
			}
			Zombie zombie = EntityTypes.ZOMBIE.create(level, EntitySpawnReason.EVENT);
			if (zombie == null) {
				continue;
			}
			zombie.snapTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, level.getRandom().nextFloat() * 360.0f, 0.0f);
			zombie.finalizeSpawn(level, level.getCurrentDifficultyAt(spot), EntitySpawnReason.EVENT, null);
			zombie.setCanBreakDoors(false);
			zombie.setCanPickUpLoot(false);
			zombie.addTag(RAISED_TAG);
			if (!Creature.isSummoned(digger)) {
				zombie.addTag(VillageSiegeEvent.MOB_TAG);
			}
			level.addFreshEntityWithPassengers(zombie);
			if (digger.getTarget() != null) {
				zombie.setTarget(digger.getTarget());
			}
			level.sendParticles(ParticleTypes.SOUL, zombie.getX(), zombie.getY() + 0.5, zombie.getZ(), 12, 0.3, 0.5, 0.3, 0.03);
		}
	}

	public static void dropLoot(ServerLevel level, Mob digger, ServerPlayer killer, double relicChance) {
		RandomSource random = level.getRandom();
		Vec3 at = digger.position().add(0.0, 0.5, 0.0);
		if (random.nextDouble() < relicChance) {
			Drops.spawn(level, at, EventItems.GRAVEDIGGERS_SHOVEL.create(Lang.language(killer), 1));
		}
		Drops.spawn(level, at, new ItemStack(Items.EMERALD, Mth.nextInt(random, 6, 12)));
		Drops.spawn(level, at, new ItemStack(Items.BONE, Mth.nextInt(random, 4, 8)));
		ExperienceOrb.award(level, at, XP_REWARD);
	}
}
