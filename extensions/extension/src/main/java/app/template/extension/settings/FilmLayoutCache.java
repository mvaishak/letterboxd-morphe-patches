package app.template.extension.settings;

import java.util.*;

/** Cache only the latest preference values; imports/resets invalidate on the very next read. */
final class FilmLayoutCache {
    private final String[] keys;
    private final String legacyKey, legacyAfter;
    private String hiddenRaw, orderRaw;
    private Set<String> hidden;
    private List<String> order;

    FilmLayoutCache(String[] keys, String legacyKey, String legacyAfter) {
        this.keys = keys.clone();
        this.legacyKey = legacyKey;
        this.legacyAfter = legacyAfter;
    }

    synchronized Set<String> hidden(String raw) {
        if (hidden != null && Objects.equals(hiddenRaw, raw)) return hidden;
        hiddenRaw = raw;
        hidden = "-".equals(raw) ? Collections.emptySet()
                : Collections.unmodifiableSet(new HashSet<>(Arrays.asList(raw.split(","))));
        return hidden;
    }

    synchronized List<String> order(String raw) {
        if (order != null && Objects.equals(orderRaw, raw)) return order;
        List<String> defaults = Arrays.asList(keys);
        LinkedHashSet<String> values = new LinkedHashSet<>(Arrays.asList(raw.split(",")));
        values.retainAll(defaults);
        values.addAll(defaults);
        List<String> result = new ArrayList<>(values);
        if (legacyKey != null && !Arrays.asList(raw.split(",")).contains(legacyKey)) {
            result.remove(legacyKey);
            result.add(result.indexOf(legacyAfter) + 1, legacyKey);
        }
        orderRaw = raw;
        order = Collections.unmodifiableList(result);
        return order;
    }
}
