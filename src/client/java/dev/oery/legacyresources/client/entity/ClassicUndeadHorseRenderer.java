package dev.oery.legacyresources.client.entity;

import net.minecraft.client.renderer.entity.AbstractHorseRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EquineRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.animal.equine.AbstractHorse;

final class ClassicUndeadHorseRenderer<T extends AbstractHorse> extends AbstractHorseRenderer<T, EquineRenderState, ClassicHorseModel> {
	private final Identifier texture;
	ClassicUndeadHorseRenderer(EntityRendererProvider.Context context, Identifier texture) {
		super(context, new ClassicHorseModel(false, true), new ClassicHorseModel(false, true));
		this.texture=texture;
	}
	@Override public Identifier getTextureLocation(EquineRenderState state) { return texture; }
	@Override public EquineRenderState createRenderState() { return new EquineRenderState(); }
}
