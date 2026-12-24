package dev.oery.legacyresources.client.convert;

/** Why an active legacy pack has to do without the player's Minecraft 1.8.9 jar. */
public enum LegacyJarProblem {
	/** No jar in any of the places searched. */
	MISSING,
	/** A jar was found, but it is not the official file or cannot be read. */
	UNUSABLE
}
