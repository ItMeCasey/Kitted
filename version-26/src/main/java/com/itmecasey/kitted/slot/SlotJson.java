package com.itmecasey.kitted.slot;

import java.util.Locale;
import java.util.Set;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.itmecasey.kitted.api.MergePolicy;
import com.itmecasey.kitted.api.SlotDefinition;

/** Reads one {@code accessory_slots} file. Strict, so a typo is reported and not ignored. */
public final class SlotJson {
    private static final Set<String> KEYS = Set.of("$schema", "id", "size", "icon", "priority", "merge_policy", "max_size");

    private SlotJson() {
    }

    /**
     * @param fileId the id the path gives, {@code namespace:name}
     * @param source the pack the file came from
     * @throws IllegalArgumentException if the file is not a valid slot definition
     */
    public static SlotDefinition parse(JsonElement json, String fileId, String source) {
        if (!json.isJsonObject()) throw new IllegalArgumentException("not a JSON object");
        JsonObject object = json.getAsJsonObject();
        for (String key : object.keySet()) {
            if (!KEYS.contains(key)) throw new IllegalArgumentException("unknown field " + key);
        }
        String policy = string(object, "merge_policy", "highest");
        if (!policy.equals("highest") && !policy.equals("add")) {
            throw new IllegalArgumentException("merge_policy must be highest or add, not " + policy);
        }
        int maxSize = integer(object, "max_size", 0);
        if (object.has("max_size") && maxSize < 1) throw new IllegalArgumentException("max_size must be at least 1");
        return new SlotDefinition(
                string(object, "id", fileId),
                integer(object, "size", 1),
                string(object, "icon", null),
                integer(object, "priority", 0),
                MergePolicy.valueOf(policy.toUpperCase(Locale.ROOT)),
                maxSize,
                source);
    }

    private static String string(JsonObject object, String key, String fallback) {
        if (!object.has(key)) return fallback;
        if (object.get(key) instanceof JsonPrimitive value && value.isString()) return value.getAsString();
        throw new IllegalArgumentException(key + " must be a string");
    }

    private static int integer(JsonObject object, String key, int fallback) {
        if (!object.has(key)) return fallback;
        if (object.get(key) instanceof JsonPrimitive value && value.isNumber()) {
            try {
                return value.getAsBigDecimal().intValueExact();
            } catch (ArithmeticException e) {
                throw new IllegalArgumentException(key + " must be a whole number");
            }
        }
        throw new IllegalArgumentException(key + " must be a number");
    }
}
