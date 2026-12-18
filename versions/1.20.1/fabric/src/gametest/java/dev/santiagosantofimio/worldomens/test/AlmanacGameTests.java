package dev.santiagosantofimio.worldomens.test;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import dev.santiagosantofimio.worldomens.data.PlayerStatsData;
import dev.santiagosantofimio.worldomens.event.EventManager;
import dev.santiagosantofimio.worldomens.event.EventRegistry;
import dev.santiagosantofimio.worldomens.event.impl.GoldRushEvent;
import dev.santiagosantofimio.worldomens.util.Advancements;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundClientInformationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.ChatVisiblity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

public final class AlmanacGameTests implements FabricGameTest {
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "almanac", timeoutTicks = 100)
	public void almanacShowsExperiencedEventDefeatedBossAndUnknownEntries(GameTestHelper helper) throws Exception {
		ServerLevel level = helper.getLevel();
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
		player.teleportTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
		helper.assertTrue(EventManager.start(level, EventRegistry.get(GoldRushEvent.ID)), "gold rush did not start");
		EventManager.stop(level);
		Advancements.award(player, "defeat_blood_moon_lord");
		var commands = level.getServer().getCommands().getDispatcher();
		Checks.equal(helper, commands.execute("worldomens almanac", player.createCommandSourceStack()), 1, "almanac command");
		Checks.equal(helper, commands.execute("omens almanaque", player.createCommandSourceStack()), 1, "almanaque alias");
		Checks.equal(helper, commands.execute("eventos almanac", player.createCommandSourceStack()), 1, "eventos alias");
		ItemStack book = player.getInventory().getItem(0);
		helper.assertTrue(book.is(Items.WRITTEN_BOOK), "missing written book");
		List<String> bookPages = pages(book);
		for (String page : bookPages) {
			String[] lines = page.split("\\n", -1);
			helper.assertTrue(lines.length <= 11, "book page is too tall");
			for (String line : lines) {
				helper.assertTrue(line.length() <= 18, "book line is too wide: " + line);
			}
		}
		String text = String.join("\n", bookPages).replaceAll("\\s+", " ");
		helper.assertTrue(text.contains("Gold Rush"), "experienced event missing");
		helper.assertTrue(text.contains("Lord of Nothing"), "defeated boss missing");
		helper.assertTrue(text.contains("???"), "unknown entry revealed");
		helper.assertTrue(text.contains("Overworld at night;"), "unknown event has no condition clue");
		helper.assertTrue(text.contains("1 of " + EventRegistry.all().size()), "event count missing");
		helper.assertTrue(text.contains("1 of 13"), "boss count missing");
		helper.assertTrue(text.contains("0 of 18"), "relic count missing");
		helper.assertTrue(PlayerStatsData.get(level.getServer()).stats(player.getUUID()).experiencedEvents().contains(GoldRushEvent.ID),
				"ended event was not recorded");
		level.getServer().getPlayerList().remove(player);
		helper.succeed();
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "almanac_codec", timeoutTicks = 100)
	public void experiencedEventIdsSurviveCodecAndOldDataLoads(GameTestHelper helper) {
		PlayerStatsData.Stats original = new PlayerStatsData.Stats(2, 7, 1, 0, Set.of("gold_rush", "blood_moon"));
		var encoded = PlayerStatsData.Stats.CODEC.encodeStart(JsonOps.INSTANCE, original).result().orElseThrow();
		var decoded = PlayerStatsData.Stats.CODEC.parse(JsonOps.INSTANCE, encoded).result().orElseThrow();
		helper.assertTrue(decoded.experiencedEvents().equals(original.experiencedEvents()), "event ids lost in codec");
		Checks.equal(helper, decoded.points(), 7, "points changed in codec");
		var old = PlayerStatsData.Stats.CODEC.parse(JsonOps.INSTANCE,
				JsonParser.parseString("{\"events\":2,\"points\":7,\"seals\":1,\"bosses\":0}"))
				.result().orElseThrow();
		helper.assertTrue(old.experiencedEvents().equals(Set.of()), "old data did not get empty set");
		Checks.equal(helper, old.events(), 2, "old event count changed");
		helper.succeed();
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "almanac_drop", timeoutTicks = 100)
	public void spanishAlmanacDropsWhenInventoryIsFull(GameTestHelper helper) throws Exception {
		ServerLevel level = helper.getLevel();
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
		player.teleportTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
		player.updateOptions(new ServerboundClientInformationPacket("es_es", 8, ChatVisiblity.FULL, true, 0x7F,
				HumanoidArm.RIGHT, false, true));
		player.setGameMode(GameType.SURVIVAL);
		for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
			player.getInventory().setItem(slot, new ItemStack(Items.DIRT, 64));
		}
		int result = level.getServer().getCommands().getDispatcher()
				.execute("eventos almanaque", player.createCommandSourceStack());
		Checks.equal(helper, result, 1, "Spanish almanac command");
		helper.runAfterDelay(1, () -> {
			List<ItemEntity> books = level.getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(2.0))
					.stream().filter(item -> item.getItem().is(Items.WRITTEN_BOOK)).toList();
			Checks.equal(helper, books.size(), 1, "book dropped at player's feet");
			ItemStack book = books.get(0).getItem();
			helper.assertTrue(book.getTag().getString("title").equals("Almanaque de presagios"), "wrong Spanish title");
			helper.assertTrue(pages(book).get(0).contains("Eventos vividos"), "wrong Spanish section");
			level.getServer().getPlayerList().remove(player);
			helper.succeed();
		});
	}

	private static List<String> pages(ItemStack book) {
		ListTag stored = book.getTag().getList("pages", 8);
		List<String> result = new ArrayList<>();
		for (int index = 0; index < stored.size(); index++) {
			result.add(Component.Serializer.fromJson(stored.getString(index)).getString());
		}
		return result;
	}
}
