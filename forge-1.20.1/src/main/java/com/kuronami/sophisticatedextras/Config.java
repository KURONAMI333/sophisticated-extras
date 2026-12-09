package com.kuronami.sophisticatedextras;

import net.minecraftforge.common.ForgeConfigSpec;

/**
 * サーバー側の設定。ワールドごとではなく、この MOD 全体の既定として持つ。
 */
public final class Config {

    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

    public static final ForgeConfigSpec.BooleanValue AUTO_DISPLAY_ENABLED = BUILDER
            .comment("Automatically show the most abundant item on the front of a Sophisticated Storage block.")
            .define("autoDisplayEnabled", true);

    public static final ForgeConfigSpec.BooleanValue MAGNET_RANGE_ENABLED = BUILDER
            .comment("Allow lowering each magnet upgrade's pickup range below the server magnet range.")
            .define("magnetRangeEnabled", true);

    public static final ForgeConfigSpec.BooleanValue FILTER_FACES_ENABLED = BUILDER
            .comment("Allow restricting a filter upgrade to selected block faces.")
            .define("filterFacesEnabled", true);

    public static final ForgeConfigSpec.BooleanValue CHEST_AUTO_MERGE = BUILDER
            .comment("Automatically merge a newly placed Sophisticated Storage chest with an adjacent single chest. Sneaking while placing against another chest still merges.")
            .define("chestAutoMerge", true);

    public static final ForgeConfigSpec.BooleanValue CONTROLLER_LIST_ENABLED = BUILDER
            .comment("Open the combined storage list by right-clicking a controller with an empty hand.")
            .define("controllerListEnabled", true);

    public static final ForgeConfigSpec SPEC = BUILDER.build();

    private Config() {
    }
}
