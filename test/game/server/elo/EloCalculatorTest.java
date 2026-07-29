package game.server.elo;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class EloCalculatorTest {

    @Test
    public void equalRatingsWithDefaultKFactor() {
        EloCalculator.Result result = EloCalculator.afterGame(1200, 1200);
        assertEquals(1216, result.getNewWinnerRating());
        assertEquals(1184, result.getNewLoserRating());
    }

    @Test
    public void underdogWinningGainsMoreThanAnEvenMatch() {
        // Winner (1000) beats a much higher-rated loser (1400): should gain close to the full K factor.
        EloCalculator.Result upset = EloCalculator.afterGame(1000, 1400);
        EloCalculator.Result even = EloCalculator.afterGame(1200, 1200);
        int upsetGain = upset.getNewWinnerRating() - 1000;
        int evenGain = even.getNewWinnerRating() - 1200;
        assertTrue(upsetGain > evenGain);
    }

    @Test
    public void favoriteWinningGainsLessThanAnEvenMatch() {
        // Winner (1400) beats a much lower-rated loser (1000): should gain very little.
        EloCalculator.Result expected = EloCalculator.afterGame(1400, 1000);
        EloCalculator.Result even = EloCalculator.afterGame(1200, 1200);
        int expectedGain = expected.getNewWinnerRating() - 1400;
        int evenGain = even.getNewWinnerRating() - 1200;
        assertTrue(expectedGain < evenGain);
        assertTrue(expectedGain >= 0);
    }

    @Test
    public void loserAlwaysLosesRating() {
        EloCalculator.Result result = EloCalculator.afterGame(1300, 1100);
        assertTrue(result.getNewLoserRating() < 1100);
    }

    @Test
    public void customKFactorScalesTheChange() {
        EloCalculator.Result smallK = EloCalculator.afterGame(1200, 1200, 16);
        EloCalculator.Result bigK = EloCalculator.afterGame(1200, 1200, 64);
        int smallGain = smallK.getNewWinnerRating() - 1200;
        int bigGain = bigK.getNewWinnerRating() - 1200;
        assertEquals(8, smallGain);
        assertEquals(32, bigGain);
    }
}
