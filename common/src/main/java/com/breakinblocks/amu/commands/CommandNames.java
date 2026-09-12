package com.breakinblocks.amu.commands;

import com.breakinblocks.amu.AMU;
import com.breakinblocks.amu.config.AMUConfig;

public final class CommandNames {
    private CommandNames() {
    }

    public static String action(String command) {
        return "/" + (AMUConfig.get().registerToNamespace ? AMU.MOD_ID + " " : "") + command;
    }

    public static String root(String command) {
        String text = command.stripLeading();
        if (text.startsWith("/")) {
            text = text.substring(1);
        }
        String[] words = text.split("\\s+", 3);
        if (AMUConfig.get().registerToNamespace && words[0].equals(AMU.MOD_ID) && words.length > 1) {
            return words[1];
        }
        return words[0];
    }
}
