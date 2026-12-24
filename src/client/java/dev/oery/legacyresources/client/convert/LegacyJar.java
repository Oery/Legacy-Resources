package dev.oery.legacyresources.client.convert;

import dev.oery.legacyresources.LegacyResources;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.classfile.ClassBuilder;
import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassTransform;
import java.lang.classfile.CodeModel;
import java.lang.classfile.TypeKind;
import java.lang.constant.ClassDesc;
import java.lang.constant.ConstantDescs;
import java.lang.constant.MethodTypeDesc;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.DoubleUnaryOperator;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import org.jspecify.annotations.Nullable;

/**
 * The entity model classes of the player's own Minecraft 1.8.9 jar, runnable in isolation, so that
 * none of that code has to be part of this mod.
 *
 * <p>Only the exact official jar is accepted, because its code is executed and because the obfuscated
 * names are meaningless for any other file. The classes live in a private loader that sees nothing
 * but {@link #MODEL_CLASSES}, the JDK, Guava and the stand-ins below. The stand-ins replace the two
 * things a model touches outside itself: the entity it reads its pose from, which becomes a plain
 * holder of the few values used, and OpenGL, which becomes {@link LegacyDrawRecorder}.
 */
final class LegacyJar {
	private static final String OFFICIAL_SHA1 = "3870888a6c3d349d3771a3e9d16c9bf5e076b908";
	static final String COW = "bbb";
	static final String HORSE = "bbh";
	static final String PIG = "bbq";
	static final String FELINE = "bbp";
	static final String WOLF = "bcm";
	static final String RABBIT = "bbu";
	static final String MAGMA_CUBE = "bbl";
	static final String BAT = "bav";
	static final String MODEL_RENDERER = "bct";
	static final String ENTITY = "pk";
	static final String LIVING_ENTITY = "pr";
	static final String HORSE_ENTITY = "tp";
	static final String WOLF_ENTITY = "ua";
	static final String RABBIT_ENTITY = "tu";
	static final String BAT_ENTITY = "tk";
	private static final String GL_STATE = "bfl";
	/** The mob models, then ModelQuadruped, ModelBase, ModelRenderer, ModelBox, vertex, quad, TextureOffset, Vec3, MathHelper. */
	private static final List<String> MODEL_CLASSES = List.of(
		COW, HORSE, PIG, FELINE, WOLF, RABBIT, MAGMA_CUBE, BAT,
		"bbt", "bbo", MODEL_RENDERER, "bcr", "bcg", "bbs", "bcu", "aui", "ns"
	);

	/** Set when the jar was wanted but could not be used, until someone tells the player. */
	private static final AtomicReference<@Nullable LegacyJarProblem> PROBLEM = new AtomicReference<>();

	private final Classes classes;

	private LegacyJar(Path path) throws IOException {
		String hash = sha1(path);
		if (!OFFICIAL_SHA1.equals(hash)) {
			throw new IOException("not the official 1.8.9 client: expected SHA-1 " + OFFICIAL_SHA1 + ", found " + hash);
		}
		Map<String, byte[]> bytes = new HashMap<>();
		try (ZipFile zip = new ZipFile(path.toFile())) {
			for (String name : MODEL_CLASSES) {
				ZipEntry entry = zip.getEntry(name + ".class");
				if (entry == null) throw new IOException("missing class " + name);
				try (InputStream in = zip.getInputStream(entry)) {
					bytes.put(name, in.readAllBytes());
				}
			}
		}
		bytes.compute(MODEL_RENDERER, (name, original) -> recordDraws(original));
		bytes.put(ENTITY, standIn(ENTITY, ConstantDescs.CD_Object, Map.of("W", "I"), Map.of()));
		bytes.put(LIVING_ENTITY, standIn(LIVING_ENTITY, ClassDesc.of(ENTITY), Map.of(
			"aI", "F", "aJ", "F", "aK", "F", "aL", "F", "z", "F", "B", "F"
		), Map.of()));
		bytes.put(HORSE_ENTITY, standIn(HORSE_ENTITY, ClassDesc.of(LIVING_ENTITY), Map.of("bm", "I", "l", "L" + ENTITY + ";"), Map.of(
			"cl", "()I", "cn", "()Z", "cu", "()F", "cw", "()Z", "cG", "()Z", "p", "(F)F", "q", "(F)F", "r", "(F)F"
		)));
		bytes.put(WOLF_ENTITY, standIn(WOLF_ENTITY, ClassDesc.of(LIVING_ENTITY), Map.of(), Map.of("cn", "()Z", "cv", "()Z", "q", "(F)F", "i", "(FF)F")));
		bytes.put(RABBIT_ENTITY, standIn(RABBIT_ENTITY, ClassDesc.of(LIVING_ENTITY), Map.of(), Map.of("p", "(F)F")));
		bytes.put(BAT_ENTITY, standIn(BAT_ENTITY, ClassDesc.of(LIVING_ENTITY), Map.of(), Map.of("n", "()Z")));
		bytes.put(GL_STATE, glState());
		this.classes = new Classes(bytes);
	}

	/** The jar's models, or {@code null} when no official 1.8.9 jar could be read. */
	static @Nullable LegacyJar get() {
		return Holder.JAR;
	}

	/** What went wrong with the jar, once: later calls return {@code null}. Never opens the jar itself. */
	static @Nullable LegacyJarProblem takeProblem() {
		return PROBLEM.getAndSet(null);
	}

	/** Defers opening the jar until a classic model is first needed. */
	private static final class Holder {
		private static final @Nullable LegacyJar JAR = open();

		private static @Nullable LegacyJar open() {
			Path path = LegacyClientJar.locate();
			if (path == null) {
				LegacyResources.LOGGER.warn("No Minecraft 1.8.9 jar found; some mobs keep the current models and textures. Looked for {}", LegacyClientJar.candidates());
				PROBLEM.set(LegacyJarProblem.MISSING);
				return null;
			}
			try {
				return new LegacyJar(path);
			} catch (IOException | RuntimeException e) {
				LegacyResources.LOGGER.warn("Could not use {}; some mobs keep the current models and textures", path, e);
				PROBLEM.set(LegacyJarProblem.UNUSABLE);
				return null;
			}
		}
	}

	Class<?> type(String name) throws ClassNotFoundException {
		return classes.loadClass(name);
	}

	Object create(String name) throws ReflectiveOperationException {
		return type(name).getConstructor().newInstance();
	}

	Object create(String name, float argument) throws ReflectiveOperationException {
		return type(name).getConstructor(float.class).newInstance(argument);
	}

	static float number(Object target, String name) throws ReflectiveOperationException {
		return ((Number) get(target, name)).floatValue();
	}

	static Object get(Object target, String name) throws ReflectiveOperationException {
		return field(target.getClass(), name).get(target);
	}

	static Field field(Class<?> owner, String name) throws NoSuchFieldException {
		for (Class<?> type = owner; type != null; type = type.getSuperclass()) {
			for (Field field : type.getDeclaredFields()) {
				if (!field.getName().equals(name)) continue;
				field.setAccessible(true);
				return field;
			}
		}
		throw new NoSuchFieldException(owner.getName() + "." + name);
	}

	/** Replaces ModelRenderer's two draw methods, which would compile and call a GL display list. */
	private static byte[] recordDraws(byte[] original) {
		// render applies its angles as Z, Y, X; renderWithRotation as Y, X, Z.
		Map<String, String> draws = Map.of("a", "draw", "b", "drawYawFirst");
		ClassFile file = ClassFile.of();
		return file.transformClass(file.parse(original), ClassTransform.transformingMethods(
			method -> draws.containsKey(method.methodName().stringValue()) && method.methodType().equalsString("(F)V"),
			(method, element) -> {
				if (!(element instanceof CodeModel code)) {
					method.with(element);
					return;
				}
				String target = draws.get(code.parent().orElseThrow().methodName().stringValue());
				method.withCode(replacement -> replacement.aload(0)
					.invokestatic(LegacyDrawRecorder.class.describeConstable().orElseThrow(), target, MethodTypeDesc.ofDescriptor("(Ljava/lang/Object;)V"))
					.return_());
			}
		));
	}

	/**
	 * A class of plain public fields, whose methods each return the field of the same name. A method
	 * of two floats, partial tick and offset, instead asks an operator held in that field for the
	 * value at the offset.
	 */
	private static byte[] standIn(String name, ClassDesc parent, Map<String, String> fields, Map<String, String> methods) {
		ClassDesc self = ClassDesc.of(name);
		ClassDesc operator = DoubleUnaryOperator.class.describeConstable().orElseThrow();
		return ClassFile.of().build(self, type -> {
			type.withFlags(ClassFile.ACC_PUBLIC | ClassFile.ACC_SUPER).withSuperclass(parent);
			type.withMethodBody(ConstantDescs.INIT_NAME, ConstantDescs.MTD_void, ClassFile.ACC_PUBLIC,
				code -> code.aload(0).invokespecial(parent, ConstantDescs.INIT_NAME, ConstantDescs.MTD_void).return_());
			fields.forEach((field, descriptor) -> type.withField(field, ClassDesc.ofDescriptor(descriptor), ClassFile.ACC_PUBLIC));
			methods.forEach((method, descriptor) -> {
				MethodTypeDesc signature = MethodTypeDesc.ofDescriptor(descriptor);
				if (signature.parameterCount() == 2) {
					type.withField(method, operator, ClassFile.ACC_PUBLIC);
					type.withMethodBody(method, signature, ClassFile.ACC_PUBLIC, code -> code.aload(0).getfield(self, method, operator)
						.fload(2).f2d().invokeinterface(operator, "applyAsDouble", MethodTypeDesc.ofDescriptor("(D)D")).d2f().freturn());
					return;
				}
				ClassDesc value = signature.returnType();
				type.withField(method, value, ClassFile.ACC_PUBLIC);
				type.withMethodBody(method, signature, ClassFile.ACC_PUBLIC,
					code -> code.aload(0).getfield(self, method, value).return_(TypeKind.from(value)));
			});
		});
	}

	private static byte[] glState() {
		return ClassFile.of().build(ClassDesc.of(GL_STATE), type -> {
			type.withFlags(ClassFile.ACC_PUBLIC | ClassFile.ACC_SUPER);
			forward(type, "E", "push", "()V");
			forward(type, "F", "pop", "()V");
			forward(type, "a", "scale", "(FFF)V");
			forward(type, "b", "translate", "(FFF)V");
		});
	}

	private static void forward(ClassBuilder type, String name, String target, String descriptor) {
		MethodTypeDesc signature = MethodTypeDesc.ofDescriptor(descriptor);
		type.withMethodBody(name, signature, ClassFile.ACC_PUBLIC | ClassFile.ACC_STATIC, code -> {
			for (int i = 0; i < signature.parameterCount(); i++) code.fload(i);
			code.invokestatic(LegacyDrawRecorder.class.describeConstable().orElseThrow(), target, signature).return_();
		});
	}

	private static String sha1(Path file) throws IOException {
		try {
			MessageDigest digest = MessageDigest.getInstance("SHA-1");
			try (InputStream in = new DigestInputStream(Files.newInputStream(file), digest)) {
				in.transferTo(OutputStream.nullOutputStream());
			}
			return HexFormat.of().formatHex(digest.digest());
		} catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException(e);
		}
	}

	private static final class Classes extends ClassLoader {
		private final Map<String, byte[]> bytes;

		private Classes(Map<String, byte[]> bytes) {
			super("minecraft-1.8.9-models", ClassLoader.getPlatformClassLoader());
			this.bytes = bytes;
		}

		@Override
		protected Class<?> findClass(String name) throws ClassNotFoundException {
			if (name.startsWith("com.google.common.") || name.equals(LegacyDrawRecorder.class.getName())) {
				return Class.forName(name, false, LegacyJar.class.getClassLoader());
			}
			byte[] definition = bytes.get(name);
			if (definition == null) throw new ClassNotFoundException(name);
			return defineClass(name, definition, 0, definition.length);
		}
	}
}
