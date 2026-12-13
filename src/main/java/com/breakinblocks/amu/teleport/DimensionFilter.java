package com.breakinblocks.amu.teleport;

import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.util.Dimensions;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

public final class DimensionFilter {
    private static Matcher rtpBlacklist;
    private static Matcher rtpWhitelist;
    private static Matcher blacklistFrom;
    private static Matcher blacklistTo;

    private DimensionFilter() {}

    public static boolean isRtpAllowed(int dimension) {
        return !rtpBlacklist().test(dimension)
                && (rtpWhitelist().isEmpty() || rtpWhitelist().test(dimension));
    }

    public static boolean isAllowedFrom(int dimension) {
        return !blacklistFrom().test(dimension);
    }

    public static boolean isAllowedTo(int dimension) {
        return !blacklistTo().test(dimension);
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

    private static final class Matcher {
        private final Set<Integer> ids = new HashSet<>();
        private boolean all;

        Matcher(Collection<String> entries) {
            for (String entry : entries) {
                if ("*".equals(entry.trim())) {
                    all = true;
                    continue;
                }
                Integer id = Dimensions.parse(entry);
                if (id != null) {
                    ids.add(id);
                }
            }
        }

        boolean isEmpty() {
            return !all && ids.isEmpty();
        }

        boolean test(int dimension) {
            return all || ids.contains(dimension);
        }
    }
}
