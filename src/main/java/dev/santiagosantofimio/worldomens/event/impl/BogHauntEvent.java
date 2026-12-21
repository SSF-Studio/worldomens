package dev.santiagosantofimio.worldomens.event.impl;

import com.google.gson.JsonObject;
import dev.santiagosantofimio.worldomens.WorldOmensMod;
import dev.santiagosantofimio.worldomens.event.ActiveEvent;
import dev.santiagosantofimio.worldomens.i18n.Lang;
import dev.santiagosantofimio.worldomens.item.EventItems;
import dev.santiagosantofimio.worldomens.mob.Creature;
import dev.santiagosantofimio.worldomens.mob.MobSpawning;
import dev.santiagosantofimio.worldomens.mob.BogHag;
import dev.santiagosantofimio.worldomens.util.DayCycle;
import java.util.List;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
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
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.phys.AABB;

public final class BogHauntEvent extends AssaultEvent {
	public static final String ID = "bog_haunt";
	public static final String MOB_TAG = WorldOmensMod.MOD_ID + ".bog_haunt";
	private static final String LEFT_SECONDS = "leftSeconds";
	private static final int SPOT_VERTICAL = 8;
	private static final int SPOT_ATTEMPTS = 32;
	private static final double MIN_DISTANCE_TO_TARGET = 10.0;
	private static final int FOG_COLOR = 0x6E8F5A;
	private static final float FOG_SIZE = 2.5f;
	private static final int FOG_PER_SECOND = 70;
	private static final double STIR_RANGE = 8.0;
	private static final float STIR_DAMAGE = 4.0f;
	private static final int STIR_WEAKNESS_TICKS = 200;
	private static final int STIR_REGENERATION_TICKS = 160;

	private static final List<Attacker> ATTACKERS = List.of(
			new Attacker(EntityTypes.ZOMBIE, 1, 5),
			new Attacker(EntityTypes.SLIME, 1, 4),
			new Attacker(EntityTypes.SPIDER, 1, 3),
			new Attacker(EntityTypes.WITCH, 2, 3));

	@Override
	public String id() {
		return ID;
	}

	@Override
	public JsonObject defaultSettings() {
		JsonObject json = assaultDefaults(6, 6000, 600);
		json.addProperty("bossHealth", 200.0);
		json.addProperty("fogParticles", true);
		json.addProperty("leaveSeconds", 90);
		json.addProperty("jumpMinutes", 10);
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
		return BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.WITCH_AMBIENT);
	}

	public static boolean isSwamp(ServerLevel level, BlockPos pos) {
		Holder<net.minecraft.world.level.biome.Biome> biome = level.getBiome(pos);
		return biome.is(Biomes.SWAMP) || biome.is(Biomes.MANGROVE_SWAMP);
	}

	@Override
	public boolean canStart(ServerLevel level) {
		if (!level.isDarkOutside()) {
			return false;
		}
		for (ServerPlayer player : fighters(level)) {
			if (isSwamp(level, player.blockPosition())) {
				return true;
			}
		}
		return false;
	}

	@Override
	public boolean shouldEndEarly(ServerLevel level, ActiveEvent active) {
		return super.shouldEndEarly(level, active)
				|| active.data().getIntOr(LEFT_SECONDS, 0) >= settings().getInt("leaveSeconds");
	}

	@Override
	public void tick(ServerLevel level, ActiveEvent active) {
		super.tick(level, active);
		CompoundTag data = active.data();
		boolean anyInSwamp = false;
		for (ServerPlayer player : fighters(level)) {
			if (!isSwamp(level, player.blockPosition())) {
				continue;
			}
			anyInSwamp = true;
			if (settings().getBoolean("fogParticles")) {
				level.sendParticles(player, new DustParticleOptions(FOG_COLOR, FOG_SIZE), false, false,
						player.getX(), player.getY() + 1.5, player.getZ(), FOG_PER_SECOND, 7.0, 2.5, 7.0, 0.0);
			}
		}
		data.putInt(LEFT_SECONDS, anyInSwamp ? 0 : data.getIntOr(LEFT_SECONDS, 0) + 1);
	}

	@Override
	protected void rewardVictor(ServerLevel level, ServerPlayer player) {
		int minutes = settings().getInt("jumpMinutes");
		if (minutes > 0) {
			player.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, minutes * 60 * 20, 1));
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
		return BogHag.KIND;
	}

	@Override
	protected EntityType<? extends Mob> bossType() {
		return EntityTypes.WITCH;
	}

	@Override
	protected Mob spawnBoss(ServerLevel level, BlockPos pos, String language, double health) {
		return BogHag.spawn(level, pos, language, health);
	}

	@Override
	protected void dropBossLoot(ServerLevel level, Mob boss, ServerPlayer killer, double relicChance) {
		BogHag.dropLoot(level, boss, killer, relicChance);
	}

	@Override
	protected String victoryAdvancement() {
		return "survive_bog_haunt";
	}

	@Override
	protected String bossAdvancement() {
		return "defeat_bog_hag";
	}

	@Override
	protected SoundEvent bossSound() {
		return SoundEvents.WITCH_AMBIENT;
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
		BlockPos center = target.blockPosition();
		return MobSpawning.spotNear(level, type, center, minDistance, maxDistance, SPOT_VERTICAL, SPOT_ATTEMPTS,
				pos -> level.canSeeSky(pos) && pos.distSqr(center) >= MIN_DISTANCE_TO_TARGET * MIN_DISTANCE_TO_TARGET);
	}

	@Override
	protected void prepare(Mob mob) {
		mob.setCanPickUpLoot(false);
	}

	private static void stir(ServerLevel level, ServerPlayer player) {
		AABB area = player.getBoundingBox().inflate(STIR_RANGE);
		for (Mob mob : level.getEntitiesOfClass(Mob.class, area, mob -> mob.isAlive() && mob instanceof Enemy)) {
			mob.hurtServer(level, level.damageSources().playerAttack(player), STIR_DAMAGE);
			mob.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, STIR_WEAKNESS_TICKS, 1));
			level.sendParticles(ParticleTypes.SNEEZE, mob.getX(), mob.getY() + 1.0, mob.getZ(), 10, 0.3, 0.5, 0.3, 0.03);
		}
		for (ServerPlayer ally : level.getEntitiesOfClass(ServerPlayer.class, area, ally -> !ally.isSpectator())) {
			ally.addEffect(new MobEffectInstance(MobEffects.REGENERATION, STIR_REGENERATION_TICKS, 1));
			level.sendParticles(ParticleTypes.HAPPY_VILLAGER, ally.getX(), ally.getY() + 1.0, ally.getZ(), 12, 0.4, 0.8, 0.4, 0.04);
		}
		level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WITCH_DRINK, SoundSource.PLAYERS, 2.0f, 0.7f);
		player.sendSystemMessage(Lang.component(player, "item.hag_ladle.stir").withStyle(ChatFormatting.GREEN), true);
	}

	@Override
	public void registerHooks() {
		super.registerHooks();
		UseItemCallback.EVENT.register((player, world, hand) -> {
			ItemStack stack = player.getItemInHand(hand);
			if (!EventItems.HAG_LADLE.is(stack) || !(player instanceof ServerPlayer serverPlayer) || !(world instanceof ServerLevel level)
					|| player.getCooldowns().isOnCooldown(stack)) {
				return InteractionResult.PASS;
			}
			stir(level, serverPlayer);
			player.getCooldowns().addCooldown(EventItems.STIR, EventItems.STIR_COOLDOWN_SECONDS * 20);
			return InteractionResult.SUCCESS;
		});
	}
}
