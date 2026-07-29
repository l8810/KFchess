package game.view;

import game.engine.GameSnapshot;

/** Turns a read-only {@link GameSnapshot} into a drawable {@link Img}. Never touches Board, Piece, or GameEngine. */
public interface Renderer {
    Img render(GameSnapshot snapshot);
}
