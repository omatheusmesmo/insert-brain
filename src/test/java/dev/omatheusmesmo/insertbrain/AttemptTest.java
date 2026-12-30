package dev.omatheusmesmo.insertbrain;

import dev.omatheusmesmo.insertbrain.Attempt.End;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AttemptTest {

    private static final int POLE = 3161;

    @Test
    @DisplayName("getting further is worth more than being quick")
    void distanceBeatsTime() {
        Attempt further = new Attempt(End.DIED, 1_000, 1_500, 0);
        Attempt quicker = new Attempt(End.DIED, 800, 400, 0);

        assertTrue(further.levelScore() > quicker.levelScore());
    }

    @Test
    @DisplayName("a slow finish is worth more than a quick death next to the pole")
    void finishingBeatsAlmostFinishing() {
        Attempt slowFinish = new Attempt(End.FINISHED, POLE, 7_000, 0);
        Attempt quickDeath = new Attempt(End.DIED, POLE - 10, 1_200, 0);

        assertTrue(slowFinish.levelScore() > quickDeath.levelScore());
    }

    @Test
    @DisplayName("each screen that is left before the level counts")
    void screensCount() {
        double selection = new Attempt(End.STUCK_AT_THE_SELECTION, 0, 240, 0).menuScore();
        double title = new Attempt(End.STUCK_AT_THE_TITLE, 0, 240, 0).menuScore();
        double level = new Attempt(End.FINISHED, 0, 100, 0).menuScore();

        assertTrue(selection < title && title < level);
    }

    @Test
    @DisplayName("finishing a quarter of the tries is worth more than always dying next to the pole")
    void finishingSometimesBeatsNeverFinishing() {
        double sometimes = (new Attempt(End.FINISHED, POLE, 3_000, 0).goalScore()
                + 3 * new Attempt(End.DIED, 700, 400, 0).goalScore()) / 4;
        double never = new Attempt(End.DIED, POLE - 10, 1_200, 0).goalScore();

        assertTrue(sometimes > never);
    }

    @Test
    @DisplayName("dying quickly at an obstacle is not better than trying longer")
    void dyingQuicklyIsNoShortcut() {
        Attempt gaveUp = new Attempt(End.DIED, 722, 400, 0);
        Attempt keptTrying = new Attempt(End.STUCK, 722, 580, 0);

        assertEquals(gaveUp.goalScore(), keptTrying.goalScore());
    }

    @Test
    @DisplayName("defeating every enemy of the level is worth less than finishing it")
    void huntingIsNotTheGoal() {
        double hunter = new Attempt(End.DIED, POLE - 10, 7_000, 20).goalScore()
                + new Attempt(End.DIED, POLE - 10, 7_000, 20).enemyScore();

        assertTrue(new Attempt(End.FINISHED, POLE, 7_000, 0).goalScore() > hunter);
    }
}
