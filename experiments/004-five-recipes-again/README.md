# 004: the five recipes again, and the simple one wins

30 and 31 December 2026, 15 trainings, 64 networks, 5 million frames for each training, commit `f82306f`. The first training had 6 threads for itself, the others ran two at a time with 6 threads each, until only one was left. The budget is counted in frames, so this changes the seconds and not the comparison.

**Question.** The same as in [003](../003-five-recipes): which ideas from [the research](../../docs/research.md) help to get further in the level? This time with the menus repaired.

**Nobody passed the level.** The verdict is 100 complete runs from the power button, with random numbers that nothing else uses. The pole is at about 3,160. These are the mean distances:

| Recipe | Seed 1 | Seed 2 | Seed 3 | Mean of the three | Furthest run | Generations |
|---|---|---|---|---|---|---|
| `plain` | 1,638 | 1,648 | 1,086 | 1,458 | 2,402 | 66 to 72 |
| `final` | 589 | 803 | 946 | 779 | 1,518 | 41 to 48 |
| `final,goal` | 663 | 575 | 792 | 677 | 1,411 | 40 to 52 |
| `final,goal,places` | 764 | 707 | 1,472 | 981 | 2,178 | 47 to 61 |
| `final,goal,places,stomp` | 613 | 1,348 | 1,515 | 1,159 | 2,468 | 47 to 50 |

**The repair of the menus worked.** None of the 1,500 runs ended before the level. In 003, two champions of seed 2 never got there.

**We expected the opposite.** `final` lets the 16 best networks play 6 more tries before they become parents, so that luck counts less. It was the first thing that we wanted to change, and it is the one that hurt: with each of the three seeds, `plain` got further than `final` and than `final,goal`.

**Where they stop: at the pipes.** The first four pipes of the level stop Mario at 434, 594, 722 and 898 pixels. A run that ends there means that Mario pushed against the pipe until the time without progress was over.

| Recipe | Runs of 300 stopped by a pipe | Runs of 300 that got past the fourth pipe |
|---|---|---|
| `plain` | 14 | 244 |
| `final` | 166 | 58 |
| `final,goal` | 127 | 53 |
| `final,goal,places` | 158 | 117 |
| `final,goal,places,stomp` | 54 | 170 |

**What may explain it.**

- *Fewer generations.* The extra tries cost frames, so the recipes with `final` had about a third fewer generations. This is only a part of it: up to generation 40, the last two exams had a mean of 1,185 with `plain` and 714 with `final`.
- *Less luck, fewer discoveries.* A network that has just learned to jump over a pipe does it once in a while and fails in many other tries. With two tries it can win by luck and have children, which get better at it. With eight tries, a safe network that always stops at the pipe can have the better mean. This fits the pipes above, but nothing here measured it, so it is an idea and not a result.

**What this does not show.**

- Three seeds are few. The best training of `final` (946) is close to the worst one of `plain` (1,086), and the complete recipe beat `plain` with seed 3.
- `goal`, `places` and `stomp` were only tried on top of `final`. With it, `places` and `stomp` had better means, but how they do without it is unknown. That was a weakness of the plan: ideas that are stacked cannot be judged one by one.

**Enemies.** `plain` defeated the most, 2.3 to 3.1 in each run, without a point for it. It gets further and meets more of them, so this says nothing against `stomp`: with `final,goal,places` the mean was 1.5, and with `stomp` 1.2, but the seeds differ more than that.

**What changes.** `final` is taken out. The exams of `plain` were still rising at the end with seeds 1 and 2, so the next experiment gives four times the frames to `plain` and to `places,stomp`, the two ideas that looked best on top of `final`, now without it.
