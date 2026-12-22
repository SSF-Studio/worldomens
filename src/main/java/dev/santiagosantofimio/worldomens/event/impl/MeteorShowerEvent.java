package dev.santiagosantofimio.worldomens.event.impl;

import com.google.gson.JsonObject;
import dev.santiagosantofimio.worldomens.WorldOmensMod;
import dev.santiagosantofimio.worldomens.config.EventSettings;
import dev.santiagosantofimio.worldomens.config.ModConfig;
import dev.santiagosantofimio.worldomens.event.ActiveEvent;
import dev.santiagosantofimio.worldomens.event.EventManager;
import dev.santiagosantofimio.worldomens.event.WorldEvent;
import dev.santiagosantofimio.worldomens.i18n.Lang;
import dev.santiagosantofimio.worldomens.item.EventItems;
import dev.santiagosantofimio.worldomens.mob.Creature;
import dev.santiagosantofimio.worldomens.mob.LivingMeteorite;
import dev.santiagosantofimio.worldomens.mob.MobSpawning;
import dev.santiagosantofimio.worldomens.util.DayCycle;
import dev.santiagosantofimio.worldomens.util.DeferredDiscard;
import dev.santiagosantofimio.worldomens.util.Drops;
import dev.santiagosantofimio.worldomens.util.Protection;
import dev.santiagosantofimio.worldomens.util.WeightedPicker;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.monster.cubemob.MagmaCube;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class MeteorShowerEvent implements WorldEvent {
	public static final String ID = "meteor_shower";
	private static final String METEOR_TAG = WorldOmensMod.MOD_ID + ".meteor";
	private static final String LAUNCHED = "launched";

	private static final long LATEST_START = 18000;

	private static final int MAX_FALLING = 12;
	private static final int MAX_STREAKS = 16;
	private static final int MIN_IMPACT_DISTANCE = 12;
	private static final int MAX_IMPACT_DISTANCE = 40;
	private static final double MIN_PLAYER_CLEARANCE = 8.0;
	private static final double FALL_HEIGHT = 65.0;
	private static final double NOTIFY_DISTANCE = 48.0;
	private static final double MIN_CRATER_RADIUS = 1.5;
	private static final double MAX_CONFIG_CRATER_RADIUS = 4.0;
	private static final double MAX_CRATER_RADIUS = 5.5;
	private static final int FINALE_TICKS = 400;
	private static final int MAX_SITES = 24;
	private static final int SITE_LIFE_SECONDS = 600;
	private static final int SMOLDER_SECONDS = 90;
	private static final int HINT_DELAY_SECONDS = 3;
	private static final double VISIT_RANGE = 7.0;
	private static final double HINT_RANGE = 160.0;
	private static final double BEAM_RANGE = 128.0;
	private static final double SMOLDER_RANGE = 64.0;
	private static final double MINE_RANGE = 7.0;
	private static final int MINE_CAP = 8;
	private static final double SHOCK_PUSH = 1.2;
	private static final int BEAM_HEIGHT = 24;
	private static final String[] ARROWS = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};

	private record Ore(int weight, Block stone, Block deepslate) {
	}

	private record Loot(int weight, Item item, int min, int max) {
	}

	private record Kind(String id, Block body, ParticleOptions flame, ParticleOptions smoke, int trail, double craterScale, double shockRadius,
			int fragmentFactor, int pointsFactor, ChatFormatting color, List<Ore> ores, List<Loot> loot) {
	}

	private static final List<Ore> ORES = List.of(
			new Ore(35, Blocks.IRON_ORE, Blocks.DEEPSLATE_IRON_ORE),
			new Ore(25, Blocks.COPPER_ORE, Blocks.DEEPSLATE_COPPER_ORE),
			new Ore(15, Blocks.GOLD_ORE, Blocks.DEEPSLATE_GOLD_ORE),
			new Ore(10, Blocks.REDSTONE_ORE, Blocks.DEEPSLATE_REDSTONE_ORE),
			new Ore(8, Blocks.LAPIS_ORE, Blocks.DEEPSLATE_LAPIS_ORE),
			new Ore(5, Blocks.DIAMOND_ORE, Blocks.DEEPSLATE_DIAMOND_ORE),
			new Ore(2, Blocks.EMERALD_ORE, Blocks.DEEPSLATE_EMERALD_ORE));

	private static final List<Ore> NETHER_ORES = List.of(
			new Ore(55, Blocks.NETHER_GOLD_ORE, Blocks.NETHER_GOLD_ORE),
			new Ore(43, Blocks.NETHER_QUARTZ_ORE, Blocks.NETHER_QUARTZ_ORE),
			new Ore(2, Blocks.ANCIENT_DEBRIS, Blocks.ANCIENT_DEBRIS));

	private static final List<Loot> LOOT = List.of(
			new Loot(35, Items.RAW_IRON, 1, 3),
			new Loot(25, Items.RAW_COPPER, 2, 4),
			new Loot(15, Items.RAW_GOLD, 1, 2),
			new Loot(10, Items.REDSTONE, 3, 5),
			new Loot(8, Items.LAPIS_LAZULI, 3, 5),
			new Loot(5, Items.DIAMOND, 1, 1),
			new Loot(2, Items.EMERALD, 1, 1));

	private static final List<Ore> GOLD_ORES = List.of(
			new Ore(50, Blocks.GOLD_ORE, Blocks.DEEPSLATE_GOLD_ORE),
			new Ore(20, Blocks.COPPER_ORE, Blocks.DEEPSLATE_COPPER_ORE),
			new Ore(15, Blocks.REDSTONE_ORE, Blocks.DEEPSLATE_REDSTONE_ORE),
			new Ore(10, Blocks.DIAMOND_ORE, Blocks.DEEPSLATE_DIAMOND_ORE),
			new Ore(5, Blocks.EMERALD_ORE, Blocks.DEEPSLATE_EMERALD_ORE));

	private static final List<Loot> GOLD_LOOT = List.of(
			new Loot(50, Items.RAW_GOLD, 2, 4),
			new Loot(20, Items.RAW_COPPER, 2, 4),
			new Loot(15, Items.REDSTONE, 3, 5),
			new Loot(10, Items.DIAMOND, 1, 1),
			new Loot(5, Items.EMERALD, 1, 1));

	private static final List<Ore> CRYSTAL_ORES = List.of(
			new Ore(35, Blocks.AMETHYST_BLOCK, Blocks.AMETHYST_BLOCK),
			new Ore(25, Blocks.CALCITE, Blocks.CALCITE),
			new Ore(15, Blocks.LAPIS_ORE, Blocks.DEEPSLATE_LAPIS_ORE),
			new Ore(17, Blocks.DIAMOND_ORE, Blocks.DEEPSLATE_DIAMOND_ORE),
			new Ore(8, Blocks.EMERALD_ORE, Blocks.DEEPSLATE_EMERALD_ORE));

	private static final List<Loot> CRYSTAL_LOOT = List.of(
			new Loot(40, Items.AMETHYST_SHARD, 3, 6),
			new Loot(20, Items.LAPIS_LAZULI, 3, 5),
			new Loot(25, Items.DIAMOND, 1, 1),
			new Loot(15, Items.EMERALD, 1, 2));

	private static final List<Ore> BOLIDE_ORES = List.of(
			new Ore(25, Blocks.DIAMOND_ORE, Blocks.DEEPSLATE_DIAMOND_ORE),
			new Ore(15, Blocks.EMERALD_ORE, Blocks.DEEPSLATE_EMERALD_ORE),
			new Ore(20, Blocks.GOLD_ORE, Blocks.DEEPSLATE_GOLD_ORE),
			new Ore(24, Blocks.IRON_ORE, Blocks.DEEPSLATE_IRON_ORE),
			new Ore(8, Blocks.LAPIS_ORE, Blocks.DEEPSLATE_LAPIS_ORE),
			new Ore(8, Blocks.ANCIENT_DEBRIS, Blocks.ANCIENT_DEBRIS));

	private static final List<Loot> BOLIDE_LOOT = List.of(
			new Loot(30, Items.DIAMOND, 1, 2),
			new Loot(20, Items.EMERALD, 1, 2),
			new Loot(25, Items.RAW_GOLD, 2, 4),
			new Loot(25, Items.RAW_IRON, 3, 5));

	private static final Kind IRON = new Kind("iron", Blocks.MAGMA_BLOCK, ParticleTypes.FLAME, ParticleTypes.LARGE_SMOKE, 4, 1.0, 7.0, 1, 1,
			ChatFormatting.GRAY, ORES, LOOT);
	private static final Kind GOLD = new Kind("gold", Blocks.RAW_GOLD_BLOCK, ParticleTypes.FLAME, ParticleTypes.WAX_ON, 4, 1.0, 7.0, 1, 2,
			ChatFormatting.GOLD, GOLD_ORES, GOLD_LOOT);
	private static final Kind CRYSTAL = new Kind("crystal", Blocks.AMETHYST_BLOCK, ParticleTypes.SOUL_FIRE_FLAME, ParticleTypes.END_ROD, 4, 1.0, 7.0, 1, 2,
			ChatFormatting.LIGHT_PURPLE, CRYSTAL_ORES, CRYSTAL_LOOT);
	private static final Kind BOLIDE = new Kind("bolide", Blocks.CRYING_OBSIDIAN, ParticleTypes.LAVA, ParticleTypes.LARGE_SMOKE, 7, 1.6, 12.0, 2, 4,
			ChatFormatting.RED, BOLIDE_ORES, BOLIDE_LOOT);
	private static final List<Kind> KINDS = List.of(IRON, GOLD, CRYSTAL, BOLIDE);

	private static final Set<Block> ORE_BLOCKS = new HashSet<>();

	static {
		for (Kind kind : KINDS) {
			for (Ore ore : kind.ores()) {
				ORE_BLOCKS.add(ore.stone());
				ORE_BLOCKS.add(ore.deepslate());
			}
		}
	}

	@Override
	public String id() {
		return ID;
	}

	@Override
	public JsonObject defaultSettings() {
		JsonObject json = EventSettings.defaults(true, 10, 4800, 180);
		json.addProperty("shootingStarInterval", 1);
		json.addProperty("impactChance", 0.03);
		json.addProperty("impactsPerPlayer", 4);
		json.addProperty("craters", true);
		json.addProperty("craterRadius", 2.5);
		json.addProperty("oreChance", 0.35);
		json.addProperty("fragmentsPerImpact", 2);
		json.addProperty("livingMeteoriteChance", 0.2);
		json.addProperty("pickaxeChance", 0.15);
		json.addProperty("ironWeight", 60);
		json.addProperty("goldWeight", 20);
		json.addProperty("crystalWeight", 15);
		json.addProperty("bolideWeight", 5);
		json.addProperty("finale", true);
		json.addProperty("bolideScrapChance", 0.15);
		json.addProperty("visitPoints", 2);
		json.addProperty("minePoints", 1);
		return json;
	}

	@Override
	public BossEvent.BossBarColor barColor() {
		return BossEvent.BossBarColor.PURPLE;
	}

	@Override
	public ChatFormatting textColor() {
		return ChatFormatting.LIGHT_PURPLE;
	}

	@Override
	public Holder<SoundEvent> startSound() {
		return BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.FIREWORK_ROCKET_LARGE_BLAST_FAR);
	}

	@Override
	public boolean isAvailable(ServerLevel level) {
		return level.dimensionType().hasSkyLight() && !level.dimensionType().hasFixedTime() && !level.dimensionType().hasCeiling();
	}

	@Override
	public boolean canStart(ServerLevel level) {
		return level.isDarkOutside() && DayCycle.isBetween(level, DayCycle.NIGHT_START, LATEST_START);
	}

	@Override
	public void tick(ServerLevel level, ActiveEvent active) {
		ShowerState state = active.state(ShowerState::new);
		state.meteorites.removeIf(meteorite -> meteorite.isRemoved() || !meteorite.isAlive());
		EventSettings settings = settings();
		double starChance = 1.0 / Math.max(1, settings.getInt("shootingStarInterval"));
		double impactChance = settings.getDouble("impactChance");
		int impactCap = settings.getInt("impactsPerPlayer");
		RandomSource random = level.getRandom();
		for (ServerPlayer player : level.players()) {
			if (player.isSpectator() || random.nextDouble() >= starChance) {
				continue;
			}
			int launched = launchedBy(active, player.getUUID());
			if (launched < impactCap && state.falling.size() < MAX_FALLING && random.nextDouble() < impactChance
					&& launchMeteor(level, player, state, pickKind(settings, random))) {
				recordLaunch(active, player.getUUID(), launched + 1);
			} else if (state.streaks.size() < MAX_STREAKS) {
				state.streaks.add(Streak.near(player, level, random));
			}
		}
		if (settings.getBoolean("finale") && active.remainingTicks() <= FINALE_TICKS) {
			startFinale(level, state);
		}
		followSites(level, state, settings);
	}

	private void mineAtSite(ServerPlayer miner, BlockPos pos, ShowerState state) {
		Vec3 at = Vec3.atCenterOf(pos);
		for (Site site : state.sites) {
			if (site.center().distanceToSqr(at) > MINE_RANGE * MINE_RANGE) {
				continue;
			}
			int mined = site.mined.getOrDefault(miner.getUUID(), 0);
			if (mined < MINE_CAP) {
				site.mined.put(miner.getUUID(), mined + 1);
				EventManager.score(miner, ID, settings().getInt("minePoints"));
			}
			return;
		}
	}

	private static Kind pickKind(EventSettings settings, RandomSource random) {
		Kind kind = WeightedPicker.pick(KINDS, entry -> settings.getInt(entry.id() + "Weight"), random.nextDouble());
		return kind == null ? IRON : kind;
	}

	private static void startFinale(ServerLevel level, ShowerState state) {
		for (ServerPlayer player : level.players()) {
			if (player.isSpectator() || state.finaleFor.contains(player.getUUID()) || state.falling.size() >= MAX_FALLING) {
				continue;
			}
			if (launchMeteor(level, player, state, BOLIDE)) {
				state.finaleFor.add(player.getUUID());
				player.sendSystemMessage(Lang.component(player, "event.meteor_shower.finale").withStyle(BOLIDE.color()));
			}
		}
	}

	private void followSites(ServerLevel level, ShowerState state, EventSettings settings) {
		Iterator<Site> sites = state.sites.iterator();
		while (sites.hasNext()) {
			Site site = sites.next();
			site.seconds++;
			if (site.seconds > SITE_LIFE_SECONDS) {
				sites.remove();
			}
		}
		for (Site site : state.sites) {
			if (site.seconds <= SMOLDER_SECONDS && anyPlayerWithin(level, site.center(), SMOLDER_RANGE)) {
				Vec3 at = site.center();
				level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, true, false, at.x, at.y + 0.5, at.z, 2, 0.6, 0.2, 0.6, 0.01);
				level.sendParticles(ParticleTypes.FLAME, true, false, at.x, at.y + 0.3, at.z, 3, 0.8, 0.1, 0.8, 0.01);
			}
		}
		for (ServerPlayer player : level.players()) {
			if (player.isSpectator()) {
				continue;
			}
			Site nearest = null;
			double nearestDistance = Double.MAX_VALUE;
			for (Site site : state.sites) {
				if (site.visited.contains(player.getUUID())) {
					continue;
				}
				double distance = player.distanceToSqr(site.center());
				if (distance <= VISIT_RANGE * VISIT_RANGE) {
					visit(player, site, settings);
					continue;
				}
				if (distance < BEAM_RANGE * BEAM_RANGE && site.seconds % 2 == 0) {
					beam(level, player, site.center());
				}
				if (site.seconds >= HINT_DELAY_SECONDS && distance < HINT_RANGE * HINT_RANGE && distance < nearestDistance) {
					nearest = site;
					nearestDistance = distance;
				}
			}
			if (nearest != null) {
				hint(player, nearest, Math.sqrt(nearestDistance));
			}
		}
	}

	private static void beam(ServerLevel level, ServerPlayer player, Vec3 base) {
		for (int i = 0; i < BEAM_HEIGHT; i++) {
			level.sendParticles(player, ParticleTypes.END_ROD, true, true, base.x, base.y + i, base.z, 1, 0.0, 0.0, 0.0, 0.0);
		}
	}

	private static boolean anyPlayerWithin(ServerLevel level, Vec3 at, double range) {
		for (ServerPlayer player : level.players()) {
			if (player.distanceToSqr(at) < range * range) {
				return true;
			}
		}
		return false;
	}

	private static void visit(ServerPlayer player, Site site, EventSettings settings) {
		site.visited.add(player.getUUID());
		EventManager.score(player, ID, settings.getInt("visitPoints") * site.kind.pointsFactor());
		player.sendSystemMessage(Lang.component(player, "event.meteor_shower.visited", kindName(player, site.kind)).withStyle(site.kind.color()), true);
	}

	private static void hint(ServerPlayer player, Site site, double distance) {
		Vec3 toward = site.center().subtract(player.position());
		double yaw = Math.toRadians(player.getYRot());
		double ahead = toward.x * -Math.sin(yaw) + toward.z * Math.cos(yaw);
		double right = toward.x * -Math.cos(yaw) + toward.z * -Math.sin(yaw);
		int slot = Math.floorMod((int) Math.round(Math.toDegrees(Math.atan2(right, ahead)) / 45.0), 8);
		player.sendSystemMessage(Lang.component(player, "event.meteor_shower.hint", ARROWS[slot], kindName(player, site.kind), (int) distance)
				.withStyle(site.kind.color()), true);
	}

	private static String kindName(ServerPlayer player, Kind kind) {
		return Lang.text(Lang.language(player), "event.meteor_shower.type." + kind.id());
	}

	@Override
	public void fastTick(ServerLevel level, ActiveEvent active) {
		ShowerState state = active.state(ShowerState::new);
		Iterator<Streak> streaks = state.streaks.iterator();
		while (streaks.hasNext()) {
			Streak streak = streaks.next();
			streak.render(level);
			if (streak.advance()) {
				streaks.remove();
			}
		}

		Iterator<Meteor> meteors = state.falling.iterator();
		while (meteors.hasNext()) {
			Meteor meteor = meteors.next();
			FallingBlockEntity entity = meteor.entity;
			Kind kind = meteor.kind;
			if (entity.isRemoved()) {
				meteors.remove();
				if (entity.getRemovalReason() == Entity.RemovalReason.DISCARDED) {
					landedOnItsOwn(level, entity, kind);
					state.landed++;
				}
				continue;
			}
			Vec3 pos = entity.position();
			Vec3 tail = entity.getDeltaMovement().scale(-1.0);
			double spread = kind == BOLIDE ? 0.6 : 0.3;
			for (int i = 0; i < kind.trail(); i++) {
				Vec3 at = pos.add(tail.scale(i * 0.9));
				level.sendParticles(kind.flame(), true, false, at.x, at.y + 0.5, at.z, 3, spread, spread, spread, 0.01);
				level.sendParticles(kind.smoke(), true, false, at.x, at.y + 0.5, at.z, 1, spread, spread, spread, 0.01);
			}
			level.sendParticles(ParticleTypes.LAVA, true, false, pos.x, pos.y + 0.5, pos.z, kind == BOLIDE ? 5 : 2, spread, spread, spread, 0.0);
			if (entity.tickCount % 6 == 0) {
				level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.WEATHER, 5.0f, 0.5f);
			}

			Vec3 next = pos.add(entity.getDeltaMovement().add(0.0, -0.04, 0.0).scale(1.5));
			BlockHitResult hit = level.clip(new ClipContext(pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, entity));
			if (hit.getType() == HitResult.Type.BLOCK || entity.onGround() || entity.isInWater()) {
				BlockPos ground = hit.getType() == HitResult.Type.BLOCK ? hit.getBlockPos().immutable() : entity.blockPosition().below();
				entity.discard();
				meteors.remove();
				impact(level, ground, kind);
				state.landed++;
			}
		}
	}

	@Override
	public void end(ServerLevel level, ActiveEvent active) {
		ShowerState state = active.state(ShowerState::new);
		for (Meteor meteor : state.falling) {
			meteor.entity.discard();
		}
		state.falling.clear();
		state.streaks.clear();
		for (MagmaCube meteorite : level.getEntities(EntityTypeTest.forClass(MagmaCube.class),
				meteorite -> LivingMeteorite.is(meteorite) && !Creature.isSummoned(meteorite))) {
			level.sendParticles(ParticleTypes.LARGE_SMOKE, meteorite.getX(), meteorite.getY() + 1.0, meteorite.getZ(), 20, 0.4, 0.8, 0.4, 0.02);
			Creature.remove(meteorite);
		}
		state.meteorites.clear();
	}

	@Override
	public void registerHooks() {
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (!(entity instanceof FallingBlockEntity) || !entity.entityTags().contains(METEOR_TAG)) {
				return;
			}
			ActiveEvent active = EventManager.active(level);
			boolean tracked = active != null && active.event() == this && active.state(ShowerState::new).tracks(entity);
			if (!tracked) {
				DeferredDiscard.discard(entity);
			}
		});

		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (!(entity instanceof MagmaCube meteorite) || !LivingMeteorite.is(meteorite) || Creature.isSummoned(meteorite)) {
				return;
			}
			ActiveEvent active = EventManager.active(level);
			if (active != null && active.event() == this) {
				List<MagmaCube> meteorites = active.state(ShowerState::new).meteorites;
				if (!meteorites.contains(meteorite)) {
					meteorites.add(meteorite);
				}
			} else {
				DeferredDiscard.discard(meteorite);
				meteorite.getPassengers().forEach(DeferredDiscard::discard);
			}
		});

		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (!(entity instanceof MagmaCube meteorite) || !LivingMeteorite.is(meteorite) || !(meteorite.level() instanceof ServerLevel level)) {
				return;
			}
			ServerPlayer killer = source.getEntity() instanceof ServerPlayer player ? player
					: meteorite.getLastHurtByPlayer() instanceof ServerPlayer player ? player : null;
			if (killer != null) {
				LivingMeteorite.dropLoot(level, meteorite, killer, settings().getInt("fragmentsPerImpact") + 2, settings().getDouble("pickaxeChance"));
				if (!Creature.isSummoned(meteorite)) {
					EventManager.score(killer, ID, 5);
				}
			}
		});

		PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, blockEntity) -> {
			if (player instanceof ServerPlayer miner && world instanceof ServerLevel level && ORE_BLOCKS.contains(state.getBlock())) {
				ActiveEvent active = EventManager.active(level);
				if (active != null && active.event() == this) {
					mineAtSite(miner, pos, active.state(ShowerState::new));
				}
			}
			return true;
		});

		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseDamage, damageTaken, blocked) -> {
			if (damageTaken > 0 && source.getEntity() instanceof MagmaCube meteorite && LivingMeteorite.is(meteorite) && source.getDirectEntity() == meteorite) {
				entity.igniteForSeconds(4.0f);
			}
		});
	}

	private static boolean launchMeteor(ServerLevel level, ServerPlayer player, ShowerState state, Kind kind) {
		RandomSource random = level.getRandom();
		for (int attempt = 0; attempt < 4; attempt++) {
			double angle = random.nextDouble() * Math.PI * 2;
			double distance = Mth.nextDouble(random, MIN_IMPACT_DISTANCE, MAX_IMPACT_DISTANCE);
			int x = Mth.floor(player.getX() + Math.cos(angle) * distance);
			int z = Mth.floor(player.getZ() + Math.sin(angle) * distance);
			if (!level.isPositionEntityTicking(new BlockPos(x, player.getBlockY(), z))) {
				continue;
			}
			int surfaceY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
			BlockPos target = new BlockPos(x, surfaceY - 1, z);
			if (Protection.isSpawnProtected(level, target) || !level.getFluidState(target).isEmpty() || isNearPlayer(level, target)) {
				continue;
			}
			double heading = random.nextDouble() * Math.PI * 2;
			Vec3 velocity = new Vec3(Math.cos(heading) * 0.7, -0.6, Math.sin(heading) * 0.7);
			Vec3 drift = horizontalDrift(velocity, FALL_HEIGHT);
			BlockPos start = BlockPos.containing(x + 0.5 - drift.x, surfaceY + FALL_HEIGHT, z + 0.5 - drift.z);
			if (start.getY() >= level.getMaxY() || !level.isPositionEntityTicking(start) || !level.getBlockState(start).isAir()) {
				continue;
			}
			FallingBlockEntity meteor = FallingBlockEntity.fall(level, start, kind.body().defaultBlockState());
			meteor.setDeltaMovement(velocity);
			meteor.disableDrop();
			meteor.addTag(METEOR_TAG);
			state.falling.add(new Meteor(meteor, kind));
			level.playSound(null, start.getX(), start.getY(), start.getZ(), SoundEvents.BLAZE_SHOOT, SoundSource.WEATHER, 6.0f, 0.5f);
			return true;
		}
		return false;
	}

	private static Vec3 horizontalDrift(Vec3 velocity, double height) {
		double x = 0;
		double y = 0;
		double z = 0;
		Vec3 motion = velocity;
		for (int i = 0; i < 400 && y > -height; i++) {
			motion = motion.add(0.0, -0.04, 0.0);
			x += motion.x;
			y += motion.y;
			z += motion.z;
			motion = motion.scale(0.98);
		}
		return new Vec3(x, 0.0, z);
	}

	private static boolean isNearPlayer(ServerLevel level, BlockPos pos) {
		Vec3 center = Vec3.atCenterOf(pos);
		for (ServerPlayer player : level.players()) {
			if (player.distanceToSqr(center) < MIN_PLAYER_CLEARANCE * MIN_PLAYER_CLEARANCE) {
				return true;
			}
		}
		return false;
	}

	private void landedOnItsOwn(ServerLevel level, FallingBlockEntity entity, Kind kind) {
		BlockPos pos = entity.blockPosition();
		if (!level.isLoaded(pos)) {
			return;
		}
		if (level.getBlockState(pos).is(kind.body())) {
			level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		}
		impact(level, pos.below(), kind);
	}

	public void impact(ServerLevel level, BlockPos ground) {
		impact(level, ground, IRON);
	}

	public void impact(ServerLevel level, BlockPos ground, String kindId) {
		Kind chosen = IRON;
		for (Kind kind : KINDS) {
			if (kind.id().equals(kindId)) {
				chosen = kind;
			}
		}
		impact(level, ground, chosen);
	}

	private void impact(ServerLevel level, BlockPos ground, Kind kind) {
		Vec3 center = Vec3.atCenterOf(ground).add(0.0, 0.6, 0.0);
		level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, true, false, center.x, center.y, center.z, 1, 0.0, 0.0, 0.0, 0.0);
		level.sendParticles(ParticleTypes.LAVA, true, false, center.x, center.y, center.z, 20, 1.2, 0.6, 1.2, 0.0);
		level.sendParticles(ParticleTypes.LARGE_SMOKE, true, false, center.x, center.y, center.z, 30, 1.5, 1.0, 1.5, 0.02);
		level.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, 4.0f, 0.7f);
		level.playSound(null, center.x, center.y, center.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 6.0f, 1.3f);
		level.sendParticles(kind.flame(), true, false, center.x, center.y, center.z, 60, 1.0, 1.5, 1.0, 0.15);
		for (int i = 0; i < 24; i++) {
			double angle = i * Math.PI / 12;
			level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, true, false, center.x + Math.cos(angle) * 1.5, center.y, center.z + Math.sin(angle) * 1.5,
					0, Math.cos(angle), 0.05, Math.sin(angle), 0.35);
		}
		shockwave(level, center, kind);

		EventSettings settings = settings();
		boolean craters = ModConfig.get().blockDamage() && settings.getBoolean("craters");
		int removed = 0;
		if (craters && level.getFluidState(ground).isEmpty() && !Protection.isSpawnProtected(level, ground)) {
			double base = Math.clamp(settings.getDouble("craterRadius"), MIN_CRATER_RADIUS, MAX_CONFIG_CRATER_RADIUS);
			removed = carveCrater(level, ground, Math.min(base * kind.craterScale(), MAX_CRATER_RADIUS), settings.getDouble("oreChance"), kind);
		}
		if (removed == 0) {
			dropLoot(level, center, kind);
		}
		String language = Lang.languageNear(level, center, NOTIFY_DISTANCE);
		int fragments = settings.getInt("fragmentsPerImpact") * kind.fragmentFactor();
		if (fragments > 0) {
			Drops.spawn(level, center, EventItems.METEORITE_FRAGMENT.create(language, fragments));
		}
		if (kind == BOLIDE && level.getRandom().nextDouble() < settings.getDouble("bolideScrapChance")) {
			Drops.spawn(level, center, new ItemStack(Items.NETHERITE_SCRAP));
		}
		ActiveEvent active = EventManager.active(level);
		if (active != null && active.event() == this) {
			ShowerState state = active.state(ShowerState::new);
			state.sites.add(new Site(ground.immutable(), kind));
			while (state.sites.size() > MAX_SITES) {
				state.sites.remove(0);
			}
		}
		if (level.getDifficulty() != Difficulty.PEACEFUL && level.getRandom().nextDouble() < settings.getDouble("livingMeteoriteChance")) {
			raiseMeteorite(level, ground, language);
		}

		for (ServerPlayer player : level.players()) {
			if (player.distanceToSqr(center) < NOTIFY_DISTANCE * NOTIFY_DISTANCE) {
				player.sendSystemMessage(Lang.component(player, "event.meteor_shower.impact", kindName(player, kind)).withStyle(kind.color()), true);
			}
		}
	}

	private void raiseMeteorite(ServerLevel level, BlockPos ground, String language) {
		BlockPos spot = MobSpawning.spotInColumn(level, EntityTypes.MAGMA_CUBE, ground.getX(), ground.getZ(), ground.getY() + 2, ground.getY() - 4);
		if (spot == null) {
			return;
		}
		MagmaCube meteorite = LivingMeteorite.spawn(level, spot, language);
		if (meteorite == null) {
			return;
		}
		ActiveEvent active = EventManager.active(level);
		if (active != null && active.event() == this && !active.state(ShowerState::new).meteorites.contains(meteorite)) {
			active.state(ShowerState::new).meteorites.add(meteorite);
		}
		for (ServerPlayer player : level.players()) {
			if (player.distanceToSqr(meteorite) < NOTIFY_DISTANCE * NOTIFY_DISTANCE) {
				player.sendSystemMessage(Lang.component(player, "mob.living_meteorite.rises").withStyle(textColor()));
			}
		}
	}

	private static int carveCrater(ServerLevel level, BlockPos ground, double radius, double oreChance, Kind kind) {
		double r = Math.clamp(radius, MIN_CRATER_RADIUS, MAX_CRATER_RADIUS);
		int reach = Mth.ceil(r) + 1;
		double cx = ground.getX() + 0.5;
		double cy = ground.getY() + 0.5 + r * 0.35;
		double cz = ground.getZ() + 0.5;
		RandomSource random = level.getRandom();
		List<BlockPos> shell = new ArrayList<>();
		int removed = 0;
		int lowestCenterY = Integer.MAX_VALUE;
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int dx = -reach; dx <= reach; dx++) {
			for (int dy = -reach; dy <= reach; dy++) {
				for (int dz = -reach; dz <= reach; dz++) {
					pos.set(ground.getX() + dx, ground.getY() + dy, ground.getZ() + dz);
					double distance = Math.sqrt(Mth.square(pos.getX() + 0.5 - cx) + Mth.square(pos.getY() + 0.5 - cy) + Mth.square(pos.getZ() + 0.5 - cz));
					if (distance > r + 1.0 || !canChange(level, pos)) {
						continue;
					}
					BlockState state = level.getBlockState(pos);
					if (distance <= r) {
						if (isNaturalGround(state) || isLoosePlant(state)) {
							level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
							removed++;
							if (dx == 0 && dz == 0) {
								lowestCenterY = Math.min(lowestCenterY, pos.getY());
							}
						}
					} else if (pos.getY() + 0.5 < cy && isNaturalGround(state)) {
						shell.add(pos.immutable());
					}
				}
			}
		}
		if (removed == 0) {
			return 0;
		}
		BlockPos core = null;
		if (lowestCenterY != Integer.MAX_VALUE) {
			BlockPos below = new BlockPos(ground.getX(), lowestCenterY - 1, ground.getZ());
			if (canChange(level, below) && isNaturalGround(level.getBlockState(below))) {
				level.setBlock(below, kind.body().defaultBlockState(), Block.UPDATE_ALL);
				core = below;
			}
		}
		for (BlockPos wall : shell) {
			if (!wall.equals(core) && random.nextDouble() < oreChance) {
				level.setBlock(wall, pickOre(level.getBlockState(wall), random, kind), Block.UPDATE_ALL);
			}
		}
		return removed;
	}

	public static boolean canChange(ServerLevel level, BlockPos pos) {
		if (!level.isLoaded(pos)) {
			return false;
		}
		BlockState state = level.getBlockState(pos);
		return !state.hasBlockEntity() && state.getFluidState().isEmpty() && !Protection.isSpawnProtected(level, pos);
	}

	public static boolean isNaturalGround(BlockState state) {
		return state.is(BlockTags.SUBSTRATE_OVERWORLD)
				|| state.is(BlockTags.SAND)
				|| state.is(BlockTags.BASE_STONE_OVERWORLD)
				|| state.is(BlockTags.BASE_STONE_NETHER)
				|| state.is(BlockTags.NYLIUM)
				|| state.is(BlockTags.SNOW)
				|| state.is(Blocks.GRAVEL)
				|| state.is(Blocks.CLAY)
				|| state.is(Blocks.END_STONE);
	}

	private static boolean isLoosePlant(BlockState state) {
		return !state.isAir() && (state.is(BlockTags.REPLACEABLE) || state.is(BlockTags.SMALL_FLOWERS));
	}

	private static BlockState pickOre(BlockState replaced, RandomSource random, Kind kind) {
		List<Ore> table = replaced.is(BlockTags.BASE_STONE_NETHER) ? NETHER_ORES : kind.ores();
		Ore ore = WeightedPicker.pick(table, Ore::weight, random.nextDouble());
		boolean deep = replaced.is(BlockTags.DEEPSLATE_ORE_REPLACEABLES);
		return (deep ? ore.deepslate() : ore.stone()).defaultBlockState();
	}

	private static void shockwave(ServerLevel level, Vec3 center, Kind kind) {
		double radius = kind.shockRadius();
		AABB area = new AABB(center, center).inflate(radius);
		for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, area, entity -> entity.isAlive() && !entity.isSpectator())) {
			Vec3 away = entity.position().subtract(center).multiply(1.0, 0.0, 1.0);
			double distance = away.length();
			if (distance > radius) {
				continue;
			}
			double falloff = 1.0 - distance / radius;
			Vec3 direction = distance < 0.01 ? Vec3.ZERO : away.scale(1.0 / distance);
			double strength = falloff * SHOCK_PUSH;
			entity.setDeltaMovement(entity.getDeltaMovement().add(direction.x * strength, 0.2 + 0.3 * falloff, direction.z * strength));
			if (entity instanceof ServerPlayer player) {
				player.syncVelocity = true;
			}
		}
		for (int i = 0; i < 32; i++) {
			double angle = i * Math.PI / 16;
			level.sendParticles(ParticleTypes.CLOUD, true, false, center.x + Math.cos(angle) * 2.0, center.y, center.z + Math.sin(angle) * 2.0,
					0, Math.cos(angle), 0.02, Math.sin(angle), radius / 14.0);
		}
	}

	private static void dropLoot(ServerLevel level, Vec3 at, Kind kind) {
		RandomSource random = level.getRandom();
		int stacks = Mth.nextInt(random, 2, 3);
		for (int i = 0; i < stacks; i++) {
			Loot loot = WeightedPicker.pick(kind.loot(), Loot::weight, random.nextDouble());
			Drops.spawn(level, at, new ItemStack(loot.item(), Mth.nextInt(random, loot.min(), loot.max())));
		}
	}

	public static int launchedBy(ActiveEvent active, UUID id) {
		return active.data().getCompoundOrEmpty(LAUNCHED).getIntOr(id.toString(), 0);
	}

	private static void recordLaunch(ActiveEvent active, UUID id, int count) {
		CompoundTag launched = active.data().getCompoundOrEmpty(LAUNCHED);
		launched.putInt(id.toString(), count);
		active.data().put(LAUNCHED, launched);
	}

	public static int landedCount(ActiveEvent active) {
		return active.state(ShowerState::new).landed;
	}

	private static final class ShowerState {
		private final List<Meteor> falling = new ArrayList<>();
		private final List<Streak> streaks = new ArrayList<>();
		private final List<Site> sites = new ArrayList<>();
		private final List<MagmaCube> meteorites = new ArrayList<>();
		private int landed;
		private final Set<UUID> finaleFor = new HashSet<>();

		private boolean tracks(Entity entity) {
			for (Meteor meteor : falling) {
				if (meteor.entity == entity) {
					return true;
				}
			}
			return false;
		}
	}

	private record Meteor(FallingBlockEntity entity, Kind kind) {
	}

	private static final class Site {
		private final BlockPos pos;
		private final Kind kind;
		private final Set<UUID> visited = new HashSet<>();
		private final Map<UUID, Integer> mined = new HashMap<>();
		private int seconds;

		private Site(BlockPos pos, Kind kind) {
			this.pos = pos;
			this.kind = kind;
		}

		private Vec3 center() {
			return Vec3.atCenterOf(pos);
		}
	}

	private static final class Streak {
		private Vec3 pos;
		private final Vec3 step;
		private int ticksLeft;

		private Streak(Vec3 pos, Vec3 step, int ticksLeft) {
			this.pos = pos;
			this.step = step;
			this.ticksLeft = ticksLeft;
		}

		private static Streak near(ServerPlayer player, ServerLevel level, RandomSource random) {
			double yaw = Math.toRadians(player.getYRot());
			Vec3 forward = new Vec3(-Math.sin(yaw), 0.0, Math.cos(yaw));
			Vec3 side = new Vec3(forward.z, 0.0, -forward.x);
			double distance = Mth.nextDouble(random, 18, 30);
			double lateral = Mth.nextDouble(random, -10, 10);
			double y = Math.max(player.getY(), level.getSeaLevel()) + Mth.nextDouble(random, 18, 30);
			Vec3 start = player.position().add(forward.scale(distance)).add(side.scale(lateral));
			start = new Vec3(start.x, y, start.z);
			double speed = Mth.nextDouble(random, 1.6, 2.2) * (lateral >= 0.0 ? -1.0 : 1.0);
			Vec3 step = side.scale(speed).add(forward.scale(0.25)).add(0.0, -Mth.nextDouble(random, 0.15, 0.35), 0.0);
			level.playSound(null, start.x, start.y, start.z, SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.WEATHER, 1.5f, Mth.nextFloat(random, 1.5f, 2.0f));
			return new Streak(start, step, Mth.nextInt(random, 14, 24));
		}

		private void render(ServerLevel level) {
			int points = Math.max(3, (int) Math.ceil(step.length() / 0.35));
			for (int i = 0; i < points; i++) {
				Vec3 at = pos.add(step.scale(i / (double) points));
				level.sendParticles(ParticleTypes.END_ROD, true, false, at.x, at.y, at.z, 2, 0.08, 0.08, 0.08, 0.0);
				level.sendParticles(ParticleTypes.FLAME, true, false, at.x, at.y, at.z, 1, 0.12, 0.12, 0.12, 0.0);
			}
			level.sendParticles(ParticleTypes.FIREWORK, true, false, pos.x, pos.y, pos.z, 4, 0.15, 0.15, 0.15, 0.03);
		}

		private boolean advance() {
			pos = pos.add(step);
			return --ticksLeft <= 0;
		}
	}
}
