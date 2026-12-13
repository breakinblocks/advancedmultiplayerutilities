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
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextComponentTranslation;

public final class Translations {
    private static final Map<String, String> ENGLISH = load();
    private static final Pattern FORMAT = Pattern.compile("%(?:(\\d+)\\$)?([A-Za-z%]|$)");

    private Translations() {}

    public static ITextComponent translatable(String key, Object... args) {
        String fallback = ENGLISH.get(key);
        return fallback == null ? new TextComponentTranslation(key, args) : format(fallback, args);
    }

    public static String text(String key, Object... args) {
        return translatable(key, args).getUnformattedText();
    }

    public static boolean hasKey(String key) {
        return ENGLISH.containsKey(key);
    }

    private static ITextComponent format(String template, Object[] args) {
        ITextComponent result = new TextComponentString("");
        Matcher matcher = FORMAT.matcher(template);
        int last = 0;
        int next = 0;
        while (matcher.find()) {
            if (matcher.start() > last) {
                result.appendSibling(new TextComponentString(template.substring(last, matcher.start())));
            }
            String type = matcher.group(2);
            if ("%".equals(type)) {
                result.appendSibling(new TextComponentString("%"));
            } else if ("s".equals(type)) {
                int index = matcher.group(1) == null ? next++ : Integer.parseInt(matcher.group(1)) - 1;
                result.appendSibling(argument(args, index));
            } else {
                result.appendSibling(new TextComponentString(matcher.group()));
            }
            last = matcher.end();
        }
        if (last < template.length()) {
            result.appendSibling(new TextComponentString(template.substring(last)));
        }
        return result;
    }

    private static ITextComponent argument(Object[] args, int index) {
        if (index < 0 || index >= args.length) {
            return new TextComponentString("");
        }
        Object value = args[index];
        return value instanceof ITextComponent
                ? ((ITextComponent) value).createCopy()
                : new TextComponentString(String.valueOf(value));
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
