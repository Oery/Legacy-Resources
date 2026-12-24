package dev.oery.legacyresources.client.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.oery.legacyresources.client.convert.LegacyJarModels;
import dev.oery.legacyresources.client.convert.LegacyPackResources;
import java.util.Set;
import net.minecraft.client.model.BabyModelTransform;
import net.minecraft.client.model.animal.feline.AbstractFelineModel;
import net.minecraft.client.model.animal.feline.AdultOcelotModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.OcelotRenderer;
import net.minecraft.client.renderer.entity.state.FelineRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.entity.animal.feline.Ocelot;

/** Uses the classic 64×32 ocelot sheet and its scaled adult geometry for legacy-pack cubs. */
final class HybridOcelotRenderer extends MobRenderer<Ocelot, FelineRenderState, AbstractFelineModel<FelineRenderState>> {
	/** 1.8.9 drew cubs and kittens as the adult at half size, with the head at three quarters. */
	static final BabyModelTransform CUB = new BabyModelTransform(true, 10, 4, Set.of("head"));
	static final Identifier ADULT_TEXTURE = Identifier.withDefaultNamespace("textures/entity/cat/ocelot.png");
	private static final Identifier BABY_TEXTURE = Identifier.withDefaultNamespace("textures/entity/cat/ocelot_baby.png");
	private final ResourceManager resources;
	private final OcelotRenderer modern;
	private final AbstractFelineModel<FelineRenderState> adultModel;
	private final AbstractFelineModel<FelineRenderState> babyModel;

	HybridOcelotRenderer(EntityRendererProvider.Context context) {
		super(context, new AdultOcelotModel(LegacyJarModels.feline().bakeRoot()), .4f);
		adultModel = model;
		babyModel = new AdultOcelotModel(LegacyJarModels.feline().apply(CUB).bakeRoot());
		resources = context.getResourceManager();
		modern = new OcelotRenderer(context);
	}

	@Override public Identifier getTextureLocation(FelineRenderState state) {
		return state.isBaby && !usesLegacy() ? BABY_TEXTURE : ADULT_TEXTURE;
	}
	@Override public FelineRenderState createRenderState() { return new FelineRenderState(); }
	@Override public void extractRenderState(Ocelot ocelot, FelineRenderState state, float partial) { super.extractRenderState(ocelot, state, partial); }
	@Override public void submit(FelineRenderState state, PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera) {
		if (usesLegacy()) {
			model = state.isBaby ? babyModel : adultModel;
			super.submit(state, poses, collector, camera);
		} else modern.submit(state, poses, collector, camera);
	}

	private boolean usesLegacy() {
		return resources.getResource(ADULT_TEXTURE).map(Resource::source).filter(LegacyPackResources.class::isInstance).isPresent();
	}

}
