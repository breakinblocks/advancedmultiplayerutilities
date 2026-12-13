package com.breakinblocks.amu.teleport;

import com.breakinblocks.amu.config.AMUConfig;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

public final class DimensionFilter {
    private static Matcher rtpBlacklist;
    private static Matcher rtpWhitelist;
    private static Matcher blacklistFrom;
    private static Matcher blacklistTo;

    private DimensionFilter() {}

    public static boolean isRtpAllowed(ResourceKey<Level> dimension) {
        ResourceLocation id = dimension.location();
        return !rtpBlacklist().test(id)
                && (rtpWhitelist().isEmpty() || rtpWhitelist().test(id));
    }

    public static boolean isAllowedFrom(ResourceKey<Level> dimension) {
        return !blacklistFrom().test(dimension.location());
    }

    public static boolean isAllowedTo(ResourceKey<Level> dimension) {
        return !blacklistTo().test(dimension.location());
    }

    public static void clearCaches() {
        rtpBlacklist = null;
        rtpWhitelist = null;
        blacklistFrom = null;
        blacklistTo = null;
    }

    private static Matcher rtpBlacklist() {
        if (rtpBlacklist == null) {
            rtpBlacklist = new Matcher(AMUConfig.get().teleportation.rtp.dimensionBlacklist);
        }
        return rtpBlacklist;
    }

    private static Matcher rtpWhitelist() {
        if (rtpWhitelist == null) {
            rtpWhitelist = new Matcher(AMUConfig.get().teleportation.rtp.dimensionWhitelist);
        }
        return rtpWhitelist;
    }

    private static Matcher blacklistFrom() {
        if (blacklistFrom == null) {
            blacklistFrom = new Matcher(AMUConfig.get().teleportation.blacklists.from);
        }
        return blacklistFrom;
    }

    private static Matcher blacklistTo() {
        if (blacklistTo == null) {
            blacklistTo = new Matcher(AMUConfig.get().teleportation.blacklists.to);
        }
        return blacklistTo;
    }

    private static final class Matcher implements Predicate<ResourceLocation> {
        private final Set<String> namespaces = new HashSet<>();
        private final Set<ResourceLocation> ids = new HashSet<>();

        Matcher(Collection<String> entries) {
            for (String entry : entries) {
                if (entry.endsWith(":*")) {
                    namespaces.add(entry.substring(0, entry.length() - 2));
                } else {
                    ResourceLocation id = ResourceLocation.tryParse(entry);
                    if (id != null) {
                        ids.add(id);
                    }
                }
            }
        }

        boolean isEmpty() {
            return namespaces.isEmpty() && ids.isEmpty();
        }

        @Override
        public boolean test(ResourceLocation id) {
            return ids.contains(id) || namespaces.contains(id.getNamespace());
        }
    }
}
