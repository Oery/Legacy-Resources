package dev.oery.legacyresources.client.convert;

import dev.oery.legacyresources.LegacyResources;
import java.lang.reflect.Array;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.DoubleUnaryOperator;
import net.minecraft.client.model.animal.feline.AdultFelineModel;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import org.jspecify.annotations.Nullable;

/**
 * Translates classic entity geometry from the player's own {@link LegacyJar} into current models.
 *
 * <p>1.8.9 has no model files: a mob's shape exists only as the boxes its model class builds in its
 * constructor. The class is therefore instantiated and the resulting boxes are read back. That is
 * enough for mobs whose current animation still fits; the others run through {@link LegacyJarRig}.
 *
 * <p>When the jar is unavailable the matching textures must be withheld too ({@link #withholds}):
 * they are drawn for the classic UV layout and are scrambled on the current model.
 */
public final class LegacyJarModels {
	/** ModelQuadruped's renderer fields, by the part names the current quadruped animation looks up. */
	private static final Map<String, String> QUADRUPED_PARTS = Map.of(
		"a", "head", "b", "body",
		"c", "right_hind_leg", "d", "left_hind_leg", "e", "right_front_leg", "f", "left_front_leg"
	);
	private static final Map<String, String> FELINE_PARTS = Map.of(
		"a", "left_hind_leg", "b", "right_hind_leg", "c", "left_front_leg", "d", "right_front_leg",
		"e", "tail1", "f", "tail2", "g", "head", "h", "body"
	);
	private static final Map<String, String> WOLF_PARTS = Map.of(
		"a", "head/real_head", "b", "body", "h", "upper_body", "g", "tail/real_tail",
		"c", "right_hind_leg", "d", "left_hind_leg", "e", "right_front_leg", "f", "left_front_leg"
	);
	private static final Set<String> COW_TEXTURES = Set.of(
		"textures/entity/cow/cow_temperate.png", "textures/entity/cow/cow_temperate_baby.png",
		"textures/entity/cow/mooshroom_red.png", "textures/entity/cow/mooshroom_red_baby.png",
		"textures/entity/cow/mooshroom_brown.png", "textures/entity/cow/mooshroom_brown_baby.png"
	);
	private static final String MAGMA_CUBE_TEXTURE = "textures/entity/slime/magmacube.png";
	private static final String PIG_TEXTURE_DIR = "textures/entity/pig/";
	private static final String WOLF_TEXTURE_DIR = "textures/entity/wolf/";
	private static final String RABBIT_TEXTURE_DIR = "textures/entity/rabbit/";
	private static final String BAT_TEXTURE_DIR = "textures/entity/bat/";
	private static final String HORSE_TEXTURE_DIR = "textures/entity/horse/";
	/** Read by the classic armour layer alone; the current renderer keeps its armour elsewhere. */
	private static final String HORSE_ARMOR_TEXTURE_DIR = HORSE_TEXTURE_DIR + "armor/";

	private static final Map<String, Optional<LayerDefinition>> LAYERS = new ConcurrentHashMap<>();
	private static final Map<String, Boolean> WORKING = new ConcurrentHashMap<>();

	private LegacyJarModels() {
	}

	@FunctionalInterface
	interface Reader<T> {
		T read(LegacyJar jar) throws ReflectiveOperationException;
	}

	@FunctionalInterface
	interface Check {
		void run(LegacyJar jar) throws ReflectiveOperationException;
	}

	/** The classic cow, or {@code null} when no official 1.8.9 jar could be read. */
	public static @Nullable LayerDefinition cow() {
		return layer("cow", jar -> read(jar.create(LegacyJar.COW), QUADRUPED_PARTS, null));
	}

	/** The classic pig, or its saddle when inflated; {@code null} when no official 1.8.9 jar could be read. */
	public static @Nullable LayerDefinition pig(float inflation) {
		return layer("pig inflated by " + inflation, jar -> read(jar.create(LegacyJar.PIG, inflation), QUADRUPED_PARTS, null));
	}

	/** The classic magma cube, or {@code null} when no official 1.8.9 jar could be read. */
	public static @Nullable LayerDefinition magmaCube() {
		return layer("magma cube", jar -> {
			Object model = jar.create(LegacyJar.MAGMA_CUBE);
			MeshDefinition mesh = new MeshDefinition();
			int[] textureSize = new int[2];
			Object segments = LegacyJar.get(model, "a");
			for (int i = 0; i < Array.getLength(segments); i++) addPart(mesh.getRoot(), "cube" + i, Array.get(segments, i), textureSize);
			addPart(mesh.getRoot(), "inside_cube", LegacyJar.get(model, "b"), textureSize);
			return LayerDefinition.create(mesh, textureSize[0], textureSize[1]);
		});
	}

	/** The classic ocelot and cat. The current one differs by a fraction of a pixel, so it can stand in. */
	public static LayerDefinition feline() {
		LayerDefinition classic = layer("ocelot", jar -> read(jar.create(LegacyJar.FELINE), FELINE_PARTS, null));
		return classic != null ? classic : LayerDefinition.create(AdultFelineModel.createBodyMesh(CubeDeformation.NONE), 64, 32);
	}

	/** The classic wolf at rest, for its armour; {@code null} when no official 1.8.9 jar could be read. */
	public static @Nullable LayerDefinition wolf() {
		return layer("wolf armour", jar -> {
			Object wolf = jar.create(LegacyJar.WOLF_ENTITY);
			LegacyJar.field(wolf.getClass(), "i").set(wolf, (DoubleUnaryOperator) offset -> 0);
			return read(jar.create(LegacyJar.WOLF), WOLF_PARTS, wolf);
		});
	}

	/**
	 * Why the active legacy packs have to do without the 1.8.9 jar, or {@code null} when all is well, no
	 * legacy pack has asked for it yet, or this was already returned once.
	 */
	public static @Nullable LegacyJarProblem takeProblem() {
		return LegacyJar.takeProblem();
	}

	/** Whether a texture must stay vanilla because the classic model it was drawn for is unavailable. */
	static boolean withholds(String texturePath) {
		if (COW_TEXTURES.contains(texturePath)) return cow() == null;
		if (texturePath.equals(MAGMA_CUBE_TEXTURE)) return magmaCube() == null;
		if (texturePath.startsWith(PIG_TEXTURE_DIR)) return pig(0) == null;
		if (texturePath.startsWith(RABBIT_TEXTURE_DIR)) return !LegacyRabbitModel.available();
		if (texturePath.startsWith(BAT_TEXTURE_DIR)) return !LegacyBatModel.available();
		// The current wolf shares the classic layout, but the current puppy does not.
		if (texturePath.startsWith(WOLF_TEXTURE_DIR)) return texturePath.endsWith("_baby.png") && !LegacyWolfModel.available();
		return texturePath.startsWith(HORSE_TEXTURE_DIR) && !texturePath.startsWith(HORSE_ARMOR_TEXTURE_DIR) && !LegacyJarHorse.available();
	}

	private static @Nullable LayerDefinition layer(String mob, Reader<LayerDefinition> reader) {
		return LAYERS.computeIfAbsent(mob, key -> {
			LegacyJar jar = LegacyJar.get();
			if (jar == null) return Optional.empty();
			try {
				return Optional.of(reader.read(jar));
			} catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
				warn(mob, e);
				return Optional.empty();
			}
		}).orElse(null);
	}

	/** Whether {@code check}, which should build and pose the mob once, succeeds on the player's jar. */
	static boolean works(String mob, Check check) {
		return WORKING.computeIfAbsent(mob, key -> {
			LegacyJar jar = LegacyJar.get();
			if (jar == null) return false;
			try {
				check.run(jar);
				return true;
			} catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
				warn(mob, e);
				return false;
			}
		});
	}

	private static void warn(String mob, Throwable e) {
		LegacyResources.LOGGER.warn("Could not use the classic {} model; the current one stays", mob, e);
	}

	/** For models already known to be available; each caller gets its own, as models hold state. */
	static <T> T require(String mob, Reader<T> reader) {
		LegacyJar jar = LegacyJar.get();
		if (jar == null) throw new IllegalStateException("The classic " + mob + " is read from the official 1.8.9 jar, which was not found");
		try {
			return reader.read(jar);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException("Could not build the classic " + mob, e);
		}
	}

	/** {@code entity} is only needed by models that assign their rest pose from one. */
	private static LayerDefinition read(Object model, Map<String, String> partNames, @Nullable Object entity) throws ReflectiveOperationException {
		// Some rest poses, the cow's horizontal body among them, are assigned by the animation methods
		// rather than the constructor. All-zero input leaves every other part where it was built.
		if (entity != null) animate(model, 4, entity, 0.0f, 0.0f, 0.0f);
		animate(model, 7, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, entity);
		MeshDefinition mesh = new MeshDefinition();
		int[] textureSize = new int[2];
		// By field, not from the model's own part list: that keeps the parts ModelQuadruped built and
		// the cow then replaced.
		for (Map.Entry<String, String> part : partNames.entrySet()) {
			addPart(mesh.getRoot(), part.getValue(), LegacyJar.get(model, part.getKey()), textureSize);
		}
		return LayerDefinition.create(mesh, textureSize[0], textureSize[1]);
	}

	/** Calls setLivingAnimations(entity, float x3) or setRotationAngles(float x6, entity); render, too, has seven. */
	private static void animate(Object model, int parameters, @Nullable Object... arguments) throws ReflectiveOperationException {
		for (Method method : model.getClass().getMethods()) {
			Class<?>[] types = method.getParameterTypes();
			if (!method.getName().equals("a") || types.length != parameters) continue;
			if (parameters == 7 && types[0] != float.class) continue;
			method.invoke(model, arguments);
			return;
		}
		throw new NoSuchMethodException("animation method of " + parameters + " parameters");
	}

	/**
	 * Adds a ModelRenderer and its children; {@code textureSize} is filled in by the first part. A
	 * {@code name} of the form {@code pivot/part} poses an empty outer part and hangs the boxes below it.
	 */
	static void addPart(PartDefinition parent, String name, Object part, int[] textureSize) throws ReflectiveOperationException {
		int width = (int) LegacyJar.number(part, "a");
		int height = (int) LegacyJar.number(part, "b");
		if (textureSize[0] == 0) {
			textureSize[0] = width;
			textureSize[1] = height;
		} else if (textureSize[0] != width || textureSize[1] != height) {
			throw new IllegalStateException("parts disagree on texture size");
		}
		if (LegacyJar.number(part, "o") != 0 || LegacyJar.number(part, "p") != 0 || LegacyJar.number(part, "q") != 0) {
			throw new IllegalStateException("part offsets are not supported");
		}
		CubeListBuilder cubes = CubeListBuilder.create();
		for (Object box : (List<?>) LegacyJar.get(part, "l")) addBox(cubes, box, width, height);
		PartPose pose = PartPose.offsetAndRotation(
			LegacyJar.number(part, "c"), LegacyJar.number(part, "d"), LegacyJar.number(part, "e"),
			LegacyJar.number(part, "f"), LegacyJar.number(part, "g"), LegacyJar.number(part, "h")
		);
		int split = name.indexOf('/');
		PartDefinition added = split < 0
			? parent.addOrReplaceChild(name, cubes, pose)
			: parent.addOrReplaceChild(name.substring(0, split), CubeListBuilder.create(), pose)
				.addOrReplaceChild(name.substring(split + 1), cubes, PartPose.ZERO);
		List<?> children = children(part);
		for (int i = 0; i < children.size(); i++) addPart(added, childName(i), children.get(i), textureSize);
	}

	static List<?> children(Object part) throws ReflectiveOperationException {
		return LegacyJar.get(part, "m") instanceof List<?> children ? children : List.of();
	}

	static String childName(int index) {
		return "child" + index;
	}

	/** A box forgets its texture offset, inflation and mirroring, but all three show in its vertices. */
	private static void addBox(CubeListBuilder cubes, Object box, int width, int height) throws ReflectiveOperationException {
		float minU = Float.POSITIVE_INFINITY;
		float minV = Float.POSITIVE_INFINITY;
		Object quads = LegacyJar.get(box, "i");
		for (int i = 0; i < Array.getLength(quads); i++) {
			Object vertices = LegacyJar.get(Array.get(quads, i), "a");
			for (int j = 0; j < Array.getLength(vertices); j++) {
				minU = Math.min(minU, LegacyJar.number(Array.get(vertices, j), "b"));
				minV = Math.min(minV, LegacyJar.number(Array.get(vertices, j), "c"));
			}
		}
		float x = LegacyJar.number(box, "a");
		float y = LegacyJar.number(box, "b");
		float z = LegacyJar.number(box, "c");
		Object corners = LegacyJar.get(box, "h");
		float firstX = cornerX(corners, 0);
		float secondX = cornerX(corners, 1);
		cubes.texOffs(Math.round(minU * width), Math.round(minV * height))
			.mirror(firstX > secondX)
			.addBox(x, y, z, LegacyJar.number(box, "d") - x, LegacyJar.number(box, "e") - y, LegacyJar.number(box, "f") - z,
				new CubeDeformation(x - Math.min(firstX, secondX)));
	}

	private static float cornerX(Object corners, int index) throws ReflectiveOperationException {
		return LegacyJar.number(LegacyJar.get(Array.get(corners, index), "a"), "a");
	}
}
