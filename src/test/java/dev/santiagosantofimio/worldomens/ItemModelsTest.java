package dev.santiagosantofimio.worldomens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class ItemModelsTest {
	private static final Path ITEM_DEFINITIONS = Path.of("src/main/resources/assets/minecraft/items");

	@Test
	void everyModelUsedByAnItemDefinitionExists() throws IOException {
		List<Path> definitions;
		try (Stream<Path> files = Files.list(ITEM_DEFINITIONS)) {
			definitions = files.filter(file -> file.toString().endsWith(".json")).sorted().toList();
		}
		assertFalse(definitions.isEmpty());
		Set<String> missing = new TreeSet<>();
		for (Path definition : definitions) {
			collectMissing(definition.getFileName().toString(), JsonParser.parseString(Files.readString(definition)), missing);
		}
		assertEquals(Set.of(), missing);
	}

	private static void collectMissing(String definition, JsonElement element, Set<String> missing) {
		if (element.isJsonArray()) {
			element.getAsJsonArray().forEach(child -> collectMissing(definition, child, missing));
		} else if (element.isJsonObject()) {
			element.getAsJsonObject().entrySet().forEach(entry -> {
				JsonElement value = entry.getValue();
				if (entry.getKey().equals("model") && value.isJsonPrimitive()) {
					String[] id = value.getAsString().split(":", 2);
					String resource = "/assets/" + id[0] + "/models/" + id[1] + ".json";
					if (ItemModelsTest.class.getResource(resource) == null) {
						missing.add(definition + " -> " + value.getAsString());
					}
				} else {
					collectMissing(definition, value, missing);
				}
			});
		}
	}
}
