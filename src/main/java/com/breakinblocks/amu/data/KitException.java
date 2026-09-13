package com.breakinblocks.amu.data;

import net.minecraft.util.IChatComponent;

public final class KitException extends Exception {
    private final IChatComponent component;

    public KitException(IChatComponent component) {
        super(component.getUnformattedText());
        this.component = component;
    }

    public IChatComponent component() {
        return component;
    }
}
