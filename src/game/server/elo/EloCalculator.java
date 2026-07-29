package game.server.elo;

/** Standard ELO rating update after a decided game (no draw rule exists in this project). */
public final class EloCalculator {

    public static final int DEFAULT_K_FACTOR = 32;

    private EloCalculator() {}

    public static final class Result {
        private final int newWinnerRating;
        private final int newLoserRating;

        Result(int newWinnerRating, int newLoserRating) {
            this.newWinnerRating = newWinnerRating;
            this.newLoserRating = newLoserRating;
        }

        public int getNewWinnerRating() { return newWinnerRating; }
        public int getNewLoserRating() { return newLoserRating; }
    }

    public static Result afterGame(int winnerRatingBefore, int loserRatingBefore) {
        return afterGame(winnerRatingBefore, loserRatingBefore, DEFAULT_K_FACTOR);
    }

    public static Result afterGame(int winnerRatingBefore, int loserRatingBefore, int kFactor) {
        double expectedWinner = 1.0 / (1.0 + Math.pow(10, (loserRatingBefore - winnerRatingBefore) / 400.0));
        int newWinner = (int) Math.round(winnerRatingBefore + kFactor * (1 - expectedWinner));
        int newLoser = (int) Math.round(loserRatingBefore + kFactor * (0 - (1 - expectedWinner)));
        return new Result(newWinner, newLoser);
    }
}
