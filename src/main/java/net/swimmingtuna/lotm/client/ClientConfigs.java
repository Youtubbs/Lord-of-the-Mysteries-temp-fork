package net.swimmingtuna.lotm.client;

import net.minecraftforge.common.ForgeConfigSpec;

/**
 * Client configuration.
 */
public class ClientConfigs {
    public static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();
    public static final ForgeConfigSpec.ConfigValue<SpiritualityBarOverlay.Display> SPIRITUALITY_BAR_DISPLAY;
    public static final ForgeConfigSpec.ConfigValue<Integer> SPIRITUALITY_BAR_Y_OFFSET;
    public static final ForgeConfigSpec.ConfigValue<Integer> SPIRITUALITY_BAR_X_OFFSET;
    public static final ForgeConfigSpec.ConfigValue<Boolean> SPIRITUALITY_BAR_TEXT_VISIBLE;
    public static final ForgeConfigSpec.ConfigValue<SpiritualityBarOverlay.Anchor> SPIRITUALITY_BAR_ANCHOR;
    public static final ForgeConfigSpec.IntValue SHOW_PROPHECY_AMOUNT = BUILDER.defineInRange("showProphecyAmount", -1, -1, 256);
    public static final ForgeConfigSpec.ConfigValue<OverlayPosition> LUCK_OVERLAY_POSITION;

    /** Toggle for the client ribbon overlay drawn during divination. */
    public static final ForgeConfigSpec.BooleanValue DIVINATION_RIBBON_ENABLED;

    public static final ForgeConfigSpec SPEC;

    static {
        SPIRITUALITY_BAR_DISPLAY = BUILDER.defineEnum("spiritualityBarDisplay", SpiritualityBarOverlay.Display.CONTEXTUAL);
        SPIRITUALITY_BAR_Y_OFFSET = BUILDER.define("manaBarYOffset", 0);
        SPIRITUALITY_BAR_X_OFFSET = BUILDER.define("manaBarXOffset", 0);
        SPIRITUALITY_BAR_TEXT_VISIBLE = BUILDER.define("manaBarTextVisible", true);
        SPIRITUALITY_BAR_ANCHOR = BUILDER.defineEnum("manaBarAnchor", SpiritualityBarOverlay.Anchor.HUNGER);

        LUCK_OVERLAY_POSITION = BUILDER
                .comment("Position of the Luck overlays (Perception and Prophesizing)")
                .defineEnum("luckOverlayPosition", OverlayPosition.TOP_RIGHT);

        DIVINATION_RIBBON_ENABLED = BUILDER
                .comment("If true, the client will render the divination path ribbon when Spirit Vision is active and updates arrive.")
                .define("divinationRibbonEnabled", true);

        SPEC = BUILDER.build();
    }

    public enum OverlayPosition {
        TOP_LEFT,
        TOP_RIGHT,
    }
}
