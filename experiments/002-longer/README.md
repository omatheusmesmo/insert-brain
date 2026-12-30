# 002: the same seed, faster and longer

30 December 2026, stopped after 23 minutes, seed 1, 64 networks, 4 threads.

**Question.** Does the mode without picture and sound change the training, and how far does the method get with more time?

**The shortcut is right.** The first four generations have exactly the numbers of [experiment 001](../001-does-it-learn), down to the count of frames, in 125 seconds instead of 208.

**The method gets stuck.** 42 generations and 2.6 million frames:

| Generation | Exam: mean distance | Exam: finished |
|---|---|---|
| 0 | 0 | 0 of 20 |
| 5 | 591 | 0 of 20 |
| 10 | 656 | 0 of 20 |
| 15 | 633 | 0 of 20 |
| 20 | 650 | 0 of 20 |
| 25 | 677 | 0 of 20 |
| 30 | 706 | 0 of 20 |
| 35 | 596 | 0 of 20 |
| 40 | 657 | 0 of 20 |

The menus are solved by generation 5. After that the exam moves between 590 and 710 pixels, while the training reports best distances of up to 1,125. The networks that look best were mostly lucky.

**How it dies.** The champion of generation 30 played the level 30 more times: 20 deaths before the first pit, where only enemies can kill, 6 times stuck at a pipe, and 4 deaths at about 1,100, where the first pit is. The champion of generation 5 died 6 times near the first enemy, and this one only once, so it did learn something.

**Where the time goes.** In a profile of one thread, the network takes 0.1% and the emulator the rest: 43.7% for the CPU and the memory of the console, 41.9% for the picture that still has to be calculated, 14.0% for the channels of the sound. A faster network, with the Vector API or on a GPU, could save at most that 0.1%.

**Why it was stopped.** [Reading about the problem](../../docs/research.md) showed mistakes in the score that more time does not fix. The same seed runs again, for longer, as `plain` in the next experiment.
