package net.zhcmd;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

final class Settings {

	private final Path path;

	boolean enabled = true;
	boolean feedback = false;

	private Settings(Path path) {
		this.path = path;
	}

	static Settings load() {
		Path path = FabricLoader.getInstance().getConfigDir().resolve("localized_commands.properties");
		Settings settings = new Settings(path);
		if (Files.exists(path)) {
			Properties properties = new Properties();
			try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
				properties.load(reader);
			} catch (IOException ignored) {

			}
			settings.enabled = !"false".equalsIgnoreCase(properties.getProperty("enabled", "true"));
			settings.feedback = !"false".equalsIgnoreCase(properties.getProperty("feedback", "false"));
		} else {
			settings.save();
		}
		return settings;
	}

	void save() {
		Properties properties = new Properties();
		properties.setProperty("enabled", Boolean.toString(enabled));
		properties.setProperty("feedback", Boolean.toString(feedback));
		try {
			Files.createDirectories(path.getParent());
			try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
				properties.store(writer, "Localized Commands (localized_commands)");
			}
		} catch (IOException ignored) {

		}
	}
}
