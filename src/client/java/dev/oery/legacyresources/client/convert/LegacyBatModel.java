package dev.oery.legacyresources.client.convert;

import java.util.Map;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.state.BatRenderState;

/** 1.8.9's bat, run from the player's own jar, see {@link LegacyJarRig}. */
public final class LegacyBatModel extends EntityModel<BatRenderState> {
	private final LegacyJarRig rig;

	private LegacyBatModel(LegacyJarRig rig) {
		super(rig.root());
		this.rig = rig;
	}

	private static LegacyBatModel read(LegacyJar jar) throws ReflectiveOperationException {
		return new LegacyBatModel(new LegacyJarRig(jar, LegacyJar.BAT, LegacyJar.BAT_ENTITY, Map.of()));
	}

	/** Whether the classic bat can be built; when it cannot, its texture is withheld too. */
	public static boolean available() {
		return LegacyJarModels.works("bat", jar -> read(jar).setupAnim(new BatRenderState()));
	}

	/** Only call when {@link #available()}. */
	public static LegacyBatModel create() {
		return LegacyJarModels.require("bat", LegacyBatModel::read);
	}

	@Override
	public void setupAnim(BatRenderState state) {
		rig.set("n", state.isResting);
		rig.pose(false, state.walkAnimationPos, state.walkAnimationSpeed, 0, state.ageInTicks, state.yRot, state.xRot);
	}
}
