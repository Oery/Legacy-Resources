package dev.oery.legacyresources.client.entity;

import dev.oery.legacyresources.client.convert.LegacyBatModel;
import dev.oery.legacyresources.client.convert.LegacyJarModels;
import dev.oery.legacyresources.client.convert.LegacyRabbitModel;
import dev.oery.legacyresources.client.convert.LegacyWolfModel;
import java.util.Set;
import net.minecraft.client.model.BabyModelTransform;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.animal.chicken.AdultChickenModel;
import net.minecraft.client.model.animal.cow.CowModel;
import net.minecraft.client.model.animal.feline.AdultCatModel;
import net.minecraft.client.model.animal.feline.AdultOcelotModel;
import net.minecraft.client.model.animal.pig.PigModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshTransformer;
import org.jspecify.annotations.Nullable;

/** Development-only construction bridge for the models the production renderers use. */
public final class LegacyPilotModelLabAccess {
	private LegacyPilotModelLabAccess() { }
	public static Model<?> chicken(boolean baby) {
		return new AdultChickenModel(bake(AdultChickenModel.createBodyLayer(), baby, new BabyModelTransform(false, 5, 2, Set.of("head"))));
	}
	/** Without the renderer's overall cat scale, which 1.8.9 likewise applied outside the model. */
	public static Model<?> cat(boolean baby) { return new AdultCatModel(bake(LegacyJarModels.feline(), baby, HybridOcelotRenderer.CUB)); }
	public static Model<?> ocelot(boolean baby) { return new AdultOcelotModel(bake(LegacyJarModels.feline(), baby, HybridOcelotRenderer.CUB)); }
	public static Model<?> cow(boolean baby) { return new CowModel(bake(LegacyJarModels.cow(), baby, CowModel.BABY_TRANSFORMER)); }
	public static Model<?> pig(boolean baby, float inflation) { return new PigModel(bake(LegacyJarModels.pig(inflation), baby, PigModel.BABY_TRANSFORMER)); }
	public static Model<?> rabbit() { return LegacyRabbitModel.create(); }
	public static Model<?> bat() { return LegacyBatModel.create(); }
	public static Model<?> wolf() { return LegacyWolfModel.create(); }
	private static ModelPart bake(@Nullable LayerDefinition layer, boolean baby, MeshTransformer young) {
		if (layer == null) throw new IllegalStateException("Classic models are read from the official 1.8.9 jar; pass -Plegacyresources.legacyJar=<path>");
		return (baby ? layer.apply(young) : layer).bakeRoot();
	}
}
