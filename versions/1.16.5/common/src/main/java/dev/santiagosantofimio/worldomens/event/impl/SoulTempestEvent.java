package dev.santiagosantofimio.worldomens.event.impl;

import com.google.gson.JsonObject;
import dev.santiagosantofimio.worldomens.WorldOmensMod;
import dev.santiagosantofimio.worldomens.event.ActiveEvent;
import dev.santiagosantofimio.worldomens.i18n.Lang;
import dev.santiagosantofimio.worldomens.item.EventItems;
import dev.santiagosantofimio.worldomens.mob.Creature;
import dev.santiagosantofimio.worldomens.mob.MobSpawning;
import dev.santiagosantofimio.worldomens.mob.SoulWarden;
import java.util.List;
import dev.santiagosantofimio.worldomens.platform.Hooks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.phys.AABB;

public final class SoulTempestEvent extends AssaultEvent {
	public static final String ID = "soul_tempest";
	public static final String MOB_TAG = WorldOmensMod.MOD_ID + ".soul_tempest";
	private static final String LEFT_SECONDS = "leftSeconds";
	private static final int SPOT_VERTICAL = 8;
	private static final int SPOT_ATTEMPTS = 32;
	private static final double MIN_DISTANCE_TO_TARGET = 10.0;
	private static final int SOULS_PER_SECOND = 30;
	private static final int FLAMES_PER_SECOND = 10;
	private static final double PULSE_RANGE = 8.0;
	private static final float PULSE_DAMAGE = 3.0f;
	private static final int PULSE_SLOWNESS_TICKS = 100;
	private static final int PULSE_GLOW_TICKS = 200;
	private static final int PULSE_SPEED_TICKS = 160;

	private static final List<Attacker> ATTACKERS = List.of(
			new Attacker(EntityType.SKELETON, 1, 5),
			new Attacker(EntityType.WITHER_SKELETON, 1, 4),
			new Attacker(EntityType.BLAZE, 2, 3));

	@Override
	public String id() {
		return ID;
	}

	@Override
	public JsonObject defaultSettings() {
		JsonObject json = assaultDefaults(5, 6000, 600);
		json.addProperty("bossHealth", 220.0);
		json.addProperty("soulParticles", true);
		json.addProperty("leaveSeconds", 90);
		json.addProperty("fireMinutes", 10);
		return json;
	}

	@Override
	public BossEvent.BossBarColor barColor() {
		return BossEvent.BossBarColor.BLUE;
	}

	@Override
	public ChatFormatting textColor() {
		return ChatFormatting.AQUA;
	}

	@Override
	public SoundEvent startSound() {
		return SoundEvents.SOUL_ESCAPE;
	}

	public static boolean isValley(ServerLevel level, BlockPos pos) {
		return Biomes.SOUL_SAND_VALLEY.location().equals(level.registryAccess().registryOrThrow(Registry.BIOME_REGISTRY).getKey(level.getBiome(pos)));
	}

	@Override
	public boolean canStart(ServerLevel level) {
		for (ServerPlayer player : fighters(level)) {
			if (isValley(level, player.blockPosition())) {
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
		boolean anyInValley = false;
		for (ServerPlayer player : fighters(level)) {
			if (!isValley(level, player.blockPosition())) {
				continue;
			}
			anyInValley = true;
			if (settings().getBoolean("soulParticles")) {
				level.sendParticles(player, ParticleTypes.SOUL, false, player.getX(), player.getY() + 1.0, player.getZ(),
						SOULS_PER_SECOND, 7.0, 2.5, 7.0, 0.02);
				level.sendParticles(player, ParticleTypes.SOUL_FIRE_FLAME, false, player.getX(), player.getY() + 0.5, player.getZ(),
						FLAMES_PER_SECOND, 6.0, 1.0, 6.0, 0.01);
			}
		}
		data.putInt(LEFT_SECONDS, anyInValley ? 0 : data.getInt(LEFT_SECONDS) + 1);
	}

	@Override
	protected void rewardVictor(ServerLevel level, ServerPlayer player) {
		int minutes = settings().getInt("fireMinutes");
		if (minutes > 0) {
			player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, minutes * 60 * 20, 0));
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
		return SoulWarden.KIND;
	}

	@Override
	protected EntityType<? extends Mob> bossType() {
		return EntityType.WITHER_SKELETON;
	}

	@Override
	protected Mob spawnBoss(ServerLevel level, BlockPos pos, String language, double health) {
		return SoulWarden.spawn(level, pos, language, health);
	}

	@Override
	protected void dropBossLoot(ServerLevel level, Mob boss, ServerPlayer killer, double relicChance) {
		SoulWarden.dropLoot(level, boss, killer, relicChance);
	}

	@Override
	protected String victoryAdvancement() {
		return "survive_soul_tempest";
	}

	@Override
	protected String bossAdvancement() {
		return "defeat_soul_warden";
	}

	@Override
	protected SoundEvent bossSound() {
		return SoundEvents.WITHER_SKELETON_AMBIENT;
	}

	@Override
	protected boolean startsAtNight() {
		return false;
	}

	@Override
	protected boolean allowedHere(ServerLevel level) {
		return level.dimension() == Level.NETHER;
	}

	@Override
	protected BlockPos findSpot(ServerLevel level, EntityType<? extends Mob> type, ServerPlayer target, int minDistance, int maxDistance) {
		BlockPos center = target.blockPosition();
		return MobSpawning.spotNear(level, type, center, minDistance, maxDistance, SPOT_VERTICAL, SPOT_ATTEMPTS,
				pos -> pos.distSqr(center) >= MIN_DISTANCE_TO_TARGET * MIN_DISTANCE_TO_TARGET);
	}

	@Override
	protected void prepare(Mob mob) {
		mob.setCanPickUpLoot(false);
	}

	private static void pulse(ServerLevel level, ServerPlayer player) {
		AABB area = player.getBoundingBox().inflate(PULSE_RANGE);
		for (Mob mob : level.getEntitiesOfClass(Mob.class, area, mob -> mob.isAlive() && mob instanceof Enemy)) {
			mob.hurt(DamageSource.playerAttack(player), PULSE_DAMAGE);
			mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, PULSE_SLOWNESS_TICKS, 1));
			mob.addEffect(new MobEffectInstance(MobEffects.GLOWING, PULSE_GLOW_TICKS, 0, false, false));
			level.sendParticles(ParticleTypes.SOUL, mob.getX(), mob.getY() + 1.0, mob.getZ(), 8, 0.3, 0.5, 0.3, 0.03);
		}
		for (ServerPlayer ally : level.getEntitiesOfClass(ServerPlayer.class, area, ally -> !ally.isSpectator())) {
			ally.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, PULSE_SPEED_TICKS, 1));
			level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, ally.getX(), ally.getY() + 1.0, ally.getZ(), 12, 0.4, 0.8, 0.4, 0.03);
		}
		level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SOUL_ESCAPE, SoundSource.PLAYERS, 2.0f, 0.8f);
		player.displayClientMessage(Lang.component(player, "item.warden_lantern.pulse").withStyle(ChatFormatting.AQUA), true);
	}

	@Override
	public void registerHooks() {
		super.registerHooks();
		Hooks.USE_ITEM.register((player, world, hand) -> {
			ItemStack stack = player.getItemInHand(hand);
			if (!EventItems.WARDEN_LANTERN.is(stack) || !(player instanceof ServerPlayer serverPlayer) || !(world instanceof ServerLevel level)
					|| player.getCooldowns().isOnCooldown(stack.getItem())) {
				return InteractionResult.PASS;
			}
			pulse(level, serverPlayer);
			player.getCooldowns().addCooldown(stack.getItem(), EventItems.SOUL_PULSE_COOLDOWN_SECONDS * 20);
			return InteractionResult.SUCCESS;
		});
	}
}
