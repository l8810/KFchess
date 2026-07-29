package game.view;

import game.config.GameConfig;

/**
 * Shared, lazily-built {@link AssetLoader} for the view tests. Loading every piece's
 * five animation states means reading and rescaling ~300 sprites, so the whole view
 * suite reuses one instance instead of paying that per test class.
 *
 * <p>Paths are relative to the project root, which is where the run scripts and the
 * app itself resolve {@code assets/} from.
 */
final class TestAssets {

    static final int BOARD_CELLS = 8;

    private static AssetLoader loader;

    private TestAssets() {}

    static synchronized AssetLoader loader() {
        if (loader == null) {
            loader = new AssetLoader(
                "assets/images/board.png", "assets/images/pieces",
                BOARD_CELLS, BOARD_CELLS, GameConfig.CELL_SIZE);
        }
        return loader;
    }
}
