package dev.oery.legacyresources.client.convert;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.jspecify.annotations.Nullable;

/** Finds the player's own Minecraft 1.8.9 client jar. Nothing from it ships with the mod. */
final class LegacyClientJar {
	/** Explicit location, for launchers the search below does not know. Nothing else is tried when set. */
	static final String PROPERTY = "legacyresources.legacyJar";

	private static final Path VERSION_JAR = Path.of("versions", "1.8.9", "1.8.9.jar");

	private LegacyClientJar() {
	}

	/** The first candidate that exists, or {@code null} when none does. */
	static @Nullable Path locate() {
		for (Path candidate : candidates()) {
			if (Files.isRegularFile(candidate)) return candidate;
		}
		return null;
	}

	/** Where the jar is looked for, in order. */
	static List<Path> candidates() {
		String override = System.getProperty(PROPERTY);
		if (override != null) return List.of(Path.of(override));
		List<Path> candidates = new ArrayList<>();
		candidates.add(officialLauncherDirectory().resolve(VERSION_JAR));
		// Launchers start the game inside its game directory. Prism and MultiMC keep that at
		// <root>/instances/<name>/minecraft and share client jars between instances in <root>/libraries.
		Path game = Path.of("").toAbsolutePath();
		candidates.add(game.resolve(VERSION_JAR));
		Path instance = game.getParent();
		Path instances = instance == null ? null : instance.getParent();
		if (instances != null && instances.getParent() != null) {
			candidates.add(instances.getParent().resolve(
				Path.of("libraries", "com", "mojang", "minecraft", "1.8.9", "minecraft-1.8.9-client.jar")
			));
		}
		return candidates;
	}

	/** The official launcher's default folder. A folder chosen in the launcher is the game directory instead. */
	private static Path officialLauncherDirectory() {
		String system = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
		Path home = Path.of(System.getProperty("user.home"));
		if (system.startsWith("windows")) {
			String appData = System.getenv("APPDATA");
			return (appData == null ? home.resolve(Path.of("AppData", "Roaming")) : Path.of(appData)).resolve(".minecraft");
		}
		if (system.startsWith("mac")) return home.resolve(Path.of("Library", "Application Support", "minecraft"));
		return home.resolve(".minecraft");
	}
}
