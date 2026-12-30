# 001: does anything learn at all?

30 December 2026, 3 minutes, seed 1, 64 networks, 4 threads.

**Question.** Do the pieces work together, and does the score move in the right direction? Three minutes are far too short to finish the level.

**Result.** Yes, it learns.

| Generation | Through the menus | Median score | Furthest position |
|---|---|---|---|
| 0 | 1 of 64 | 197 | 594 |
| 1 | 6 of 64 | 268 | 691 |
| 2 | 23 of 64 | 445 | 587 |
| 3 | 44 of 64 | 683 | 740 |

The menus are learned first, because they are easy: the network only has to press Start while it sees that the level is not on. The pole is at about 3,160 pixels, so 740 is a quarter of the way, and no network finished.

**The exam failed.** The best network of generation 0 did not leave the menus in any of the 20 runs, so its distance is 0. That was the only exam of this run.

**What was wrong: speed.** Four threads made only 908 to 1,131 frames per second together. A generation took 35 to 82 seconds. A profile of the emulator says where the time goes: at least 15% makes sound that nobody hears, and in the level the game is done with its work between the lines 87 and 137 of the 240 of the picture. The rest of the frame only draws.

**Next.** Make the emulator skip what nobody sees or hears, and prove that the game cannot tell.

The computer was busy with other work during the run (load of 15 to 18 on 12 hardware threads), so the speeds are only good for comparisons made on the same day.
