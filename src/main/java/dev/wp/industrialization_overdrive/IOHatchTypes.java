package dev.wp.industrialization_overdrive;

import aztech.modern_industrialization.machines.multiblocks.HatchType;
import aztech.modern_industrialization.machines.multiblocks.HatchTypes;

public final class IOHatchTypes {
    private IOHatchTypes() {
    }

    public static final HatchType MIXED_INPUT = HatchTypes.register(
            IO.id("mixed_input"), IO.text().mixedInputHatch());
    public static final HatchType MIXED_OUTPUT = HatchTypes.register(
            IO.id("mixed_output"), IO.text().mixedOutputHatch());

    public static void init() {
    }
}
