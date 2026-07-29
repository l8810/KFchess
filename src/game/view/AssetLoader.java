package game.view;

import game.model.PieceColor;
import game.model.PieceKind;
import game.model.PieceState;

import java.awt.Color;
import java.awt.Dimension;
import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Loads the board background and every piece's animation clips once at
 * startup, and hands out ready-to-draw {@link Img} frames from then on.
 * Nothing here knows about game rules, time, or selection - only pixels.
 */
public final class AssetLoader {

    /** Pieces are drawn smaller than a full cell, so neighboring pieces don't touch. */
    private static final float PIECE_SCALE = 0.72f;
    private static final Color TRANSPARENT = new Color(0, 0, 0, 0);

    private final Img boardImage;
    private final Map<String, AnimationClip> clips = new HashMap<>();
    private final int pieceSize;

    public AssetLoader(String boardImagePath, String piecesRootPath, int boardWidth, int boardHeight, int cellSize) {
        this.boardImage = new Img().read(
            boardImagePath, new Dimension(boardWidth * cellSize, boardHeight * cellSize), false, null);
        this.pieceSize = Math.round(cellSize * PIECE_SCALE);
        loadAllPieceAnimations(piecesRootPath);
    }

    /** A fresh copy of the board background, safe to draw pieces onto without affecting future frames. */
    public Img freshBoardCanvas() {
        return boardImage.copy();
    }

    /** Pixel width/height every returned piece frame is padded to - use this to center it inside a cell. */
    public int getPieceSize() { return pieceSize; }

    public Img frameFor(PieceKind kind, PieceColor color, PieceState state, long stateElapsedMillis) {
        AnimationClip clip = clips.get(clipKey(kind, color, state));
        if (clip == null) {
            throw new IllegalStateException("No animation loaded for " + kind + "/" + color + "/" + state);
        }
        return clip.frameAt(stateElapsedMillis);
    }

    private void loadAllPieceAnimations(String piecesRootPath) {
        for (PieceKind kind : PieceKind.values()) {
            for (PieceColor color : PieceColor.values()) {
                String code = pieceCode(kind, color);
                loadState(piecesRootPath, code, kind, color, PieceState.IDLE, "idle");
                loadState(piecesRootPath, code, kind, color, PieceState.MOVING, "move");
                loadState(piecesRootPath, code, kind, color, PieceState.JUMPING, "jump");
                loadState(piecesRootPath, code, kind, color, PieceState.SHORT_REST, "short_rest");
                loadState(piecesRootPath, code, kind, color, PieceState.LONG_REST, "long_rest");
            }
        }
    }

    private void loadState(String root, String code, PieceKind kind, PieceColor color,
                            PieceState state, String folderName) {
        String statePath = root + "/" + code + "/states/" + folderName;
        AnimationConfig config = AnimationConfig.load(statePath + "/config.json");
        List<Img> frames = loadFrames(statePath + "/sprites");
        clips.put(clipKey(kind, color, state), new AnimationClip(frames, config.framesPerSecond(), config.isLoop()));
    }

    private List<Img> loadFrames(String spritesDir) {
        List<Img> frames = new ArrayList<>();
        for (int i = 1; ; i++) {
            File file = new File(spritesDir + "/" + i + ".png");
            if (!file.exists()) break;
            frames.add(loadFrame(file));
        }
        if (frames.isEmpty()) throw new IllegalStateException("No sprite frames found in " + spritesDir);
        return frames;
    }

    /**
     * Loads one sprite scaled to fit inside pieceSize x pieceSize (aspect
     * preserved), then pads it onto a fixed, fully transparent pieceSize x
     * pieceSize canvas. Without this padding, frames whose source images
     * have slightly different proportions come back at slightly different
     * pixel sizes, and swapping between them during animation reads as the
     * piece jittering in place instead of holding still.
     */
    private Img loadFrame(File file) {
        Img scaled = new Img().read(file.getPath(), new Dimension(pieceSize, pieceSize), true, null);
        Img padded = Img.blank(pieceSize, pieceSize, TRANSPARENT);
        int offsetX = (pieceSize - scaled.get().getWidth()) / 2;
        int offsetY = (pieceSize - scaled.get().getHeight()) / 2;
        scaled.drawOn(padded, offsetX, offsetY);
        return padded;
    }

    private static String clipKey(PieceKind kind, PieceColor color, PieceState state) {
        return pieceCode(kind, color) + "/" + state;
    }

    /** Folder naming used by the course asset pack: piece letter (K/Q/R/B/N/P) + color letter (W/B). */
    private static String pieceCode(PieceKind kind, PieceColor color) {
        return "" + kind.getLetter() + (color == PieceColor.WHITE ? 'W' : 'B');
    }
}
