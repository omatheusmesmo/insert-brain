package dev.omatheusmesmo.insertbrain;

import dev.omatheusmesmo.insertbrain.Attempt.End;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class AttemptTest {

    private static final int POLE = 3161;

    @Test
    @DisplayName("getting further is worth more than being quick")
    void distanceBeatsTime() {
        Attempt further = new Attempt(End.DIED, 1_000, 1_500);
        Attempt quicker = new Attempt(End.DIED, 800, 400);

        assertTrue(further.levelScore() > quicker.levelScore());
    }

    @Test
    @DisplayName("a slow finish is worth more than a quick death next to the pole")
    void finishingBeatsAlmostFinishing() {
        Attempt slowFinish = new Attempt(End.FINISHED, POLE, 7_000);
        Attempt quickDeath = new Attempt(End.DIED, POLE - 10, 1_200);

        assertTrue(slowFinish.levelScore() > quickDeath.levelScore());
    }

    @Test
    @DisplayName("each screen that is left before the level counts")
    void screensCount() {
        double selection = new Attempt(End.STUCK_AT_THE_SELECTION, 0, 240).menuScore();
        double title = new Attempt(End.STUCK_AT_THE_TITLE, 0, 240).menuScore();
        double level = new Attempt(End.FINISHED, 0, 100).menuScore();

        assertTrue(selection < title && title < level);
    }
}
