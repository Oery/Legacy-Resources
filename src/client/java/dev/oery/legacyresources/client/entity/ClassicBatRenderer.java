package dev.oery.legacyresources.client.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.oery.legacyresources.client.convert.LegacyBatModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.BatRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ambient.Bat;

/** Draws the classic bat, which is modelled at almost three times its size. */
final class ClassicBatRenderer extends MobRenderer<Bat, BatRenderState, LegacyBatModel> {
	static final Identifier TEXTURE = Identifier.withDefaultNamespace("textures/entity/bat/bat.png");
	private static final float SCALE = .35f;

	/** Only for a legacy-sourced bat texture, which implies that the classic model is available. */
	ClassicBatRenderer(EntityRendererProvider.Context context) {
		super(context, LegacyBatModel.create(), .25f);
	}

	@Override public Identifier getTextureLocation(BatRenderState state) { return TEXTURE; }
	@Override public BatRenderState createRenderState() { return new BatRenderState(); }
	@Override public void extractRenderState(Bat bat, BatRenderState state, float partial) {
		super.extractRenderState(bat, state, partial);
		state.isResting = bat.isResting();
	}
	@Override protected void setupRotations(BatRenderState state, PoseStack poses, float bodyRot, float entityScale) {
		poses.translate(0, state.isResting ? -.1f : Mth.cos(state.ageInTicks * .3f) * .1f, 0);
		super.setupRotations(state, poses, bodyRot, entityScale);
	}
	@Override protected void scale(BatRenderState state, PoseStack poses) { poses.scale(SCALE, SCALE, SCALE); }
}
