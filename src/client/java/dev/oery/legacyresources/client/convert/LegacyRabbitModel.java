package dev.oery.legacyresources.client.convert;

import java.util.Map;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.state.RabbitRenderState;

/** 1.8.9's rabbit, run from the player's own jar, see {@link LegacyJarRig}. */
public final class LegacyRabbitModel extends EntityModel<RabbitRenderState> {
	private final LegacyJarRig rig;

	private LegacyRabbitModel(LegacyJarRig rig) {
		super(rig.root());
		this.rig = rig;
	}

	private static LegacyRabbitModel read(LegacyJar jar) throws ReflectiveOperationException {
		return new LegacyRabbitModel(new LegacyJarRig(jar, LegacyJar.RABBIT, LegacyJar.RABBIT_ENTITY, Map.of()));
	}

	/** Whether the classic rabbit can be built; when it cannot, its textures are withheld too. */
	public static boolean available() {
		return LegacyJarModels.works("rabbit", jar -> read(jar).setupAnim(new RabbitRenderState()));
	}

	/** Only call when {@link #available()}. */
	public static LegacyRabbitModel create() {
		return LegacyJarModels.require("rabbit", LegacyRabbitModel::read);
	}

	@Override
	public void setupAnim(RabbitRenderState state) {
		rig.set("p", state.jumpCompletion);
		rig.pose(state.isBaby, state.walkAnimationPos, state.walkAnimationSpeed, 0, state.ageInTicks, state.yRot, state.xRot);
	}
}
