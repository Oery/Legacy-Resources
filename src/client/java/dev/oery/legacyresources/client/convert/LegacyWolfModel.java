package dev.oery.legacyresources.client.convert;

import java.util.Map;
import java.util.function.DoubleUnaryOperator;
import net.minecraft.client.model.animal.wolf.AdultWolfModel;
import net.minecraft.client.renderer.entity.state.WolfRenderState;

/**
 * 1.8.9's wolf and puppy, run from the player's own jar, see {@link LegacyJarRig}. The parts carry the
 * names {@link AdultWolfModel} looks up only so that the current collar and armour layers accept it.
 */
public final class LegacyWolfModel extends AdultWolfModel {
	private final LegacyJarRig rig;

	private LegacyWolfModel(LegacyJarRig rig) {
		super(rig.root());
		this.rig = rig;
	}

	private static LegacyWolfModel read(LegacyJar jar) throws ReflectiveOperationException {
		return new LegacyWolfModel(new LegacyJarRig(jar, LegacyJar.WOLF, LegacyJar.WOLF_ENTITY, Map.of(
			"a", "head/real_head", "b", "body/part", "h", "upper_body/part", "g", "tail/real_tail",
			"c", "right_hind_leg/part", "d", "left_hind_leg/part", "e", "right_front_leg/part", "f", "left_front_leg/part"
		)));
	}

	public static boolean available() {
		return LegacyJarModels.works("wolf", jar -> read(jar).setupAnim(new WolfRenderState()));
	}

	/** Only call when {@link #available()}. */
	public static LegacyWolfModel create() {
		return LegacyJarModels.require("wolf", LegacyWolfModel::read);
	}

	@Override
	public void setupAnim(WolfRenderState state) {
		rig.set("cv", state.isAngry);
		rig.set("cn", state.isSitting);
		rig.set("q", state.headRollAngle);
		rig.set("i", (DoubleUnaryOperator) offset -> state.getBodyRollAngle((float) offset));
		rig.pose(state.isBaby, state.walkAnimationPos, state.walkAnimationSpeed, 0, state.tailAngle, state.yRot, state.xRot);
	}
}
