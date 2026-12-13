package com.breakinblocks.amu.integration;

import com.breakinblocks.amu.gametest.Check;
import com.breakinblocks.amu.gametest.TestRegistrar;
import java.util.Optional;
import java.util.OptionalInt;
import net.minecraft.server.level.ServerPlayer;

public final class PermissionRegressionTests {
    public record Value(boolean present) {
        public OptionalInt asInteger() {
            return present ? OptionalInt.of(7) : OptionalInt.empty();
        }

        public Optional<Boolean> asBoolean() {
            return present ? Optional.of(true) : Optional.empty();
        }
    }

    public static Value getPermissionValue(ServerPlayer player, String node) {
        return new Value(node.equals("configured"));
    }

    public static void register(TestRegistrar tests) {
        tests.add("regression_ftb_optional_integer_contract", helper -> {
            try {
                var provider = new FTBRanksPermissions(
                        PermissionRegressionTests.class.getMethod(
                                "getPermissionValue", ServerPlayer.class, String.class),
                        Value.class.getMethod("asInteger"),
                        Value.class.getMethod("asBoolean"));
                Check.equal(
                        helper,
                        7,
                        provider.getInt(null, 3, "configured"),
                        "FTB OptionalInt overrides configured default");
                Check.equal(
                        helper, 3, provider.getInt(null, 3, "missing"), "Absent integer retains configured default");
                Check.isTrue(helper, provider.getBool(null, false, "configured"), "Boolean Optional remains supported");
                Check.isFalse(
                        helper, provider.getBool(null, false, "missing"), "Absent boolean retains configured default");
                helper.succeed();
            } catch (ReflectiveOperationException e) {
                throw new RuntimeException(e);
            }
        });
    }
}
