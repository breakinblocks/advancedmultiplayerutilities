package com.breakinblocks.amu.data;

import net.minecraft.util.text.ITextComponent;

public final class KitException extends Exception {
    private final ITextComponent component;

    public KitException(ITextComponent component) {
        super(component.getUnformattedText());
        this.component = component;
    }

    public ITextComponent component() {
        return component;
    }
}
