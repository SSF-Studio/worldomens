package dev.santiagosantofimio.worldomens.test;

import net.minecraft.commands.CommandSourceStack;

final class TestCommands {
	private static final int NOT_EXECUTED = -1;

	private TestCommands() {
	}

	static int execute(String command, CommandSourceStack source) {
		int[] outcome = {NOT_EXECUTED};
		source.getServer().getCommands().performPrefixedCommand(
				source.withCallback((success, result) -> outcome[0] = success ? result : NOT_EXECUTED), command);
		return outcome[0];
	}
}
