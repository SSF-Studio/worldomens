package dev.santiagosantofimio.worldomens.event.impl;

import com.google.gson.JsonObject;
import dev.santiagosantofimio.worldomens.WorldOmensMod;
import dev.santiagosantofimio.worldomens.event.ActiveEvent;
import dev.santiagosantofimio.worldomens.i18n.Lang;
import dev.santiagosantofimio.worldomens.item.EventItems;
import dev.santiagosantofimio.worldomens.mob.Creature;
import dev.santiagosantofimio.worldomens.mob.Gravedigger;
import dev.santiagosantofimio.worldomens.mob.MobSpawning;
import dev.santiagosantofimio.worldomens.platform.Hooks;
import dev.santiagosantofimio.worldomens.util.DayCycle;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class VillageSiegeEvent extends AssaultEvent {
	public static final String ID = "village_siege";
	public static final String MOB_TAG = WorldOmensMod.MOD_ID + ".siege";
	private static final long LATEST_START = 17000;
	private static final double VILLAGE_RANGE = 40.0;
	private static final double VILLAGE_HEIGHT = 16.0;
	private static final double PROTECTION_RANGE = 64.0;
	private static final int PROTECTION_TICKS = 100;
	private static final int IMMUNITY_AMPLIFIER = 4;
	private static final double MIN_DISTANCE_TO_TARGET = 10.0;
	private static final int SPOT_VERTICAL = 8;
	private static final int SPOT_ATTEMPTS = 32;
	private static final int ROOF_HEIGHT = 4;
	private static final double RITES_RANGE = 8.0;
	private static final float RITES_DAMAGE = 6.0f;
	private static final double RITES_PUSH = 1.1;
	private static final int RITES_REGENERATION_TICKS = 160;

	private static final List<Attacker> ATTACKERS = List.of(
			new Attacker(EntityTypes.ZOMBIE, 1, 6),
			new Attacker(EntityTypes.ZOMBIE_VILLAGER, 1, 2),
			new Attacker(EntityTypes.HUSK, 2, 3),
			new Attacker(EntityTypes.SKELETON, 2, 3));

	@Override
	public String id() {
		return ID;
	}

	@Override
	public JsonObject defaultSettings() {
		JsonObject json = assaultDefaults(8, 6000, 600);
		json.addProperty("bossHealth", 170.0);
		json.addProperty("minVillagers", 3);
		json.addProperty("protectVillagers", true);
		json.addProperty("heroMinutes", 20);
		return json;
	}

	@Override
	public BossEvent.BossBarColor barColor() {
		return BossEvent.BossBarColor.GREEN;
	}

	@Override
	public ChatFormatting textColor() {
		return ChatFormatting.DARK_GREEN;
	}

	@Override
	public Holder<SoundEvent> startSound() {
		return SoundEvents.RAID_HORN;
	}

	@Override
	public boolean canStart(ServerLevel level) {
		if (!level.isDarkOutside() || !DayCycle.isBetween(level, DayCycle.NIGHT_START, LATEST_START)) {
			return false;
		}
		for (ServerPlayer player : fighters(level)) {
			if (villageCenter(level, player) != null) {
				return true;
			}
		}
		return false;
	}

	public BlockPos villageCenter(ServerLevel level, ServerPlayer player) {
		List<Villager> villagers = level.getEntitiesOfClass(Villager.class,
				player.getBoundingBox().inflate(VILLAGE_RANGE, VILLAGE_HEIGHT, VILLAGE_RANGE), Villager::isAlive);
		if (villagers.size() < Math.max(1, settings().getInt("minVillagers"))) {
			return null;
		}
		Vec3 sum = Vec3.ZERO;
		for (Villager villager : villagers) {
			sum = sum.add(villager.position());
		}
		return BlockPos.containing(sum.scale(1.0 / villagers.size()));
	}

	@Override
	public void tick(ServerLevel level, ActiveEvent active) {
		super.tick(level, active);
		if (settings().getBoolean("protectVillagers")) {
			protectVillage(level);
		}
	}

	private static void protectVillage(ServerLevel level) {
		for (ServerPlayer player : fighters(level)) {
			AABB area = player.getBoundingBox().inflate(PROTECTION_RANGE);
			for (LivingEntity villager : level.getEntitiesOfClass(LivingEntity.class, area,
					entity -> entity instanceof Villager || entity instanceof IronGolem)) {
				villager.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, PROTECTION_TICKS, IMMUNITY_AMPLIFIER, true, false));
			}
		}
	}

	@Override
	protected void rewardVictor(ServerLevel level, ServerPlayer player) {
		int minutes = settings().getInt("heroMinutes");
		if (minutes > 0) {
			player.addEffect(new MobEffectInstance(MobEffects.HERO_OF_THE_VILLAGE, minutes * 60 * 20, 0));
		}
	}

	@Override
	protected String mobTag() {
		return MOB_TAG;
	}

	@Override
	protected List<Attacker> attackers() {
		return ATTACKERS;
	}

	@Override
	protected Creature.Kind bossKind() {
		return Gravedigger.KIND;
	}

	@Override
	protected EntityType<? extends Mob> bossType() {
		return EntityTypes.HUSK;
	}

	@Override
	protected Mob spawnBoss(ServerLevel level, BlockPos pos, String language, double health) {
		return Gravedigger.spawn(level, pos, language, health);
	}

	@Override
	protected void dropBossLoot(ServerLevel level, Mob boss, ServerPlayer killer, double relicChance) {
		Gravedigger.dropLoot(level, boss, killer, relicChance);
	}

	@Override
	protected String victoryAdvancement() {
		return "survive_village_siege";
	}

	@Override
	protected String bossAdvancement() {
		return "defeat_gravedigger";
	}

	@Override
	protected SoundEvent bossSound() {
		return SoundEvents.BELL_BLOCK;
	}

	@Override
	protected boolean startsAtNight() {
		return true;
	}

	@Override
	protected boolean allowedHere(ServerLevel level) {
		return level.dimension() == Level.OVERWORLD && DayCycle.hasDayCycle(level);
	}

	@Override
	protected BlockPos findSpot(ServerLevel level, EntityType<? extends Mob> type, ServerPlayer target, int minDistance, int maxDistance) {
		BlockPos village = villageCenter(level, target);
		BlockPos center = village != null ? village : target.blockPosition();
		return MobSpawning.spotNear(level, type, center, minDistance, maxDistance, SPOT_VERTICAL, SPOT_ATTEMPTS,
				pos -> pos.getY() <= center.getY() + ROOF_HEIGHT && level.canSeeSky(pos)
						&& pos.distSqr(target.blockPosition()) >= MIN_DISTANCE_TO_TARGET * MIN_DISTANCE_TO_TARGET);
	}

	@Override
	protected void prepare(Mob mob) {
		mob.setCanPickUpLoot(false);
		if (mob instanceof Zombie zombie) {
			zombie.setCanBreakDoors(false);
		}
	}

	private static void lastRites(ServerLevel level, ServerPlayer player) {
		AABB area = player.getBoundingBox().inflate(RITES_RANGE);
		for (Mob mob : level.getEntitiesOfClass(Mob.class, area, mob -> mob.isAlive() && mob.typeHolder().is(EntityTypeTags.UNDEAD))) {
			Vec3 away = mob.position().subtract(player.position()).multiply(1.0, 0.0, 1.0).normalize();
			mob.hurtServer(level, level.damageSources().playerAttack(player), RITES_DAMAGE);
			mob.setDeltaMovement(away.scale(RITES_PUSH).add(0.0, 0.4, 0.0));
			level.sendParticles(ParticleTypes.SOUL, mob.getX(), mob.getY() + 1.0, mob.getZ(), 8, 0.3, 0.4, 0.3, 0.03);
		}
		for (ServerPlayer ally : level.getEntitiesOfClass(ServerPlayer.class, area, ally -> !ally.isSpectator())) {
			ally.addEffect(new MobEffectInstance(MobEffects.REGENERATION, RITES_REGENERATION_TICKS, 1));
		}
		level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 1.5f, 0.7f);
		player.sendSystemMessage(Lang.component(player, "item.gravediggers_shovel.last_rites").withStyle(ChatFormatting.DARK_GREEN), true);
	}

	@Override
	public void registerHooks() {
		super.registerHooks();
		Hooks.USE_ITEM.register((player, world, hand) -> {
			ItemStack stack = player.getItemInHand(hand);
			if (!EventItems.GRAVEDIGGERS_SHOVEL.is(stack) || !(player instanceof ServerPlayer serverPlayer) || !(world instanceof ServerLevel level)
					|| player.getCooldowns().isOnCooldown(stack)) {
				return InteractionResult.PASS;
			}
			lastRites(level, serverPlayer);
			player.getCooldowns().addCooldown(EventItems.LAST_RITES, EventItems.LAST_RITES_COOLDOWN_SECONDS * 20);
			return InteractionResult.SUCCESS;
		});
	}
}
