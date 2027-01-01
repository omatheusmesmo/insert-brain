package dev.omatheusmesmo.insertbrain;

import dev.omatheusmesmo.selfmat.nes.emulator.core.input.Button;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MoveTest {

    @Test
    @DisplayName("somebody who held the jump button and stands still lets it go, so the next frame is a new jump")
    void letsTheJumpButtonGo() {
        assertEquals(Button.RIGHT.mask(), Move.JUMP.buttonsAtFirst(Move.JUMP, true));
        assertEquals(Button.RIGHT.mask() | Button.B.mask(), Move.RUNNING_JUMP.buttonsAtFirst(Move.JUMP, true));
    }

    @Test
    @DisplayName("the button stays down in the air and while Mario moves, because that makes a jump higher")
    void keepsTheJumpButton() {
        assertEquals(Move.JUMP.buttons(), Move.JUMP.buttonsAtFirst(Move.JUMP, false));
        assertEquals(Move.JUMP.buttons(), Move.JUMP.buttonsAtFirst(Move.WALK, true));
    }

    @Test
    @DisplayName("nobody can stop the game in the middle of the level")
    void cannotPause() {
        assertEquals(0, Move.START.buttonsInTheLevel());
        assertEquals(0, Move.SELECT.buttonsAtFirst(Move.NOTHING, true));
        assertEquals(Button.START.mask(), Move.START.buttons());
    }
}
