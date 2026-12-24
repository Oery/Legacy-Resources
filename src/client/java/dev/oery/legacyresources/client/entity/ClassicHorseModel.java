package dev.oery.legacyresources.client.entity;

import dev.oery.legacyresources.client.convert.LegacyJarHorse;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.state.DonkeyRenderState;
import net.minecraft.client.renderer.entity.state.EquineRenderState;

/** Feeds the current render state to 1.8.9's own horse model, see {@link LegacyJarHorse}. */
public final class ClassicHorseModel extends EntityModel<EquineRenderState> {
	private final LegacyJarHorse horse;
	private final boolean mule;
	private final boolean accessories;

	/** Requires {@link LegacyJarHorse#available()}. */
	public ClassicHorseModel(boolean mule, boolean accessories) {
		this(LegacyJarHorse.create(), mule, accessories);
	}

	private ClassicHorseModel(LegacyJarHorse horse, boolean mule, boolean accessories) {
		super(horse.root());
		this.horse = horse;
		this.mule = mule;
		this.accessories = accessories;
	}

	@Override
	public void setupAnim(EquineRenderState state) {
		super.setupAnim(state);
		horse.pose(new LegacyJarHorse.Pose(
			state.walkAnimationPos, state.walkAnimationSpeed, state.ageInTicks, state.yRot, state.xRot,
			state.eatAnimation, state.standAnimation, state.feedingAnimation, state.animateTail,
			state.isBaby, mule, accessories && !state.saddle.isEmpty(), state.isRidden,
			mule && state instanceof DonkeyRenderState donkey && donkey.hasChest
		));
	}
}
