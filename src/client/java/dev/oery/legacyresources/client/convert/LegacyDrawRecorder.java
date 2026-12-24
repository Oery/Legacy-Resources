package dev.oery.legacyresources.client.convert;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.Map;

/**
 * Stands in for OpenGL while a 1.8.9 model draws itself: notes which parts were drawn and under which
 * scale and translation. Public only because the model classes call it from their own class loader.
 * The state is shared, so a recording must hold this class's lock, see {@link LegacyJarRig}.
 */
public final class LegacyDrawRecorder {
	/** Maps a point {@code p} to {@code offset + scale * p}, in blocks. */
	record Transform(float x, float y, float z, float scaleX, float scaleY, float scaleZ) {
		private static final Transform IDENTITY = new Transform(0, 0, 0, 1, 1, 1);
	}

	/** {@code yawFirst} draws turn a part by yaw, pitch, then roll instead of roll, yaw, then pitch. */
	record Draw(Transform transform, boolean yawFirst) {
	}

	private static final Deque<Transform> STACK = new ArrayDeque<>();
	private static Transform current = Transform.IDENTITY;
	private static Map<Object, Draw> draws = new IdentityHashMap<>();

	private LegacyDrawRecorder() {
	}

	static void begin() {
		STACK.clear();
		current = Transform.IDENTITY;
		draws = new IdentityHashMap<>();
	}

	static Map<Object, Draw> finish() {
		return draws;
	}

	public static void push() {
		STACK.push(current);
	}

	public static void pop() {
		current = STACK.pop();
	}

	public static void scale(float x, float y, float z) {
		current = new Transform(current.x, current.y, current.z, current.scaleX * x, current.scaleY * y, current.scaleZ * z);
	}

	public static void translate(float x, float y, float z) {
		current = new Transform(
			current.x + current.scaleX * x, current.y + current.scaleY * y, current.z + current.scaleZ * z,
			current.scaleX, current.scaleY, current.scaleZ
		);
	}

	public static void draw(Object part) {
		draws.put(part, new Draw(current, false));
	}

	public static void drawYawFirst(Object part) {
		draws.put(part, new Draw(current, true));
	}
}
