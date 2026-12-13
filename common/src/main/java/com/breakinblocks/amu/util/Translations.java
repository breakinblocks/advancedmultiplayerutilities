package com.breakinblocks.amu.util;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;

public final class Translations {
    private static final Map<String, String> ENGLISH = load();
    private static final Pattern FORMAT = Pattern.compile("%(?:(\\d+)\\$)?([A-Za-z%]|$)");

    private Translations() {}

    public static MutableComponent translatable(String key, Object... args) {
        String fallback = ENGLISH.get(key);
        return fallback == null ? new TranslatableComponent(key, args) : format(fallback, args);
    }

    public static boolean hasKey(String key) {
        return ENGLISH.containsKey(key);
    }

    private static MutableComponent format(String template, Object[] args) {
        MutableComponent result = new TextComponent("");
        Matcher matcher = FORMAT.matcher(template);
        int last = 0;
        int next = 0;
        while (matcher.find()) {
            if (matcher.start() > last) {
                result.append(new TextComponent(template.substring(last, matcher.start())));
            }
            String type = matcher.group(2);
            if ("%".equals(type)) {
                result.append(new TextComponent("%"));
            } else if ("s".equals(type)) {
                int index = matcher.group(1) == null ? next++ : Integer.parseInt(matcher.group(1)) - 1;
                result.append(argument(args, index));
            } else {
                result.append(new TextComponent(matcher.group()));
            }
            last = matcher.end();
        }
        if (last < template.length()) {
            result.append(new TextComponent(template.substring(last)));
        }
        return result;
    }

    private static Component argument(Object[] args, int index) {
        if (index < 0 || index >= args.length) {
            return new TextComponent("");
        }
        Object value = args[index];
        return value instanceof Component component ? component : new TextComponent(String.valueOf(value));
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
