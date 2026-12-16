package net.zhcmd.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public class CommandTreeDumpTest implements FabricClientGameTest {

	private static final Logger LOGGER = LoggerFactory.getLogger("zhcmd-dump");

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext sp = context.worldBuilder().create()) {
			sp.getServer().runOnServer(server ->
					server.getPlayerList().getPlayers().forEach(player ->
							server.getPlayerList().op(player.nameAndId())));
			context.waitTicks(40);
			sp.getConnection().waitForChunksRender();

			String report = context.computeOnClient(client -> {
				net.minecraft.commands.SuggestionBox box = client.getConnection().commandSuggestions();
				return new com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(box.dumpReport());
			});

			Path target = Path.of("command-tree.json").toAbsolutePath();
			try {
				Files.writeString(target, report, StandardCharsets.UTF_8);
			} catch (java.io.IOException e) {
				throw new IllegalStateException(e);
			}
			LOGGER.info("[zhcmd-dump] wrote {} chars to {}", report.length(), target);
		}
	}
}
