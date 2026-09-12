package com.breakinblocks.amu.gametest;

import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.PlayerData;
import com.breakinblocks.amu.social.AfkTracker;
import com.breakinblocks.amu.social.ClientView;
import com.breakinblocks.amu.social.Messaging;
import net.minecraft.gametest.framework.GameTestHelper;

public final class SocialTests {
    private SocialTests() {
    }

    static void register(TestRegistrar tests) {
        tests.addIsolated("afk_marks_idle_player_and_clears_on_activity", SocialTests::afk);
        tests.add("ignore_and_reply_partner_tracking", SocialTests::messaging);
        tests.add("client_time_and_weather_overrides", SocialTests::clientView);
        tests.add("ptime_and_pweather_commands", SocialTests::clientViewCommands);
    }

    private static void afk(GameTestHelper helper) {
        TestCleanup cleanup = TestCleanup.attach(helper);
        AMUConfig.Afk config = AMUConfig.get().misc.afk;
        int original = config.timeoutSeconds;
        boolean originalBroadcast = config.broadcast;
        config.timeoutSeconds = 1;
        config.broadcast = false;
        cleanup.onFinish(() -> {
            config.timeoutSeconds = original;
            config.broadcast = originalBroadcast;
        });
        TestPlayer player = TestPlayer.join(helper);
        PlayerData data = player.data();
        helper.runAfterDelay(3, () -> {
            data.setLastActivity(System.currentTimeMillis() - 5000L);
            helper.succeedWhen(() -> {
                Check.assertTrue(helper, data.isAfk(), "idle player should be marked AFK");
                AfkTracker.onActivity(player.player());
                Check.assertFalse(helper, data.isAfk(), "activity clears AFK");
            });
        });
    }

    private static void messaging(GameTestHelper helper) {
        TestPlayer alice = TestPlayer.join(helper);
        TestPlayer bob = TestPlayer.join(helper);
        Check.isTrue(helper, Messaging.toggleIgnore(alice.player(), bob.id()), "first toggle adds the ignore");
        Check.isTrue(helper, Messaging.isIgnoring(alice.id(), bob.id()), "alice ignores bob");
        Check.isFalse(helper, Messaging.isIgnoring(bob.id(), alice.id()), "bob does not ignore alice");
        Messaging.sendPrivate(bob.player(), alice.player(), "hi");
        Check.equal(helper, bob.id(), alice.data().lastMessagePartner(), "alice's reply partner is bob");
        Check.equal(helper, alice.id(), bob.data().lastMessagePartner(), "bob's reply partner is alice");
        Check.isFalse(helper, Messaging.toggleIgnore(alice.player(), bob.id()), "second toggle removes the ignore");
        Check.isFalse(helper, Messaging.isIgnoring(alice.id(), bob.id()), "ignore cleared");
        helper.succeed();
    }

    private static void clientView(GameTestHelper helper) {
        TestPlayer player = TestPlayer.join(helper);
        ClientView.setTime(player.player(), 18000L);
        Check.equal(helper, 18000L, player.data().clientTime(), "client time stored");
        ClientView.setTime(player.player(), -1L);
        Check.equal(helper, -1L, player.data().clientTime(), "client time reset");
        ClientView.setWeather(player.player(), PlayerData.WeatherOverride.THUNDER);
        Check.equal(helper, PlayerData.WeatherOverride.THUNDER, player.data().clientWeather(), "client weather stored");
        ClientView.setWeather(player.player(), PlayerData.WeatherOverride.NONE);
        Check.equal(helper, PlayerData.WeatherOverride.NONE, player.data().clientWeather(), "client weather reset");
        helper.succeed();
    }

    private static void clientViewCommands(GameTestHelper helper) {
        TestPlayer player = TestPlayer.join(helper);
        player.run("ptime noon");
        Check.equal(helper, 6000L, player.data().clientTime(), "/ptime noon");
        player.run("ptime 1234");
        Check.equal(helper, 1234L, player.data().clientTime(), "/ptime with ticks");
        player.run("ptime reset");
        Check.equal(helper, -1L, player.data().clientTime(), "/ptime reset");
        player.run("pweather rain");
        Check.equal(helper, PlayerData.WeatherOverride.RAIN, player.data().clientWeather(), "/pweather rain");
        player.run("pweather reset");
        Check.equal(helper, PlayerData.WeatherOverride.NONE, player.data().clientWeather(), "/pweather reset");
        helper.succeed();
    }
}
