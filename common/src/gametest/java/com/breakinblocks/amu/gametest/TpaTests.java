package com.breakinblocks.amu.gametest;

import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.teleport.TeleportRequests;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;

public final class TpaTests {
    private TpaTests() {}

    static void register(TestRegistrar tests) {
        tests.add("tpa_creates_request_and_target_accepts", TpaTests::acceptByTarget);
        tests.add("tpa_accept_by_other_player_ignored", TpaTests::acceptByOther);
        tests.add("tpa_deny_by_target_removes_request", TpaTests::denyByTarget);
        tests.add("tpahere_moves_target_to_source", TpaTests::tpaHere);
        tests.add("tptoggle_blocks_incoming_requests", TpaTests::toggleBlocks);
        tests.add("tpauto_accepts_immediately", TpaTests::autoAccept);
        tests.add("request_expires_after_timeout", TpaTests::expires);
    }

    private static void acceptByTarget(GameTestHelper helper) {
        TestPlayer source = TestPlayer.join(helper);
        TestPlayer target = TestPlayer.join(helper);
        target.moveTo(helper, new BlockPos(6, 1, 6));
        source.run("tpa " + target.name());
        Optional<TeleportRequests.Request> request = TeleportRequests.find(source.id(), target.id());
        Check.isTrue(helper, request.isPresent(), "request should exist after /tpa");
        target.run("tpaccept " + request.get().id());
        Check.isTrue(helper, TeleportRequests.get(request.get().id()).isEmpty(), "request removed after accept");
        Check.isTrue(helper, source.isAt(target.player().blockPosition()), "source moved to target");
        helper.succeed();
    }

    private static void acceptByOther(GameTestHelper helper) {
        TestPlayer source = TestPlayer.join(helper);
        TestPlayer target = TestPlayer.join(helper);
        TestPlayer other = TestPlayer.join(helper);
        target.moveTo(helper, new BlockPos(6, 1, 6));
        BlockPos before = source.player().blockPosition();
        source.run("tpa " + target.name());
        TeleportRequests.Request request =
                TeleportRequests.find(source.id(), target.id()).orElseThrow();
        other.run("tpaccept " + request.id());
        Check.isTrue(
                helper,
                TeleportRequests.get(request.id()).isPresent(),
                "request must survive an accept from a non-target");
        Check.isTrue(helper, source.isAt(before), "source must not move");
        helper.succeed();
    }

    private static void denyByTarget(GameTestHelper helper) {
        TestPlayer source = TestPlayer.join(helper);
        TestPlayer target = TestPlayer.join(helper);
        TestPlayer other = TestPlayer.join(helper);
        source.run("tpa " + target.name());
        TeleportRequests.Request request =
                TeleportRequests.find(source.id(), target.id()).orElseThrow();
        other.run("tpdeny " + request.id());
        Check.isTrue(helper, TeleportRequests.get(request.id()).isPresent(), "deny from a non-target is ignored");
        target.run("tpdeny " + request.id());
        Check.isTrue(helper, TeleportRequests.get(request.id()).isEmpty(), "deny from the target removes the request");
        helper.succeed();
    }

    private static void tpaHere(GameTestHelper helper) {
        TestPlayer source = TestPlayer.join(helper);
        TestPlayer target = TestPlayer.join(helper);
        source.moveTo(helper, new BlockPos(7, 1, 2));
        target.moveTo(helper, new BlockPos(1, 1, 7));
        source.run("tpahere " + target.name());
        TeleportRequests.Request request =
                TeleportRequests.find(source.id(), target.id()).orElseThrow();
        Check.isTrue(helper, request.here(), "request flagged as here");
        target.run("tpaccept " + request.id());
        Check.isTrue(helper, target.isAt(source.player().blockPosition()), "target moved to source");
        helper.succeed();
    }

    private static void toggleBlocks(GameTestHelper helper) {
        TestPlayer source = TestPlayer.join(helper);
        TestPlayer target = TestPlayer.join(helper);
        target.run("tptoggle");
        Check.isTrue(helper, target.data().tpaDisabled(), "tptoggle disables requests");
        source.run("tpa " + target.name());
        Check.isTrue(helper, TeleportRequests.find(source.id(), target.id()).isEmpty(), "no request while disabled");
        target.run("tptoggle");
        source.run("tpa " + target.name());
        Check.isTrue(
                helper,
                TeleportRequests.find(source.id(), target.id()).isPresent(),
                "request allowed after re-enabling");
        helper.succeed();
    }

    private static void autoAccept(GameTestHelper helper) {
        TestPlayer source = TestPlayer.join(helper);
        TestPlayer target = TestPlayer.join(helper);
        target.op();
        target.moveTo(helper, new BlockPos(6, 1, 6));
        target.run("tpauto @a[name=" + source.name() + "]");
        Check.isTrue(helper, target.data().tpaAutoAccept().contains(source.id()), "tpauto stored the source");
        source.run("tpa " + target.name());
        Check.isTrue(
                helper,
                TeleportRequests.find(source.id(), target.id()).isEmpty(),
                "auto-accepted request leaves nothing pending");
        Check.isTrue(helper, source.isAt(target.player().blockPosition()), "source moved immediately");
        helper.succeed();
    }

    private static void expires(GameTestHelper helper) {
        TestPlayer source = TestPlayer.join(helper);
        TestPlayer target = TestPlayer.join(helper);
        long timeout = AMUConfig.get().teleportation.tpa.requestTimeout * 1000L;
        TeleportRequests.Request fresh = TeleportRequests.create(source.id(), target.id(), false);
        TeleportRequests.Request stale =
                TeleportRequests.create(target.id(), source.id(), false, System.currentTimeMillis() - timeout - 1000L);
        helper.succeedWhen(() -> {
            Check.assertTrue(helper, TeleportRequests.get(stale.id()).isEmpty(), "stale request should expire");
            Check.assertTrue(helper, TeleportRequests.get(fresh.id()).isPresent(), "fresh request should remain");
            TeleportRequests.remove(fresh.id());
        });
    }
}
