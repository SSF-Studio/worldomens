package dev.santiagosantofimio.worldomens.command;

import dev.santiagosantofimio.worldomens.data.PlayerStatsData;
import dev.santiagosantofimio.worldomens.event.EventRegistry;
import dev.santiagosantofimio.worldomens.event.WorldEvent;
import dev.santiagosantofimio.worldomens.i18n.Lang;
import dev.santiagosantofimio.worldomens.item.EventItems;
import dev.santiagosantofimio.worldomens.util.Advancements;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class OmenAlmanac {
	private static final int LINE_WIDTH = 18;
	private static final int LINES_PER_PAGE = 11;
	private static final List<Entry> BOSSES = List.of(
			new Entry("defeat_blood_moon_lord", "blood_moon"),
			new Entry("calm_the_storm", "thunderstorm"),
			new Entry("defeat_horde_warlord", "horde"),
			new Entry("defeat_spectral_captain", "treasure_hunt"),
			new Entry("defeat_magma_colossus", "eruption"),
			new Entry("defeat_void_stalker", "void_storm"),
			new Entry("defeat_eclipse_wraith", "eclipse"),
			new Entry("defeat_frost_yeti", "blizzard"),
			new Entry("defeat_piglin_warchief", "piglin_warband"),
			new Entry("defeat_tidecaller", "drowned_tide"),
			new Entry("defeat_gravedigger", "village_siege"),
			new Entry("defeat_burrower", "deep_tremor"),
			new Entry("defeat_sand_pharaoh", "sandstorm"),
			new Entry("defeat_bog_hag", "bog_haunt"),
			new Entry("defeat_soul_warden", "soul_tempest"));
	private static final Map<String, String> RELIC_EVENTS = Map.ofEntries(
			Map.entry("meteorite_fragment", "meteor_shower"),
			Map.entry("lucky_nugget", "gold_rush"),
			Map.entry("blood_scythe", "blood_moon"),
			Map.entry("bottled_lightning", "thunderstorm"),
			Map.entry("starfall_pickaxe", "meteor_shower"),
			Map.entry("golden_seed", "blessed_harvest"),
			Map.entry("warlord_axe", "horde"),
			Map.entry("captains_cutlass", "treasure_hunt"),
			Map.entry("magma_heart", "eruption"),
			Map.entry("colossus_hammer", "eruption"),
			Map.entry("unstable_pearl", "void_storm"),
			Map.entry("eclipse_shard", "eclipse"),
			Map.entry("frostfang", "blizzard"),
			Map.entry("warchiefs_cleaver", "piglin_warband"),
			Map.entry("tidecallers_conch", "drowned_tide"),
			Map.entry("gravediggers_shovel", "village_siege"),
			Map.entry("burrowers_pick", "deep_tremor"),
			Map.entry("pharaohs_scepter", "sandstorm"),
			Map.entry("hag_ladle", "bog_haunt"),
			Map.entry("warden_lantern", "soul_tempest"),
			Map.entry("tide_staff", "drowned_tide"),
			Map.entry("void_blade", "void_storm"),
			Map.entry("harvest_wand", "blessed_harvest"),
			Map.entry("nomad_lantern", "merchant_caravan"));

	private OmenAlmanac() {
	}

	public static ItemStack create(ServerPlayer player) {
		String language = Lang.language(player);
		List<Component> pages = new ArrayList<>();
		Set<String> experienced = PlayerStatsData.get(player.level.getServer()).stats(player.getUUID()).experiencedEvents();
		List<WorldEvent> events = List.copyOf(EventRegistry.all());
		int eventCount = (int) events.stream().filter(event -> experienced.contains(event.id())).count();
		for (WorldEvent event : events) {
			boolean known = experienced.contains(event.id());
			String name = known ? Lang.text(language, "event." + event.id() + ".name") : "???";
			String clue = known ? null : Lang.text(language, "command.help." + event.id() + ".conditions");
			addPages(pages, language, "almanac.events", eventCount, events.size(), name, clue);
		}

		int bossCount = (int) BOSSES.stream().filter(entry -> Advancements.has(player, entry.advancementId())).count();
		for (Entry entry : BOSSES) {
			boolean known = Advancements.has(player, entry.advancementId());
			String name = known ? Lang.text(language, "advancements.worldomens." + entry.advancementId() + ".title") : "???";
			String clue = known ? null : Lang.text(language, "command.help." + entry.eventId() + ".conditions");
			addPages(pages, language, "almanac.bosses", bossCount, BOSSES.size(), name, clue);
		}

		List<Entry> relics = EventItems.all().stream()
				.filter(item -> RELIC_EVENTS.containsKey(item.id()))
				.map(item -> new Entry(item.id(), RELIC_EVENTS.get(item.id())))
				.toList();
		int relicCount = (int) relics.stream().filter(entry -> Advancements.has(player, entry.advancementId())).count();
		for (Entry entry : relics) {
			boolean known = Advancements.has(player, entry.advancementId());
			String name = known ? Lang.text(language, "advancements.worldomens." + entry.advancementId() + ".title") : "???";
			String clue = known ? null : Lang.text(language, "command.help." + entry.eventId() + ".conditions");
			addPages(pages, language, "almanac.relics", relicCount, relics.size(), name, clue);
		}

		ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
		CompoundTag tag = book.getOrCreateTag();
		tag.putString("title", Lang.text(language, "almanac.title"));
		tag.putString("author", "World Omens");
		tag.putBoolean("resolved", true);
		ListTag serializedPages = new ListTag();
		for (Component page : pages) {
			serializedPages.add(StringTag.valueOf(Component.Serializer.toJson(page)));
		}
		tag.put("pages", serializedPages);
		return book;
	}

	private static void addPages(List<Component> pages, String language, String sectionKey, int count, int total,
			String name, String clue) {
		List<String> heading = wrapped(Lang.text(language, sectionKey));
		heading.add(Lang.text(language, "almanac.count", count, total));
		heading.add("");
		List<String> body = wrapped(name);
		if (clue != null) {
			body.add("");
			body.addAll(wrapped(clue));
		}
		int available = LINES_PER_PAGE - heading.size();
		for (int offset = 0; offset < body.size(); offset += available) {
			List<String> lines = new ArrayList<>(heading);
			lines.addAll(body.subList(offset, Math.min(offset + available, body.size())));
			pages.add(new TextComponent(String.join("\n", lines)));
		}
	}

	private static List<String> wrapped(String text) {
		List<String> lines = new ArrayList<>();
		StringBuilder current = new StringBuilder();
		for (String word : text.split("\\s+")) {
			if (current.length() > 0 && current.length() + word.length() + 1 > LINE_WIDTH) {
				lines.add(current.toString());
				current.setLength(0);
			}
			if (current.length() > 0) {
				current.append(' ');
			}
			current.append(word);
		}
		if (current.length() > 0) {
			lines.add(current.toString());
		}
		return lines;
	}

	private record Entry(String advancementId, String eventId) {
	}
}
