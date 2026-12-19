package dev.santiagosantofimio.worldomens.event.impl;

import com.google.gson.JsonObject;
import dev.santiagosantofimio.worldomens.WorldOmensMod;
import dev.santiagosantofimio.worldomens.mob.Creature;
import dev.santiagosantofimio.worldomens.mob.MobSpawning;
import dev.santiagosantofimio.worldomens.util.DayCycle;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.illager.Pillager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.raid.Raid;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biomes;

public final class PillagerExpeditionEvent extends AssaultEvent {
	public static final String ID = "pillager_expedition";
	public static final String MOB_TAG = WorldOmensMod.MOD_ID + ".expedition";
	public static final double CAPTAIN_HEALTH = 60.0;
	public static final Creature.Kind CAPTAIN = Creature.kind("expedition_captain", Items.PILLAGER_SPAWN_EGG,
			(level, pos, language, summoner) -> spawnCaptain(level, pos, language, CAPTAIN_HEALTH));
	private static final String NAME_KEY = CAPTAIN.nameKey();
	private static final long LATEST_START = 9000;
	private static final int SPOT_VERTICAL = 8;
	private static final int SPOT_ATTEMPTS = 32;
	private static final double MIN_DISTANCE_TO_TARGET = 10.0;
	private static final double VILLAGE_RANGE = 48.0;
	private static final double VILLAGE_HEIGHT = 16.0;
	private static final double CAPTAIN_FOLLOW_RANGE = 48.0;
	private static final float BANNER_DROP_CHANCE = 2.0f;

	private static final List<Attacker> ATTACKERS = List.of(
			new Attacker(EntityTypes.PILLAGER, 1, 6),
			new Attacker(EntityTypes.VINDICATOR, 1, 3),
			new Attacker(EntityTypes.RAVAGER, 3, 2));

	@Override
	public String id() {
		return ID;
	}

	@Override
	public JsonObject defaultSettings() {
		JsonObject json = assaultDefaults(7, 6000, 600);
		json.addProperty("bossHealth", CAPTAIN_HEALTH);
		json.addProperty("strengthMinutes", 10);
		return json;
	}

	@Override
	public BossEvent.BossBarColor barColor() {
		return BossEvent.BossBarColor.RED;
	}

	@Override
	public ChatFormatting textColor() {
		return ChatFormatting.DARK_RED;
	}

	@Override
	public Holder<SoundEvent> startSound() {
		return SoundEvents.RAID_HORN;
	}

	public static boolean isOpenCountry(ServerLevel level, BlockPos pos) {
		Holder<net.minecraft.world.level.biome.Biome> biome = level.getBiome(pos);
		return level.canSeeSky(pos) && (biome.is(Biomes.PLAINS) || biome.is(Biomes.SUNFLOWER_PLAINS) || biome.is(Biomes.MEADOW)
				|| biome.is(BiomeTags.IS_FOREST));
	}

	public static boolean inVillage(ServerLevel level, ServerPlayer player) {
		return !level.getEntitiesOfClass(Villager.class,
				player.getBoundingBox().inflate(VILLAGE_RANGE, VILLAGE_HEIGHT, VILLAGE_RANGE), Villager::isAlive).isEmpty();
	}

	@Override
	public boolean canStart(ServerLevel level) {
		if (level.isDarkOutside() || !DayCycle.isBetween(level, 0, LATEST_START)) {
			return false;
		}
		for (ServerPlayer player : fighters(level)) {
			if (isOpenCountry(level, player.blockPosition()) && !inVillage(level, player)) {
				return true;
			}
		}
		return false;
	}

	@Override
	protected void rewardVictor(ServerLevel level, ServerPlayer player) {
		int minutes = settings().getInt("strengthMinutes");
		if (minutes > 0) {
			player.addEffect(new MobEffectInstance(MobEffects.STRENGTH, minutes * 60 * 20, 0));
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
		return CAPTAIN;
	}

	@Override
	protected EntityType<? extends Mob> bossType() {
		return EntityTypes.PILLAGER;
	}

	@Override
	protected Mob spawnBoss(ServerLevel level, BlockPos pos, String language, double health) {
		return spawnCaptain(level, pos, language, health);
	}

	public static Pillager spawnCaptain(ServerLevel level, BlockPos pos, String language, double health) {
		Pillager captain = EntityTypes.PILLAGER.create(level, EntitySpawnReason.EVENT);
		if (captain == null) {
			return null;
		}
		captain.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, level.getRandom().nextFloat() * 360.0f, 0.0f);
		captain.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), EntitySpawnReason.EVENT, null);
		captain.setCanPickUpLoot(false);
		captain.setCanJoinRaid(false);
		MobSpawning.setBase(captain, Attributes.MAX_HEALTH, health);
		MobSpawning.setBase(captain, Attributes.FOLLOW_RANGE, CAPTAIN_FOLLOW_RANGE);
		captain.setHealth(captain.getMaxHealth());
		captain.setItemSlot(EquipmentSlot.HEAD, Raid.getOminousBannerInstance(level.registryAccess().lookupOrThrow(Registries.BANNER_PATTERN)));
		captain.setDropChance(EquipmentSlot.HEAD, BANNER_DROP_CHANCE);
		MobSpawning.name(captain, NAME_KEY, language, ChatFormatting.DARK_RED);
		Creature.mark(captain, CAPTAIN);
		level.addFreshEntityWithPassengers(captain);
		return captain;
	}

	@Override
	protected void dropBossLoot(ServerLevel level, Mob boss, ServerPlayer killer, double relicChance) {
	}

	@Override
	protected String victoryAdvancement() {
		return "survive_pillager_expedition";
	}

	@Override
	protected String bossAdvancement() {
		return victoryAdvancement();
	}

	@Override
	protected SoundEvent bossSound() {
		return SoundEvents.RAID_HORN.value();
	}

	@Override
	protected boolean startsAtNight() {
		return false;
	}

	@Override
	protected boolean allowedHere(ServerLevel level) {
		return level.dimension() == Level.OVERWORLD && DayCycle.hasDayCycle(level);
	}

	@Override
	protected BlockPos findSpot(ServerLevel level, EntityType<? extends Mob> type, ServerPlayer target, int minDistance, int maxDistance) {
		BlockPos center = target.blockPosition();
		return MobSpawning.spotNear(level, type, center, minDistance, maxDistance, SPOT_VERTICAL, SPOT_ATTEMPTS,
				pos -> level.canSeeSky(pos) && pos.distSqr(center) >= MIN_DISTANCE_TO_TARGET * MIN_DISTANCE_TO_TARGET);
	}

	@Override
	protected void prepare(Mob mob) {
		mob.setCanPickUpLoot(false);
		if (mob instanceof Raider raider) {
			raider.setCanJoinRaid(false);
		}
	}
}
