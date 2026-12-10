package dev.santiagosantofimio.worldomens.event.impl;

import com.google.gson.JsonObject;
import dev.santiagosantofimio.worldomens.WorldOmensMod;
import dev.santiagosantofimio.worldomens.event.ActiveEvent;
import dev.santiagosantofimio.worldomens.i18n.Lang;
import dev.santiagosantofimio.worldomens.item.EventItems;
import dev.santiagosantofimio.worldomens.mob.Creature;
import dev.santiagosantofimio.worldomens.mob.MobSpawning;
import dev.santiagosantofimio.worldomens.mob.SandPharaoh;
import dev.santiagosantofimio.worldomens.platform.Hooks;
import dev.santiagosantofimio.worldomens.util.DayCycle;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.phys.AABB;
import org.joml.Vector3f;

public final class SandstormEvent extends AssaultEvent {
	public static final String ID = "sandstorm";
	public static final String MOB_TAG = WorldOmensMod.MOD_ID + ".sandstorm";
	private static final String LEFT_SECONDS = "leftSeconds";
	private static final long LATEST_START = 9000;
	private static final int SPOT_VERTICAL = 8;
	private static final int SPOT_ATTEMPTS = 32;
	private static final double MIN_DISTANCE_TO_TARGET = 10.0;
	private static final int SAND_COLOR = 0xD9C48A;
	private static final float SAND_SIZE = 2.5f;
	private static final int SAND_PER_SECOND = 90;
	private static final double MIRAGE_RANGE = 8.0;
	private static final int MIRAGE_TICKS = 200;

	private static final List<Attacker> ATTACKERS = List.of(
			new Attacker(EntityType.HUSK, 1, 6),
			new Attacker(EntityType.PILLAGER, 2, 2),
			new Attacker(EntityType.VINDICATOR, 2, 2));

	@Override
	public String id() {
		return ID;
	}

	@Override
	public JsonObject defaultSettings() {
		JsonObject json = assaultDefaults(6, 6000, 600);
		json.addProperty("bossHealth", 190.0);
		json.addProperty("sandParticles", true);
		json.addProperty("leaveSeconds", 90);
		json.addProperty("speedMinutes", 10);
		return json;
	}

	@Override
	public BossEvent.BossBarColor barColor() {
		return BossEvent.BossBarColor.WHITE;
	}

	@Override
	public ChatFormatting textColor() {
		return ChatFormatting.YELLOW;
	}

	@Override
	public Holder<SoundEvent> startSound() {
		return BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.SAND_BREAK);
	}

	public static boolean isDesert(ServerLevel level, BlockPos pos) {
		Holder<net.minecraft.world.level.biome.Biome> biome = level.getBiome(pos);
		return biome.is(Biomes.DESERT) || biome.is(BiomeTags.IS_BADLANDS);
	}

	@Override
	public boolean canStart(ServerLevel level) {
		if (level.isNight() || !DayCycle.isBetween(level, 0, LATEST_START)) {
			return false;
		}
		for (ServerPlayer player : fighters(level)) {
			if (isDesert(level, player.blockPosition())) {
				return true;
			}
		}
		return false;
	}

	@Override
	public boolean shouldEndEarly(ServerLevel level, ActiveEvent active) {
		return super.shouldEndEarly(level, active)
				|| active.data().getInt(LEFT_SECONDS) >= settings().getInt("leaveSeconds");
	}

	@Override
	public void tick(ServerLevel level, ActiveEvent active) {
		super.tick(level, active);
		CompoundTag data = active.data();
		boolean anyInDesert = false;
		for (ServerPlayer player : fighters(level)) {
			if (!isDesert(level, player.blockPosition())) {
				continue;
			}
			anyInDesert = true;
			if (settings().getBoolean("sandParticles")) {
				level.sendParticles(player, new DustParticleOptions(new Vector3f(0.851f, 0.769f, 0.541f), SAND_SIZE), false,
						player.getX(), player.getY() + 1.5, player.getZ(), SAND_PER_SECOND, 7.0, 2.5, 7.0, 0.0);
			}
		}
		data.putInt(LEFT_SECONDS, anyInDesert ? 0 : data.getInt(LEFT_SECONDS) + 1);
	}

	@Override
	protected void rewardVictor(ServerLevel level, ServerPlayer player) {
		int minutes = settings().getInt("speedMinutes");
		if (minutes > 0) {
			player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, minutes * 60 * 20, 0));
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
		return SandPharaoh.KIND;
	}

	@Override
	protected EntityType<? extends Mob> bossType() {
		return EntityType.HUSK;
	}

	@Override
	protected Mob spawnBoss(ServerLevel level, BlockPos pos, String language, double health) {
		return SandPharaoh.spawn(level, pos, language, health);
	}

	@Override
	protected void dropBossLoot(ServerLevel level, Mob boss, ServerPlayer killer, double relicChance) {
		SandPharaoh.dropLoot(level, boss, killer, relicChance);
	}

	@Override
	protected String victoryAdvancement() {
		return "survive_sandstorm";
	}

	@Override
	protected String bossAdvancement() {
		return "defeat_sand_pharaoh";
	}

	@Override
	protected SoundEvent bossSound() {
		return SoundEvents.SAND_BREAK;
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
	}

	private static void mirage(ServerLevel level, ServerPlayer player) {
		AABB area = player.getBoundingBox().inflate(MIRAGE_RANGE);
		List<ServerPlayer> allies = level.getEntitiesOfClass(ServerPlayer.class, area, ally -> !ally.isSpectator());
		for (ServerPlayer ally : allies) {
			ally.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, MIRAGE_TICKS, 0));
			ally.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, MIRAGE_TICKS, 1));
			level.sendParticles(ParticleTypes.CLOUD, ally.getX(), ally.getY() + 1.0, ally.getZ(), 20, 0.4, 0.8, 0.4, 0.04);
		}
		for (Mob mob : level.getEntitiesOfClass(Mob.class, area, mob -> mob.isAlive() && mob instanceof Enemy && mob.getTarget() instanceof ServerPlayer target && allies.contains(target))) {
			mob.setTarget(null);
		}
		level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SAND_BREAK, SoundSource.PLAYERS, 2.0f, 0.6f);
		player.sendSystemMessage(Lang.component(player, "item.pharaohs_scepter.mirage").withStyle(ChatFormatting.YELLOW), true);
	}

	@Override
	public void registerHooks() {
		super.registerHooks();
		Hooks.USE_ITEM.register((player, world, hand) -> {
			ItemStack stack = player.getItemInHand(hand);
			if (!EventItems.PHARAOHS_SCEPTER.is(stack) || !(player instanceof ServerPlayer serverPlayer) || !(world instanceof ServerLevel level)
					|| player.getCooldowns().isOnCooldown(stack.getItem())) {
				return InteractionResult.PASS;
			}
			mirage(level, serverPlayer);
			player.getCooldowns().addCooldown(stack.getItem(), EventItems.MIRAGE_COOLDOWN_SECONDS * 20);
			return InteractionResult.SUCCESS;
		});
	}
}
