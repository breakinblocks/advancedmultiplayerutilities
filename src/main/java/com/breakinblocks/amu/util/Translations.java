package com.breakinblocks.amu.util;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.IChatComponent;

public final class Translations {
    private static final Map<String, String> ENGLISH = load();
    private static final Pattern FORMAT = Pattern.compile("%(?:(\\d+)\\$)?([A-Za-z%]|$)");

    private Translations() {}

    public static IChatComponent translatable(String key, Object... args) {
        String fallback = ENGLISH.get(key);
        return fallback == null ? new ChatComponentTranslation(key, args) : format(fallback, args);
    }

    public static String text(String key, Object... args) {
        return translatable(key, args).getUnformattedText();
    }

    public static boolean hasKey(String key) {
        return ENGLISH.containsKey(key);
    }

    private static IChatComponent format(String template, Object[] args) {
        IChatComponent result = new ChatComponentText("");
        Matcher matcher = FORMAT.matcher(template);
        int last = 0;
        int next = 0;
        while (matcher.find()) {
            if (matcher.start() > last) {
                result.appendSibling(new ChatComponentText(template.substring(last, matcher.start())));
            }
            String type = matcher.group(2);
            if ("%".equals(type)) {
                result.appendSibling(new ChatComponentText("%"));
            } else if ("s".equals(type)) {
                int index = matcher.group(1) == null ? next++ : Integer.parseInt(matcher.group(1)) - 1;
                result.appendSibling(argument(args, index));
            } else {
                result.appendSibling(new ChatComponentText(matcher.group()));
            }
            last = matcher.end();
        }
        if (last < template.length()) {
            result.appendSibling(new ChatComponentText(template.substring(last)));
        }
        return result;
    }

    private static IChatComponent argument(Object[] args, int index) {
        if (index < 0 || index >= args.length) {
            return new ChatComponentText("");
        }
        Object value = args[index];
        return value instanceof IChatComponent
                ? ((IChatComponent) value).createCopy()
                : new ChatComponentText(String.valueOf(value));
    }

    private static Map<String, String> load() {
        InputStream stream = Translations.class.getResourceAsStream("/assets/amu/lang/en_us.json");
        if (stream == null) {
            throw new IllegalStateException("Missing AMU English translations");
        }
        try (InputStreamReader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            Map<String, String> result = new HashMap<>();
            for (Map.Entry<String, JsonElement> entry :
                    new JsonParser().parse(reader).getAsJsonObject().entrySet()) {
                result.put(entry.getKey(), entry.getValue().getAsString());
            }
            return Collections.unmodifiableMap(result);
        } catch (IOException e) {
            throw new IllegalStateException("Could not load AMU English translations", e);
        }
    }
}
