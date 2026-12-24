package dev.oery.legacyresources.client;

import dev.oery.legacyresources.client.convert.LegacyJarModels;
import dev.oery.legacyresources.client.convert.LegacyJarProblem;
import java.util.Locale;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.network.chat.Component;

/** Tells the player, once per session, that a legacy pack is missing out because of the 1.8.9 jar. */
final class LegacyJarWarning {
	/** Longer than the default, as there is an instruction to read. */
	private static final SystemToast.SystemToastId TOAST = new SystemToast.SystemToastId(15_000L);

	private LegacyJarWarning() {
	}

	static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(LegacyJarWarning::tick);
	}

	private static void tick(Minecraft client) {
		// Packs load behind the loading screen, which would hide the toast.
		if (client.gui.overlay() != null) return;
		LegacyJarProblem problem = LegacyJarModels.takeProblem();
		if (problem == null) return;
		String key = "legacy-resources.jar." + problem.name().toLowerCase(Locale.ROOT);
		SystemToast.add(client.gui.toastManager(), TOAST, Component.translatable(key + ".title"), Component.translatable(key + ".message"));
	}
}
