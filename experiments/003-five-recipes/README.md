# 003: five recipes, and a hole in the menus

30 December 2026, stopped after 8 of 15 trainings, 64 networks, 6 threads, 5 million frames for each training, commit `ad8a810`.

**Question.** Which of the ideas from [the research](../../docs/research.md) help to get further in the level? Five recipes, each adding one idea to the one before, should run with the same three seeds.

**Nobody passed the level.** The verdict is 100 complete runs from the power button, with random numbers that nothing else uses. The pole is at about 3,160.

| Recipe | Seed 1: mean distance | Seed 1: furthest run | Seed 2: mean distance |
|---|---|---|---|
| `plain` | 976 | 1,519 | 148 |
| `final` | 1,277 | 2,748 | 0 |
| `final,goal` | 1,163 | 2,178 | 0 |
| `final,goal,places` | 1,008 | 1,432 | stopped, every exam 0 |
| `final,goal,places,stomp` | 1,171 | 2,164 | not started |

With seed 1 the four recipes with new ideas got further than `plain`, and `stomp` defeated the most enemies, 1.7 in each run against 1.1 of `plain`. One seed proves nothing, and the second one shows why.

**The zeros are not bad players.** In the training, seed 2 of `plain` reached 2,472 pixels, the furthest of all trainings. But from generation 6 on, hardly any of its 64 networks got through the menus. It learned the level and forgot how to start the game.

**The first mistake: the score allowed a trade.** The score was one sum, with about 400 points for the menus and thousands for the level, and a network played the level in its training also when it had failed in the menus. A child that forgot the menus and got a little further in the level was a winner. In seed 1 this did not happen, by luck.

**The second mistake: the training did not begin where the exam begins.** The training of the menus began 150 frames after power on, with the selection of the game already on the screen. The exam begins at the power button. The champion of `plain` with seed 2 left the menus in 4 of 4 tries of the training kind, and in 1 of 4 from the power button. In `final,goal` with seed 2, up to 41 of 64 networks left the menus in the training while none of the 8 exams got past them. That fits the same cause, but the networks were not saved, so it is not proven.

**A third one, found on the way.** With every exam at 0, the first network of all stayed the champion, and nothing of what was learned later was kept. Its verdict says nothing about the training.

**What changes.**

- Networks are ranked by the menus first, and by the level only among equals.
- The menus are trained from the power button.
- The best network of the last exam is saved too, not only the champion.

The numbers of seed 1 stay valid as a description of those five trainings, but the recipes are compared again from the beginning, because all of them had the same hole.
