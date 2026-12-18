package dev.santiagosantofimio.worldomens.data;

import dev.santiagosantofimio.worldomens.WorldOmensMod;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

public final class PlayerStatsData extends SavedData {
	public record Stats(int events, int points, int seals, int bosses, Set<String> experiencedEvents) {
		public static final Stats NONE = new Stats(0, 0, 0, 0, Set.of());

		public Stats plus(int events, int points, int seals, int bosses) {
			return new Stats(this.events + events, this.points + points, this.seals + seals, this.bosses + bosses, experiencedEvents);
		}
		public Stats experienced(String eventId) {
			Set<String> updated = new HashSet<>(experiencedEvents);
			updated.add(eventId);
			return new Stats(events, points, seals, bosses, Set.copyOf(updated));
		}
	}

	private static final String FILE = WorldOmensMod.MOD_ID + "_stats";

	private final Map<String, Stats> stats = new HashMap<>();

	private PlayerStatsData() {
	}

	public static PlayerStatsData get(MinecraftServer server) {
		return server.overworld().getDataStorage().computeIfAbsent(PlayerStatsData::load, PlayerStatsData::new, FILE);
	}

	private static PlayerStatsData load(CompoundTag tag) {
		PlayerStatsData data = new PlayerStatsData();
		CompoundTag all = tag.getCompound("stats");
		for (String key : all.getAllKeys()) {
			CompoundTag player = all.getCompound(key);
			Set<String> experienced = new HashSet<>();
			ListTag savedEvents = player.getList("experiencedEvents", 8);
			for (int index = 0; index < savedEvents.size(); index++) {
				experienced.add(savedEvents.getString(index));
			}
			data.stats.put(key, new Stats(player.getInt("events"), player.getInt("points"), player.getInt("seals"), player.getInt("bosses"), Set.copyOf(experienced)));
		}
		return data;
	}

	@Override
	public CompoundTag save(CompoundTag tag) {
		CompoundTag all = new CompoundTag();
		for (Map.Entry<String, Stats> entry : stats.entrySet()) {
			CompoundTag player = new CompoundTag();
			player.putInt("events", entry.getValue().events());
			player.putInt("points", entry.getValue().points());
			player.putInt("seals", entry.getValue().seals());
			player.putInt("bosses", entry.getValue().bosses());
			ListTag experienced = new ListTag();
			entry.getValue().experiencedEvents().stream().sorted().forEach(eventId -> experienced.add(StringTag.valueOf(eventId)));
			player.put("experiencedEvents", experienced);
			all.put(entry.getKey(), player);
		}
		tag.put("stats", all);
		return tag;
	}

	public Stats stats(UUID player) {
		return stats.getOrDefault(player.toString(), Stats.NONE);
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

	public void add(UUID player, int events, int points, int seals, int bosses) {
		stats.merge(player.toString(), Stats.NONE.plus(events, points, seals, bosses), (old, added) -> old.plus(added.events(), added.points(), added.seals(), added.bosses()));
		setDirty();
	}
}
