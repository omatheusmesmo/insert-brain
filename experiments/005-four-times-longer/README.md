# 005: four times longer, the first finished levels, and a staircase

31 December 2026 and 1 January 2027, 6 trainings, 64 networks, 20 million frames for each training, commit `82fb837`. They ran two at a time with 6 threads each, on a computer that was also doing other work. The budget is counted in frames, so this changes the seconds and not the comparison.

**Question.** [004](../004-five-recipes-again) ended with exams that were still rising. Do four times the frames get further, and do `places` and `stomp` help without `final`?

**The level was finished for the first time, but it is not passed.** The verdict is 100 complete runs from the power button, with random numbers that nothing else uses. Six of the 600 runs finished. The plan asks for most of the runs of one champion, and the best champion finished 3 of 100. The pole is at about 3,160.

| Recipe | Seed 1 | Seed 2 | Seed 3 | Mean of the three | Finished, of 300 | Generations |
|---|---|---|---|---|---|---|
| `plain`, 5 million frames (004) | 1,638 | 1,648 | 1,086 | 1,458 | 0 | 66 to 72 |
| `plain` | 2,077 | 905 | 2,045 | 1,675 | 5 | 220 to 226 |
| `places,stomp` | 1,626 | 1,320 | 1,882 | 1,609 | 1 | 289 to 320 |

**The pipes do not stop `plain` any more. Now it is a staircase.** The first staircase begins at about 2,140 pixels. Mario climbs one or two steps and pushes against the next one, without a jump, until the time without progress is over. The video of a run shows it, and the distances repeat to the pixel: 2,162 is the second step.

| Recipe | Runs of 300 stopped by a pipe | Runs of 300 stopped on the staircase | Runs of 300 that got past it |
|---|---|---|---|
| `plain` | 0 | 86 | 53 |
| `places,stomp` | 18 | 51 | 16 |

With seed 3 of `plain`, 52 of 100 runs end there. The rest is mostly enemies and holes: 169 of the 300 runs of `plain` and 198 of `places,stomp` ended with a death.

**A lucky run chose the wrong champion.** Seed 2 of `plain` looks like a training that got worse, but the fault is in how we choose. In the exam of 20 runs, one finished level counted more than any distance. In generation 185 one run reached the pole, and no later network could take its place. Three networks of that training, with the 100 runs of the verdict:

| Network of `plain`, seed 2 | Finished | Mean distance | Runs that ended before 330 pixels, near the first enemy |
|---|---|---|---|
| Generation 185, the champion | 1 | 905 | 59 |
| Generation 225, the last exam | 0 | 1,704 | 14 |
| Generation 70, the best mean of the first 100 generations | 0 | 1,648 | 0 |

The champion stays the champion in the first table, because changing the rule after seeing the result would be cheating. The next experiment uses another rule from the start.

**What this does not show.**

- That one recipe is better. The means differ by 66 pixels, and two seeds of `plain` by 1,172. `places,stomp` was further with seed 2 only, where the champion of `plain` was the unlucky one.
- That `stomp` teaches to attack. Its runs defeated 2.7 enemies on average and the ones of `plain` 1.9, but seed 3 of `plain` defeated 2.8 without a point for it, and the champion of seed 2 usually died at the first enemy.
- That more frames alone would finish the level. Two of the three trainings of `plain` were better with four times the frames, and both stop at the same place.

**What changes.**

- The champion needs a better rule: the mean distance, where a finished level counts as its distance and a fixed bonus, and not as more than everything else.
- The staircase comes first. `places` already lets tries begin near it, and that was not enough: 67 runs of `places,stomp` reached the staircase and 16 got past it, against 139 and 53 with `plain`. So the next step is to look at what the network sees in front of the second step, before changing the score again.
- After that, choosing parents by how they do in different parts of the level, and not by one sum.

## Added later: the staircase was a mistake of ours

1 January 2027. The plan was to look at what the network sees in front of the second step. It sees the step, and it chooses to jump. Mario does not jump because of how we press the buttons, and not because of what the network learned.

- **The jump button never went up.** The game jumps when A goes down, not while it is down. A network that chose "jump" in every decision held A all the time. In the 8 stuck runs that we looked at, A was down for about 170 frames in a row, with Mario standing in front of the step.
- **Start stops the game.** With the first mistake fixed, we looked at 4 runs that still got stuck, and all of them were paused. The network had pressed Start in the middle of the level, and nothing moved until the time was over.

Now A goes up for one frame when Mario stands still and the move before was a jump too, and Start and Select do nothing inside the level. The same six champions, with the same random numbers of the verdict and **without any new training**:

| Champion | As published above | Jump button fixed | Both fixed |
|---|---|---|---|
| `plain`, seed 1 | 2,077, 1 finished | 2,110, 4 finished | 2,157, 6 finished |
| `plain`, seed 2 | 905, 1 finished | 915, 3 finished | 915, 3 finished |
| `plain`, seed 3 | 2,045, 3 finished | 2,257, 5 finished | 2,365, 13 finished |
| `places,stomp`, seed 1 | 1,626, 0 finished | 1,764, 6 finished | 1,790, 10 finished |
| `places,stomp`, seed 2 | 1,320, 1 finished | 1,496, 2 finished | 1,528, 2 finished |
| `places,stomp`, seed 3 | 1,882, 0 finished | 2,010, 0 finished | 2,010, 0 finished |
| **Finished, of 600** | **6** | **20** | **34** |

The last network of `plain` with seed 2, the one that the lucky run kept away from the title, finished 0 of 100 before and 20 of 100 now. That is more than any champion, so the bad rule for the champion cost more than it looked.

**A stricter rule was worse.** The first version let A go in every decision on the ground. The champion of `plain` with seed 3 fell from 2,045 to 619, because these networks had learned to play with the button as it was. The softer rule only acts where Mario was stuck anyway.

**What is still open.** 26 of the 300 runs of `plain` still get stuck on the first staircase, and we have not looked at why. And these networks were trained with the broken controls. The next experiment trains from zero with the fixed ones and with a champion chosen by the mean distance, where a finished run adds 1,000 pixels to its own distance.
