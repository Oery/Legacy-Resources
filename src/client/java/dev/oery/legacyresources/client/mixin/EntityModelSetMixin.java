package dev.oery.legacyresources.client.mixin;

import dev.oery.legacyresources.client.convert.LegacyJarModels;
import dev.oery.legacyresources.client.convert.LegacyPackResources;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.animal.cow.CowModel;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Swaps in the classic geometry that the current animations can still drive.
 * More involved families (notably horses) are selected through reload-aware renderer providers,
 * because their classic animation and render layers are inseparable from their geometry.
 */
@Mixin(EntityModelSet.class)
public class EntityModelSetMixin {
	private static final Identifier CLASSIC_COW_TEXTURE = Identifier.withDefaultNamespace("textures/entity/cow/cow_temperate.png");
	private static final Identifier CLASSIC_MOOSHROOM_TEXTURE = Identifier.withDefaultNamespace("textures/entity/cow/mooshroom_red.png");
	private static final Identifier CLASSIC_MAGMA_CUBE_TEXTURE = Identifier.withDefaultNamespace("textures/entity/slime/magmacube.png");
	private static final Identifier[] CLASSIC_WOLF_TEXTURES = {
		Identifier.withDefaultNamespace("textures/entity/wolf/wolf.png"),
		Identifier.withDefaultNamespace("textures/entity/wolf/wolf_tame.png"),
		Identifier.withDefaultNamespace("textures/entity/wolf/wolf_angry.png"),
		Identifier.withDefaultNamespace("textures/entity/wolf/wolf_collar.png")
	};

	@Inject(method = "bakeLayer", at = @At("HEAD"), cancellable = true)
	private void legacyresources$useLegacyMobModels(ModelLayerLocation id, CallbackInfoReturnable<ModelPart> cir) {
		Minecraft client = Minecraft.getInstance();
		if (client == null) {
			return;
		}
		if ((id.equals(ModelLayers.COW) || id.equals(ModelLayers.COW_BABY)) && legacyresources$isLegacySourced(client, CLASSIC_COW_TEXTURE)
			|| (id.equals(ModelLayers.MOOSHROOM) || id.equals(ModelLayers.MOOSHROOM_BABY)) && legacyresources$isLegacySourced(client, CLASSIC_MOOSHROOM_TEXTURE)) {
			LayerDefinition cow = LegacyJarModels.cow();
			// Without the player's 1.8.9 jar the pack's cow textures are withheld as well, so this only
			// guards against the two ever disagreeing.
			if (cow == null) return;
			boolean baby = id.equals(ModelLayers.COW_BABY) || id.equals(ModelLayers.MOOSHROOM_BABY);
			cir.setReturnValue((baby ? cow.apply(CowModel.BABY_TRANSFORMER) : cow).bakeRoot());
			return;
		}
		if (id.equals(ModelLayers.MAGMA_CUBE) && legacyresources$isLegacySourced(client, CLASSIC_MAGMA_CUBE_TEXTURE)) legacyresources$use(LegacyJarModels.magmaCube(), cir);
		if (id.equals(ModelLayers.WOLF_ARMOR) && legacyresources$hasLegacySource(client, CLASSIC_WOLF_TEXTURES)) legacyresources$use(LegacyJarModels.wolf(), cir);
	}

	private static void legacyresources$use(@Nullable LayerDefinition classic, CallbackInfoReturnable<ModelPart> cir) {
		if (classic != null) cir.setReturnValue(classic.bakeRoot());
	}

	private static boolean legacyresources$isLegacySourced(Minecraft client, Identifier texture) {
		return client.getResourceManager().getResource(texture).map(Resource::source).filter(LegacyPackResources.class::isInstance).isPresent();
	}

	private static boolean legacyresources$hasLegacySource(Minecraft client, Identifier[] textures) {
		for (Identifier texture : textures) if (legacyresources$isLegacySourced(client, texture)) return true;
		return false;
	}
}
