package dev.oery.legacyresources.client.convert;

import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;

/** 1.8.9's horse, donkey and mule model, run from the player's own jar, see {@link LegacyJarRig}. */
public final class LegacyJarHorse {
	/** What 1.8.9 returns for a newborn; current foals likewise keep one size until they grow up. */
	private static final float FOAL_SIZE = 0.5f;

	/** The values the original code reads from its entity. */
	public record Pose(
		float walkPosition, float walkSpeed, float age, float headYaw, float headPitch,
		float eating, float rearing, float mouth, boolean swishingTail,
		boolean foal, boolean longEared, boolean saddled, boolean ridden, boolean chested
	) {
	}

	private final LegacyJarRig rig;
	private final Object rider;

	private LegacyJarHorse(LegacyJar jar) throws ReflectiveOperationException {
		rig = new LegacyJarRig(jar, LegacyJar.HORSE, LegacyJar.HORSE_ENTITY, Map.of());
		rider = jar.create(LegacyJar.ENTITY);
	}

	/** Whether the classic horse can be built; when it cannot, its textures are withheld too. */
	public static boolean available() {
		return LegacyJarModels.works("horse", jar ->
			new LegacyJarHorse(jar).pose(new Pose(0, 0, 0, 0, 0, 0, 0, 0, false, true, true, true, true, true)));
	}

	/** A model with its own state. Only call when {@link #available()}. */
	public static LegacyJarHorse create() {
		return LegacyJarModels.require("horse", LegacyJarHorse::new);
	}

	public ModelPart root() {
		return rig.root();
	}

	public void pose(Pose pose) {
		// Previous and current angles are equal because the render state is already interpolated.
		rig.set("aI", 0.0f);
		rig.set("aJ", 0.0f);
		rig.set("aK", pose.headYaw);
		rig.set("aL", pose.headYaw);
		rig.set("z", pose.headPitch);
		rig.set("B", pose.headPitch);
		rig.set("W", (int) Math.floor(pose.age));
		rig.set("bm", pose.swishingTail ? 1 : 0);
		rig.set("l", pose.ridden ? rider : null);
		rig.set("cl", pose.longEared ? 1 : 0);
		rig.set("cn", !pose.foal);
		rig.set("cu", pose.foal ? FOAL_SIZE : 1.0f);
		rig.set("cw", pose.chested);
		rig.set("cG", pose.saddled);
		rig.set("p", pose.eating);
		rig.set("q", pose.rearing);
		rig.set("r", pose.mouth);
		// The original adds the partial tick to a whole tick count.
		float partialTick = pose.age - (float) Math.floor(pose.age);
		rig.pose(pose.foal, pose.walkPosition, pose.walkSpeed, partialTick, pose.age, pose.headYaw, pose.headPitch);
	}
}
