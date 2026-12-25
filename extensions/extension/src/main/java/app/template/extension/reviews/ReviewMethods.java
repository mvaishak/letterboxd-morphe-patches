package app.template.extension.reviews;

import java.lang.reflect.Method;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Resolve zero-argument host methods once per actual class, including inherited private methods. */
final class ReviewMethods {
    // These are host-model classes from the application class loader. Bound the map;
    // ClassValue would unnecessarily raise the minimum Android version to API 34.
    private static final ConcurrentHashMap<Class<?>, ConcurrentHashMap<String, Optional<Method>>> METHODS = new ConcurrentHashMap<>();

    static Object call(Object object, String name) throws Exception {
        if (object == null) return null;
        Class<?> type = object.getClass();
        ConcurrentHashMap<String, Optional<Method>> methods = METHODS.get(type);
        if (methods == null && METHODS.size() < 64)
            methods = METHODS.computeIfAbsent(type, key -> new ConcurrentHashMap<>());
        Optional<Method> method = methods == null ? resolve(type, name)
                : methods.computeIfAbsent(name, key -> resolve(type, key));
        if (!method.isPresent()) throw new NoSuchMethodException(name);
        return method.get().invoke(object);
    }

    private static Optional<Method> resolve(Class<?> type, String name) {
        for (; type != null; type = type.getSuperclass()) {
            try {
                Method method = type.getDeclaredMethod(name);
                method.setAccessible(true);
                return Optional.of(method);
            } catch (NoSuchMethodException ignored) { }
        }
        return Optional.empty();
    }
}
