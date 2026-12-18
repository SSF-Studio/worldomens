package dev.santiagosantofimio.worldomens.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.santiagosantofimio.worldomens.WorldOmensMod;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;

public final class PlayerStatsData extends SavedData {
	public record Stats(int events, int points, int seals, int bosses, Set<String> experiencedEvents) {
		public static final Stats NONE = new Stats(0, 0, 0, 0, Set.of());
		public static final Codec<Stats> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				Codec.INT.optionalFieldOf("events", 0).forGetter(Stats::events),
				Codec.INT.optionalFieldOf("points", 0).forGetter(Stats::points),
				Codec.INT.optionalFieldOf("seals", 0).forGetter(Stats::seals),
				Codec.INT.optionalFieldOf("bosses", 0).forGetter(Stats::bosses),
				Codec.STRING.listOf().xmap(Set::copyOf, value -> value.stream().sorted().toList())
						.optionalFieldOf("experiencedEvents", Set.of()).forGetter(Stats::experiencedEvents)
		).apply(instance, Stats::new));

		public Stats plus(int events, int points, int seals, int bosses) {
			return new Stats(this.events + events, this.points + points, this.seals + seals, this.bosses + bosses, experiencedEvents);
		}

		public Stats experienced(String eventId) {
			Set<String> updated = new java.util.HashSet<>(experiencedEvents);
			updated.add(eventId);
			return new Stats(events, points, seals, bosses, Set.copyOf(updated));
		}
	}

	private static final Codec<PlayerStatsData> CODEC = Codec.unboundedMap(Codec.STRING, Stats.CODEC)
			.xmap(PlayerStatsData::new, data -> data.stats);

	private static final SavedData.Factory<PlayerStatsData> FACTORY = new SavedData.Factory<>(
			PlayerStatsData::new, PlayerStatsData::load, DataFixTypes.SAVED_DATA_COMMAND_STORAGE);

	private final Map<String, Stats> stats;

	private PlayerStatsData() {
		this(Map.of());
	}

	private PlayerStatsData(Map<String, Stats> stats) {
		this.stats = new HashMap<>(stats);
	}

	public static PlayerStatsData get(MinecraftServer server) {
		return server.overworld().getDataStorage().computeIfAbsent(FACTORY, WorldOmensMod.MOD_ID + "_stats");
	}

	public Stats stats(UUID player) {
		return stats.getOrDefault(player.toString(), Stats.NONE);
	}

	public void add(UUID player, int events, int points, int seals, int bosses) {
		stats.merge(player.toString(), Stats.NONE.plus(events, points, seals, bosses), (old, added) -> old.plus(added.events(), added.points(), added.seals(), added.bosses()));
		setDirty();
	}

	public void recordEvent(UUID player, String eventId) {
		String key = player.toString();
		Stats current = stats.getOrDefault(key, Stats.NONE);
		if (current.experiencedEvents().contains(eventId)) {
			return;
		}
		stats.put(key, current.experienced(eventId));
		setDirty();
	}

	private static PlayerStatsData load(CompoundTag tag, HolderLookup.Provider registries) {
		return CODEC.parse(registries.createSerializationContext(NbtOps.INSTANCE), tag)
				.resultOrPartial(WorldOmensMod.LOGGER::error)
				.orElseGet(PlayerStatsData::new);
	}

	@Override
	public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
		CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), this)
				.resultOrPartial(WorldOmensMod.LOGGER::error)
				.ifPresent(encoded -> tag.merge((CompoundTag) encoded));
		return tag;
	}
}
