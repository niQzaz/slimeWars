package io.github.niqzaz.slimewars.game;

import com.badlogic.gdx.graphics.Color;

/** Semantic, read-only color values and common geometry in design units. */
final class UiTheme {
    static final Color BG=Color.valueOf("0C1C24"), BOARD=Color.valueOf("10272E"),
        PANEL=Color.valueOf("162D36"), BORDER=Color.valueOf("47676D"),
        WHITE=Color.valueOf("F3F7F9"), MUTED=Color.valueOf("B8CBD2"),
        MINT=Color.valueOf("83F1C0"), CORAL=Color.valueOf("FF9C88"),
        LILAC=Color.valueOf("C5BFE3"), INK=Color.valueOf("122733"),
        PROGRESS_TRACK=Color.valueOf("3E6267"), GOLD=Color.valueOf("FFE4A6"), RELAY=Color.valueOf("9EE6F2"),
        FORTRESS=Color.valueOf("D7C8FF");
    static final Color SURFACE_TOP=Color.valueOf("223E45"), SURFACE_BOTTOM=Color.valueOf("172D36"),
        PRIMARY_TOP=Color.valueOf("A9F6D0"), PRIMARY_BOTTOM=Color.valueOf("78D9B3"),
        PRIMARY_EDGE=Color.valueOf("BBF8DB"),
        DISABLED=Color.valueOf("1C3039"), DISABLED_BORDER=Color.valueOf("364C54"),
        DANGER_TOP=Color.valueOf("FFBDA9"), DANGER_BOTTOM=Color.valueOf("E79180"),
        NEUTRAL_TOP=Color.valueOf("DCD4F2"), NEUTRAL_BOTTOM=Color.valueOf("B8ABD8"),
        SHADOW=new Color(0.018f,0.038f,0.06f,.55f),
        DARK_PANEL=new Color(.030f,.067f,.09f,.91f),
        SCRIM=new Color(.022f,.038f,.058f,.83f),
        HUD_SHADE=new Color(.022f,.038f,.050f,.85f), HUD_CLEAR=new Color(.022f,.038f,.050f,0);
    static final float RADIUS=16, DIALOG_RADIUS=24, STROKE=2, FOCUS_STROKE=3,
        SPACE_SMALL=8, SPACE=16, SPACE_LARGE=24, PRESS_SECONDS=.10f;
    private UiTheme(){}
}
