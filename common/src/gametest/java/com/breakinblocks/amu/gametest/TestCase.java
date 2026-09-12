package com.breakinblocks.amu.gametest;

import com.google.gson.JsonParser;
import net.minecraft.gametest.framework.GameTestHelper;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;

public record TestCase(String name, String batch, int maxTicks, Consumer<GameTestHelper> body) {
    public TestCase {
        String resource = "/data/amu/test_instance/" + name + ".json";
        var stream = TestCase.class.getResourceAsStream(resource);
        if (stream == null) {
            throw new IllegalStateException("Missing test definition " + resource);
        }
        try (var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            var definition = JsonParser.parseReader(reader).getAsJsonObject();
            if (!definition.get("function").getAsString().equals("amu:" + name)
                    || !definition.get("environment").getAsString().equals(batch.replace("amu.", "amu:"))
                    || definition.get("max_ticks").getAsInt() != maxTicks) {
                throw new IllegalStateException("Test definition does not match registration: " + resource);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read test definition " + resource, e);
        }
    }
}
