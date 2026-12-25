package app.template.extension.settings;

import java.util.*;

public final class FilmLayoutCacheTest {
    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
    public static void main(String[] args) {
        FilmLayoutCache cache = new FilmLayoutCache(new String[]{"a", "watch", "ratings", "z"}, "ratings", "watch");
        Set<String> hidden = cache.hidden("a,z");
        check(hidden == cache.hidden("a,z"), "unchanged settings reuse parsed set");
        check(cache.hidden("-").isEmpty(), "reset immediately invalidates visibility");
        check(cache.hidden("z").equals(Collections.singleton("z")), "import immediately changes visibility");
        List<String> migrated = cache.order("z,watch,a");
        check(migrated.equals(Arrays.asList("z", "watch", "ratings", "a")), "legacy independent ratings slot");
        check(migrated == cache.order("z,watch,a"), "unchanged order reuses parsed list");
        check(cache.order("ratings,unknown,ratings,a").equals(Arrays.asList("ratings", "a", "watch", "z")), "explicit order and unknown/duplicate handling");
        check(cache.order("").equals(Arrays.asList("a", "watch", "ratings", "z")), "default order reset");
        try { migrated.add("bad"); throw new AssertionError("mutable cache"); }
        catch (UnsupportedOperationException expected) { }
        List<String> editor = new ArrayList<>(cache.order(""));
        Collections.reverse(editor);
        check(cache.order("").get(0).equals("a"), "editor changes cannot corrupt cache");
        System.out.println("Film layout cache/invalidation/migration checks passed");
    }
}
