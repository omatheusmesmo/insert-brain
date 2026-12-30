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
}
