package game.rules;

import game.model.Board;
import game.model.Piece;
import game.model.Position;

import java.util.Set;

/**
 * Movement geometry for one kind of piece. Stateless: calculates legal
 * destinations from the given board and piece only. Never captures,
 * removes, moves, or otherwise mutates pieces.
 */
public interface PieceRules {
    Set<Position> legalDestinations(Board board, Piece piece);
}
