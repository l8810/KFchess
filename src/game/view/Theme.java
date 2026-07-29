package game.view;

import java.awt.Color;

/**
 * One palette for every surface the player sees - the rendered board scene and the Swing
 * windows around it. Kept here in {@code game.view} rather than beside the Swing classes
 * because {@link GameSceneRenderer} needs it too, and two half-matching palettes drifting
 * apart is exactly what this avoids.
 *
 * <p>Dark slate rather than pure black: the piece sprites carry their own drop shadows,
 * which vanish on #000 and read properly against a lifted background.
 */
public final class Theme {

    private Theme() {}

    /** Page background, behind everything. */
    public static final Color BACKGROUND = new Color(0x0E, 0x11, 0x17);

    /** Raised card surface - player panels, dialogs. */
    public static final Color SURFACE = new Color(0x18, 0x1D, 0x27);

    /** Second level up, for table headers and hovered rows. */
    public static final Color SURFACE_ALT = new Color(0x22, 0x28, 0x35);

    /** Hairline that separates a card from the background. */
    public static final Color BORDER = new Color(0x2E, 0x36, 0x46);

    public static final Color TEXT = new Color(0xE7, 0xEA, 0xF2);
    public static final Color TEXT_MUTED = new Color(0x8D, 0x97, 0xAB);

    /** Primary accent: titles, focus, the app's identity colour. */
    public static final Color ACCENT = new Color(0x56, 0xB6, 0xF2);

    /** Warm accent, reserved for scores and the winner caption. */
    public static final Color ACCENT_WARM = new Color(0xF5, 0xB7, 0x3C);

    /** Piece-colour swatches used in the player panels. */
    public static final Color SWATCH_WHITE = new Color(0xEC, 0xEF, 0xF6);
    public static final Color SWATCH_BLACK = new Color(0x39, 0x42, 0x54);

    /** Corner diameter shared by every card, so nothing looks hand-placed. */
    public static final int CARD_ARC = 14;
}
