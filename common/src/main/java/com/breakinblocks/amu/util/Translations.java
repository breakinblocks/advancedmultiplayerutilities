package com.breakinblocks.amu.util;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

public final class Translations {
    private static final Map<String, String> ENGLISH = load();

    private Translations() {}

    public static MutableComponent translatable(String key, Object... args) {
        String fallback = ENGLISH.get(key);
        return fallback == null
                ? Component.translatable(key, args)
                : Component.translatableWithFallback(key, fallback, args);
    }

    private static Map<String, String> load() {
        var stream = Translations.class.getResourceAsStream("/assets/amu/lang/en_us.json");
        if (stream == null) {
            throw new IllegalStateException("Missing AMU English translations");
        }
        try (var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            Map<String, String> result = new HashMap<>();
            JsonParser.parseReader(reader)
                    .getAsJsonObject()
                    .entrySet()
                    .forEach(
                            entry -> result.put(entry.getKey(), entry.getValue().getAsString()));
            return Map.copyOf(result);
        } catch (IOException e) {
            throw new IllegalStateException("Could not load AMU English translations", e);
        }
    }
}
