package dev.oery.legacyresources.client.convert;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import org.jspecify.annotations.Nullable;

/**
 * A 1.8.9 model from the player's own jar, animated by its own code.
 *
 * <p>Each frame the original animation and draw code runs against a stand-in entity, and the outcome
 * is copied onto {@link #root()}: the pose of every part, whether it was drawn at all, and the
 * transform it was drawn under. The last is what shapes the young of a species, so nothing outside
 * the model needs to scale them.
 */
final class LegacyJarRig {
	private static final float MODEL_UNIT = 1.0f / 16.0f;
	/** ModelRenderer's rotation point, then its rotation angles. */
	private static final List<String> POSE_FIELDS = List.of("c", "d", "e", "f", "g", "h");

	/** {@code group} carries the draw transform and is {@code null} for a part drawn by its parent. */
	private record Part(Object source, @Nullable ModelPart group, ModelPart part) {
	}

	private final Object model;
	private final Object entity;
	private final Method animate;
	private final Method render;
	private final Field child;
	private final Field[] poseFields;
	private final Field hidden;
	private final Field shown;
	private final Map<String, Field> entityFields = new HashMap<>();
	private final ModelPart root;
	private final List<Part> parts = new ArrayList<>();

	/**
	 * @param partNames names for the model's renderer fields, as {@code group/part}, where a current
	 *                  model class looks parts up by name; other fields keep their own name
	 */
	LegacyJarRig(LegacyJar jar, String modelClass, String entityClass, Map<String, String> partNames) throws ReflectiveOperationException {
		model = jar.create(modelClass);
		entity = jar.create(entityClass);
		Class<?> modelType = jar.type(modelClass);
		animate = modelType.getMethod("a", jar.type(LegacyJar.LIVING_ENTITY), float.class, float.class, float.class);
		render = modelType.getMethod("a", jar.type(LegacyJar.ENTITY), float.class, float.class, float.class, float.class, float.class, float.class);
		child = LegacyJar.field(modelType, "r");
		Class<?> renderer = jar.type(LegacyJar.MODEL_RENDERER);
		poseFields = new Field[POSE_FIELDS.size()];
		for (int i = 0; i < poseFields.length; i++) poseFields[i] = LegacyJar.field(renderer, POSE_FIELDS.get(i));
		hidden = LegacyJar.field(renderer, "k");
		shown = LegacyJar.field(renderer, "j");

		// A part is reachable both from its own field and from its parent, which is what draws it.
		Set<Object> children = Collections.newSetFromMap(new IdentityHashMap<>());
		Map<String, Object> sources = new HashMap<>();
		for (Field field : modelType.getDeclaredFields()) {
			if (field.getType() != renderer) continue;
			field.setAccessible(true);
			sources.put(partNames.getOrDefault(field.getName(), field.getName() + "/part"), field.get(model));
			children.addAll(LegacyJarModels.children(field.get(model)));
		}
		sources.values().removeIf(children::contains);
		MeshDefinition mesh = new MeshDefinition();
		int[] textureSize = new int[2];
		for (Map.Entry<String, Object> source : sources.entrySet()) {
			String[] name = source.getKey().split("/");
			PartDefinition group = mesh.getRoot().addOrReplaceChild(name[0], CubeListBuilder.create(), PartPose.ZERO);
			LegacyJarModels.addPart(group, name[1], source.getValue(), textureSize);
		}
		root = LayerDefinition.create(mesh, textureSize[0], textureSize[1]).bakeRoot();
		for (Map.Entry<String, Object> source : sources.entrySet()) {
			String[] name = source.getKey().split("/");
			ModelPart group = root.getChild(name[0]);
			addPart(source.getValue(), group, group.getChild(name[1]));
		}
	}

	private void addPart(Object source, @Nullable ModelPart group, ModelPart part) throws ReflectiveOperationException {
		parts.add(new Part(source, group, part));
		List<?> children = LegacyJarModels.children(source);
		for (int i = 0; i < children.size(); i++) addPart(children.get(i), null, part.getChild(LegacyJarModels.childName(i)));
	}

	ModelPart root() {
		return root;
	}

	/** Sets a value the original code reads from its entity. */
	void set(String entityField, @Nullable Object value) {
		try {
			Field field = entityFields.get(entityField);
			if (field == null) {
				field = LegacyJar.field(entity.getClass(), entityField);
				entityFields.put(entityField, field);
			}
			field.set(entity, value);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException("The classic entity has no usable field " + entityField, e);
		}
	}

	/** {@code age} is whatever the mob's renderer passed as such: a wolf's is the angle of its tail. */
	void pose(boolean young, float walkPosition, float walkSpeed, float partialTick, float age, float headYaw, float headPitch) {
		try {
			child.setBoolean(model, young);
			// Textures are loaded off the render thread, and deciding whether to serve them tries a model.
			synchronized (LegacyDrawRecorder.class) {
				LegacyDrawRecorder.begin();
				animate.invoke(model, entity, walkPosition, walkSpeed, partialTick);
				render.invoke(model, entity, walkPosition, walkSpeed, age, headYaw, headPitch, MODEL_UNIT);
				Map<Object, LegacyDrawRecorder.Draw> draws = LegacyDrawRecorder.finish();
				for (Part part : parts) copy(part, draws.get(part.source));
			}
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException("A classic model failed", e);
		}
	}

	private void copy(Part target, LegacyDrawRecorder.@Nullable Draw draw) throws IllegalAccessException {
		Object source = target.source;
		ModelPart part = target.part;
		part.visible = shown.getBoolean(source) && !hidden.getBoolean(source);
		part.setPos(poseFields[0].getFloat(source), poseFields[1].getFloat(source), poseFields[2].getFloat(source));
		part.setRotation(poseFields[3].getFloat(source), poseFields[4].getFloat(source), poseFields[5].getFloat(source));
		ModelPart group = target.group;
		if (group == null) return;
		group.visible = draw != null;
		if (draw == null) return;
		LegacyDrawRecorder.Transform transform = draw.transform();
		group.setPos(transform.x() / MODEL_UNIT, transform.y() / MODEL_UNIT, transform.z() / MODEL_UNIT);
		group.xScale = transform.scaleX();
		group.yScale = transform.scaleY();
		group.zScale = transform.scaleZ();
		if (!draw.yawFirst()) return;
		// ModelPart always rolls first, so yaw and pitch move up to the group. That puts them before the
		// scale, which only makes no difference while the scale is uniform.
		if (group.xScale != group.yScale || group.yScale != group.zScale) throw new IllegalStateException("cannot turn a stretched part");
		group.setPos(group.x + group.xScale * part.x, group.y + group.yScale * part.y, group.z + group.zScale * part.z);
		group.setRotation(part.xRot, part.yRot, 0);
		part.setPos(0, 0, 0);
		part.setRotation(0, 0, part.zRot);
	}
}
