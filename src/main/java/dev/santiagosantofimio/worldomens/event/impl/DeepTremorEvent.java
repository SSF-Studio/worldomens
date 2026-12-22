package dev.santiagosantofimio.worldomens.event.impl;

import com.google.gson.JsonObject;
import dev.santiagosantofimio.worldomens.WorldOmensMod;
import dev.santiagosantofimio.worldomens.event.ActiveEvent;
import dev.santiagosantofimio.worldomens.i18n.Lang;
import dev.santiagosantofimio.worldomens.item.EventItems;
import dev.santiagosantofimio.worldomens.mob.Burrower;
import dev.santiagosantofimio.worldomens.mob.Creature;
import dev.santiagosantofimio.worldomens.mob.MobSpawning;
import dev.santiagosantofimio.worldomens.util.BreakSounds;
import dev.santiagosantofimio.worldomens.util.Protection;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

public final class DeepTremorEvent extends AssaultEvent {
	public static final String ID = "deep_tremor";
	public static final String MOB_TAG = WorldOmensMod.MOD_ID + ".tremor";
	public static final String COLLAPSE_TAG = WorldOmensMod.MOD_ID + ".collapse";
	private static final String COLLAPSE_IN = "collapseIn";
	private static final String SURFACE_SECONDS = "surfaceSeconds";
	private static final int SPOT_VERTICAL = 8;
	private static final int SPOT_ATTEMPTS = 48;
	private static final double MIN_DISTANCE_TO_TARGET = 8.0;
	private static final int COLLAPSE_REACH = 3;
	private static final int COLLAPSE_HEIGHT = 5;
	private static final int COLLAPSE_ATTEMPTS = 12;
	private static final float COLLAPSE_DAMAGE_PER_BLOCK = 1.0f;
	private static final int COLLAPSE_DAMAGE_MAX = 10;
	private static final double PULSE_RANGE = 8.0;
	private static final float PULSE_DAMAGE = 5.0f;
	private static final int PULSE_SLOWNESS_TICKS = 80;
	private static final int PULSE_GLOW_TICKS = 100;
	private static final int PULSE_HASTE_TICKS = 400;

	private static final List<Attacker> ATTACKERS = List.of(
			new Attacker(EntityTypes.ZOMBIE, 1, 4),
			new Attacker(EntityTypes.SKELETON, 1, 3),
			new Attacker(EntityTypes.SPIDER, 1, 3),
			new Attacker(EntityTypes.CAVE_SPIDER, 2, 2),
			new Attacker(EntityTypes.SILVERFISH, 2, 2));

	private final List<BlockPos> pending = new ArrayList<>();

	@Override
	public String id() {
		return ID;
	}

	@Override
	public JsonObject defaultSettings() {
		JsonObject json = assaultDefaults(6, 6000, 720);
		json.addProperty("bossHealth", 180.0);
		json.addProperty("maxY", 0);
		json.addProperty("collapses", true);
		json.addProperty("collapseSeconds", 10);
		json.addProperty("collapseBlocks", 4);
		json.addProperty("surfaceGraceSeconds", 90);
		json.addProperty("hasteMinutes", 10);
		return json;
	}

	@Override
	public BossEvent.BossBarColor barColor() {
		return BossEvent.BossBarColor.YELLOW;
	}

	@Override
	public ChatFormatting textColor() {
		return ChatFormatting.GOLD;
	}

	@Override
	public Holder<SoundEvent> startSound() {
		return BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.WARDEN_EMERGE);
	}

	@Override
	public boolean canStart(ServerLevel level) {
		for (ServerPlayer player : fighters(level)) {
			if (isDeep(level, player)) {
				return true;
			}
		}
		return false;
	}

	private boolean isDeep(ServerLevel level, ServerPlayer player) {
		return player.getY() < settings().getInt("maxY") && isUnderground(level, player.blockPosition());
	}

	private static boolean isUnderground(ServerLevel level, BlockPos pos) {
		return level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ()) > pos.getY() + 1;
	}

	@Override
	public boolean shouldEndEarly(ServerLevel level, ActiveEvent active) {
		return super.shouldEndEarly(level, active)
				|| active.data().getIntOr(SURFACE_SECONDS, 0) >= settings().getInt("surfaceGraceSeconds");
	}

	@Override
	public void tick(ServerLevel level, ActiveEvent active) {
		super.tick(level, active);
		CompoundTag data = active.data();
		dropPending(level);
		List<ServerPlayer> deep = new ArrayList<>();
		for (ServerPlayer player : fighters(level)) {
			if (isDeep(level, player)) {
				deep.add(player);
			}
		}
		data.putInt(SURFACE_SECONDS, deep.isEmpty() ? data.getIntOr(SURFACE_SECONDS, 0) + 1 : 0);
		int period = Math.max(1, settings().getInt("collapseSeconds"));
		if (!settings().getBoolean("collapses") || deep.isEmpty() || wave(active) == 0) {
			return;
		}
		int timer = data.getIntOr(COLLAPSE_IN, period) - 1;
		if (timer > 0) {
			data.putInt(COLLAPSE_IN, timer);
			return;
		}
		data.putInt(COLLAPSE_IN, period);
		for (ServerPlayer player : deep) {
			warn(level, player);
		}
	}

	@Override
	public void end(ServerLevel level, ActiveEvent active) {
		pending.clear();
		super.end(level, active);
	}

	public int warn(ServerLevel level, ServerPlayer player) {
		RandomSource random = level.getRandom();
		BlockPos feet = player.blockPosition();
		for (int attempt = 0; attempt < COLLAPSE_ATTEMPTS; attempt++) {
			BlockPos column = feet.offset(random.nextInt(COLLAPSE_REACH * 2 + 1) - COLLAPSE_REACH, 0, random.nextInt(COLLAPSE_REACH * 2 + 1) - COLLAPSE_REACH);
			BlockPos ceiling = ceilingAbove(level, column);
			if (ceiling == null) {
				continue;
			}
			List<BlockPos> cluster = cluster(level, ceiling, Math.max(1, settings().getInt("collapseBlocks")));
			pending.addAll(cluster);
			for (BlockPos pos : cluster) {
				level.sendParticles(ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + 0.1, pos.getZ() + 0.5, 6, 0.3, 0.1, 0.3, 0.01);
			}
			level.playSound(null, ceiling, BreakSounds.of(SoundEvents.DEEPSLATE), SoundSource.BLOCKS, 1.5f, 0.5f);
			return cluster.size();
		}
		return 0;
	}

	private static BlockPos ceilingAbove(ServerLevel level, BlockPos column) {
		for (int dy = 2; dy <= COLLAPSE_HEIGHT; dy++) {
			BlockPos pos = column.above(dy);
			if (!level.isLoaded(pos)) {
				return null;
			}
			BlockState state = level.getBlockState(pos);
			if (state.isAir()) {
				continue;
			}
			return isLoose(level, pos) && level.getBlockState(pos.below()).isAir() ? pos : null;
		}
		return null;
	}

	private static List<BlockPos> cluster(ServerLevel level, BlockPos start, int limit) {
		List<BlockPos> cluster = new ArrayList<>();
		cluster.add(start);
		for (int i = 0; i < cluster.size() && cluster.size() < limit; i++) {
			for (Direction direction : Direction.Plane.HORIZONTAL) {
				BlockPos next = cluster.get(i).relative(direction);
				if (cluster.size() < limit && !cluster.contains(next) && isLoose(level, next) && level.getBlockState(next.below()).isAir()) {
					cluster.add(next);
				}
			}
		}
		return cluster;
	}

	private static boolean isLoose(ServerLevel level, BlockPos pos) {
		if (!level.isLoaded(pos) || Protection.isSpawnProtected(level, pos)) {
			return false;
		}
		BlockState state = level.getBlockState(pos);
		return state.is(BlockTags.BASE_STONE_OVERWORLD) && !state.hasBlockEntity() && state.getFluidState().isEmpty();
	}

	public void dropPending(ServerLevel level) {
		for (BlockPos pos : pending) {
			if (!isLoose(level, pos) || !level.getBlockState(pos.below()).isAir()) {
				continue;
			}
			FallingBlockEntity rubble = FallingBlockEntity.fall(level, pos, level.getBlockState(pos));
			rubble.setHurtsEntities(COLLAPSE_DAMAGE_PER_BLOCK, COLLAPSE_DAMAGE_MAX);
			rubble.addTag(COLLAPSE_TAG);
		}
		pending.clear();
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
		return Burrower.KIND;
	}

	@Override
	protected EntityType<? extends Mob> bossType() {
		return EntityTypes.RAVAGER;
	}

	@Override
	protected Mob spawnBoss(ServerLevel level, BlockPos pos, String language, double health) {
		return Burrower.spawn(level, pos, language, health);
	}

	@Override
	protected void dropBossLoot(ServerLevel level, Mob boss, ServerPlayer killer, double relicChance) {
		Burrower.dropLoot(level, boss, killer, relicChance);
	}

	@Override
	protected String victoryAdvancement() {
		return "survive_deep_tremor";
	}

	@Override
	protected String bossAdvancement() {
		return "defeat_burrower";
	}

	@Override
	protected SoundEvent bossSound() {
		return SoundEvents.RAVAGER_ROAR;
	}

	@Override
	protected boolean startsAtNight() {
		return false;
	}

	@Override
	protected boolean allowedHere(ServerLevel level) {
		return level.dimension() == Level.OVERWORLD;
	}

	@Override
	protected BlockPos findSpot(ServerLevel level, EntityType<? extends Mob> type, ServerPlayer target, int minDistance, int maxDistance) {
		BlockPos center = target.blockPosition();
		return MobSpawning.spotNear(level, type, center, Math.min(minDistance, 10), Math.min(maxDistance, 20), SPOT_VERTICAL, SPOT_ATTEMPTS,
				pos -> isUnderground(level, pos) && !Protection.isSpawnProtected(level, pos)
						&& pos.distSqr(center) >= MIN_DISTANCE_TO_TARGET * MIN_DISTANCE_TO_TARGET);
	}

	@Override
	protected void prepare(Mob mob) {
		mob.setCanPickUpLoot(false);
		if (mob instanceof Zombie zombie) {
			zombie.setCanBreakDoors(false);
		}
	}

	@Override
	protected void rewardVictor(ServerLevel level, ServerPlayer player) {
		int minutes = settings().getInt("hasteMinutes");
		if (minutes > 0) {
			player.addEffect(new MobEffectInstance(MobEffects.HASTE, minutes * 60 * 20, 1));
		}
	}

	private static void seismicPulse(ServerLevel level, ServerPlayer player) {
		AABB area = player.getBoundingBox().inflate(PULSE_RANGE);
		for (Mob mob : level.getEntitiesOfClass(Mob.class, area, mob -> mob.isAlive() && mob instanceof Enemy)) {
			mob.hurtServer(level, level.damageSources().playerAttack(player), PULSE_DAMAGE);
			mob.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, PULSE_SLOWNESS_TICKS, 1));
			mob.addEffect(new MobEffectInstance(MobEffects.GLOWING, PULSE_GLOW_TICKS, 0, false, false));
			level.sendParticles(ParticleTypes.POOF, mob.getX(), mob.getY() + 0.2, mob.getZ(), 6, 0.3, 0.1, 0.3, 0.03);
		}
		for (ServerPlayer ally : level.getEntitiesOfClass(ServerPlayer.class, area, ally -> !ally.isSpectator())) {
			ally.addEffect(new MobEffectInstance(MobEffects.HASTE, PULSE_HASTE_TICKS, 1));
		}
		level.playSound(null, player.getX(), player.getY(), player.getZ(), BreakSounds.of(SoundEvents.DEEPSLATE), SoundSource.PLAYERS, 2.0f, 0.5f);
		player.sendSystemMessage(Lang.component(player, "item.burrowers_pick.pulse").withStyle(ChatFormatting.GOLD), true);
	}

	@Override
	public void registerHooks() {
		super.registerHooks();
		UseItemCallback.EVENT.register((player, world, hand) -> {
			ItemStack stack = player.getItemInHand(hand);
			if (!EventItems.BURROWERS_PICK.is(stack) || !(player instanceof ServerPlayer serverPlayer) || !(world instanceof ServerLevel level)
					|| player.getCooldowns().isOnCooldown(stack)) {
				return InteractionResult.PASS;
			}
			seismicPulse(level, serverPlayer);
			player.getCooldowns().addCooldown(EventItems.SEISMIC_PULSE, EventItems.SEISMIC_PULSE_COOLDOWN_SECONDS * 20);
			return InteractionResult.SUCCESS;
		});
	}
}
