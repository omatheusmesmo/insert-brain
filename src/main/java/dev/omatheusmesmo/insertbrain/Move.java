package dev.omatheusmesmo.insertbrain;

import dev.omatheusmesmo.selfmat.nes.emulator.core.input.Button;

/** What the player can hold for one decision. */
enum Move {
    NOTHING,
    START(Button.START),
    SELECT(Button.SELECT),
    WALK(Button.RIGHT),
    RUN(Button.RIGHT, Button.B),
    JUMP(Button.RIGHT, Button.A),
    RUNNING_JUMP(Button.RIGHT, Button.A, Button.B),
    BACK(Button.LEFT);

    static final Move[] ALL = values();

    private final int buttons;

    Move(Button... held) {
        int mask = 0;
        for (Button button : held) {
            mask |= button.mask();
        }
        buttons = mask;
    }

    int buttons() {
        return buttons;
    }

    /** @return What to press in the level, where Start would stop the game until the time is over. */
    int buttonsInTheLevel() {
        return buttons & ~(Button.START.mask() | Button.SELECT.mask());
    }

    /**
     * The game only jumps when the button goes down, so a network that kept choosing to jump could hold it in front of a
     * wall and stand still until the time was over. There, the button goes up for one frame.
     *
     * @return What to press in the level in the first frame of a decision
     */
    int buttonsAtFirst(Move before, boolean standingStill) {
        int pressed = buttonsInTheLevel();
        return standingStill && before.jumps() ? pressed & ~Button.A.mask() : pressed;
    }

    private boolean jumps() {
        return (buttons & Button.A.mask()) != 0;
    }
}
